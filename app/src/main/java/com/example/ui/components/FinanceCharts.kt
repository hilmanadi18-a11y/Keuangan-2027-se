package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnualRow
import com.example.data.BudgetRow
import com.example.data.FinanceConstants
import com.example.data.FinanceFormat
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Sky500
import com.example.ui.theme.Slate400
import com.example.ui.theme.TabularStyle
import kotlin.math.max

@Composable
fun BudgetBarChart(
    rows: List<BudgetRow>,
    modifier: Modifier = Modifier
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current
    val textSizePx = with(density) { 9.5.sp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = max(
            1_000_000.0,
            rows.maxOfOrNull { max(it.target, it.real).toDouble() } ?: 1_000_000.0
        )
        val ceilMax = kotlin.math.ceil(maxVal / 1_000_000.0) * 1_000_000.0

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val leftPad = 42.dp.toPx()
            val bottomPad = 26.dp.toPx()
            val topPad = 8.dp.toPx()
            val chartW = (size.width - leftPad - 6.dp.toPx()).coerceAtLeast(10f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

            val axisPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.argb(
                    (labelColor.alpha * 255).toInt(),
                    (labelColor.red * 255).toInt(),
                    (labelColor.green * 255).toInt(),
                    (labelColor.blue * 255).toInt()
                )
                textSize = textSizePx
                isAntiAlias = true
            }

            // Grid lines & Y-axis labels
            val steps = 4
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val y = topPad + chartH * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                val label = FinanceFormat.formatChartAxis(ceilMax * frac)
                axisPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    leftPad - 6.dp.toPx(),
                    y + textSizePx / 3f,
                    axisPaint
                )
            }

            if (rows.isEmpty()) return@Canvas
            val groupW = chartW / rows.size.toFloat()
            val barW = (groupW * 0.30f).coerceAtMost(24.dp.toPx())
            val gap = 3.dp.toPx()
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            rows.forEachIndexed { idx, row ->
                val centerX = leftPad + groupW * (idx + 0.5f)
                val tH = ((row.target.toDouble() / ceilMax) * chartH).toFloat().coerceAtLeast(0f)
                val rH = ((row.real.toDouble() / ceilMax) * chartH).toFloat().coerceAtLeast(0f)

                // Target bar
                drawRoundRect(
                    color = Slate400.copy(alpha = 0.45f),
                    topLeft = Offset(centerX - barW - gap / 2f, topPad + chartH - tH),
                    size = Size(barW, tH),
                    cornerRadius = radius
                )

                // Realisasi bar
                val realColor = when {
                    row.jenis == FinanceConstants.JENIS_PEMASUKAN -> Emerald500
                    row.name == FinanceConstants.CATEGORY_SAVINGS -> Indigo500
                    row.ratio > 1.0 -> Rose500
                    row.ratio >= 0.85 -> Amber500
                    else -> Sky500
                }
                drawRoundRect(
                    color = realColor,
                    topLeft = Offset(centerX + gap / 2f, topPad + chartH - rH),
                    size = Size(barW, rH),
                    cornerRadius = radius
                )

                // Short category label
                val shortName = row.name
                    .substringBefore(" / ")
                    .substringBefore(" & ")
                    .take(9)
                axisPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    shortName,
                    centerX,
                    size.height - 6.dp.toPx(),
                    axisPaint
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(color = Slate400.copy(alpha = 0.65f), label = "Target")
            Spacer(modifier = Modifier.width(12.dp))
            ChartLegendItem(color = Emerald500, label = "Pemasukan")
            Spacer(modifier = Modifier.width(12.dp))
            ChartLegendItem(color = Indigo500, label = "Tabungan")
            Spacer(modifier = Modifier.width(12.dp))
            ChartLegendItem(color = Sky500, label = "Belanja")
        }
    }
}

