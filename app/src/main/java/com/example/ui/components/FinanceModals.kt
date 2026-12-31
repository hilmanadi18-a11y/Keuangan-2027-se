package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.FinanceArchive
import com.example.data.FinanceConstants
import com.example.data.FinanceFormat
import com.example.data.FinanceTransaction
import com.example.data.SavingsGoal
import com.example.data.SyncState
import com.example.data.SyncStatus
import com.example.ui.theme.Amber50
import com.example.ui.theme.Amber600
import com.example.ui.theme.Amber800
import com.example.ui.theme.Blue50
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GreenBadgeText
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.RoseBadgeBg
import com.example.ui.theme.RoseBadgeBorder
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.YellowBadgeBg
import com.example.ui.theme.YellowBadgeBorder
import java.util.Calendar
import java.util.TimeZone

@Composable
fun TransactionModal(
    editingTx: FinanceTransaction?,
    activeMonth: String,
    startDate: String?,
    paymentMethods: List<String> = FinanceConstants.METODE_BAYAR,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        editId: String?,
        tanggal: String,
        jenis: String,
        kategori: String,
        sub: String,
        keterangan: String,
        metode: String,
        nominal: Long
    ) -> Unit,
    onDelete: (String) -> Unit
) {
    val initialDate = editingTx?.tanggal ?: FinanceFormat.defaultDateForMonth(activeMonth, startDate)
    val initialJenis = editingTx?.jenis ?: FinanceConstants.JENIS_PENGELUARAN
    val initialKat = editingTx?.kategori
        ?: FinanceConstants.categoriesForJenis(initialJenis).firstOrNull().orEmpty()
    val initialSub = editingTx?.sub
        ?: FinanceConstants.subCategoriesFor(initialKat).firstOrNull().orEmpty()

    var tanggal by remember(editingTx) { mutableStateOf(initialDate) }
    var jenis by remember(editingTx) { mutableStateOf(initialJenis) }
    var kategori by remember(editingTx) { mutableStateOf(initialKat) }
    var sub by remember(editingTx) { mutableStateOf(initialSub) }
    var nominalText by remember(editingTx) { mutableStateOf(editingTx?.nominal?.toString() ?: "") }
    var keterangan by remember(editingTx) { mutableStateOf(editingTx?.keterangan ?: "") }
    val safeMethods = paymentMethods.ifEmpty { FinanceConstants.METODE_BAYAR }
    var metode by remember(editingTx, safeMethods) {
        mutableStateOf(editingTx?.metode ?: safeMethods.firstOrNull().orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val katOptions = remember(jenis) { FinanceConstants.categoriesForJenis(jenis) }
    val subOptions = remember(kategori) { FinanceConstants.subCategoriesFor(kategori) }

    if (showDatePicker) {
        IsoDatePickerDialog(
            currentIso = tanggal,
            onDismiss = { showDatePicker = false },
            onPicked = {
                tanggal = it
                showDatePicker = false
            }
        )
    }

    ModalDialogShell(
        title = if (editingTx == null) "Tambah Transaksi" else "Edit Transaksi",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    ModalFieldLabel("Tanggal")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                            .testTag("tx_date_picker_field")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FinanceFormat.formatDateId(tanggal),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1
                            )
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    ModalFieldLabel("Jenis Arus Kas")
                    ModalDropdownField(
                        selected = jenis,
                        options = FinanceConstants.JENIS_LIST,
                        onSelected = { newJenis ->
                            jenis = newJenis
                            val newKats = FinanceConstants.categoriesForJenis(newJenis)
                            kategori = newKats.firstOrNull().orEmpty()
                            sub = FinanceConstants.subCategoriesFor(kategori).firstOrNull().orEmpty()
                        }
                    )
                }
            }

            Column {
                ModalFieldLabel("Kategori Utama")
                ModalDropdownField(
                    selected = kategori,
                    options = katOptions,
                    onSelected = { newKat ->
                        kategori = newKat
                        sub = FinanceConstants.subCategoriesFor(newKat).firstOrNull().orEmpty()
                    }
                )
            }

            Column {
                ModalFieldLabel("Sub-Kategori")
                ModalDropdownField(
                    selected = sub,
                    options = subOptions,
                    onSelected = { sub = it }
                )
            }

            Column {
                ModalFieldLabel("Nominal (Rp)")
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it.filter { ch -> ch.isDigit() }.take(12) },
                    placeholder = { Text("contoh: 50000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_nominal_input")
                )
            }

            Column {
                ModalFieldLabel("Keterangan Transaksi")
                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it.take(200) },
                    placeholder = { Text("cth: Makan siang, Setor Dana Darurat") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_keterangan_input")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gunakan kata kunci seperti Dana Darurat, Upgrade Gear, atau Liburan agar terhitung otomatis di Pelacak Target.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                ModalFieldLabel("Metode Bayar")
                ModalDropdownField(
                    selected = metode,
                    options = safeMethods,
                    onSelected = { metode = it }
                )
            }

            val parsedNominal = nominalText.toLongOrNull() ?: 0L
            val isValid = parsedNominal > 0L && keterangan.isNotBlank() && kategori.isNotBlank() && sub.isNotBlank()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editingTx != null) {
                    OutlinedButton(
                        onClick = { onDelete(editingTx.id) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700),
                        border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tx_delete_button")
                    ) {
                        Text("Hapus", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            editingTx?.id,
                            tanggal,
                            jenis,
                            kategori,
                            sub,
                            keterangan.trim(),
                            metode,
                            parsedNominal
                        )
                    },
                    enabled = isValid && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tx_save_button")
                ) {
                    Text(if (isBusy) "Menyimpan..." else "Simpan Transaksi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BudgetModal(
    category: String,
    currentTarget: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var input by remember(category) { mutableStateOf(currentTarget.toString()) }

    ModalDialogShell(title = "Ubah Target Anggaran", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = category,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column {
                ModalFieldLabel("Target Bulanan (Rp)")
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() }.take(12) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_amount_input")
                )
            }
            Button(
                onClick = { onSave(category, input.toLongOrNull() ?: 0L) },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("budget_save_button")
            ) {
                Text("Simpan Target", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun GoalModal(
    editingGoal: SavingsGoal?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (editId: String?, nama: String, keyword: String, target: Long) -> Unit,
    onDelete: (String) -> Unit
) {
    var nama by remember(editingGoal) { mutableStateOf(editingGoal?.nama ?: "") }
    var keyword by remember(editingGoal) { mutableStateOf(editingGoal?.keyword ?: "") }
    var targetText by remember(editingGoal) { mutableStateOf(editingGoal?.target?.toString() ?: "") }

    ModalDialogShell(
        title = if (editingGoal == null) "Tambah Target Tabungan" else "Edit Target Tabungan",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                ModalFieldLabel("Nama Target")
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it.take(120) },
                    placeholder = { Text("cth: Dana Darurat") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column {
                ModalFieldLabel("Kata Kunci Keterangan")
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it.take(80) },
                    placeholder = { Text("cth: Dana Darurat") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column {
                ModalFieldLabel("Target Dana (Rp)")
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() }.take(12) },
                    placeholder = { Text("minimal 1000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val parsedTarget = targetText.toLongOrNull() ?: 0L
            val valid = nama.isNotBlank() && keyword.isNotBlank() && parsedTarget >= 1_000L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editingGoal != null) {
                    OutlinedButton(
                        onClick = { onDelete(editingGoal.id) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700),
                        border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Hapus")
                    }
                }
                Button(
                    onClick = { onSave(editingGoal?.id, nama.trim(), keyword.trim(), parsedTarget) },
                    enabled = valid && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Simpan Target", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FreshStartModal(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (startDate: String, keepBudgets: Boolean, keepGoals: Boolean) -> Unit
) {
    var startDate by remember { mutableStateOf(FinanceFormat.todayIso()) }
    var keepBudgets by remember { mutableStateOf(true) }
    var keepGoals by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val previewMonth = FinanceFormat.getBulanLabel(startDate)
    val previewYear = previewMonth.split("-").getOrNull(1).orEmpty()

    if (showDatePicker) {
        IsoDatePickerDialog(
            currentIso = startDate,
            onDismiss = { showDatePicker = false },
            onPicked = {
                startDate = it
                showDatePicker = false
            }
        )
    }

    ModalDialogShell(title = "Mulai Pencatatan Baru", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Semua pencatatan transaksi akan dihapus bersih (mulai dari Rp 0) agar Anda bisa memulai ulang sesuai tanggal, bulan, dan tahun yang dipilih.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column {
                ModalFieldLabel("Tanggal Mulai Baru")
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = FinanceFormat.formatDateId(startDate),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                        )
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Emerald50,
                    border = BorderStroke(1.dp, Emerald200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Periode aktif akan diatur ke: $previewMonth (mulai ${FinanceFormat.formatDateId(startDate)}, rekap tahun $previewYear)",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenBadgeText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { keepBudgets = !keepBudgets }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = keepBudgets,
                        onCheckedChange = { keepBudgets = it },
                        colors = CheckboxDefaults.colors(checkedColor = Emerald600)
                    )
                    Text(
                        "Pertahankan target anggaran bulanan saat ini",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { keepGoals = !keepGoals }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = keepGoals,
                        onCheckedChange = { keepGoals = it },
                        colors = CheckboxDefaults.colors(checkedColor = Emerald600)
                    )
                    Text(
                        "Pertahankan daftar target tabungan saat ini",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = { onConfirm(startDate, keepBudgets, keepGoals) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Reset & Mulai", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ResetExcelModal(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    ModalDialogShell(title = "Reset Data ke Awal?", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Rose600)
                Text(
                    "Kembalikan Contoh Excel",
                    style = MaterialTheme.typography.titleSmall,
                    color = Rose700
                )
            }
            Text(
                text = "Semua perubahan transaksi, target anggaran, dan target tabungan akan dikembalikan ke isi asli file Manajemen_Keuangan_Lengkap_2026-v2 (1).xlsx.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = onConfirm,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Ya, Reset", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StorageArchiveModal(
    activeMonth: String,
    archives: List<FinanceArchive>,
    lastUpdatedText: String,
    syncStatus: SyncStatus = SyncStatus(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSyncNow: () -> Unit = {},
    onSaveArchive: (String) -> Unit,
    onLoadArchive: (FinanceArchive) -> Unit,
    onOverwriteArchive: (FinanceArchive) -> Unit,
    onDeleteArchive: (FinanceArchive) -> Unit,
    onBackupJson: () -> Unit,
    onNewBlank: () -> Unit
) {
    var archiveName by remember(activeMonth) { mutableStateOf("Catatan $activeMonth") }

    ModalDialogShell(title = "Penyimpanan & Arsip Catatan", onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Auto-save cloud & multi-device sync status
            val (bgColor, borderColor, iconTint, titleColor, subColor, statusIcon, statusHeadline) = when (syncStatus.state) {
                SyncState.SYNCED -> SyncCardStyle(
                    bg = Emerald50,
                    border = Emerald200,
                    iconTint = Emerald700,
                    titleColor = GreenBadgeText,
                    subColor = Emerald700,
                    icon = Icons.Rounded.CheckCircle,
                    headline = "Tersinkron Otomatis (Semua Perangkat)"
                )
                SyncState.SYNCING -> SyncCardStyle(
                    bg = YellowBadgeBg,
                    border = YellowBadgeBorder,
                    iconTint = Amber600,
                    titleColor = Amber800,
                    subColor = Amber800,
                    icon = Icons.Rounded.Sync,
                    headline = "Sedang Menyinkronkan..."
                )
                SyncState.OFFLINE -> SyncCardStyle(
                    bg = Slate100,
                    border = Slate200,
                    iconTint = Slate600,
                    titleColor = Slate700,
                    subColor = Slate600,
                    icon = Icons.Rounded.CloudOff,
                    headline = "Mode Offline (Tersimpan Lokal)"
                )
                SyncState.ERROR -> SyncCardStyle(
                    bg = RoseBadgeBg,
                    border = RoseBadgeBorder,
                    iconTint = Rose600,
                    titleColor = Rose700,
                    subColor = Rose600,
                    icon = Icons.Rounded.ErrorOutline,
                    headline = "Sinkronisasi Tertunda"
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusHeadline,
                                style = MaterialTheme.typography.labelLarge,
                                color = titleColor
                            )
                            Text(
                                text = syncStatus.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Terakhir sinkron: $lastUpdatedText",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSyncNow,
                        enabled = !isBusy && syncStatus.state != SyncState.SYNCING,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, borderColor),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = titleColor,
                            containerColor = Color.White.copy(alpha = 0.72f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("modal_sync_now_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (syncStatus.state == SyncState.SYNCING) "Menyinkronkan..." else "Sinkronkan Sekarang",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Create Named Archive
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Simpan sebagai Catatan Baru / Arsip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Simpan seluruh pencatatan saat ini agar bisa dibuka kembali, diedit, atau ditambahkan nanti.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = archiveName,
                        onValueChange = { archiveName = it.take(120) },
                        placeholder = { Text("cth: Keuangan Des 2026") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = archiveName.trim()
                            if (clean.isNotEmpty()) {
                                onSaveArchive(clean)
                                archiveName = ""
                            }
                        },
                        enabled = archiveName.isNotBlank() && !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("save_archive_button")
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Saved Archives List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Daftar Catatan Tersimpan", style = MaterialTheme.typography.labelLarge)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${archives.size} catatan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (archives.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada arsip catatan. Beri nama di atas lalu tekan Simpan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    archives.forEach { arc ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    Text(
                                        text = arc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${arc.transactionCount} transaksi · Periode ${arc.activeMonth} · ${FinanceFormat.formatTimestampId(arc.updatedAt ?: arc.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onLoadArchive(arc) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Buka", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Indigo50,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !isBusy) { onOverwriteArchive(arc) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Text("Timpa", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Indigo700)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Rose50,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !isBusy) { onDeleteArchive(arc) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Text("Hapus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Rose700)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Quick Backup / New Blank actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Blue50,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onBackupJson)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Blue700, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unduh JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Blue700)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Amber50,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onNewBlank)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = Amber600, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Catatan Baru", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Amber800)
                    }
                }
            }
        }
    }
}

private data class SyncCardStyle(
    val bg: Color,
    val border: Color,
    val iconTint: Color,
    val titleColor: Color,
    val subColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val headline: String
)

@Composable
private fun ModalDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_modal)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                content()
            }
        }
    }
}

@Composable
private fun ModalFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun ModalDropdownField(
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selected.ifBlank { "Pilih..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == selected) Emerald600 else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IsoDatePickerDialog(
    currentIso: String,
    onDismiss: () -> Unit,
    onPicked: (String) -> Unit
) {
    val initialMillis = remember(currentIso) {
        val parts = currentIso.split("-")
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        if (parts.size == 3) {
            cal.set(
                parts[0].toIntOrNull() ?: 2026,
                (parts[1].toIntOrNull()?.minus(1) ?: 0).coerceIn(0, 11),
                (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31),
                12, 0, 0
            )
        }
        cal.timeInMillis
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                    val y = cal.get(Calendar.YEAR)
                    val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
                    val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
                    onPicked("$y-$m-$d")
                } else {
                    onDismiss()
                }
            }) {
                Text("Pilih", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        DatePicker(state = state)
    }
}
