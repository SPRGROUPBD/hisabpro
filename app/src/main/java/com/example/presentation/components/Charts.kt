package com.example.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.AppCurrency
import com.example.core.util.MoneyUtils
import com.example.domain.model.CategorySlice
import com.example.domain.model.MonthlyChartPoint
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyChartPoint>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(points) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessLow))
    }
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.incomePoisha, it.expensePoisha) }?.coerceAtLeast(100L) ?: 100L
    }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = IncomeGreen, label = strings.income)
            LegendDot(color = ExpenseRed, label = strings.expense)
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceIn(8.dp.toPx(), 24.dp.toPx())
            val gap = 4.dp.toPx()
            val chartH = size.height - 10.dp.toPx()

            // Horizontal guide lines
            repeat(4) { idx ->
                val y = chartH * (idx / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }

            points.forEachIndexed { i, pt ->
                val centerX = slotW * i + slotW / 2f
                val incH = ((pt.incomePoisha.toFloat() / maxVal) * chartH * anim.value).coerceAtLeast(0f)
                val expH = ((pt.expensePoisha.toFloat() / maxVal) * chartH * anim.value).coerceAtLeast(0f)

                if (incH > 0f) {
                    drawRoundRect(
                        color = IncomeGreen,
                        topLeft = Offset(centerX - barW - gap / 2f, chartH - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = ExpenseRed,
                        topLeft = Offset(centerX + gap / 2f, chartH - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Text(
                    text = strings.monthNamesShort.getOrElse(pt.month - 1) { "" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    currency: AppCurrency,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessVeryLow))
    }
    val totalPoisha = remember(slices) { slices.sumOf { it.amountPoisha } }
    val bgTrack = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
            Canvas(modifier = Modifier.size(136.dp)) {
                val strokeW = 20.dp.toPx()
                drawArc(
                    color = bgTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeW)
                )
                var startAngle = -90f
                slices.forEachIndexed { idx, slice ->
                    val sweep = (slice.percentage * 360f * anim.value)
                    val color = ChartPalette[idx % ChartPalette.size]
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                    )
                    startAngle += slice.percentage * 360f
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.expense,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = MoneyUtils.formatPoisha(totalPoisha, currency, strings.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.take(5).forEachIndexed { idx, slice ->
                val color = ChartPalette[idx % ChartPalette.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.categoryName(slice.categoryId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = MoneyUtils.formatPercent(slice.percentage, strings.language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TrendLineChart(
    labels: List<String>,
    values: List<Long>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessLow))
    }
    val maxVal = remember(values) { values.maxOrNull()?.coerceAtLeast(100L) ?: 100L }
    val minVal = remember(values) { values.minOrNull()?.coerceAtMost(0L) ?: 0L }
    val range = (maxVal - minVal).coerceAtLeast(100L)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val chartH = size.height - padTop - padBottom
            val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width

            repeat(3) { idx ->
                val y = padTop + chartH * (idx / 2f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }

            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = if (values.size > 1) idx * stepX else size.width / 2f
                val normalized = (v - minVal).toFloat() / range.toFloat()
                val y = padTop + chartH * (1f - normalized * anim.value)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, padTop + chartH)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
            }
            if (values.size > 1) {
                fillPath.lineTo((values.size - 1) * stepX, padTop + chartH)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun WalletBalanceBarChart(
    items: List<Triple<String, Long, Color>>,
    currency: AppCurrency,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val maxAbs = remember(items) { items.maxOfOrNull { kotlin.math.abs(it.second) }?.coerceAtLeast(100L) ?: 100L }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (name, balance, color) ->
            val fraction = (kotlin.math.abs(balance).toFloat() / maxAbs.toFloat()).coerceIn(0f, 1f)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        text = MoneyUtils.formatPoisha(balance, currency, strings.language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (balance < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = if (balance == 0L) 0.02f else fraction.coerceAtLeast(0.04f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (balance < 0L) ExpenseRed else color)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