@Composable
fun AnnualBarChart(
    rows: List<AnnualRow>,
    modifier: Modifier = Modifier
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current
    val textSizePx = with(density) { 9.sp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = max(
            1_000_000.0,
            rows.maxOfOrNull { maxOf(it.income, it.expense, it.savings).toDouble() } ?: 1_000_000.0
        )
        val ceilMax = kotlin.math.ceil(maxVal / 1_000_000.0) * 1_000_000.0

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val leftPad = 40.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val topPad = 8.dp.toPx()
            val chartW = (size.width - leftPad - 4.dp.toPx()).coerceAtLeast(10f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

            val axisPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.argb(
                    (labelColor.alpha * 255).toInt(),
                    (labelColor.red * 255).toInt(),
                    (labelColor.green * 255).toInt(),
                    (labelColor.blue * 255).toInt()
                )
                textSize = textSizePx
                isAntiAlias = true
            }

            val steps = 4
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val y = topPad + chartH * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                axisPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    FinanceFormat.formatChartAxis(ceilMax * frac),
                    leftPad - 5.dp.toPx(),
                    y + textSizePx / 3f,
                    axisPaint
                )
            }

            if (rows.isEmpty()) return@Canvas
            val groupW = chartW / rows.size.toFloat()
            val barW = (groupW * 0.24f).coerceAtMost(10.dp.toPx())
            val gap = 1.5.dp.toPx()
            val radius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())

            rows.forEachIndexed { idx, row ->
                val centerX = leftPad + groupW * (idx + 0.5f)
                val incH = ((row.income.toDouble() / ceilMax) * chartH).toFloat().coerceAtLeast(0f)
                val outH = ((row.expense.toDouble() / ceilMax) * chartH).toFloat().coerceAtLeast(0f)
                val savH = ((row.savings.toDouble() / ceilMax) * chartH).toFloat().coerceAtLeast(0f)

                drawRoundRect(
                    color = Emerald500,
                    topLeft = Offset(centerX - barW * 1.5f - gap, topPad + chartH - incH),
                    size = Size(barW, incH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Rose500,
                    topLeft = Offset(centerX - barW * 0.5f, topPad + chartH - outH),
                    size = Size(barW, outH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Indigo500,
                    topLeft = Offset(centerX + barW * 0.5f + gap, topPad + chartH - savH),
                    size = Size(barW, savH),
                    cornerRadius = radius
                )

                axisPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    row.shortLabel,
                    centerX,
                    size.height - 6.dp.toPx(),
                    axisPaint
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(color = Emerald500, label = "Pemasukan")
            Spacer(modifier = Modifier.width(14.dp))
            ChartLegendItem(color = Rose500, label = "Pengeluaran")
            Spacer(modifier = Modifier.width(14.dp))
            ChartLegendItem(color = Indigo500, label = "Tabungan")
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ZoneProgressBar(
    row: BudgetRow,
    modifier: Modifier = Modifier
) {
    val g = row.ratio.coerceIn(0.0, 0.85)
    val y = (row.ratio - 0.85).coerceIn(0.0, 0.15)
    val r = (row.ratio - 1.0).coerceAtLeast(0.0)
    val maxScale = max(1.2, row.ratio)

    val gFrac = (g / maxScale).toFloat()
    val yFrac = (y / maxScale).toFloat()
    val rFrac = (r / maxScale).toFloat()

    val isOver = row.ratio > 1.0 && row.name != FinanceConstants.CATEGORY_SAVINGS

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = FinanceFormat.formatPct(row.ratio),
                style = TabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = if (isOver) Rose600 else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                if (gFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(gFrac)
                            .height(12.dp)
                            .background(Emerald500)
                    )
                }
                if (yFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(yFrac)
                            .height(12.dp)
                            .background(Amber400)
                    )
                }
                if (rFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(rFrac)
                            .height(12.dp)
                            .background(Rose500)
                    )
                }
                val rem = (1f - gFrac - yFrac - rFrac).coerceAtLeast(0f)
                if (rem > 0f) {
                    Spacer(modifier = Modifier.weight(rem))
                }
            }
        }
    }
}
