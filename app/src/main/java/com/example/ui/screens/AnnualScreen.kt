package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTextConfig
import com.example.data.FinanceConstants
import com.example.data.FinanceConstants.TextKeys
import com.example.data.FinanceFormat
import com.example.data.GoalProgress
import com.example.data.SavingsGoal
import com.example.ui.AnnualComputed
import com.example.ui.components.AnnualBarChart
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate50
import com.example.ui.theme.TabularStyle

@Composable
fun AnnualScreen(
    annual: AnnualComputed,
    activeMonth: String,
    availableYears: List<String> = FinanceConstants.BUILT_IN_YEARS,
    isExpanded: Boolean,
    textConfig: AppTextConfig = AppTextConfig(),
    onSelectYear: (String) -> Unit = {},
    onPickMonth: (String) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Year switcher chips (2026 & 2027)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tahun Rekap:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                availableYears.forEach { yr ->
                    val selected = yr == annual.activeYear
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectYear(yr) },
                        label = {
                            Text(
                                text = yr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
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
                            .testTag("annual_year_chip_$yr")
                    )
                }
            }
        }

        // Annual KPI Cards
        item {
            val cards = listOf(
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.ANN_KPI_INCOME),
                        value = FinanceFormat.formatRpShort(annual.totalIncome),
                        subtitle = "Akumulasi ${annual.activeYear}",
                        valueColor = Emerald700,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.ANN_KPI_EXPENSE),
                        value = FinanceFormat.formatRpShort(annual.totalExpense),
                        subtitle = "Akumulasi ${annual.activeYear}",
                        valueColor = Rose600,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.ANN_KPI_SAVINGS),
                        value = FinanceFormat.formatRpShort(annual.totalSavings),
                        subtitle = "Rasio ${FinanceFormat.formatPct(annual.totalSavingsRatio)}",
                        valueColor = Indigo700,
                        modifier = mod
                    )
                },
                @Composable { mod: Modifier ->
                    KpiCard(
                        title = textConfig.text(TextKeys.ANN_KPI_CASHFLOW),
                        value = FinanceFormat.formatRpShort(annual.totalCashflow),
                        subtitle = annual.totalStatus.replace(Regex("^(HIJAU|KUNING|MERAH) - "), ""),
                        valueColor = if (annual.totalCashflow >= 0L) MaterialTheme.colorScheme.onSurface else Rose600,
                        modifier = mod
                    )
                }
            )
            if (isExpanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    cards.forEach { it(Modifier.weight(1f)) }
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

        // 12-Month Chart
        item {
            SectionCard(contentPadding = PaddingValues(16.dp)) {
                Column {
                    Text(
                        text = "${textConfig.text(TextKeys.ANN_CHART_TITLE)} (${annual.activeYear})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = textConfig.text(TextKeys.ANN_CHART_SUBTITLE),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AnnualBarChart(rows = annual.rows)
                }
            }
        }

        // Annual Recap Table
        item {
            SectionCard {
                Column {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = textConfig.text(TextKeys.ANN_TABLE_TITLE),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = textConfig.text(TextKeys.ANN_TABLE_SUBTITLE),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column(modifier = Modifier.width(740.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate50)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("BULAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(86.dp))
                                Text("PEMASUKAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text("PENGELUARAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text("TABUNGAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(100.dp))
                                Text("CASHFLOW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text("RASIO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(65.dp))
                                Text("STATUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(140.dp))
                            }

                            annual.rows.forEachIndexed { idx, row ->
                                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                val isActive = row.month == activeMonth
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) Indigo50.copy(alpha = 0.7f) else Color.Transparent)
                                        .clickable { onPickMonth(row.month) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = textConfig.displayMonth(row.month),
                                        style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                        color = if (isActive) Indigo700 else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.width(86.dp)
                                    )
                                    Text(FinanceFormat.formatRp(row.income), style = TabularStyle.copy(fontSize = 12.sp), color = Emerald700, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                    Text(FinanceFormat.formatRp(row.expense), style = TabularStyle.copy(fontSize = 12.sp), color = Rose700, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                    Text(FinanceFormat.formatRp(row.savings), style = TabularStyle.copy(fontSize = 12.sp), color = Indigo700, textAlign = TextAlign.End, modifier = Modifier.width(100.dp))
                                    Text(
                                        text = FinanceFormat.formatRp(row.cashflow),
                                        style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                        color = if (row.cashflow < 0L) Rose600 else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(105.dp)
                                    )
                                    Text(FinanceFormat.formatPct(row.savingsRatio), style = TabularStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(65.dp))
                                    Box(modifier = Modifier.width(140.dp), contentAlignment = Alignment.Center) {
                                        StatusBadge(statusText = row.status)
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate100)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("TOTAL ${annual.activeYear}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(86.dp))
                                Text(FinanceFormat.formatRp(annual.totalIncome), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = Emerald700, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text(FinanceFormat.formatRp(annual.totalExpense), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = Rose700, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text(FinanceFormat.formatRp(annual.totalSavings), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = Indigo700, textAlign = TextAlign.End, modifier = Modifier.width(100.dp))
                                Text(FinanceFormat.formatRp(annual.totalCashflow), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = if (annual.totalCashflow < 0L) Rose700 else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End, modifier = Modifier.width(105.dp))
                                Text(FinanceFormat.formatPct(annual.totalSavingsRatio), style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End, modifier = Modifier.width(65.dp))
                                Box(modifier = Modifier.width(140.dp), contentAlignment = Alignment.Center) {
                                    StatusBadge(statusText = annual.totalStatus)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Savings Goal Tracker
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
                                text = textConfig.text(TextKeys.ANN_GOALS_TITLE),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = textConfig.text(TextKeys.ANN_GOALS_SUBTITLE),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onAddGoal,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_goal_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(textConfig.text(TextKeys.ANN_ADD_GOAL_BTN), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (annual.goalsProgress.isEmpty()) {
                        Text(
                            text = "Belum ada target tabungan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    } else {
                        annual.goalsProgress.forEachIndexed { idx, gp ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            GoalItemRow(gp = gp, onClick = { onEditGoal(gp.goal) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalItemRow(
    gp: GoalProgress,
    onClick: () -> Unit
) {
    val barColor = when {
        gp.ratio >= 1.0 -> Emerald500
        gp.ratio >= 0.4 -> Amber400
        else -> Rose400
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("goal_row_${gp.goal.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gp.goal.nama,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Kata kunci: \"${gp.goal.keyword}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(statusText = gp.status)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(gp.ratio.toFloat().coerceIn(0f, 1f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${FinanceFormat.formatRp(gp.terkumpul)} / ${FinanceFormat.formatRp(gp.goal.target)}",
                style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${FinanceFormat.formatPct(gp.ratio)} · Kurang ${FinanceFormat.formatRpShort(gp.kekurangan)}",
                style = TabularStyle.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
