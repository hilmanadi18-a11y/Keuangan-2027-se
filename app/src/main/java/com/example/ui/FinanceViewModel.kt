package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnnualRow
import com.example.data.AppTab
import com.example.data.AppTextConfig
import com.example.data.BudgetRow
import com.example.data.BudgetTarget
import com.example.data.FinanceArchive
import com.example.data.FinanceBackupHelper
import com.example.data.FinanceConstants
import com.example.data.FinanceFormat
import com.example.data.FinanceRepository
import com.example.data.FinanceSettings
import com.example.data.FinanceTransaction
import com.example.data.GoalProgress
import com.example.data.ReceiptScanner
import com.example.data.SavingsGoal
import com.example.data.ScanUiState
import com.example.data.ScannedTransaction
import com.example.data.SubCategorySummary
import com.example.data.SyncState
import com.example.data.SyncStatus
import com.example.data.TxViewMode
import com.example.data.UiState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardComputed(
    val activeMonth: String,
    val activeYear: String,
    val startDate: String?,
    val incomeRows: List<BudgetRow>,
    val outcomeRows: List<BudgetRow>,
    val totalIncomeRow: BudgetRow,
    val totalOutcomeRow: BudgetRow,
    val netRow: BudgetRow,
    val savingsReal: Long,
    val savingsRatio: Double,
    val subCategories: List<SubCategorySummary>,
    val subCategoriesTotal: Long
)

data class AnnualComputed(
    val activeYear: String,
    val rows: List<AnnualRow>,
    val totalIncome: Long,
    val totalExpense: Long,
    val totalSavings: Long,
    val totalCashflow: Long,
    val totalSavingsRatio: Double,
    val totalStatus: String,
    val goalsProgress: List<GoalProgress>
)

data class FinanceFilterState(
    val query: String = "",
    val jenisFilter: String = "",
    val bulanFilter: String = "ACTIVE", // ACTIVE, ALL, or specific month label
    val viewMode: TxViewMode = TxViewMode.CARD
)

