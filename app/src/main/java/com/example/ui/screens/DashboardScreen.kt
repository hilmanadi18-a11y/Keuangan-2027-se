package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTextConfig
import com.example.data.BudgetRow
import com.example.data.FinanceConstants.TextKeys
import com.example.data.FinanceFormat
import com.example.ui.DashboardComputed
import com.example.ui.components.BudgetBarChart
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZoneProgressBar
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GreenBadgeText
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate50
import com.example.ui.theme.TabularStyle

@Composable
fun DashboardScreen(
    dashboard: DashboardComputed,
    isExpanded: Boolean,
    textConfig: AppTextConfig = AppTextConfig(),
    onEditBudget: (String) -> Unit,
    onOpenScan: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Cards (2x2 compact, 4x1 expanded)
        item {
            val netColor = when {
                dashboard.netRow.real > 0L -> Emerald600
                dashboard.netRow.real == 0L -> Amber600
                else -> Rose600
            }
            val cards = listOf(
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.KPI_INCOME),
                        value = FinanceFormat.formatRpShort(dashboard.totalIncomeRow.real),
                        subtitle = "${FinanceFormat.formatPct(dashboard.totalIncomeRow.ratio)} dr target",
                        icon = Icons.Rounded.TrendingUp,
                        iconTint = Emerald500,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.KPI_OUTCOME),
                        value = FinanceFormat.formatRpShort(dashboard.totalOutcomeRow.real),
                        subtitle = "${FinanceFormat.formatPct(dashboard.totalOutcomeRow.ratio)} dr anggaran",
                        icon = Icons.Rounded.TrendingDown,
                        iconTint = Rose500,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.KPI_SAVINGS),
                        value = FinanceFormat.formatRpShort(dashboard.savingsReal),
                        subtitle = "Rasio ${FinanceFormat.formatPct(dashboard.savingsRatio)}",
                        icon = Icons.Rounded.Savings,
                        iconTint = Indigo500,
                        valueColor = Indigo700,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.KPI_CASHFLOW),
                        value = FinanceFormat.formatRpShort(dashboard.netRow.real),
                        subtitle = dashboard.netRow.status.replace(Regex("^(HIJAU|KUNING|MERAH) - "), ""),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconTint = netColor,
                        valueColor = netColor,
                        modifier = mod
                    )
                }
            )

            if (isExpanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    cards.forEach { card -> card(Modifier.weight(1f)) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        cards[0](Modifier.weight(1f))
                        cards[1](Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        cards[2](Modifier.weight(1f))
                        cards[3](Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Foto & Screenshot Auto-Record Banner
        item {
            Surface(
                onClick = onOpenScan,
                shape = RoundedCornerShape(16.dp),
                color = Emerald50,
                border = BorderStroke(1.dp, Emerald200),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_scan_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Emerald600)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Foto Struk & Screenshot",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = GreenBadgeText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Otomatis baca nominal, tipe, kategori & masuk total",
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Emerald700,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Anggaran vs Realisasi Table
        item {
            SectionCard {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = textConfig.text(TextKeys.DASH_BUDGET_TITLE),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = textConfig.text(TextKeys.DASH_BUDGET_SUBTITLE),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = textConfig.displayMonth(dashboard.activeMonth),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column(modifier = Modifier.width(710.dp)) {
                            BudgetTableHeader()
                            dashboard.incomeRows.forEach { row ->
                                BudgetTableRow(row = row, onEditTarget = onEditBudget)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                            BudgetTotalRow(
                                row = dashboard.totalIncomeRow,
                                background = Emerald50.copy(alpha = 0.85f)
                            )
                            dashboard.outcomeRows.forEach { row ->
                                BudgetTableRow(row = row, onEditTarget = onEditBudget)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                            BudgetTotalRow(
                                row = dashboard.totalOutcomeRow,
                                background = Slate100
                            )
                            HorizontalDivider(thickness = 2.dp, color = Indigo500.copy(alpha = 0.25f))
                            BudgetTotalRow(
                                row = dashboard.netRow,
                                background = Indigo50.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Chart + Zone Indicator Progress
        item {
            val allChartRows = dashboard.incomeRows + dashboard.outcomeRows
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ChartCard(allChartRows, textConfig, Modifier.weight(1f))
                        ZoneIndicatorCard(dashboard.outcomeRows, textConfig, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ChartCard(allChartRows, textConfig, Modifier.fillMaxWidth())
                        ZoneIndicatorCard(dashboard.outcomeRows, textConfig, Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Sub-kategori Pengeluaran Bulan Ini
        item {
            SectionCard {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = textConfig.text(TextKeys.DASH_SUBCAT_TITLE),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = textConfig.text(TextKeys.DASH_SUBCAT_SUBTITLE),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = FinanceFormat.formatRp(dashboard.subCategoriesTotal),
                            style = TabularStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (dashboard.subCategories.isEmpty()) {
                        Text(
                            text = "Belum ada transaksi pengeluaran pada bulan ${textConfig.displayMonth(dashboard.activeMonth)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    } else {
                        dashboard.subCategories.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.sub,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = FinanceFormat.formatRp(item.total),
                                            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(item.ratio.toFloat().coerceIn(0f, 1f))
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(Indigo500)
                                        )
                                    }
                                }
                                Text(
                                    text = FinanceFormat.formatPct(item.ratio),
                                    style = TabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(44.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCard(
    rows: List<BudgetRow>,
    textConfig: AppTextConfig,
    modifier: Modifier = Modifier
) {
    SectionCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = textConfig.text(TextKeys.DASH_CHART_TITLE),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = textConfig.text(TextKeys.DASH_CHART_SUBTITLE),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            BudgetBarChart(rows = rows)
        }
    }
}

@Composable
private fun ZoneIndicatorCard(
    rows: List<BudgetRow>,
    textConfig: AppTextConfig,
    modifier: Modifier = Modifier
) {
    SectionCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = textConfig.text(TextKeys.DASH_ZONE_TITLE),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZoneDotLegend(Emerald500, "0–85%")
                    ZoneDotLegend(Amber400, "85–100%")
                    ZoneDotLegend(Rose500, ">100%")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    ZoneProgressBar(row = row)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = textConfig.text(TextKeys.DASH_ZONE_NOTE),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ZoneDotLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BudgetTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Slate50)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("KATEGORI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(190.dp))
        Text("TARGET (RP)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
        Text("REALISASI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
        Text("SELISIH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(100.dp))
        Text("TERPAKAI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(65.dp))
        Text("STATUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(115.dp))
    }
}

@Composable
private fun BudgetTableRow(
    row: BudgetRow,
    onEditTarget: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(190.dp)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = row.jenis,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .width(105.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onEditTarget(row.name) }
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .testTag("edit_budget_${row.name.take(12).lowercase().replace(' ', '_')}"),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = FinanceFormat.formatRp(row.target),
                style = TabularStyle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                ),
                color = Indigo700,
                maxLines = 1
            )
        }
        Text(
            text = FinanceFormat.formatRp(row.real),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(105.dp)
        )
        Text(
            text = FinanceFormat.formatRp(row.selisih),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = if (row.selisih < 0) FontWeight.Bold else FontWeight.Medium),
            color = if (row.selisih < 0) Rose600 else Emerald700,
            textAlign = TextAlign.End,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = FinanceFormat.formatPct(row.ratio),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(65.dp)
        )
        Box(
            modifier = Modifier.width(115.dp),
            contentAlignment = Alignment.Center
        ) {
            StatusBadge(statusText = row.status)
        }
    }
}

@Composable
private fun BudgetTotalRow(
    row: BudgetRow,
    background: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(190.dp)
        )
        Text(
            text = FinanceFormat.formatRp(row.target),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(105.dp)
        )
        Text(
            text = FinanceFormat.formatRp(row.real),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(105.dp)
        )
        Text(
            text = FinanceFormat.formatRp(row.selisih),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = if (row.selisih < 0) Rose600 else Emerald700,
            textAlign = TextAlign.End,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = FinanceFormat.formatPct(row.ratio),
            style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(65.dp)
        )
        Box(
            modifier = Modifier.width(115.dp),
            contentAlignment = Alignment.Center
        ) {
            StatusBadge(statusText = row.status)
        }
    }
}
