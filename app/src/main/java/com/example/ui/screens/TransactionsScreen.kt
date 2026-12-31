package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppTextConfig
import com.example.data.FinanceConstants
import com.example.data.FinanceConstants.TextKeys
import com.example.data.FinanceFormat
import com.example.data.FinanceTransaction
import com.example.data.TxViewMode
import com.example.ui.FinanceFilterState
import com.example.ui.components.SectionCard
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo100
import com.example.ui.theme.Indigo700
import com.example.ui.theme.RoseBadgeBg
import com.example.ui.theme.Rose700
import com.example.ui.theme.TabularStyle

@Composable
fun TransactionsScreen(
    transactions: List<FinanceTransaction>,
    activeMonth: String,
    availableMonths: List<String>,
    filterState: FinanceFilterState,
    textConfig: AppTextConfig = AppTextConfig(),
    onSearchChange: (String) -> Unit,
    onJenisFilterChange: (String) -> Unit,
    onBulanFilterChange: (String) -> Unit,
    onViewModeChange: (TxViewMode) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (FinanceTransaction) -> Unit,
    onScanClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val totalNominal = transactions.sumOf { it.nominal }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Filter & Search bar card
        item {
            SectionCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = filterState.query,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    textConfig.text(TextKeys.TX_SEARCH_HINT),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (filterState.query.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tx_search_input")
                        )

                        Surface(
                            onClick = onScanClick,
                            shape = RoundedCornerShape(12.dp),
                            color = Emerald50,
                            border = BorderStroke(1.dp, Emerald200),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tx_scan_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = stringResource(R.string.cd_scan_receipt),
                                    tint = Emerald700,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onAddClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tx_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(textConfig.text(TextKeys.TX_ADD_BUTTON), style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Filter Row
                    val allJenisLabel = textConfig.text(TextKeys.TX_FILTER_ALL_JENIS)
                    val allBulanLabel = textConfig.text(TextKeys.TX_FILTER_ALL_BULAN)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterDropdownChip(
                            label = if (filterState.jenisFilter.isBlank()) allJenisLabel else filterState.jenisFilter,
                            options = listOf("" to allJenisLabel) + FinanceConstants.JENIS_LIST.map { it to it },
                            selected = filterState.jenisFilter,
                            onSelected = onJenisFilterChange,
                            modifier = Modifier.weight(1f)
                        )

                        val bulanLabel = when (filterState.bulanFilter) {
                            "ACTIVE" -> "Bulan Aktif (${textConfig.displayMonth(activeMonth)})"
                            "ALL" -> allBulanLabel
                            else -> textConfig.displayMonth(filterState.bulanFilter)
                        }
                        val bulanOptions = listOf(
                            "ACTIVE" to "Bulan Aktif (${textConfig.displayMonth(activeMonth)})",
                            "ALL" to allBulanLabel
                        ) + availableMonths.map { it to textConfig.displayMonth(it) }

                        FilterDropdownChip(
                            label = bulanLabel,
                            options = bulanOptions,
                            selected = filterState.bulanFilter,
                            onSelected = onBulanFilterChange,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Segmented View Toggle + Totals
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${transactions.size} transaksi ditampilkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Total: ${FinanceFormat.formatRp(totalNominal)}",
                                style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                SegmentedToggleItem(
                                    label = textConfig.text(TextKeys.TX_MODE_CARD),
                                    selected = filterState.viewMode == TxViewMode.CARD,
                                    onClick = { onViewModeChange(TxViewMode.CARD) },
                                    modifier = Modifier.testTag("view_mode_card")
                                )
                                SegmentedToggleItem(
                                    label = textConfig.text(TextKeys.TX_MODE_TABLE),
                                    selected = filterState.viewMode == TxViewMode.TABLE,
                                    onClick = { onViewModeChange(TxViewMode.TABLE) },
                                    modifier = Modifier.testTag("view_mode_table")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                SectionCard(contentPadding = PaddingValues(32.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = textConfig.text(TextKeys.TX_EMPTY_TITLE),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ubah filter atau tekan tombol + untuk menambah transaksi baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (filterState.viewMode == TxViewMode.CARD) {
            items(transactions, key = { it.id }) { tx ->
                TransactionCard(tx = tx, textConfig = textConfig, onClick = { onEditClick(tx) })
            }
        } else {
            item {
                SectionCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column(modifier = Modifier.width(860.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text("TANGGAL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp))
                                Text("JENIS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(120.dp))
                                Text("KATEGORI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(145.dp))
                                Text("SUB-KATEGORI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(145.dp))
                                Text("KETERANGAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(160.dp))
                                Text("NOMINAL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text("BULAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(65.dp))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            transactions.forEachIndexed { idx, tx ->
                                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val jColor = when (tx.jenis) {
                                    FinanceConstants.JENIS_PEMASUKAN -> Emerald700
                                    FinanceConstants.JENIS_INVESTASI -> Indigo700
                                    else -> Rose700
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditClick(tx) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(FinanceFormat.formatDateWithLabels(tx.tanggal, textConfig), style = TabularStyle.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp))
                                    Text(tx.jenis, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = jColor, maxLines = 1, modifier = Modifier.width(120.dp))
                                    Text(tx.kategori, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(145.dp))
                                    Text(tx.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(145.dp))
                                    Text(tx.keterangan, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(160.dp))
                                    Text(FinanceFormat.formatRp(tx.nominal), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                    Text(textConfig.displayMonth(FinanceFormat.getBulanLabel(tx.tanggal)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(65.dp))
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
private fun TransactionCard(
    tx: FinanceTransaction,
    textConfig: AppTextConfig,
    onClick: () -> Unit
) {
    val isInc = tx.jenis == FinanceConstants.JENIS_PEMASUKAN
    val isSav = tx.jenis == FinanceConstants.JENIS_INVESTASI
    val iconBg = when {
        isInc -> Emerald100
        isSav -> Indigo100
        else -> RoseBadgeBg
    }
    val iconTint = when {
        isInc -> Emerald700
        isSav -> Indigo700
        else -> Rose700
    }
    val icon = when {
        isInc -> Icons.Rounded.ArrowDownward
        isSav -> Icons.Rounded.Savings
        else -> Icons.Rounded.ArrowUpward
    }
    val amountColor = when {
        isInc -> Emerald600
        isSav -> Indigo700
        else -> MaterialTheme.colorScheme.onSurface
    }
    val prefix = when {
        isInc -> "+"
        isSav -> ""
        else -> "-"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_card_${tx.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tx.jenis,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.keterangan,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.sub} · ${tx.metode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FinanceFormat.formatDateWithLabels(tx.tanggal, textConfig)} · ${textConfig.displayMonth(FinanceFormat.getBulanLabel(tx.tanggal))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefix${FinanceFormat.formatRp(tx.nominal)}",
                    style = TabularStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = tx.jenis,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownChip(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = display,
                            fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (value == selected) Emerald600 else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun SegmentedToggleItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