data class FinanceUiSnapshot(
    val settings: FinanceSettings = FinanceSettings(),
    val textConfig: AppTextConfig = AppTextConfig(),
    val transactions: List<FinanceTransaction> = emptyList(),
    val budgets: Map<String, Long> = FinanceConstants.DEFAULT_BUDGETS,
    val goals: List<SavingsGoal> = emptyList(),
    val archives: List<FinanceArchive> = emptyList(),
    val availableYears: List<String> = FinanceConstants.BUILT_IN_YEARS,
    val availableMonths: List<String> = FinanceConstants.BUILT_IN_YEARS.flatMap { FinanceFormat.getMonthsForYear(it) },
    val dashboard: DashboardComputed,
    val annual: AnnualComputed
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    val currentUserId: String
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _filterState = MutableStateFlow(FinanceFilterState())
    val filterState: StateFlow<FinanceFilterState> = _filterState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus())
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private var isOnline: Boolean = true
    private var hasSeenInitialRemote: Boolean = false
    private var lastRemoteUpdatedAtMillis: Long? = null
    private var lastLocalWriteTimeMs: Long = 0L
    private var lastResumeSyncMs: Long = 0L
    private var lastMetaFromCache: Boolean = true
    private var lastMetaPendingWrites: Boolean = false

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // Modal state
    private val _showTxModal = MutableStateFlow(false)
    val showTxModal: StateFlow<Boolean> = _showTxModal.asStateFlow()
    private val _editingTx = MutableStateFlow<FinanceTransaction?>(null)
    val editingTx: StateFlow<FinanceTransaction?> = _editingTx.asStateFlow()

    private val _editingBudgetCategory = MutableStateFlow<String?>(null)
    val editingBudgetCategory: StateFlow<String?> = _editingBudgetCategory.asStateFlow()

    private val _showGoalModal = MutableStateFlow(false)
    val showGoalModal: StateFlow<Boolean> = _showGoalModal.asStateFlow()
    private val _editingGoal = MutableStateFlow<SavingsGoal?>(null)
    val editingGoal: StateFlow<SavingsGoal?> = _editingGoal.asStateFlow()

    private val _showFreshStartModal = MutableStateFlow(false)
    val showFreshStartModal: StateFlow<Boolean> = _showFreshStartModal.asStateFlow()

    private val _showResetExcelModal = MutableStateFlow(false)
    val showResetExcelModal: StateFlow<Boolean> = _showResetExcelModal.asStateFlow()

    private val _showStorageModal = MutableStateFlow(false)
    val showStorageModal: StateFlow<Boolean> = _showStorageModal.asStateFlow()

    private val _showEditAllModal = MutableStateFlow(false)
    val showEditAllModal: StateFlow<Boolean> = _showEditAllModal.asStateFlow()

    private val _showScanModal = MutableStateFlow(false)
    val showScanModal: StateFlow<Boolean> = _showScanModal.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _autoSaveScan = MutableStateFlow(true)
    val autoSaveScan: StateFlow<Boolean> = _autoSaveScan.asStateFlow()

    val uiState: StateFlow<UiState<FinanceUiSnapshot>> = combine(
        repository.observeSettings(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observeBudgets(currentUserId),
        repository.observeGoals(currentUserId),
        repository.observeArchives(currentUserId)
    ) { settings, transactions, budgetDocs, goals, archives ->
        val safeSettings = settings ?: FinanceSettings(
            userId = currentUserId,
            activeMonth = FinanceConstants.DEFAULT_ACTIVE_MONTH,
            seeded = false
        )
        val budgetsMap = buildBudgetMap(budgetDocs)
        buildSnapshot(safeSettings, transactions, budgetsMap, goals, archives)
    }
        .map<FinanceUiSnapshot, UiState<FinanceUiSnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing finance data", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat data keuangan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId).onFailure { err ->
                Log.w(TAG, "Initial seed check warning: ${err.message}")
            }
        }
        viewModelScope.launch {
            repository.observeSyncMetadata(currentUserId).collect { meta ->
                lastMetaFromCache = meta.isFromCache
                lastMetaPendingWrites = meta.hasPendingWrites

                val now = System.currentTimeMillis()
                val isFreshServerSnapshot = !meta.isFromCache && !meta.hasPendingWrites
                if (isFreshServerSnapshot) {
                    val prevTs = lastRemoteUpdatedAtMillis
                    val newTs = meta.updatedAtMillis
                    if (hasSeenInitialRemote && newTs != null && prevTs != null && newTs > prevTs &&
                        (now - lastLocalWriteTimeMs > 2_500L)
                    ) {
                        emitToast("Data diperbarui otomatis dari perangkat lain")
                    }
                    hasSeenInitialRemote = true
                    if (newTs != null) {
                        lastRemoteUpdatedAtMillis = newTs
                    }
                }
                refreshSyncStatus(
                    updateTimestamp = isFreshServerSnapshot
                )
            }
        }
    }

    private fun markLocalWrite() {
        lastLocalWriteTimeMs = System.currentTimeMillis()
    }

    private fun refreshSyncStatus(
        detailOverride: String? = null,
        forceError: Boolean = false,
        updateTimestamp: Boolean = false
    ) {
        val current = _syncStatus.value
        val newState = when {
            forceError -> SyncState.ERROR
            !isOnline -> SyncState.OFFLINE
            lastMetaPendingWrites -> SyncState.SYNCING
            !lastMetaFromCache -> SyncState.SYNCED
            else -> SyncState.SYNCING
        }
        val detail = detailOverride ?: when (newState) {
            SyncState.SYNCED -> "Tersinkron otomatis di semua perangkat"
            SyncState.SYNCING -> if (lastMetaPendingWrites) {
                "Mengirim pembaruan ke cloud..."
            } else {
                "Menyinkronkan data terbaru..."
            }
            SyncState.OFFLINE -> "Offline · otomatis sinkron saat online"
            SyncState.ERROR -> "Gagal sinkronisasi, coba lagi"
        }
        _syncStatus.value = current.copy(
            state = newState,
            isOnline = isOnline,
            hasPendingWrites = lastMetaPendingWrites,
            isFromCache = lastMetaFromCache,
            lastSyncedAt = if (updateTimestamp) Timestamp.now() else current.lastSyncedAt,
            detail = detail
        )
    }

    fun onNetworkChanged(online: Boolean) {
        val wasOffline = !isOnline
        isOnline = online
        if (!online) {
            refreshSyncStatus(detailOverride = "Offline · perubahan disimpan & otomatis sinkron saat online")
            return
        }
        refreshSyncStatus(detailOverride = "Terhubung · menyinkronkan perangkat...")
        if (wasOffline) {
            viewModelScope.launch {
                repository.enableNetworkSafely()
                if (!hasSeenInitialRemote) {
                    repository.ensureSeeded(currentUserId)
                }
                repository.syncNow(currentUserId)
                    .onSuccess {
                        lastMetaFromCache = false
                        lastMetaPendingWrites = false
                        hasSeenInitialRemote = true
                        refreshSyncStatus(updateTimestamp = true)
                    }
                    .onFailure {
                        refreshSyncStatus(detailOverride = "Menunggu koneksi stabil...")
                    }
            }
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        if (now - lastResumeSyncMs < 10_000L) return
        lastResumeSyncMs = now
        if (!isOnline) {
            refreshSyncStatus()
            return
        }
        viewModelScope.launch {
            repository.enableNetworkSafely()
            if (!hasSeenInitialRemote) {
                repository.ensureSeeded(currentUserId)
            }
        }
    }

    fun forceSyncNow() {
        if (!isOnline) {
            refreshSyncStatus(detailOverride = "Perangkat sedang offline")
            emitToast("Tidak ada koneksi internet. Perubahan akan sinkron otomatis saat online.")
            return
        }
        viewModelScope.launch {
            _syncStatus.value = _syncStatus.value.copy(
                state = SyncState.SYNCING,
                detail = "Menyinkronkan ke semua perangkat..."
            )
            repository.syncNow(currentUserId)
                .onSuccess {
                    lastMetaFromCache = false
                    lastMetaPendingWrites = false
                    hasSeenInitialRemote = true
                    refreshSyncStatus(updateTimestamp = true)
                    emitToast("Semua perangkat sudah tersinkron")
                }
                .onFailure { err ->
                    val offlineErr = (err as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.UNAVAILABLE
                    if (offlineErr) {
                        refreshSyncStatus(detailOverride = "Menunggu koneksi ke server...")
                        emitToast("Server belum terjangkau, sinkronisasi dilanjutkan otomatis.")
                    } else {
                        refreshSyncStatus(
                            detailOverride = err.message ?: "Gagal menyinkronkan data",
                            forceError = true
                        )
                        emitToast(err.message ?: "Gagal menyinkronkan data.")
                    }
                }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun updateSearch(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun updateJenisFilter(jenis: String) {
        _filterState.value = _filterState.value.copy(jenisFilter = jenis)
    }

    fun updateBulanFilter(bulan: String) {
        _filterState.value = _filterState.value.copy(bulanFilter = bulan)
    }

    fun updateViewMode(mode: TxViewMode) {
        _filterState.value = _filterState.value.copy(viewMode = mode)
    }

    fun selectMonth(month: String, jumpToDashboard: Boolean = false) {
        markLocalWrite()
        viewModelScope.launch {
            repository.updateActiveMonth(currentUserId, month)
                .onSuccess {
                    if (jumpToDashboard) {
                        _currentTab.value = AppTab.DASHBOARD
                        emitToast("Periode aktif: $month")
                    }
                }
                .onFailure { emitToast(it.message ?: "Gagal mengganti periode bulan.") }
        }
    }

    fun openAddTx() {
        _editingTx.value = null
        _showTxModal.value = true
    }

    fun openEditTx(tx: FinanceTransaction) {
        _editingTx.value = tx
        _showTxModal.value = true
    }

    fun closeTxModal() {
        _showTxModal.value = false
        _editingTx.value = null
    }

    fun openBudgetModal(category: String) {
        _editingBudgetCategory.value = category
    }

    fun closeBudgetModal() {
        _editingBudgetCategory.value = null
    }

    fun openAddGoal() {
        _editingGoal.value = null
        _showGoalModal.value = true
    }

    fun openEditGoal(goal: SavingsGoal) {
        _editingGoal.value = goal
        _showGoalModal.value = true
    }

    fun closeGoalModal() {
        _showGoalModal.value = false
        _editingGoal.value = null
    }

    fun setFreshStartModalVisible(visible: Boolean) {
        _showFreshStartModal.value = visible
    }

    fun setResetExcelModalVisible(visible: Boolean) {
        _showResetExcelModal.value = visible
    }

    fun setStorageModalVisible(visible: Boolean) {
        _showStorageModal.value = visible
    }

    fun setEditAllModalVisible(visible: Boolean) {
        _showEditAllModal.value = visible
    }

    fun openScanModal() {
        _scanState.value = ScanUiState.Idle
        _showScanModal.value = true
    }

    fun closeScanModal() {
        _showScanModal.value = false
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    fun setAutoSaveScan(enabled: Boolean) {
        _autoSaveScan.value = enabled
    }

    fun scanImageUri(context: Context, uri: Uri) {
        _showScanModal.value = true
        val snapshot = (uiState.value as? UiState.Success)?.data
        val activeMonth = snapshot?.settings?.activeMonth ?: FinanceConstants.DEFAULT_ACTIVE_MONTH
        val startDate = snapshot?.settings?.startDate
        val methods = snapshot?.textConfig?.methods ?: FinanceConstants.METODE_BAYAR

        viewModelScope.launch {
            var preview: Bitmap? = null
            try {
                _scanState.value = ScanUiState.Analyzing(
                    preview = null,
                    progressMessage = "Memuat gambar..."
                )
                preview = ReceiptScanner.decodeAndScaleBitmap(context, uri)
                _scanState.value = ScanUiState.Analyzing(
                    preview = preview,
                    progressMessage = "Membaca nominal, tipe & kategori..."
                )
                val result = ReceiptScanner.analyzeReceipt(
                    bitmap = preview,
                    activeMonth = activeMonth,
                    startDate = startDate,
                    paymentMethods = methods,
                    onProgress = { msg ->
                        _scanState.value = ScanUiState.Analyzing(
                            preview = preview,
                            progressMessage = msg
                        )
                    }
                )

                if (_autoSaveScan.value) {
                    _scanState.value = ScanUiState.Analyzing(
                        preview = preview,
                        progressMessage = "Menyimpan otomatis ke total..."
                    )
                    markLocalWrite()
                    val saveRes = repository.saveTransaction(
                        userId = currentUserId,
                        editId = null,
                        tanggal = result.tanggal,
                        jenis = result.jenis,
                        kategori = result.kategori,
                        sub = result.sub,
                        keterangan = result.keterangan,
                        metode = result.metode,
                        nominal = result.nominal
                    )
                    saveRes.onSuccess { newId ->
                        _scanState.value = ScanUiState.Success(
                            result = result,
                            preview = preview,
                            savedTxId = newId,
                            autoSaved = true
                        )
                        emitToast("Otomatis tercatat: ${result.jenis} ${FinanceFormat.formatRp(result.nominal)} → ${result.sub}")
                    }.onFailure { err ->
                        Log.e(TAG, "Auto-save scanned transaction failed", err)
                        _scanState.value = ScanUiState.Success(
                            result = result,
                            preview = preview,
                            savedTxId = null,
                            autoSaved = false
                        )
                        emitToast("Berhasil dibaca, tapi gagal menyimpan otomatis: ${err.message ?: "Coba simpan manual."}")
                    }
                } else {
                    _scanState.value = ScanUiState.Success(
                        result = result,
                        preview = preview,
                        savedTxId = null,
                        autoSaved = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt scanning timed out", e)
                _scanState.value = ScanUiState.Error(
                    message = "Waktu pembacaan gambar habis. Silakan coba lagi dengan koneksi stabil.",
                    preview = preview
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt scanning failed", e)
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Gagal membaca gambar. Pastikan nominal terlihat jelas.",
                    preview = preview
                )
            }
        }
    }

    fun confirmSaveScanned(result: ScannedTransaction) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            val currentPreview = (_scanState.value as? ScanUiState.Success)?.preview
            repository.saveTransaction(
                userId = currentUserId,
                editId = null,
                tanggal = result.tanggal,
                jenis = result.jenis,
                kategori = result.kategori,
                sub = result.sub,
                keterangan = result.keterangan,
                metode = result.metode,
                nominal = result.nominal
            ).onSuccess { newId ->
                _scanState.value = ScanUiState.Success(
                    result = result,
                    preview = currentPreview,
                    savedTxId = newId,
                    autoSaved = true
                )
                emitToast("Tersimpan ke total: ${result.jenis} ${FinanceFormat.formatRp(result.nominal)}")
            }.onFailure { err ->
                emitToast(err.message ?: "Gagal menyimpan hasil scan.")
            }
            _isBusy.value = false
        }
    }

    fun editScannedTransaction(result: ScannedTransaction, savedTxId: String?) {
        _showScanModal.value = false
        _editingTx.value = FinanceTransaction(
            id = savedTxId.orEmpty(),
            userId = currentUserId,
            tanggal = result.tanggal,
            jenis = result.jenis,
            kategori = result.kategori,
            sub = result.sub,
            keterangan = result.keterangan,
            metode = result.metode,
            nominal = result.nominal
        )
        _showTxModal.value = true
    }

    fun saveCustomization(
        customLabels: Map<String, String>,
        customTips: List<String>,
        customMethods: List<String>,
        customMonths: List<String>,
        newActiveMonth: String? = null,
        newStartDate: String? = null
    ) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCustomization(
                userId = currentUserId,
                customLabels = customLabels,
                customTips = customTips,
                customMethods = customMethods,
                customMonths = customMonths,
                newActiveMonth = newActiveMonth,
                newStartDate = newStartDate
            ).onSuccess {
                _showEditAllModal.value = false
                emitToast("Semua perubahan teks & fitur disimpan")
            }.onFailure {
                emitToast(it.message ?: "Gagal menyimpan perubahan tampilan.")
            }
            _isBusy.value = false
        }
    }

    fun resetCustomization() {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.resetCustomization(currentUserId)
                .onSuccess {
                    _showEditAllModal.value = false
                    emitToast("Semua teks & fitur dikembalikan ke default")
                }
                .onFailure { emitToast(it.message ?: "Gagal mereset kustomisasi.") }
            _isBusy.value = false
        }
    }

    fun saveTransaction(
        editId: String?,
        tanggal: String,
        jenis: String,
        kategori: String,
        sub: String,
        keterangan: String,
        metode: String,
        nominal: Long
    ) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveTransaction(
                userId = currentUserId,
                editId = editId,
                tanggal = tanggal,
                jenis = jenis,
                kategori = kategori,
                sub = sub,
                keterangan = keterangan,
                metode = metode,
                nominal = nominal
            ).onSuccess {
                closeTxModal()
                emitToast(if (editId == null) "Transaksi ditambahkan" else "Transaksi diperbarui")
            }.onFailure {
                emitToast(it.message ?: "Gagal menyimpan transaksi.")
            }
            _isBusy.value = false
        }
    }

    fun deleteTransaction(txId: String) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTransaction(currentUserId, txId)
                .onSuccess {
                    closeTxModal()
                    emitToast("Transaksi dihapus")
                }
                .onFailure { emitToast(it.message ?: "Gagal menghapus transaksi.") }
            _isBusy.value = false
        }
    }

    fun saveBudget(category: String, target: Long) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateBudget(currentUserId, category, target)
                .onSuccess {
                    closeBudgetModal()
                    emitToast("Target anggaran diperbarui")
                }
                .onFailure { emitToast(it.message ?: "Gagal memperbarui target.") }
            _isBusy.value = false
        }
    }

    fun saveGoal(editId: String?, nama: String, keyword: String, target: Long) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveGoal(currentUserId, editId, nama, keyword, target)
                .onSuccess {
                    closeGoalModal()
                    emitToast(if (editId == null) "Target tabungan ditambahkan" else "Target tabungan diperbarui")
                }
                .onFailure { emitToast(it.message ?: "Gagal menyimpan target tabungan.") }
            _isBusy.value = false
        }
    }

    fun deleteGoal(goalId: String) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteGoal(currentUserId, goalId)
                .onSuccess {
                    closeGoalModal()
                    emitToast("Target tabungan dihapus")
                }
                .onFailure { emitToast(it.message ?: "Gagal menghapus target.") }
            _isBusy.value = false
        }
    }

    fun confirmFreshStart(startDate: String, keepBudgets: Boolean, keepGoals: Boolean) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.freshStart(currentUserId, startDate, keepBudgets, keepGoals)
                .onSuccess {
                    _showFreshStartModal.value = false
                    emitToast("Pencatatan direset! Mulai baru: ${FinanceFormat.formatDateId(startDate)}")
                }
                .onFailure { emitToast(it.message ?: "Gagal mereset pencatatan.") }
            _isBusy.value = false
        }
    }

    fun confirmResetExcel() {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.resetToExcelDefaults(currentUserId)
                .onSuccess {
                    _showResetExcelModal.value = false
                    emitToast("Data dikembalikan ke data awal Excel")
                }
                .onFailure { emitToast(it.message ?: "Gagal mengembalikan data awal.") }
            _isBusy.value = false
        }
    }

    fun saveNewArchive(name: String, snapshot: FinanceUiSnapshot) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveArchive(
                userId = currentUserId,
                existingArchiveId = null,
                name = name,
                activeMonth = snapshot.settings.activeMonth,
                startDate = snapshot.settings.startDate,
                transactions = snapshot.transactions,
                budgets = snapshot.budgets,
                goals = snapshot.goals
            ).onSuccess {
                emitToast("Arsip \"$name\" tersimpan")
            }.onFailure { emitToast(it.message ?: "Gagal menyimpan arsip.") }
            _isBusy.value = false
        }
    }

    fun overwriteArchive(archive: FinanceArchive, snapshot: FinanceUiSnapshot) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveArchive(
                userId = currentUserId,
                existingArchiveId = archive.id,
                name = archive.name,
                activeMonth = snapshot.settings.activeMonth,
                startDate = snapshot.settings.startDate,
                transactions = snapshot.transactions,
                budgets = snapshot.budgets,
                goals = snapshot.goals
            ).onSuccess {
                emitToast("Arsip \"${archive.name}\" diperbarui")
            }.onFailure { emitToast(it.message ?: "Gagal memperbarui arsip.") }
            _isBusy.value = false
        }
    }

    fun loadArchive(archive: FinanceArchive) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadArchive(currentUserId, archive.id)
                .onSuccess { name ->
                    _showStorageModal.value = false
                    emitToast("Catatan \"$name\" dibuka")
                }
                .onFailure { emitToast(it.message ?: "Gagal membuka arsip.") }
            _isBusy.value = false
        }
    }

    fun deleteArchive(archive: FinanceArchive) {
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteArchive(currentUserId, archive.id)
                .onSuccess { emitToast("Arsip catatan dihapus") }
                .onFailure { emitToast(it.message ?: "Gagal menghapus arsip.") }
            _isBusy.value = false
        }
    }

    fun importBackupJson(rawJson: String) {
        val parsed = FinanceBackupHelper.parseJson(rawJson)
        parsed.onFailure {
            emitToast("Gagal memuat JSON: format tidak sesuai")
            return
        }
        val payload = parsed.getOrThrow()
        markLocalWrite()
        viewModelScope.launch {
            _isBusy.value = true
            repository.replaceAllFromBackup(currentUserId, payload)
                .onSuccess { emitToast("Data berhasil dipulihkan") }
                .onFailure { emitToast(it.message ?: "Gagal memulihkan data JSON.") }
            _isBusy.value = false
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun filteredTransactions(
        snapshot: FinanceUiSnapshot,
        filter: FinanceFilterState
    ): List<FinanceTransaction> {
        val q = filter.query.trim().lowercase()
        val activeMonth = snapshot.settings.activeMonth
        return snapshot.transactions.filter { tx ->
            if (filter.jenisFilter.isNotBlank() && tx.jenis != filter.jenisFilter) return@filter false
            val txMonth = FinanceFormat.getBulanLabel(tx.tanggal)
            when (filter.bulanFilter) {
                "ACTIVE" -> if (txMonth != activeMonth) return@filter false
                "ALL" -> Unit
                else -> if (txMonth != filter.bulanFilter) return@filter false
            }
            if (q.isNotEmpty()) {
                val hay = "${tx.keterangan} ${tx.kategori} ${tx.sub} ${tx.metode} ${tx.jenis}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }.sortedByDescending { it.tanggal }
    }

    private fun buildBudgetMap(budgetDocs: List<BudgetTarget>): Map<String, Long> {
        val map = LinkedHashMap<String, Long>()
        FinanceConstants.DEFAULT_BUDGETS.keys.forEach { cat -> map[cat] = 0L }
        budgetDocs.forEach { doc ->
            val key = doc.kategori.ifBlank { FinanceConstants.SLUG_TO_CATEGORY[doc.id] ?: doc.id }
            map[key] = doc.target
        }
        return map
    }

    private fun buildSnapshot(
        settings: FinanceSettings,
        transactions: List<FinanceTransaction>,
        budgets: Map<String, Long>,
        goals: List<SavingsGoal>,
        archives: List<FinanceArchive>
    ): FinanceUiSnapshot {
        val activeMonth = settings.activeMonth.ifBlank { FinanceConstants.DEFAULT_ACTIVE_MONTH }
        val activeYear = FinanceFormat.getYearFromMonthLabel(activeMonth)
        val textConfig = AppTextConfig.fromSettings(settings)

        val years = linkedSetOf<String>()
        years.addAll(FinanceConstants.BUILT_IN_YEARS)
        years.add(activeYear)
        transactions.forEach { tx ->
            val lbl = FinanceFormat.getBulanLabel(tx.tanggal)
            lbl.split("-").getOrNull(1)?.takeIf { it.length == 4 }?.let { years.add(it) }
        }
        val availableYears = years.sorted()
        val availableMonths = availableYears.flatMap { FinanceFormat.getMonthsForYear(it) }.toMutableList()
        if (activeMonth !in availableMonths) availableMonths.add(activeMonth)

        val monthTx = transactions.filter { FinanceFormat.getBulanLabel(it.tanggal) == activeMonth }

        val incRows = FinanceConstants.INCOME_CATEGORIES.map { name ->
            val target = budgets[name] ?: 0L
            val real = monthTx.filter { it.kategori == name }.sumOf { it.nominal }
            val selisih = real - target
            val ratio = if (target > 0L) real.toDouble() / target.toDouble() else 0.0
            val status = when {
                ratio >= 1.0 -> "HIJAU - Tercapai"
                ratio >= 0.85 -> "KUNING - Mendekati Target"
                else -> "MERAH - Di Bawah Target"
            }
            BudgetRow(name, FinanceConstants.JENIS_PEMASUKAN, target, real, selisih, ratio, status, true)
        }
        val totIncTarget = incRows.sumOf { it.target }
        val totIncReal = incRows.sumOf { it.real }
        val totIncRatio = if (totIncTarget > 0L) totIncReal.toDouble() / totIncTarget.toDouble() else 0.0
        val totalIncRow = BudgetRow(
            name = "TOTAL PEMASUKAN",
            jenis = FinanceConstants.JENIS_PEMASUKAN,
            target = totIncTarget,
            real = totIncReal,
            selisih = totIncReal - totIncTarget,
            ratio = totIncRatio,
            status = if (totIncRatio >= 1.0) "HIJAU - Surplus" else "KUNING - Kurang dari Target",
            isEditable = false
        )

        val outRows = FinanceConstants.OUTCOME_CATEGORIES.map { (name, jenis) ->
            val target = budgets[name] ?: 0L
            val real = monthTx.filter { it.kategori == name }.sumOf { it.nominal }
            val selisih = target - real
            val ratio = if (target > 0L) real.toDouble() / target.toDouble() else 0.0
            val status = if (name == FinanceConstants.CATEGORY_SAVINGS) {
                when {
                    ratio >= 1.0 -> "HIJAU - Target Tercapai"
                    ratio >= 0.85 -> "KUNING - Hampir Tercapai"
                    else -> "MERAH - Belum Tercapai"
                }
            } else {
                when {
                    ratio > 1.0 -> "MERAH - Overbudget"
                    ratio >= 0.85 -> "KUNING - Waspada Limit"
                    else -> "HIJAU - Aman"
                }
            }
            BudgetRow(name, jenis, target, real, selisih, ratio, status, true)
        }
        val totOutTarget = outRows.sumOf { it.target }
        val totOutReal = outRows.sumOf { it.real }
        val totOutRatio = if (totOutTarget > 0L) totOutReal.toDouble() / totOutTarget.toDouble() else 0.0
        val totalOutRow = BudgetRow(
            name = "TOTAL PENGELUARAN & SIMPANAN",
            jenis = FinanceConstants.JENIS_PENGELUARAN,
            target = totOutTarget,
            real = totOutReal,
            selisih = totOutTarget - totOutReal,
            ratio = totOutRatio,
            status = when {
                totOutRatio > 1.0 -> "MERAH - Melebihi Anggaran"
                totOutRatio >= 0.85 -> "KUNING - Mendekati Batas"
                else -> "HIJAU - Terkendali"
            },
            isEditable = false
        )

        val netTarget = totIncTarget - totOutTarget
        val netReal = totIncReal - totOutReal
        val netRatio = if (totIncReal > 0L) netReal.toDouble() / totIncReal.toDouble() else 0.0
        val netRow = BudgetRow(
            name = "SISA SALDO BERSIH (CASHFLOW)",
            jenis = "Cashflow",
            target = netTarget,
            real = netReal,
            selisih = netReal - netTarget,
            ratio = netRatio,
            status = when {
                netReal > 0L -> "HIJAU - Cashflow Positif"
                netReal == 0L -> "KUNING - Impas"
                else -> "MERAH - Defisit"
            },
            isEditable = false
        )

        val savingsReal = outRows.find { it.name == FinanceConstants.CATEGORY_SAVINGS }?.real ?: 0L
        val savingsRatio = if (totIncReal > 0L) savingsReal.toDouble() / totIncReal.toDouble() else 0.0

        val subPairs = FinanceConstants.EXPENSE_SUBCATS_ORDER.map { sub ->
            sub to monthTx.filter { it.sub == sub }.sumOf { it.nominal }
        }
        val subTotal = subPairs.sumOf { it.second }
        val activeSubs = subPairs
            .filter { it.second > 0L }
            .sortedByDescending { it.second }
            .map { (sub, amt) ->
                SubCategorySummary(sub, amt, if (subTotal > 0L) amt.toDouble() / subTotal.toDouble() else 0.0)
            }

        val dashboard = DashboardComputed(
            activeMonth = activeMonth,
            activeYear = activeYear,
            startDate = settings.startDate,
            incomeRows = incRows,
            outcomeRows = outRows,
            totalIncomeRow = totalIncRow,
            totalOutcomeRow = totalOutRow,
            netRow = netRow,
            savingsReal = savingsReal,
            savingsRatio = savingsRatio,
            subCategories = activeSubs,
            subCategoriesTotal = subTotal
        )

        val yearMonths = FinanceFormat.getMonthsForYear(activeYear)
        val annualRows = yearMonths.mapIndexed { idx, month ->
            val mTx = transactions.filter { FinanceFormat.getBulanLabel(it.tanggal) == month }
            val inc = mTx.filter { it.jenis == FinanceConstants.JENIS_PEMASUKAN }.sumOf { it.nominal }
            val out = mTx.filter { it.jenis == FinanceConstants.JENIS_PENGELUARAN }.sumOf { it.nominal }
            val sav = mTx.filter { it.jenis == FinanceConstants.JENIS_INVESTASI }.sumOf { it.nominal }
            val cf = inc - out - sav
            val rasio = if (inc > 0L) sav.toDouble() / inc.toDouble() else 0.0
            val status = if (inc == 0L && out == 0L && sav == 0L) {
                "Belum Ada Data"
            } else {
                when {
                    inc == 0L -> "MERAH - Defisit"
                    cf >= 0L && rasio >= 0.2 -> "HIJAU - Sehat"
                    cf >= 0L -> "KUNING - Cukup"
                    else -> "MERAH - Defisit"
                }
            }
            AnnualRow(month, textConfig.displayMonthShort(idx), inc, out, sav, cf, rasio, status)
        }
        val aInc = annualRows.sumOf { it.income }
        val aOut = annualRows.sumOf { it.expense }
        val aSav = annualRows.sumOf { it.savings }
        val aCf = annualRows.sumOf { it.cashflow }
        val aRasio = if (aInc > 0L) aSav.toDouble() / aInc.toDouble() else 0.0
        val aStatus = when {
            aCf >= 0L && aRasio >= 0.2 -> "HIJAU - Tahunan Sehat"
            aCf >= 0L -> "KUNING - Cukup"
            else -> "MERAH - Defisit"
        }

        val goalsProgress = goals.map { g ->
            val kw = g.keyword.lowercase()
            val terkumpul = transactions
                .filter { it.jenis == FinanceConstants.JENIS_INVESTASI && it.keterangan.lowercase().contains(kw) }
                .sumOf { it.nominal }
            val kekurangan = (g.target - terkumpul).coerceAtLeast(0L)
            val ratio = if (g.target > 0L) terkumpul.toDouble() / g.target.toDouble() else 0.0
            val status = when {
                ratio >= 1.0 -> "HIJAU - Tercapai"
                ratio >= 0.4 -> "KUNING - Berjalan"
                else -> "MERAH - Baru Mulai"
            }
            GoalProgress(g, terkumpul, kekurangan, ratio, status)
        }

        val annual = AnnualComputed(
            activeYear = activeYear,
            rows = annualRows,
            totalIncome = aInc,
            totalExpense = aOut,
            totalSavings = aSav,
            totalCashflow = aCf,
            totalSavingsRatio = aRasio,
            totalStatus = aStatus,
            goalsProgress = goalsProgress
        )

        return FinanceUiSnapshot(
            settings = settings.copy(activeMonth = activeMonth),
            textConfig = textConfig,
            transactions = transactions,
            budgets = budgets,
            goals = goals,
            archives = archives,
            availableYears = availableYears,
            availableMonths = availableMonths,
            dashboard = dashboard,
            annual = annual
        )
    }

    private companion object {
        const val TAG = "FinanceVM"
    }
}
