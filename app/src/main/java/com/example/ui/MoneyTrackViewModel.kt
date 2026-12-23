package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.data.local.BillItemEntity
import com.example.data.local.MoneyTrackDatabase
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.repository.TransactionRepository
import androidx.room.withTransaction
import com.example.data.model.BillKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.SavingsCategory
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.PinHasher
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.CloudStreamResult
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.FirestoreUserSettings
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.data.remote.UpdateDownloadState
import com.example.data.remote.VersionComparator
import com.example.domain.BalanceCalculator
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

data class DonutSlice(
    val id: String,
    val label: String,
    val amount: Long,
    val percentage: Float,
    val colorHex: androidx.compose.ui.graphics.Color,
    val transactionCount: Int,
)

data class MoneyTrackUiState(
    val isSettingsLoaded: Boolean = false,
    val isPinUnlocked: Boolean = false,
    val isGuestMode: Boolean = true,
    val isCloudSyncing: Boolean = false,
    val isCloudSynced: Boolean = false,
    val cloudError: String? = null,
    val guestMigrationMessage: String? = null,
    val authEmail: String = "",
    val allTransactions: List<TransactionEntity> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val totalBalance: Long = 0L,
    val cashBalance: Long = 0L,
    val transferBalance: Long = 0L,
    val totalIncomeAllTime: Long = 0L,
    val totalExpenseAllTime: Long = 0L,
    val currentMonthIncome: Long = 0L,
    val currentMonthExpense: Long = 0L,
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val chartIncomeTotal: Long = 0L,
    val chartExpenseTotal: Long = 0L,
    val savingsAccounts: List<SavingsAccountEntity> = emptyList(),
    val totalSavingsBalance: Long = 0L,
    val billItems: List<BillItemEntity> = emptyList(),
    val totalUnpaidBills: Long = 0L,
    val settings: UserSettings = UserSettings(),
    val evaluationNotes: Map<String, String> = emptyMap(),
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
)

