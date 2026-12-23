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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.ThemeMode
import com.example.data.remote.AppUpdateManager
import com.example.ui.MoneyTrackViewModel
import com.example.ui.auth.signOutUser
import com.example.ui.components.MoneyTrackBottomBar
import com.example.ui.components.MoneyTrackNavigationRail
import com.example.ui.components.MoneyTrackTab
import com.example.ui.components.SavingsAccountDialog
import com.example.ui.components.TransactionModalSheet
import com.example.ui.components.UpdateDownloadDialog
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChartScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.MoneyTrackTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private const val ROUTE_ACCOUNT_DETAIL = "account_detail/{accountId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppUpdateManager(this).cleanupAfterUpgrade()
        enableEdgeToEdge()
        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var continueAsGuest by rememberSaveable { mutableStateOf(false) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                    if (auth.currentUser != null) {
                        continueAsGuest = false
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            if (currentUser == null && !continueAsGuest) {
                MoneyTrackTheme(darkTheme = isSystemInDarkTheme()) {
                    AuthScreen(
                        onAuthSuccess = {
                            continueAsGuest = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onContinueAsGuest = {
                            continueAsGuest = true
                        },
                    )
                }
            } else {
                val sessionKey = currentUser?.uid ?: "guest_local"
                key(sessionKey) {
                    val context = LocalContext.current
                    val viewModel: MoneyTrackViewModel = viewModel(
                        key = sessionKey,
                        factory = MoneyTrackViewModel.factory(context.applicationContext, currentUser?.uid),
                    )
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
                                        onAuthChanged = {
                                            val updatedUser = Firebase.auth.currentUser
                                            currentUser = updatedUser
                                            if (updatedUser == null) {
                                                continueAsGuest = false
                                            }
                                        },
                                        onOpenAuthScreen = {
                                            continueAsGuest = false
                                        },
                                    )
                                }
                            }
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
    onAuthChanged: () -> Unit = {},
    onOpenAuthScreen: () -> Unit = {},
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var preselectedAccountId by remember { mutableStateOf<Long?>(null) }
    var editingDetailAccount by remember { mutableStateOf<SavingsAccountEntity?>(null) }

    val isOnAccountDetail = currentRoute?.startsWith("account_detail/") == true

    val pendingInstallFile by viewModel.pendingInstallFile.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pendingInstallFile) {
        val apkFile = pendingInstallFile ?: return@LaunchedEffect
        viewModel.consumePendingInstallFile()
        if (apkFile.exists()) {
            try {
                context.startActivity(viewModel.updateManager.createInstallIntent(apkFile))
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Gagal membuka installer pembaruan: ${e.localizedMessage ?: "coba lagi"}",
                )
            }
        }
    }

    LaunchedEffect(uiState.cloudError) {
        val err = uiState.cloudError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.dismissCloudError()
        }
    }

    LaunchedEffect(uiState.guestMigrationMessage) {
        val msg = uiState.guestMigrationMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissGuestMigrationMessage()
        }
    }

    fun navigateToTab(tab: MoneyTrackTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddSheet(accountId: Long? = null) {
        editingTransaction = null
        preselectedAccountId = accountId
        showTransactionSheet = true
    }

    fun openEditSheet(tx: TransactionEntity) {
        editingTransaction = tx
        preselectedAccountId = null
        showTransactionSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && !isOnAccountDetail) {
                MoneyTrackNavigationRail(
                    currentRoute = currentRoute,
                    onSelectTab = ::navigateToTab,
                    onAddClick = { openAddSheet() },
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && !isOnAccountDetail) {
                        MoneyTrackBottomBar(
                            currentRoute = currentRoute,
                            onSelectTab = ::navigateToTab,
                            onAddClick = { openAddSheet() },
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
                            onOpenProfileUpdates = {
                                val available = uiState.updateCheckState as? com.example.data.remote.UpdateCheckState.UpdateAvailable
                                if (available != null &&
                                    !available.apkName.isNullOrBlank() &&
                                    available.downloadUrl.endsWith(".apk", ignoreCase = true)
                                ) {
                                    viewModel.startUpdateDownload(available)
                                } else {
                                    navigateToTab(MoneyTrackTab.PROFILE)
                                }
                            },
                            onOpenProfile = { navigateToTab(MoneyTrackTab.PROFILE) },
                        )
                    }
                    composable(MoneyTrackTab.CHART.route) {
                        ChartScreen(
                            state = uiState,
                            onPreviousMonth = { viewModel.shiftChartMonth(-1) },
                            onNextMonth = { viewModel.shiftChartMonth(1) },
                            onResetToCurrentMonth = viewModel::resetChartMonthToCurrent,
                            onUpdateBudget = { budget ->
                                viewModel.updateMonthlyBudget(budget)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Anggaran bulanan diperbarui")
                                }
                            },
                            onSaveEvaluationNote = viewModel::saveEvaluationNote,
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
                            onOpenAccountDetail = { accountId ->
                                navController.navigate("account_detail/$accountId")
                            },
                            onRecordForAccount = { accountId ->
                                openAddSheet(accountId)
                            },
                            onTransactionClick = ::openEditSheet,
                            onTransferBetweenAccounts = { from, to, amount, note ->
                                viewModel.transferBetweenAccounts(from, to, amount, note)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Transfer ke ${to.name} berhasil")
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
                    composable(
                        route = ROUTE_ACCOUNT_DETAIL,
                        arguments = listOf(navArgument("accountId") { type = NavType.LongType }),
                    ) { entry ->
                        val accountId = entry.arguments?.getLong("accountId") ?: -1L
                        val account = uiState.savingsAccounts.firstOrNull { it.id == accountId }
                        if (account != null) {
                            AccountDetailScreen(
                                account = account,
                                allAccounts = uiState.savingsAccounts,
                                allTransactions = uiState.allTransactions,
                                userName = uiState.settings.userName,
                                onBack = { navController.popBackStack() },
                                onEditAccount = { acc -> editingDetailAccount = acc },
                                onDeleteAccount = { acc ->
                                    viewModel.deleteSavingsAccount(acc)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Simpanan dihapus")
                                    }
                                },
                                onRecordTransaction = { accId -> openAddSheet(accId) },
                                onTransactionClick = ::openEditSheet,
                                onTransfer = { from, to, amount, note ->
                                    viewModel.transferBetweenAccounts(from, to, amount, note)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Transfer ke ${to.name} berhasil")
                                    }
                                },
                                onShowMessage = { msg ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MoneyTrackBlue)
                            }
                        }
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
                            onCheckUpdatesNow = { viewModel.checkForUpdates(autoDownload = false) },
                            onDownloadUpdate = viewModel::startUpdateDownload,
                            onClearAllData = {
                                viewModel.clearAllTransactions()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Semua catatan transaksi telah dihapus")
                                }
                            },
                            onSignInSuccess = onAuthChanged,
                            onOpenEmailLogin = onOpenAuthScreen,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = coroutineScope,
                                    beforeFirebaseSignOut = { viewModel.stopCloudListeners() },
                                    onSignOutComplete = onAuthChanged,
                                )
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
            savingsAccounts = uiState.savingsAccounts,
            paymentPreference = uiState.settings.paymentPreference,
            preselectedAccountId = preselectedAccountId,
            onDismiss = {
                showTransactionSheet = false
                preselectedAccountId = null
            },
            onSave = { existingId, title, amount, type, category, paymentMethod, timestamp, note, isAuto, savingsAccountId ->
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
                    savingsAccountId = savingsAccountId,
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

    editingDetailAccount?.let { acc ->
        SavingsAccountDialog(
            editingAccount = acc,
            onDismiss = { editingDetailAccount = null },
            onSave = { id, name, category, accNum, balance, note ->
                viewModel.saveSavingsAccount(id, name, category, accNum, balance, note)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Simpanan diperbarui")
                }
            },
        )
    }

    UpdateDownloadDialog(
        state = uiState.updateDownloadState,
        onCancel = viewModel::cancelUpdateDownload,
        onInstallNow = viewModel::retriggerInstall,
        onOpenPermissionSettings = {
            try {
                context.startActivity(viewModel.updateManager.createUnknownSourcesIntent())
            } catch (_: Exception) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Tidak dapat membuka pengaturan izin instalasi.")
                }
            }
        },
        onRetry = viewModel::retryUpdateDownload,
    )
}
