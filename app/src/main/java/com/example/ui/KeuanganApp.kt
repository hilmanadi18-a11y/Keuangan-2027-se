package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppTab
import com.example.data.AppTextConfig
import com.example.data.FinanceBackupHelper
import com.example.data.FinanceFormat
import com.example.data.FinanceRepository
import com.example.data.NetworkSyncMonitor
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AppHeaderBar
import com.example.ui.components.BudgetModal
import com.example.ui.components.EditAllFeaturesModal
import com.example.ui.components.FreshStartModal
import com.example.ui.components.GoalModal
import com.example.ui.components.ReceiptScanModal
import com.example.ui.components.ResetExcelModal
import com.example.ui.components.StorageArchiveModal
import com.example.ui.components.TransactionModal
import com.example.ui.screens.AnnualScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MasterScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Slate500
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavTabDef(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabDef(AppTab.DASHBOARD, R.string.tab_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavTabDef(AppTab.TRANSAKSI, R.string.tab_transactions, Icons.Rounded.TableChart, Icons.Outlined.TableChart),
    NavTabDef(AppTab.TAHUNAN, R.string.tab_annual, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavTabDef(AppTab.MASTER, R.string.tab_master, Icons.Rounded.AccountTree, Icons.Outlined.AccountTree)
)

@Composable
fun KeuanganApp(
    pendingSharedImageUri: Uri? = null,
    onConsumeSharedImage: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedKeuanganContent(
                currentUserId = user.uid,
                userEmail = user.email,
                pendingSharedImageUri = pendingSharedImageUri,
                onConsumeSharedImage = onConsumeSharedImage
            )
        }
    }
}

