package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppTextConfig
import com.example.data.FinanceConstants
import com.example.data.FinanceConstants.TextKeys
import com.example.data.FinanceFormat
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate200

private val EDIT_SECTIONS = listOf(
    "Header & Tgl",
    "Tab",
    "Bulan 2027",
    "Dashboard",
    "Transaksi",
    "Tahunan",
    "Master & Fitur"
)

@Composable
fun EditAllFeaturesModal(
    textConfig: AppTextConfig,
    activeMonth: String,
    startDate: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        customLabels: Map<String, String>,
        customTips: List<String>,
        customMethods: List<String>,
        customMonths: List<String>,
        newActiveMonth: String?,
        newStartDate: String?
    ) -> Unit,
    onResetAll: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }

    // Editable label map seeded with current custom values or defaults
    val labels = remember(textConfig) {
        mutableStateMapOf<String, String>().apply {
            FinanceConstants.DEFAULT_TEXT_LABELS.forEach { (k, def) ->
                val current = textConfig.labels[k]
                put(k, current ?: def)
            }
            // Month short labels (0..11)
            for (i in 0..11) {
                val key = TextKeys.monthShortKey(i)
                put(key, textConfig.labels[key] ?: FinanceConstants.MONTH_SHORT_ID[i])
            }
            // 2027 explicit month overrides
            FinanceFormat.getMonthsForYear("2027").forEach { mk ->
                val key = TextKeys.monthOverrideKey(mk)
                val existing = textConfig.labels[key]
                put(key, existing ?: "")
            }
        }
    }

    val tipsList = remember(textConfig) {
        mutableStateListOf<String>().apply { addAll(textConfig.tips) }
    }
    var newTipText by remember { mutableStateOf("") }

    val methodsList = remember(textConfig) {
        mutableStateListOf<String>().apply { addAll(textConfig.methods) }
    }
    var newMethodText by remember { mutableStateOf("") }

    val extraMonths = remember(textConfig) {
        mutableStateListOf<String>().apply { addAll(textConfig.extraMonths) }
    }
    var newMonthText by remember { mutableStateOf("") }

    var pendingActiveMonth by remember(activeMonth) { mutableStateOf(activeMonth) }
    var pendingStartDate by remember(startDate) { mutableStateOf(startDate ?: "") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Edit Semua Teks & Fitur",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ubah, tambah, atau hapus huruf, angka, bulan 2027 & daftar fitur",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_modal)
                        )
                    }
                }

                // Section selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EDIT_SECTIONS.forEachIndexed { idx, title ->
                        val selected = selectedSection == idx
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSection = idx },
                            label = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald100,
                                selectedLabelColor = Emerald700
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_section_chip_$idx")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable editor content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedSection) {
                        0 -> {
                            SectionHint("Ubah judul header, angka tahun, subjudul, dan teks tanggal yang tampil di bagian atas aplikasi.")
                            EditTextField(
                                label = "Judul Header",
                                value = labels[TextKeys.HEADER_TITLE].orEmpty(),
                                onValueChange = { labels[TextKeys.HEADER_TITLE] = it },
                                testTag = "edit_header_title"
                            )
                            EditTextField(
                                label = "Angka Tahun di Header (kosongkan jika tidak ingin tampil)",
                                value = labels[TextKeys.HEADER_YEAR].orEmpty(),
                                onValueChange = { labels[TextKeys.HEADER_YEAR] = it },
                                testTag = "edit_header_year"
                            )
                            EditTextField(
                                label = "Subjudul Header",
                                value = labels[TextKeys.HEADER_SUBTITLE].orEmpty(),
                                onValueChange = { labels[TextKeys.HEADER_SUBTITLE] = it }
                            )
                            EditTextField(
                                label = "Teks Tanggal Kustom (mengganti \"Mulai ...\", bebas huruf & angka)",
                                value = labels[TextKeys.HEADER_DATE_OVERRIDE].orEmpty(),
                                onValueChange = { labels[TextKeys.HEADER_DATE_OVERRIDE] = it },
                                placeholder = "cth: Periode 1 Jan - 31 Des 2027"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Emerald50,
                                border = BorderStroke(1.dp, Emerald200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Pintasan Tahun & Tanggal 2027",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Emerald700
                                    )
                                    Text(
                                        text = "Periode terpilih: $pendingActiveMonth" +
                                            if (pendingStartDate.isNotBlank()) " · Mulai $pendingStartDate" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            pendingActiveMonth = "Jan-2027"
                                            pendingStartDate = "2027-01-01"
                                            labels[TextKeys.HEADER_YEAR] = "2027"
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Emerald600.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald700),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Atur ke 1 Jan 2027", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        1 -> {
                            SectionHint("Ubah tulisan pada 4 tab navigasi utama aplikasi.")
                            EditTextField("Tab 1 (Dashboard)", labels[TextKeys.TAB_DASHBOARD].orEmpty()) {
                                labels[TextKeys.TAB_DASHBOARD] = it
                            }
                            EditTextField("Tab 2 (Transaksi)", labels[TextKeys.TAB_TRANSAKSI].orEmpty()) {
                                labels[TextKeys.TAB_TRANSAKSI] = it
                            }
                            EditTextField("Tab 3 (Tahunan)", labels[TextKeys.TAB_TAHUNAN].orEmpty()) {
                                labels[TextKeys.TAB_TAHUNAN] = it
                            }
                            EditTextField("Tab 4 (Master)", labels[TextKeys.TAB_MASTER].orEmpty()) {
                                labels[TextKeys.TAB_MASTER] = it
                            }
                        }

                        2 -> {
                            SectionHint("Semua bulan tahun 2027 (Jan-2027 s/d Des-2027) sudah tersedia. Anda bisa mengubah nama singkat bulan, memberi label khusus 2027, atau menambah/menghapus periode kustom.")

                            OutlinedButton(
                                onClick = {
                                    pendingActiveMonth = "Jan-2027"
                                    pendingStartDate = "2027-01-01"
                                    labels[TextKeys.HEADER_YEAR] = "2027"
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Emerald600.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald700),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("activate_2027_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Aktifkan Periode Awal Jan 2027", fontWeight = FontWeight.SemiBold)
                            }

                            Text(
                                text = "Nama Singkat 12 Bulan",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (rowStart in 0 until 12 step 2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (i in rowStart..(rowStart + 1)) {
                                            val key = TextKeys.monthShortKey(i)
                                            OutlinedTextField(
                                                value = labels[key].orEmpty(),
                                                onValueChange = { labels[key] = it.take(20) },
                                                label = { Text("Bulan ${i + 1}") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Slate200)
                            Text(
                                text = "Label Khusus Bulan Tahun 2027 (opsional)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FinanceFormat.getMonthsForYear("2027").forEachIndexed { idx, mk ->
                                val key = TextKeys.monthOverrideKey(mk)
                                val defDisplay = "${FinanceConstants.MONTH_SHORT_ID[idx]}-2027"
                                EditTextField(
                                    label = "Tampilan $defDisplay",
                                    value = labels[key].orEmpty(),
                                    onValueChange = { labels[key] = it.take(40) },
                                    placeholder = "Default: $defDisplay"
                                )
                            }

                            HorizontalDivider(color = Slate200)
                            Text(
                                text = "Label Bulan / Periode Tambahan (Kustom)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AddListItemRow(
                                placeholder = "cth: THR 2027, Bonus Q1...",
                                text = newMonthText,
                                onTextChange = { newMonthText = it.take(40) },
                                onAdd = {
                                    val clean = newMonthText.trim()
                                    if (clean.isNotEmpty()) {
                                        extraMonths.add(clean)
                                        newMonthText = ""
                                    }
                                }
                            )
                            extraMonths.forEachIndexed { idx, item ->
                                EditableListItemRow(
                                    value = item,
                                    onValueChange = { extraMonths[idx] = it.take(40) },
                                    onDelete = { extraMonths.removeAt(idx) }
                                )
                            }
                        }

                        3 -> {
                            SectionHint("Ubah judul kartu KPI, grafik, tabel, dan keterangan di halaman Dashboard.")
                            EditTextField("KPI Pemasukan", labels[TextKeys.KPI_INCOME].orEmpty()) { labels[TextKeys.KPI_INCOME] = it }
                            EditTextField("KPI Alokasi / Pengeluaran", labels[TextKeys.KPI_OUTCOME].orEmpty()) { labels[TextKeys.KPI_OUTCOME] = it }
                            EditTextField("KPI Tabungan", labels[TextKeys.KPI_SAVINGS].orEmpty()) { labels[TextKeys.KPI_SAVINGS] = it }
                            EditTextField("KPI Sisa Cashflow", labels[TextKeys.KPI_CASHFLOW].orEmpty()) { labels[TextKeys.KPI_CASHFLOW] = it }
                            EditTextField("Judul Tabel Anggaran", labels[TextKeys.DASH_BUDGET_TITLE].orEmpty()) { labels[TextKeys.DASH_BUDGET_TITLE] = it }
                            EditTextField("Subjudul Tabel Anggaran", labels[TextKeys.DASH_BUDGET_SUBTITLE].orEmpty()) { labels[TextKeys.DASH_BUDGET_SUBTITLE] = it }
                            EditTextField("Judul Grafik", labels[TextKeys.DASH_CHART_TITLE].orEmpty()) { labels[TextKeys.DASH_CHART_TITLE] = it }
                            EditTextField("Subjudul Grafik", labels[TextKeys.DASH_CHART_SUBTITLE].orEmpty()) { labels[TextKeys.DASH_CHART_SUBTITLE] = it }
                            EditTextField("Judul Zona Indikator", labels[TextKeys.DASH_ZONE_TITLE].orEmpty()) { labels[TextKeys.DASH_ZONE_TITLE] = it }
                            EditTextField("Catatan Zona Indikator", labels[TextKeys.DASH_ZONE_NOTE].orEmpty()) { labels[TextKeys.DASH_ZONE_NOTE] = it }
                            EditTextField("Judul Sub-Kategori", labels[TextKeys.DASH_SUBCAT_TITLE].orEmpty()) { labels[TextKeys.DASH_SUBCAT_TITLE] = it }
                            EditTextField("Subjudul Sub-Kategori", labels[TextKeys.DASH_SUBCAT_SUBTITLE].orEmpty()) { labels[TextKeys.DASH_SUBCAT_SUBTITLE] = it }
                        }

                        4 -> {
                            SectionHint("Ubah label pencarian, tombol tambah, filter, dan tampilan mode di halaman Transaksi.")
                            EditTextField("Placeholder Pencarian", labels[TextKeys.TX_SEARCH_HINT].orEmpty()) { labels[TextKeys.TX_SEARCH_HINT] = it }
                            EditTextField("Tombol Tambah", labels[TextKeys.TX_ADD_BUTTON].orEmpty()) { labels[TextKeys.TX_ADD_BUTTON] = it }
                            EditTextField("Filter Semua Jenis", labels[TextKeys.TX_FILTER_ALL_JENIS].orEmpty()) { labels[TextKeys.TX_FILTER_ALL_JENIS] = it }
                            EditTextField("Filter Semua Bulan", labels[TextKeys.TX_FILTER_ALL_BULAN].orEmpty()) { labels[TextKeys.TX_FILTER_ALL_BULAN] = it }
                            EditTextField("Label Mode Kartu", labels[TextKeys.TX_MODE_CARD].orEmpty()) { labels[TextKeys.TX_MODE_CARD] = it }
                            EditTextField("Label Mode Tabel", labels[TextKeys.TX_MODE_TABLE].orEmpty()) { labels[TextKeys.TX_MODE_TABLE] = it }
                            EditTextField("Judul Saat Kosong", labels[TextKeys.TX_EMPTY_TITLE].orEmpty()) { labels[TextKeys.TX_EMPTY_TITLE] = it }
                        }

                        5 -> {
                            SectionHint("Ubah judul kartu KPI, grafik arus kas, tabel rekap, dan pelacak target di halaman Tahunan.")
                            EditTextField("KPI Total Pemasukan", labels[TextKeys.ANN_KPI_INCOME].orEmpty()) { labels[TextKeys.ANN_KPI_INCOME] = it }
                            EditTextField("KPI Total Pengeluaran", labels[TextKeys.ANN_KPI_EXPENSE].orEmpty()) { labels[TextKeys.ANN_KPI_EXPENSE] = it }
                            EditTextField("KPI Total Tabungan", labels[TextKeys.ANN_KPI_SAVINGS].orEmpty()) { labels[TextKeys.ANN_KPI_SAVINGS] = it }
                            EditTextField("KPI Sisa Cashflow", labels[TextKeys.ANN_KPI_CASHFLOW].orEmpty()) { labels[TextKeys.ANN_KPI_CASHFLOW] = it }
                            EditTextField("Judul Grafik Arus Kas", labels[TextKeys.ANN_CHART_TITLE].orEmpty()) { labels[TextKeys.ANN_CHART_TITLE] = it }
                            EditTextField("Subjudul Grafik Arus Kas", labels[TextKeys.ANN_CHART_SUBTITLE].orEmpty()) { labels[TextKeys.ANN_CHART_SUBTITLE] = it }
                            EditTextField("Judul Tabel Rekap", labels[TextKeys.ANN_TABLE_TITLE].orEmpty()) { labels[TextKeys.ANN_TABLE_TITLE] = it }
                            EditTextField("Subjudul Tabel Rekap", labels[TextKeys.ANN_TABLE_SUBTITLE].orEmpty()) { labels[TextKeys.ANN_TABLE_SUBTITLE] = it }
                            EditTextField("Judul Pelacak Target", labels[TextKeys.ANN_GOALS_TITLE].orEmpty()) { labels[TextKeys.ANN_GOALS_TITLE] = it }
                            EditTextField("Subjudul Pelacak Target", labels[TextKeys.ANN_GOALS_SUBTITLE].orEmpty()) { labels[TextKeys.ANN_GOALS_SUBTITLE] = it }
                            EditTextField("Label Tombol Tambah Target", labels[TextKeys.ANN_ADD_GOAL_BTN].orEmpty()) { labels[TextKeys.ANN_ADD_GOAL_BTN] = it }
                        }

                        6 -> {
                            SectionHint("Ubah judul halaman Master serta tambah, ubah, atau hapus daftar Tips Keuangan dan Metode Pembayaran.")
                            EditTextField("Judul Kartu Tips", labels[TextKeys.MASTER_TIPS_TITLE].orEmpty()) { labels[TextKeys.MASTER_TIPS_TITLE] = it }
                            EditTextField("Judul Metode Pembayaran", labels[TextKeys.MASTER_METHODS_TITLE].orEmpty()) { labels[TextKeys.MASTER_METHODS_TITLE] = it }
                            EditTextField("Judul Tabel Master Kategori", labels[TextKeys.MASTER_CAT_TITLE].orEmpty()) { labels[TextKeys.MASTER_CAT_TITLE] = it }
                            EditTextField("Subjudul Master Kategori", labels[TextKeys.MASTER_CAT_SUBTITLE].orEmpty()) { labels[TextKeys.MASTER_CAT_SUBTITLE] = it }

                            HorizontalDivider(color = Slate200)
                            Text(
                                text = "Daftar Metode Pembayaran (${methodsList.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AddListItemRow(
                                placeholder = "Tambah metode baru...",
                                text = newMethodText,
                                onTextChange = { newMethodText = it.take(60) },
                                onAdd = {
                                    val clean = newMethodText.trim()
                                    if (clean.isNotEmpty()) {
                                        methodsList.add(clean)
                                        newMethodText = ""
                                    }
                                }
                            )
                            methodsList.forEachIndexed { idx, item ->
                                EditableListItemRow(
                                    value = item,
                                    onValueChange = { methodsList[idx] = it.take(60) },
                                    onDelete = { methodsList.removeAt(idx) }
                                )
                            }

                            HorizontalDivider(color = Slate200)
                            Text(
                                text = "Daftar Tips Keuangan (${tipsList.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AddListItemRow(
                                placeholder = "Tambah tips / catatan baru...",
                                text = newTipText,
                                onTextChange = { newTipText = it.take(300) },
                                onAdd = {
                                    val clean = newTipText.trim()
                                    if (clean.isNotEmpty()) {
                                        tipsList.add(clean)
                                        newTipText = ""
                                    }
                                }
                            )
                            tipsList.forEachIndexed { idx, item ->
                                EditableListItemRow(
                                    value = item,
                                    onValueChange = { tipsList[idx] = it.take(300) },
                                    onDelete = { tipsList.removeAt(idx) },
                                    singleLine = false
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer action buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetAll,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700),
                        border = BorderStroke(1.dp, Rose600.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_all_reset_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Default", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val finalLabels = labels.toMutableMap()
                            finalLabels[TextKeys.TIPS_CUSTOMIZED] = "1"
                            finalLabels[TextKeys.METHODS_CUSTOMIZED] = "1"
                            onSave(
                                finalLabels,
                                tipsList.toList(),
                                methodsList.toList(),
                                extraMonths.toList(),
                                pendingActiveMonth.takeIf { it != activeMonth },
                                pendingStartDate.takeIf { it.isNotBlank() && it != (startDate ?: "") }
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("edit_all_save_button")
                    ) {
                        Text(
                            text = if (isBusy) "Menyimpan..." else "Simpan Semua",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun EditTextField(
    label: String,
    value: String,
    placeholder: String = "",
    testTag: String? = null,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(200)) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, style = MaterialTheme.typography.bodySmall) }) else null,
        singleLine = value.length < 60,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}

@Composable
private fun AddListItemRow(
    placeholder: String,
    text: String,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onAdd,
            enabled = text.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EditableListItemRow(
    value: String,
    onValueChange: (String) -> Unit,
    onDelete: () -> Unit,
    singleLine: Boolean = true
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Hapus item",
                tint = Rose700,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
