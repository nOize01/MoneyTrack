package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.BillItemEntity
import com.example.data.local.MoneyTrackDatabase
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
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
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.data.remote.VersionComparator
import com.example.data.repository.ReportRepository
import com.example.data.repository.TransactionRepository
import com.example.domain.BalanceCalculator
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
)

class MoneyTrackViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val GITHUB_OWNER = "nOize01"
        const val GITHUB_REPO = "MoneyTrack"
        const val GITHUB_REPO_URL = "https://github.com/nOize01/MoneyTrack"
        const val GITHUB_RELEASES_URL = "https://github.com/nOize01/MoneyTrack/releases"
    }

    private val database = MoneyTrackDatabase.getInstance(application)
    private val transactionRepository = TransactionRepository(
        dao = database.transactionDao(),
        savingsDao = database.savingsAccountDao(),
        database = database,
    )
    private val reportRepository = ReportRepository(
        database.savingsAccountDao(),
        database.billItemDao(),
    )
    private val preferencesRepository = UserPreferencesRepository(application)

    private val selectedYearMonth = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) },
    )
    private val updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private val isSettingsLoaded = MutableStateFlow(false)
    private val isPinUnlocked = MutableStateFlow(false)

    private val baseDataFlow = combine(
        transactionRepository.allTransactions,
        reportRepository.allSavingsAccounts,
        reportRepository.allBills,
        preferencesRepository.settingsFlow,
        selectedYearMonth,
    ) { transactions, savings, bills, settings, (year, month) ->
        BaseSnapshot(
            transactions = transactions,
            savings = savings,
            bills = bills,
            settings = settings,
            year = year,
            month = month,
        )
    }

    val uiState: StateFlow<MoneyTrackUiState> = combine(
        baseDataFlow,
        updateCheckState,
        isSettingsLoaded,
        isPinUnlocked,
    ) { base, updateState, loaded, unlocked ->
        val transactions = base.transactions
        val settings = base.settings
        val year = base.year
        val month = base.month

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
                    if (Formatters.isInMonth(tx.timestamp, year, month)) {
                        chartMonthIncome += tx.amount
                    }
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amount
                    if (Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)) {
                        currentMonthExpense += tx.amount
                    }
                    if (Formatters.isInMonth(tx.timestamp, year, month)) {
                        chartMonthExpense += tx.amount
                    }
                }
            }
        }

        val balanceSummary = BalanceCalculator.computeBalances(
            transactions = transactions,
            savingsAccounts = base.savings,
        )
        val totalUnpaid = base.bills.filter { !it.isPaid }.sumOf { it.amount }

        MoneyTrackUiState(
            isSettingsLoaded = loaded,
            isPinUnlocked = unlocked || !settings.pinEnabled || !settings.hasPinConfigured,
            allTransactions = transactions,
            recentTransactions = transactions.take(8),
            totalBalance = balanceSummary.totalBalance,
            cashBalance = balanceSummary.cashBalance,
            transferBalance = balanceSummary.transferBalance,
            totalIncomeAllTime = totalIncome,
            totalExpenseAllTime = totalExpense,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            selectedYear = year,
            selectedMonth = month,
            chartIncomeTotal = chartMonthIncome,
            chartExpenseTotal = chartMonthExpense,
            savingsAccounts = base.savings,
            totalSavingsBalance = balanceSummary.totalSavings,
            billItems = base.bills,
            totalUnpaidBills = totalUnpaid,
            settings = settings,
            updateCheckState = updateState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyTrackUiState(),
    )

    init {
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settingsFlow.first()
            isPinUnlocked.value = !initialSettings.pinEnabled || !initialSettings.hasPinConfigured
            isSettingsLoaded.value = true
        }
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
            if (existingId != null && existingId > 0L) {
                transactionRepository.updateTransaction(entity)
            } else {
                transactionRepository.insertTransaction(entity)
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionRepository.deleteTransaction(transaction)
        }
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            transactionRepository.clearAllTransactions()
        }
    }

    // Simpanan (Rekening, Kartu Emoney, Dompet Digital)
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
            reportRepository.saveAccount(
                SavingsAccountEntity(
                    id = existingId ?: 0L,
                    name = name.trim(),
                    category = category,
                    accountNumber = accountNumber.trim(),
                    balance = balance.coerceAtLeast(0L),
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun deleteSavingsAccount(account: SavingsAccountEntity) {
        viewModelScope.launch {
            reportRepository.deleteAccount(account)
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
            transactionRepository.transferBetweenAccounts(
                fromAccountId = from.id,
                fromAccountName = from.name,
                fromIsCash = from.category == SavingsCategory.TUNAI,
                toAccountId = to.id,
                toAccountName = to.name,
                toIsCash = to.category == SavingsCategory.TUNAI,
                amount = amount,
                note = note,
            )
        }
    }

    // Tagihan (Hutang, Tagihan Bulanan, Langganan Bulanan)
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
            reportRepository.saveBill(
                BillItemEntity(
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
                ),
            )
        }
    }

    fun toggleBillPaid(bill: BillItemEntity) {
        viewModelScope.launch {
            reportRepository.saveBill(
                bill.copy(
                    isPaid = !bill.isPaid,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun deleteBillItem(bill: BillItemEntity) {
        viewModelScope.launch {
            reportRepository.deleteBill(bill)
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
        viewModelScope.launch { preferencesRepository.updateProfile(name, email) }
    }

    fun updateMonthlyBudget(budget: Long) {
        viewModelScope.launch { preferencesRepository.updateMonthlyBudget(budget) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.updateThemeMode(mode) }
    }

    fun updatePaymentPreference(pref: PaymentPreference) {
        viewModelScope.launch { preferencesRepository.updatePaymentPreference(pref) }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            updateCheckState.value = UpdateCheckState.Checking
            try {
                val release = GitHubUpdateClient.api.getLatestRelease(GITHUB_OWNER, GITHUB_REPO)
                val current = BuildConfig.VERSION_NAME
                if (VersionComparator.isNewerVersion(release.tagName, current)) {
                    val apkAsset = release.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true)
                    }
                    updateCheckState.value = UpdateCheckState.UpdateAvailable(
                        currentVersion = current,
                        latestVersion = release.tagName,
                        releaseNotes = release.body?.takeIf { it.isNotBlank() }
                            ?: "Pembaruan Alurna ${release.tagName} tersedia di GitHub.",
                        downloadUrl = apkAsset?.browserDownloadUrl ?: release.htmlUrl,
                        releasePageUrl = release.htmlUrl,
                        apkName = apkAsset?.name,
                    )
                } else {
                    updateCheckState.value = UpdateCheckState.UpToDate(currentVersion = current)
                }
            } catch (e: Exception) {
                updateCheckState.value = UpdateCheckState.Error(
                    "Belum ditemukan rilis terbaru atau koneksi terputus (${e.localizedMessage ?: "cek GitHub"}).",
                )
            }
        }
    }

    private data class BaseSnapshot(
        val transactions: List<TransactionEntity>,
        val savings: List<SavingsAccountEntity>,
        val bills: List<BillItemEntity>,
        val settings: UserSettings,
        val year: Int,
        val month: Int,
    )
}