@Composable
private fun AuthenticatedKeuanganContent(
    currentUserId: String,
    userEmail: String?,
    pendingSharedImageUri: Uri? = null,
    onConsumeSharedImage: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) }
    }

    val vm: FinanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                try {
                    db.firestoreSettings = firestoreSettings {
                        setLocalCacheSettings(persistentCacheSettings {})
                    }
                } catch (_: IllegalStateException) {
                    // Firestore settings already locked after first use in this process.
                }
                FinanceViewModel(FinanceRepository(db), currentUserId)
            }
        }
    )

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()

    val showTxModal by vm.showTxModal.collectAsStateWithLifecycle()
    val editingTx by vm.editingTx.collectAsStateWithLifecycle()
    val editingBudgetCat by vm.editingBudgetCategory.collectAsStateWithLifecycle()
    val showGoalModal by vm.showGoalModal.collectAsStateWithLifecycle()
    val editingGoal by vm.editingGoal.collectAsStateWithLifecycle()
    val showFreshStart by vm.showFreshStartModal.collectAsStateWithLifecycle()
    val showResetExcel by vm.showResetExcelModal.collectAsStateWithLifecycle()
    val showStorageModal by vm.showStorageModal.collectAsStateWithLifecycle()
    val showEditAllModal by vm.showEditAllModal.collectAsStateWithLifecycle()
    val showScanModal by vm.showScanModal.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val autoSaveScan by vm.autoSaveScan.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        vm.selectTab(AppTab.DASHBOARD)
    }
    LaunchedEffect(vm) {
        vm.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(context, vm) {
        NetworkSyncMonitor.observeIsOnline(context).collect { online ->
            vm.onNetworkChanged(online)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentSnapshot = (uiState as? UiState.Success)?.data
    val activeTextConfig = currentSnapshot?.textConfig ?: AppTextConfig()

    LaunchedEffect(pendingSharedImageUri, currentSnapshot != null) {
        if (pendingSharedImageUri != null && currentSnapshot != null) {
            vm.scanImageUri(context, pendingSharedImageUri)
            onConsumeSharedImage()
        }
    }

    // SAF CSV Export
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val snap = currentSnapshot ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val csv = FinanceBackupHelper.buildCsv(snap.transactions)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Tidak dapat membuka file tujuan.")
                }
            }.onSuccess {
                vm.emitToast("CSV transaksi berhasil diekspor")
            }.onFailure {
                vm.emitToast("Gagal mengekspor CSV")
            }
        }
    }

    // SAF JSON Backup Export
    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val snap = currentSnapshot ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = FinanceBackupHelper.buildJson(
                    activeMonth = snap.settings.activeMonth,
                    startDate = snap.settings.startDate,
                    budgets = snap.budgets,
                    goals = snap.goals,
                    transactions = snap.transactions
                )
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Tidak dapat membuka file tujuan.")
                }
            }.onSuccess {
                vm.emitToast("Backup JSON berhasil disimpan")
            }.onFailure {
                vm.emitToast("Gagal menyimpan backup JSON")
            }
        }
    }

    // SAF JSON Restore Import
    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Tidak dapat membaca file JSON.")
                }
            }.onSuccess { raw ->
                vm.importBackupJson(raw)
            }.onFailure {
                vm.emitToast("Gagal membaca file backup JSON")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                val dash = currentSnapshot?.dashboard
                Surface(color = MaterialTheme.colorScheme.surface) {
                    AppHeaderBar(
                        activeYear = dash?.activeYear ?: "2027",
                        activeMonth = dash?.activeMonth ?: "Jan-2027",
                        startDate = dash?.startDate,
                        availableMonths = currentSnapshot?.availableMonths ?: listOf("Jan-2027"),
                        userEmail = userEmail,
                        textConfig = activeTextConfig,
                        syncStatus = syncStatus,
                        onSelectMonth = { vm.selectMonth(it) },
                        onOpenStorage = { vm.setStorageModalVisible(true) },
                        onOpenEditAll = { vm.setEditAllModalVisible(true) },
                        onSyncNow = vm::forceSyncNow,
                        onExportCsv = { csvLauncher.launch("Transaksi_Keuangan_${dash?.activeYear ?: "2027"}.csv") },
                        onExportJson = { jsonExportLauncher.launch("Backup_Keuangan_${dash?.activeYear ?: "2027"}.json") },
                        onImportJson = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onOpenFreshStart = { vm.setFreshStartModalVisible(true) },
                        onOpenResetExcel = { vm.setResetExcelModalVisible(true) },
                        onSignOut = {
                            signOutUser(credentialManager = credentialManager.value, scope = scope)
                        },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
            },
            floatingActionButton = {
                if (currentSnapshot != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FloatingActionButton(
                            onClick = { vm.openScanModal() },
                            shape = CircleShape,
                            containerColor = Emerald50,
                            contentColor = Emerald700,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fab_scan_receipt")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = stringResource(R.string.cd_scan_receipt),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        FloatingActionButton(
                            onClick = { vm.openAddTx() },
                            shape = CircleShape,
                            containerColor = Emerald600,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("fab_add_tx")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_tx),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    Column {
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 1.dp
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_TABS.forEach { def ->
                                val selected = currentTab == def.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(def.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) def.selectedIcon else def.unselectedIcon,
                                            contentDescription = activeTextConfig.tabLabel(def.tab)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = activeTextConfig.tabLabel(def.tab),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Emerald700,
                                        selectedTextColor = Emerald700,
                                        unselectedIconColor = Slate500,
                                        unselectedTextColor = Slate500,
                                        indicatorColor = Emerald100
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${def.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NAV_TABS.forEach { def ->
                            val selected = currentTab == def.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(def.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) def.selectedIcon else def.unselectedIcon,
                                        contentDescription = activeTextConfig.tabLabel(def.tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = activeTextConfig.tabLabel(def.tab),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Emerald700,
                                    selectedTextColor = Emerald700,
                                    unselectedIconColor = Slate500,
                                    unselectedTextColor = Slate500,
                                    indicatorColor = Emerald100
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = Emerald600)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Memuat catatan keuangan...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Gagal memuat data",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        is UiState.Success -> {
                            val snap = state.data
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    dashboard = snap.dashboard,
                                    isExpanded = isExpanded,
                                    textConfig = snap.textConfig,
                                    onEditBudget = { vm.openBudgetModal(it) },
                                    onOpenScan = vm::openScanModal
                                )

                                AppTab.TRANSAKSI -> {
                                    val filtered = remember(snap, filterState) {
                                        vm.filteredTransactions(snap, filterState)
                                    }
                                    TransactionsScreen(
                                        transactions = filtered,
                                        activeMonth = snap.settings.activeMonth,
                                        availableMonths = snap.availableMonths,
                                        filterState = filterState,
                                        textConfig = snap.textConfig,
                                        onSearchChange = vm::updateSearch,
                                        onJenisFilterChange = vm::updateJenisFilter,
                                        onBulanFilterChange = vm::updateBulanFilter,
                                        onViewModeChange = vm::updateViewMode,
                                        onAddClick = vm::openAddTx,
                                        onEditClick = vm::openEditTx,
                                        onScanClick = vm::openScanModal
                                    )
                                }

                                AppTab.TAHUNAN -> AnnualScreen(
                                    annual = snap.annual,
                                    activeMonth = snap.settings.activeMonth,
                                    availableYears = snap.availableYears,
                                    isExpanded = isExpanded,
                                    textConfig = snap.textConfig,
                                    onSelectYear = { year -> vm.selectMonth("Jan-$year") },
                                    onPickMonth = { vm.selectMonth(it, jumpToDashboard = true) },
                                    onAddGoal = vm::openAddGoal,
                                    onEditGoal = vm::openEditGoal
                                )

                                AppTab.MASTER -> MasterScreen(textConfig = snap.textConfig)
                            }
                        }
                    }
                }
            }
        }
    }

    // Active Modals
    if (showTxModal && currentSnapshot != null) {
        TransactionModal(
            editingTx = editingTx,
            activeMonth = currentSnapshot.settings.activeMonth,
            startDate = currentSnapshot.settings.startDate,
            paymentMethods = currentSnapshot.textConfig.methods,
            isBusy = isBusy,
            onDismiss = vm::closeTxModal,
            onSave = vm::saveTransaction,
            onDelete = vm::deleteTransaction
        )
    }

    if (editingBudgetCat != null && currentSnapshot != null) {
        BudgetModal(
            category = editingBudgetCat!!,
            currentTarget = currentSnapshot.budgets[editingBudgetCat] ?: 0L,
            isBusy = isBusy,
            onDismiss = vm::closeBudgetModal,
            onSave = vm::saveBudget
        )
    }

    if (showGoalModal) {
        GoalModal(
            editingGoal = editingGoal,
            isBusy = isBusy,
            onDismiss = vm::closeGoalModal,
            onSave = vm::saveGoal,
            onDelete = vm::deleteGoal
        )
    }

    if (showFreshStart) {
        FreshStartModal(
            isBusy = isBusy,
            onDismiss = { vm.setFreshStartModalVisible(false) },
            onConfirm = vm::confirmFreshStart
        )
    }

    if (showResetExcel) {
        ResetExcelModal(
            isBusy = isBusy,
            onDismiss = { vm.setResetExcelModalVisible(false) },
            onConfirm = vm::confirmResetExcel
        )
    }

    if (showStorageModal && currentSnapshot != null) {
        StorageArchiveModal(
            activeMonth = currentSnapshot.settings.activeMonth,
            archives = currentSnapshot.archives,
            lastUpdatedText = FinanceFormat.formatTimestampId(syncStatus.lastSyncedAt ?: currentSnapshot.settings.updatedAt),
            syncStatus = syncStatus,
            isBusy = isBusy,
            onDismiss = { vm.setStorageModalVisible(false) },
            onSyncNow = vm::forceSyncNow,
            onSaveArchive = { name -> vm.saveNewArchive(name, currentSnapshot) },
            onLoadArchive = vm::loadArchive,
            onOverwriteArchive = { arc -> vm.overwriteArchive(arc, currentSnapshot) },
            onDeleteArchive = vm::deleteArchive,
            onBackupJson = {
                jsonExportLauncher.launch("Backup_Keuangan_${currentSnapshot.dashboard.activeYear}.json")
            },
            onNewBlank = {
                vm.setStorageModalVisible(false)
                vm.setFreshStartModalVisible(true)
            }
        )
    }

    if (showEditAllModal && currentSnapshot != null) {
        EditAllFeaturesModal(
            textConfig = currentSnapshot.textConfig,
            activeMonth = currentSnapshot.settings.activeMonth,
            startDate = currentSnapshot.settings.startDate,
            isBusy = isBusy,
            onDismiss = { vm.setEditAllModalVisible(false) },
            onSave = { labels, tips, methods, months, newActiveMonth, newStartDate ->
                vm.saveCustomization(labels, tips, methods, months, newActiveMonth, newStartDate)
            },
            onResetAll = vm::resetCustomization
        )
    }

    if (showScanModal && currentSnapshot != null) {
        ReceiptScanModal(
            scanState = scanState,
            autoSaveEnabled = autoSaveScan,
            isBusy = isBusy,
            onToggleAutoSave = vm::setAutoSaveScan,
            onImageSelected = { uri -> vm.scanImageUri(context, uri) },
            onConfirmSave = vm::confirmSaveScanned,
            onEditScanned = vm::editScannedTransaction,
            onResetScan = vm::resetScanState,
            onDismiss = vm::closeScanModal
        )
    }
}