class MoneyTrackViewModel(
    appContext: Context,
    private val userId: String?,
    private val syncRepository: FirestoreSyncRepository = FirestoreSyncRepository(appContext),
) : ViewModel() {

    val isGuestMode: Boolean
        get() = userId.isNullOrBlank()

    companion object {
        const val GITHUB_OWNER = "nOize01"
        const val GITHUB_REPO = "MoneyTrack"
        const val GITHUB_REPO_URL = "https://github.com/nOize01/MoneyTrack"
        const val GITHUB_RELEASES_URL = "https://github.com/nOize01/MoneyTrack/releases"

        fun factory(context: Context, userId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MoneyTrackViewModel(
                    appContext = context.applicationContext,
                    userId = userId,
                )
            }
        }
    }

    private val localDb = MoneyTrackDatabase.getInstance(appContext)
    private val localTxRepository = TransactionRepository(
        dao = localDb.transactionDao(),
        savingsDao = localDb.savingsAccountDao(),
        database = localDb,
    )
    private val preferencesRepository = UserPreferencesRepository(appContext)
    val updateManager = AppUpdateManager(appContext)

    private val authUser = if (!userId.isNullOrBlank()) Firebase.auth.currentUser else null
    private val authEmailValue = authUser?.email.orEmpty()

    private val cloudTransactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private val cloudAccounts = MutableStateFlow<List<SavingsAccountEntity>>(emptyList())
    private val cloudBills = MutableStateFlow<List<BillItemEntity>>(emptyList())
    private val cloudSettings = MutableStateFlow<FirestoreUserSettings?>(null)
    private val isCloudSyncing = MutableStateFlow(!userId.isNullOrBlank())
    private val isCloudSynced = MutableStateFlow(false)
    private val cloudError = MutableStateFlow<String?>(null)
    private val guestMigrationMessage = MutableStateFlow<String?>(null)
    private val localSettings = MutableStateFlow(UserSettings())
    private val evaluationNotes = MutableStateFlow<Map<String, String>>(emptyMap())

    private val selectedYearMonth = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) },
    )
    private val updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private val updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    private val _pendingInstallFile = MutableStateFlow<File?>(null)
    val pendingInstallFile: StateFlow<File?> = _pendingInstallFile.asStateFlow()
    private val isSettingsLoaded = MutableStateFlow(false)
    private val isPinUnlocked = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(
        MoneyTrackUiState(
            isGuestMode = userId.isNullOrBlank(),
            authEmail = authEmailValue,
        ),
    )
    val uiState: StateFlow<MoneyTrackUiState> = _uiState.asStateFlow()

    private val listenerJobs = mutableListOf<Job>()
    private var updateDownloadJob: Job? = null
    private var lastUpdateTarget: UpdateCheckState.UpdateAvailable? = null
    private var hasAutoCheckedUpdate = false

    init {
        viewModelScope.launch {
            val initialLocal = preferencesRepository.settingsFlow.first()
            localSettings.value = initialLocal
            isPinUnlocked.value = !initialLocal.pinEnabled || !initialLocal.hasPinConfigured
            isSettingsLoaded.value = true
        }

        // Observe device-local PIN, preferences & evaluation notes
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { prefs ->
                localSettings.value = prefs
            }
        }
        viewModelScope.launch {
            preferencesRepository.evaluationNotesFlow.collect { notes ->
                evaluationNotes.value = notes
            }
        }

        // Combine flows into single UI state
        viewModelScope.launch {
            val dataFlow = combine(
                cloudTransactions,
                cloudAccounts,
                cloudBills,
                cloudSettings,
                localSettings,
            ) { transactions, savings, bills, remoteSettings, localPrefs ->
                DataSnapshot(
                    transactions = transactions,
                    savings = savings,
                    bills = bills,
                    remoteSettings = remoteSettings,
                    localPrefs = localPrefs,
                )
            }
            val metaFlow = combine(
                selectedYearMonth,
                updateCheckState,
                updateDownloadState,
                isSettingsLoaded,
                isPinUnlocked,
            ) { (year, month), updateState, downloadState, loaded, unlocked ->
                MetaSnapshot(year, month, updateState, downloadState, loaded, unlocked)
            }
            val statusFlow = combine(
                isCloudSyncing,
                isCloudSynced,
                cloudError,
                guestMigrationMessage,
                evaluationNotes,
            ) { syncing, synced, error, migrationMsg, evalNotes ->
                SyncSnapshot(syncing, synced, error, migrationMsg, evalNotes)
            }
            combine(dataFlow, metaFlow, statusFlow) { data, meta, sync ->
                buildUiState(data, meta, sync)
            }.collect { newState ->
                _uiState.value = newState
            }
        }

        if (userId.isNullOrBlank()) {
            startLocalGuestObservers()
        } else {
            // Initialize cloud profile and automatically merge any local guest records into cloud
            viewModelScope.launch {
                val initialLocal = preferencesRepository.settingsFlow.first()
                syncRepository.ensureUserSettingsInitialized(
                    displayName = authUser?.displayName ?: initialLocal.userName,
                    email = authUser?.email ?: initialLocal.userEmail,
                    initialBudget = initialLocal.monthlyBudget,
                    initialThemeMode = initialLocal.themeMode,
                    initialPaymentPreference = initialLocal.paymentPreference,
                )
                try {
                    val localTx = localDb.transactionDao().getAllTransactions().first()
                    val localAcc = localDb.savingsAccountDao().getAllAccounts().first()
                    val localBills = localDb.billItemDao().getAllBills().first()
                    if (localTx.isNotEmpty() || localAcc.isNotEmpty() || localBills.isNotEmpty()) {
                        syncRepository.mergeLocalGuestData(
                            localTransactions = localTx,
                            localAccounts = localAcc,
                            localBills = localBills,
                        ).onSuccess { count ->
                            // Clear migrated local guest rows so they never duplicate on future logins
                            localDb.withTransaction {
                                localDb.transactionDao().deleteAll()
                                localDb.savingsAccountDao().deleteAll()
                                localDb.billItemDao().deleteAll()
                            }
                            if (count > 0) {
                                guestMigrationMessage.value =
                                    "$count catatan lokal berhasil disinkronkan ke akun Google Anda!"
                            }
                        }.onFailure { err ->
                            cloudError.value =
                                "Gagal menyinkronkan catatan lokal: ${err.localizedMessage ?: "coba lagi"}"
                        }
                    }
                } catch (_: Exception) {
                    // Non-fatal: continue with cloud streams
                }
            }
            startCloudListeners(userId)
        }

        updateManager.cleanupAfterUpgrade()
        if (!hasAutoCheckedUpdate) {
            hasAutoCheckedUpdate = true
            checkForUpdates(autoDownload = true)
        }
    }

    private fun startLocalGuestObservers() {
        stopCloudListeners()
        isCloudSyncing.value = false
        isCloudSynced.value = false
        listenerJobs += viewModelScope.launch {
            localDb.transactionDao().getAllTransactions().collect { txs ->
                cloudTransactions.value = txs
            }
        }
        listenerJobs += viewModelScope.launch {
            localDb.savingsAccountDao().getAllAccounts().collect { accs ->
                cloudAccounts.value = accs
            }
        }
        listenerJobs += viewModelScope.launch {
            localDb.billItemDao().getAllBills().collect { bills ->
                cloudBills.value = bills
            }
        }
    }

    private fun startCloudListeners(activeUid: String) {
        stopCloudListeners()
        var txReady = false
        var accReady = false
        var billReady = false
        var settingsReady = false

        fun markReady() {
            if (txReady && accReady && billReady && settingsReady) {
                isCloudSyncing.value = false
                isCloudSynced.value = true
            }
        }

        listenerJobs += viewModelScope.launch {
            syncRepository.observeTransactions(activeUid).collect { result ->
                when (result) {
                    is CloudStreamResult.Success -> {
                        cloudTransactions.value = result.data
                        cloudError.value = null
                        txReady = true
                        markReady()
                    }
                    is CloudStreamResult.Error -> {
                        cloudError.value = result.message
                        isCloudSyncing.value = false
                    }
                }
            }
        }
        listenerJobs += viewModelScope.launch {
            syncRepository.observeSavingsAccounts(activeUid).collect { result ->
                when (result) {
                    is CloudStreamResult.Success -> {
                        cloudAccounts.value = result.data
                        accReady = true
                        markReady()
                    }
                    is CloudStreamResult.Error -> {
                        cloudError.value = result.message
                        isCloudSyncing.value = false
                    }
                }
            }
        }
        listenerJobs += viewModelScope.launch {
            syncRepository.observeBillItems(activeUid).collect { result ->
                when (result) {
                    is CloudStreamResult.Success -> {
                        cloudBills.value = result.data
                        billReady = true
                        markReady()
                    }
                    is CloudStreamResult.Error -> {
                        cloudError.value = result.message
                        isCloudSyncing.value = false
                    }
                }
            }
        }
        listenerJobs += viewModelScope.launch {
            syncRepository.observeUserSettings(activeUid).collect { result ->
                when (result) {
                    is CloudStreamResult.Success -> {
                        cloudSettings.value = result.data
                        settingsReady = true
                        markReady()
                    }
                    is CloudStreamResult.Error -> {
                        cloudError.value = result.message
                        isCloudSyncing.value = false
                    }
                }
            }
        }
    }

    fun stopCloudListeners() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs.clear()
    }

    override fun onCleared() {
        stopCloudListeners()
        updateDownloadJob?.cancel()
        updateManager.cancelActiveDownload()
        super.onCleared()
    }

    private fun buildUiState(
        data: DataSnapshot,
        meta: MetaSnapshot,
        sync: SyncSnapshot,
    ): MoneyTrackUiState {
        val transactions = data.transactions
        val remote = data.remoteSettings
        val mergedSettings = data.localPrefs.copy(
            userName = remote?.userName?.takeIf { it.isNotBlank() }
                ?: authUser?.displayName?.takeIf { it.isNotBlank() }
                ?: data.localPrefs.userName,
            userEmail = authEmailValue.ifBlank {
                remote?.userEmail?.takeIf { it.isNotBlank() } ?: data.localPrefs.userEmail
            },
            monthlyBudget = remote?.monthlyBudget ?: data.localPrefs.monthlyBudget,
            themeMode = remote?.resolvedThemeMode() ?: data.localPrefs.themeMode,
            paymentPreference = remote?.resolvedPaymentPreference() ?: data.localPrefs.paymentPreference,
        )

        val nowCal = Calendar.getInstance()
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowMonth = nowCal.get(Calendar.MONTH)

        var totalIncome = 0L
        var totalExpense = 0L
        var currentMonthIncome = 0L
        var currentMonthExpense = 0L
        var chartMonthIncome = 0L
        var chartMonthExpense = 0L

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncome += tx.amount
                    if (Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)) {
                        currentMonthIncome += tx.amount
                    }
                    if (Formatters.isInMonth(tx.timestamp, meta.year, meta.month)) {
                        chartMonthIncome += tx.amount
                    }
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amount
                    if (Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)) {
                        currentMonthExpense += tx.amount
                    }
                    if (Formatters.isInMonth(tx.timestamp, meta.year, meta.month)) {
                        chartMonthExpense += tx.amount
                    }
                }
            }
        }

        val balanceSummary = BalanceCalculator.computeBalances(
            transactions = transactions,
            savingsAccounts = data.savings,
        )
        val totalUnpaid = data.bills.filter { !it.isPaid && it.kind != BillKind.PIUTANG }.sumOf { it.amount }

        return MoneyTrackUiState(
            isSettingsLoaded = meta.loaded,
            isPinUnlocked = meta.unlocked || !mergedSettings.pinEnabled || !mergedSettings.hasPinConfigured,
            isGuestMode = isGuestMode,
            isCloudSyncing = sync.syncing,
            isCloudSynced = sync.synced,
            cloudError = sync.error,
            guestMigrationMessage = sync.migrationMessage,
            authEmail = authEmailValue.ifBlank { mergedSettings.userEmail },
            allTransactions = transactions,
            recentTransactions = transactions.take(8),
            totalBalance = balanceSummary.totalBalance,
            cashBalance = balanceSummary.cashBalance,
            transferBalance = balanceSummary.transferBalance,
            totalIncomeAllTime = totalIncome,
            totalExpenseAllTime = totalExpense,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            selectedYear = meta.year,
            selectedMonth = meta.month,
            chartIncomeTotal = chartMonthIncome,
            chartExpenseTotal = chartMonthExpense,
            savingsAccounts = data.savings,
            totalSavingsBalance = balanceSummary.totalSavings,
            billItems = data.bills,
            totalUnpaidBills = totalUnpaid,
            settings = mergedSettings,
            evaluationNotes = sync.evalNotes,
            updateCheckState = meta.updateState,
            updateDownloadState = meta.downloadState,
        )
    }

    fun saveEvaluationNote(periodKey: String, note: String) {
        viewModelScope.launch {
            preferencesRepository.saveEvaluationNote(periodKey, note)
        }
    }

    fun dismissCloudError() {
        cloudError.value = null
    }

    fun dismissGuestMigrationMessage() {
        guestMigrationMessage.value = null
    }

    fun verifyPin(rawPin: String): Boolean {
        val matches = PinHasher.matches(rawPin, uiState.value.settings.pinHash)
        if (matches) {
            isPinUnlocked.value = true
        }
        return matches
    }

    fun savePin(rawPin: String, enableImmediately: Boolean) {
        viewModelScope.launch {
            preferencesRepository.savePin(rawPin, enableImmediately)
            isPinUnlocked.value = true
        }
    }

    fun setPinEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPinEnabled(enabled)
            if (!enabled) {
                isPinUnlocked.value = true
            }
        }
    }

    fun addOrUpdateTransaction(
        existingId: Long? = null,
        title: String,
        amount: Long,
        type: TransactionType,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        timestamp: Long,
        note: String,
        isAutoCategorized: Boolean,
        savingsAccountId: Long? = null,
    ) {
        if (amount <= 0L) return
        viewModelScope.launch {
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                title = title.trim().ifEmpty { category.label },
                amount = amount,
                type = type,
                category = category,
                paymentMethod = paymentMethod,
                timestamp = timestamp,
                note = note.trim(),
                isAutoCategorized = isAutoCategorized,
                savingsAccountId = savingsAccountId,
            )
            if (isGuestMode) {
                if (existingId != null && existingId > 0L) {
                    localTxRepository.updateTransaction(entity)
                } else {
                    localTxRepository.insertTransaction(entity)
                }
            } else {
                syncRepository.saveTransaction(entity)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menyimpan transaksi." }
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            if (isGuestMode) {
                localTxRepository.deleteTransaction(transaction)
            } else {
                syncRepository.deleteTransaction(transaction)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menghapus transaksi." }
            }
        }
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            if (isGuestMode) {
                localTxRepository.clearAllTransactions()
            } else {
                syncRepository.clearAllTransactions()
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menghapus semua transaksi." }
            }
        }
    }

    fun saveSavingsAccount(
        existingId: Long? = null,
        name: String,
        category: SavingsCategory,
        accountNumber: String,
        balance: Long,
        note: String,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = SavingsAccountEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                category = category,
                accountNumber = accountNumber.trim(),
                balance = balance.coerceAtLeast(0L),
                note = note.trim(),
                updatedAt = System.currentTimeMillis(),
            )
            if (isGuestMode) {
                if (existingId != null && existingId > 0L) {
                    localDb.savingsAccountDao().update(entity)
                } else {
                    localDb.savingsAccountDao().insert(entity)
                }
            } else {
                syncRepository.saveSavingsAccount(entity)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menyimpan rekening." }
            }
        }
    }

    fun deleteSavingsAccount(account: SavingsAccountEntity) {
        viewModelScope.launch {
            if (isGuestMode) {
                localDb.savingsAccountDao().delete(account)
            } else {
                syncRepository.deleteSavingsAccount(account)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menghapus rekening." }
            }
        }
    }

    fun transferBetweenAccounts(
        from: SavingsAccountEntity,
        to: SavingsAccountEntity,
        amount: Long,
        note: String,
    ) {
        if (amount <= 0L || from.id == to.id) return
        viewModelScope.launch {
            val fromIsCash = from.category == SavingsCategory.TUNAI
            val toIsCash = to.category == SavingsCategory.TUNAI
            if (isGuestMode) {
                localTxRepository.transferBetweenAccounts(
                    fromAccountId = from.id,
                    fromAccountName = from.name,
                    fromIsCash = fromIsCash,
                    toAccountId = to.id,
                    toAccountName = to.name,
                    toIsCash = toIsCash,
                    amount = amount,
                    note = note,
                )
            } else {
                syncRepository.transferBetweenAccounts(
                    from = from,
                    fromIsCash = fromIsCash,
                    to = to,
                    toIsCash = toIsCash,
                    amount = amount,
                    note = note,
                ).onFailure { cloudError.value = it.localizedMessage ?: "Gagal melakukan transfer." }
            }
        }
    }

    fun saveBillItem(
        existingId: Long? = null,
        title: String,
        kind: BillKind,
        amount: Long,
        dueDayOfMonth: Int,
        dueDateText: String,
        counterparty: String,
        isPaid: Boolean,
        note: String,
    ) {
        if (title.isBlank() || amount <= 0L) return
        viewModelScope.launch {
            val entity = BillItemEntity(
                id = existingId ?: 0L,
                title = title.trim(),
                kind = kind,
                amount = amount,
                dueDayOfMonth = dueDayOfMonth.coerceIn(1, 31),
                dueDateText = dueDateText.trim(),
                counterparty = counterparty.trim(),
                isPaid = isPaid,
                note = note.trim(),
                updatedAt = System.currentTimeMillis(),
            )
            if (isGuestMode) {
                if (existingId != null && existingId > 0L) {
                    localDb.billItemDao().update(entity)
                } else {
                    localDb.billItemDao().insert(entity)
                }
            } else {
                syncRepository.saveBillItem(entity)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menyimpan tagihan." }
            }
        }
    }

    fun toggleBillPaid(bill: BillItemEntity) {
        viewModelScope.launch {
            val updated = bill.copy(
                isPaid = !bill.isPaid,
                updatedAt = System.currentTimeMillis(),
            )
            if (isGuestMode) {
                localDb.billItemDao().update(updated)
            } else {
                syncRepository.saveBillItem(updated)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal memperbarui status tagihan." }
            }
        }
    }

    fun deleteBillItem(bill: BillItemEntity) {
        viewModelScope.launch {
            if (isGuestMode) {
                localDb.billItemDao().delete(bill)
            } else {
                syncRepository.deleteBillItem(bill)
                    .onFailure { cloudError.value = it.localizedMessage ?: "Gagal menghapus tagihan." }
            }
        }
    }

    fun shiftChartMonth(deltaMonths: Int) {
        selectedYearMonth.update { (year, month) ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, deltaMonths)
            }
            cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        }
    }

    fun resetChartMonthToCurrent() {
        val now = Calendar.getInstance()
        selectedYearMonth.value = now.get(Calendar.YEAR) to now.get(Calendar.MONTH)
    }

    fun updateProfile(name: String, email: String) {
        viewModelScope.launch {
            preferencesRepository.updateProfile(name, email)
            if (!isGuestMode) {
                syncRepository.updateUserSettings(
                    userName = name,
                    userEmail = authEmailValue.ifBlank { email },
                )
            }
        }
    }

    fun updateMonthlyBudget(budget: Long) {
        viewModelScope.launch {
            preferencesRepository.updateMonthlyBudget(budget)
            if (!isGuestMode) {
                syncRepository.updateUserSettings(monthlyBudget = budget)
            }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.updateThemeMode(mode)
            if (!isGuestMode) {
                syncRepository.updateUserSettings(themeMode = mode)
            }
        }
    }

    fun updatePaymentPreference(pref: PaymentPreference) {
        viewModelScope.launch {
            preferencesRepository.updatePaymentPreference(pref)
            if (!isGuestMode) {
                syncRepository.updateUserSettings(paymentPreference = pref)
            }
        }
    }

    fun checkForUpdates(autoDownload: Boolean = false) {
        viewModelScope.launch {
            updateCheckState.value = UpdateCheckState.Checking
            try {
                val release = GitHubUpdateClient.api.getLatestRelease(GITHUB_OWNER, GITHUB_REPO)
                val current = BuildConfig.VERSION_NAME
                if (VersionComparator.isNewerVersion(release.tagName, current)) {
                    val apkAsset = release.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true)
                    }
                    val update = UpdateCheckState.UpdateAvailable(
                        currentVersion = current,
                        latestVersion = release.tagName,
                        releaseNotes = release.body?.takeIf { it.isNotBlank() }
                            ?: "Pembaruan Alurna ${release.tagName} tersedia di GitHub.",
                        downloadUrl = apkAsset?.browserDownloadUrl ?: release.htmlUrl,
                        releasePageUrl = release.htmlUrl,
                        apkName = apkAsset?.name,
                    )
                    updateCheckState.value = update
                    if (autoDownload && apkAsset != null && updateDownloadState.value is UpdateDownloadState.Idle) {
                        startUpdateDownload(update)
                    }
                } else {
                    updateManager.cleanupAllUpdateFiles()
                    updateCheckState.value = UpdateCheckState.UpToDate(currentVersion = current)
                }
            } catch (e: Exception) {
                updateCheckState.value = UpdateCheckState.Error(
                    "Belum ditemukan rilis terbaru atau koneksi terputus (${e.localizedMessage ?: "cek GitHub"}).",
                )
            }
        }
    }

    fun startUpdateDownload(update: UpdateCheckState.UpdateAvailable) {
        if (update.apkName.isNullOrBlank() || !update.downloadUrl.endsWith(".apk", ignoreCase = true)) {
            return
        }
        if (updateDownloadState.value is UpdateDownloadState.Downloading) return

        lastUpdateTarget = update
        val fileName = update.apkName
        updateDownloadJob?.cancel()
        updateDownloadState.value = UpdateDownloadState.Downloading(
            versionName = update.latestVersion,
            fileName = fileName,
            downloadUrl = update.downloadUrl,
            releaseNotes = update.releaseNotes,
        )

        updateDownloadJob = viewModelScope.launch {
            try {
                val apkFile = updateManager.downloadApk(
                    url = update.downloadUrl,
                    versionName = update.latestVersion,
                    fileName = fileName,
                    onProgress = { downloaded, total ->
                        val fraction = if (total > 0L) {
                            (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        updateDownloadState.value = UpdateDownloadState.Downloading(
                            versionName = update.latestVersion,
                            fileName = fileName,
                            downloadUrl = update.downloadUrl,
                            releaseNotes = update.releaseNotes,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            progress = fraction,
                        )
                    },
                )
                if (updateManager.canInstallPackages()) {
                    updateDownloadState.value = UpdateDownloadState.ReadyToInstall(
                        versionName = update.latestVersion,
                        fileName = apkFile.name,
                        apkPath = apkFile.absolutePath,
                    )
                    _pendingInstallFile.value = apkFile
                } else {
                    updateDownloadState.value = UpdateDownloadState.NeedsPermission(
                        versionName = update.latestVersion,
                        fileName = apkFile.name,
                        apkPath = apkFile.absolutePath,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateDownloadState.value = UpdateDownloadState.Failed(
                    versionName = update.latestVersion,
                    fileName = fileName,
                    downloadUrl = update.downloadUrl,
                    releaseNotes = update.releaseNotes,
                    message = e.localizedMessage ?: "Gagal mengunduh file pembaruan.",
                )
            }
        }
    }

    fun retryUpdateDownload() {
        lastUpdateTarget?.let { startUpdateDownload(it) }
    }

    fun cancelUpdateDownload() {
        val currentState = updateDownloadState.value
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        updateManager.cancelActiveDownload()
        if (currentState is UpdateDownloadState.Downloading) {
            updateManager.cleanupAllUpdateFiles()
        }
        updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun retriggerInstall() {
        val state = updateDownloadState.value
        val apkPath = when (state) {
            is UpdateDownloadState.ReadyToInstall -> state.apkPath
            is UpdateDownloadState.NeedsPermission -> state.apkPath
            else -> updateManager.getPendingApkFile()?.absolutePath
        } ?: return

        val file = File(apkPath)
        if (!file.exists()) {
            lastUpdateTarget?.let { startUpdateDownload(it) }
            return
        }

        if (updateManager.canInstallPackages()) {
            val versionName = lastUpdateTarget?.latestVersion ?: when (state) {
                is UpdateDownloadState.ReadyToInstall -> state.versionName
                is UpdateDownloadState.NeedsPermission -> state.versionName
                else -> ""
            }
            updateDownloadState.value = UpdateDownloadState.ReadyToInstall(
                versionName = versionName,
                fileName = file.name,
                apkPath = file.absolutePath,
            )
            _pendingInstallFile.value = file
        } else {
            val versionName = lastUpdateTarget?.latestVersion ?: when (state) {
                is UpdateDownloadState.ReadyToInstall -> state.versionName
                is UpdateDownloadState.NeedsPermission -> state.versionName
                else -> ""
            }
            updateDownloadState.value = UpdateDownloadState.NeedsPermission(
                versionName = versionName,
                fileName = file.name,
                apkPath = file.absolutePath,
            )
        }
    }

    fun onAppResumed() {
        val state = updateDownloadState.value
        if (state is UpdateDownloadState.NeedsPermission && updateManager.canInstallPackages()) {
            val file = File(state.apkPath)
            if (file.exists()) {
                updateDownloadState.value = UpdateDownloadState.ReadyToInstall(
                    versionName = state.versionName,
                    fileName = state.fileName,
                    apkPath = state.apkPath,
                )
                _pendingInstallFile.value = file
            }
        }
    }

    fun consumePendingInstallFile() {
        _pendingInstallFile.value = null
    }

    private data class DataSnapshot(
        val transactions: List<TransactionEntity>,
        val savings: List<SavingsAccountEntity>,
        val bills: List<BillItemEntity>,
        val remoteSettings: FirestoreUserSettings?,
        val localPrefs: UserSettings,
    )

    private data class MetaSnapshot(
        val year: Int,
        val month: Int,
        val updateState: UpdateCheckState,
        val downloadState: UpdateDownloadState,
        val loaded: Boolean,
        val unlocked: Boolean,
    )

    private data class SyncSnapshot(
        val syncing: Boolean,
        val synced: Boolean,
        val error: String?,
        val migrationMessage: String?,
        val evalNotes: Map<String, String>,
    )
}
