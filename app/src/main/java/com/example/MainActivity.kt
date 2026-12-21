package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.TransactionEntity
import com.example.data.model.ThemeMode
import com.example.ui.MoneyTrackViewModel
import com.example.ui.components.MoneyTrackBottomBar
import com.example.ui.components.MoneyTrackNavigationRail
import com.example.ui.components.MoneyTrackTab
import com.example.ui.components.TransactionModalSheet
import com.example.ui.screens.ChartScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.MoneyTrackTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MoneyTrackViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            MoneyTrackTheme(darkTheme = isDark) {
                AnimatedContent(
                    targetState = Triple(
                        uiState.isSettingsLoaded,
                        uiState.settings.pinEnabled && uiState.settings.hasPinConfigured,
                        uiState.isPinUnlocked,
                    ),
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(200)) },
                    label = "app_lock_gate",
                ) { (loaded, pinRequired, unlocked) ->
                    when {
                        !loaded -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MoneyTrackBlue)
                            }
                        }
                        pinRequired && !unlocked -> {
                            PinLockScreen(
                                userName = uiState.settings.userName,
                                onVerifyPin = viewModel::verifyPin,
                            )
                        }
                        else -> {
                            MoneyTrackApp(
                                viewModel = viewModel,
                                isDarkTheme = isDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoneyTrackApp(
    viewModel: MoneyTrackViewModel,
    isDarkTheme: Boolean,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    fun navigateToTab(tab: MoneyTrackTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddSheet() {
        editingTransaction = null
        showTransactionSheet = true
    }

    fun openEditSheet(tx: TransactionEntity) {
        editingTransaction = tx
        showTransactionSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                MoneyTrackNavigationRail(
                    currentRoute = currentRoute,
                    onSelectTab = ::navigateToTab,
                    onAddClick = ::openAddSheet,
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        MoneyTrackBottomBar(
                            currentRoute = currentRoute,
                            onSelectTab = ::navigateToTab,
                            onAddClick = ::openAddSheet,
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = MoneyTrackTab.HOME.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    enterTransition = {
                        fadeIn(animationSpec = tween(220)) +
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Up,
                                animationSpec = tween(220),
                                initialOffset = { it / 18 },
                            )
                    },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                ) {
                    composable(MoneyTrackTab.HOME.route) {
                        HomeScreen(
                            state = uiState,
                            isDarkTheme = isDarkTheme,
                            onToggleDarkMode = { dark ->
                                viewModel.updateThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
                            },
                            onAddClick = ::openAddSheet,
                            onSeeAllReports = { navigateToTab(MoneyTrackTab.REPORT) },
                            onTransactionClick = ::openEditSheet,
                            onOpenProfileUpdates = { navigateToTab(MoneyTrackTab.PROFILE) },
                        )
                    }
                    composable(MoneyTrackTab.CHART.route) {
                        ChartScreen(
                            state = uiState,
                            onPreviousMonth = { viewModel.shiftChartMonth(-1) },
                            onNextMonth = { viewModel.shiftChartMonth(1) },
                        )
                    }
                    composable(MoneyTrackTab.REPORT.route) {
                        ReportScreen(
                            state = uiState,
                            onSaveSavingsAccount = { id, name, category, accNum, balance, note ->
                                viewModel.saveSavingsAccount(id, name, category, accNum, balance, note)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Simpanan tersimpan")
                                }
                            },
                            onDeleteSavingsAccount = { account ->
                                viewModel.deleteSavingsAccount(account)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Simpanan dihapus")
                                }
                            },
                            onSaveBillItem = { id, title, kind, amount, dueDay, dueDate, party, isPaid, note ->
                                viewModel.saveBillItem(id, title, kind, amount, dueDay, dueDate, party, isPaid, note)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Tagihan tersimpan")
                                }
                            },
                            onToggleBillPaid = viewModel::toggleBillPaid,
                            onDeleteBillItem = { bill ->
                                viewModel.deleteBillItem(bill)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Tagihan dihapus")
                                }
                            },
                        )
                    }
                    composable(MoneyTrackTab.PROFILE.route) {
                        ProfileScreen(
                            state = uiState,
                            isDarkTheme = isDarkTheme,
                            onUpdateProfile = viewModel::updateProfile,
                            onUpdateBudget = viewModel::updateMonthlyBudget,
                            onUpdateTheme = viewModel::updateThemeMode,
                            onUpdatePaymentPref = viewModel::updatePaymentPreference,
                            onTogglePinEnabled = viewModel::setPinEnabled,
                            onSavePin = { pin, enableImmediately ->
                                viewModel.savePin(pin, enableImmediately)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("PIN berhasil disimpan")
                                }
                            },
                            onCheckUpdatesNow = viewModel::checkForUpdates,
                            onClearAllData = {
                                viewModel.clearAllTransactions()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Semua catatan transaksi telah dihapus")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        TransactionModalSheet(
            editingTransaction = editingTransaction,
            paymentPreference = uiState.settings.paymentPreference,
            onDismiss = { showTransactionSheet = false },
            onSave = { existingId, title, amount, type, category, paymentMethod, timestamp, note, isAuto ->
                viewModel.addOrUpdateTransaction(
                    existingId = existingId,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    paymentMethod = paymentMethod,
                    timestamp = timestamp,
                    note = note,
                    isAutoCategorized = isAuto,
                )
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        if (existingId != null) "Transaksi diperbarui" else "Transaksi tersimpan",
                    )
                }
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Transaksi dihapus")
                }
            },
        )
    }
}
