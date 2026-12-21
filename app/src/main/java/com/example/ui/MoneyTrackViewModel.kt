package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.MoneyTrackDatabase
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.PinHasher
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.data.remote.VersionComparator
import com.example.data.repository.TransactionRepository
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

enum class DateFilterPreset(val label: String) {
    ALL("Semua"),
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Rentang"),
}

data class DonutSlice(
    val id: String,
    val label: String,
    val amount: Long,
    val percentage: Float,
    val colorHex: androidx.compose.ui.graphics.Color,
    val transactionCount: Int,
)

data class ReportFilterState(
    val datePreset: DateFilterPreset = DateFilterPreset.THIS_MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val selectedCategory: TransactionCategory? = null,
    val selectedType: TransactionType? = null,
    val selectedPaymentMethod: PaymentMethod? = null,
    val searchQuery: String = "",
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
    val reportFilter: ReportFilterState = ReportFilterState(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val filteredIncomeTotal: Long = 0L,
    val filteredExpenseTotal: Long = 0L,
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
    private val transactionRepository = TransactionRepository(database.transactionDao())
    private val preferencesRepository = UserPreferencesRepository(application)

    private val selectedYearMonth = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) },
    )
    private val reportFilterState = MutableStateFlow(ReportFilterState())
    private val updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private val isSettingsLoaded = MutableStateFlow(false)
    private val isPinUnlocked = MutableStateFlow(false)

    private val baseDataFlow = combine(
        transactionRepository.allTransactions,
        preferencesRepository.settingsFlow,
        selectedYearMonth,
        reportFilterState,
        updateCheckState,
    ) { transactions, settings, (year, month), filter, updateState ->
        BaseSnapshot(
            transactions = transactions,
            settings = settings,
            year = year,
            month = month,
            filter = filter,
            updateState = updateState,
        )
    }

    val uiState: StateFlow<MoneyTrackUiState> = combine(
        baseDataFlow,
        isSettingsLoaded,
        isPinUnlocked,
    ) { base, loaded, unlocked ->
        val transactions = base.transactions
        val settings = base.settings
        val year = base.year
        val month = base.month
        val filter = base.filter
        val updateState = base.updateState

        val nowCal = Calendar.getInstance()
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowMonth = nowCal.get(Calendar.MONTH)

        var totalIncome = 0L
        var totalExpense = 0L
        var cashIncome = 0L
        var cashExpense = 0L
        var transferIncome = 0L
        var transferExpense = 0L
        var currentMonthIncome = 0L
        var currentMonthExpense = 0L
        var chartMonthIncome = 0L
        var chartMonthExpense = 0L

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncome += tx.amount
                    if (tx.paymentMethod == PaymentMethod.CASH) cashIncome += tx.amount
                    else transferIncome += tx.amount
                    if (Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)) {
                        currentMonthIncome += tx.amount
                    }
                    if (Formatters.isInMonth(tx.timestamp, year, month)) {
                        chartMonthIncome += tx.amount
                    }
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amount
                    if (tx.paymentMethod == PaymentMethod.CASH) cashExpense += tx.amount
                    else transferExpense += tx.amount
                    if (Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)) {
                        currentMonthExpense += tx.amount
                    }
                    if (Formatters.isInMonth(tx.timestamp, year, month)) {
                        chartMonthExpense += tx.amount
                    }
                }
            }
        }

        val filtered = applyReportFilter(transactions, filter)
        val filteredIncome = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val filteredExpense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        MoneyTrackUiState(
            isSettingsLoaded = loaded,
            isPinUnlocked = unlocked || !settings.pinEnabled || !settings.hasPinConfigured,
            allTransactions = transactions,
            recentTransactions = transactions.take(8),
            totalBalance = totalIncome - totalExpense,
            cashBalance = cashIncome - cashExpense,
            transferBalance = transferIncome - transferExpense,
            totalIncomeAllTime = totalIncome,
            totalExpenseAllTime = totalExpense,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            selectedYear = year,
            selectedMonth = month,
            chartIncomeTotal = chartMonthIncome,
            chartExpenseTotal = chartMonthExpense,
            reportFilter = filter,
            filteredTransactions = filtered,
            filteredIncomeTotal = filteredIncome,
            filteredExpenseTotal = filteredExpense,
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

    fun setDatePreset(preset: DateFilterPreset) {
        reportFilterState.update { it.copy(datePreset = preset) }
    }

    fun setCustomDateRange(startMillis: Long?, endMillis: Long?) {
        reportFilterState.update {
            it.copy(
                datePreset = if (startMillis != null && endMillis != null) DateFilterPreset.CUSTOM else it.datePreset,
                customStartMillis = startMillis,
                customEndMillis = endMillis,
            )
        }
    }

    fun setCategoryFilter(category: TransactionCategory?) {
        reportFilterState.update { it.copy(selectedCategory = category) }
    }

    fun setTypeFilter(type: TransactionType?) {
        reportFilterState.update { it.copy(selectedType = type) }
    }

    fun setPaymentMethodFilter(method: PaymentMethod?) {
        reportFilterState.update { it.copy(selectedPaymentMethod = method) }
    }

    fun setSearchQuery(query: String) {
        reportFilterState.update { it.copy(searchQuery = query) }
    }

    fun resetReportFilters() {
        reportFilterState.value = ReportFilterState(datePreset = DateFilterPreset.ALL)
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

    fun buildCsvExport(): String {
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Judul,Tipe,Kategori,Metode,Nominal,Catatan")
        for (tx in uiState.value.filteredTransactions) {
            val dateStr = Formatters.formatFullDate(tx.timestamp)
            val cleanTitle = tx.title.replace("\"", "\"\"")
            val cleanNote = tx.note.replace("\"", "\"\"")
            sb.appendLine(
                "\"$dateStr\",\"$cleanTitle\",\"${tx.type.label}\",\"${tx.category.label}\",\"${tx.paymentMethod.label}\",${tx.amount},\"$cleanNote\"",
            )
        }
        return sb.toString()
    }

    private fun applyReportFilter(
        transactions: List<TransactionEntity>,
        filter: ReportFilterState,
    ): List<TransactionEntity> {
        val now = Calendar.getInstance()
        val todayMillis = now.timeInMillis
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val sevenDaysAgo = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val query = filter.searchQuery.trim().lowercase()

        return transactions.filter { tx ->
            val matchesDate = when (filter.datePreset) {
                DateFilterPreset.ALL -> true
                DateFilterPreset.TODAY -> Formatters.isSameDay(tx.timestamp, todayMillis)
                DateFilterPreset.LAST_7_DAYS -> tx.timestamp >= sevenDaysAgo
                DateFilterPreset.THIS_MONTH -> Formatters.isInMonth(tx.timestamp, nowYear, nowMonth)
                DateFilterPreset.CUSTOM -> {
                    val start = filter.customStartMillis
                    val end = filter.customEndMillis
                    if (start != null && end != null) {
                        val endOfDay = end + 86_399_999L
                        tx.timestamp in start..endOfDay
                    } else {
                        true
                    }
                }
            }
            val matchesCategory = filter.selectedCategory == null || tx.category == filter.selectedCategory
            val matchesType = filter.selectedType == null || tx.type == filter.selectedType
            val matchesMethod = filter.selectedPaymentMethod == null || tx.paymentMethod == filter.selectedPaymentMethod
            val matchesQuery = query.isEmpty() ||
                tx.title.lowercase().contains(query) ||
                tx.category.label.lowercase().contains(query) ||
                tx.note.lowercase().contains(query)

            matchesDate && matchesCategory && matchesType && matchesMethod && matchesQuery
        }
    }

    private data class BaseSnapshot(
        val transactions: List<TransactionEntity>,
        val settings: UserSettings,
        val year: Int,
        val month: Int,
        val filter: ReportFilterState,
        val updateState: UpdateCheckState,
    )
}
