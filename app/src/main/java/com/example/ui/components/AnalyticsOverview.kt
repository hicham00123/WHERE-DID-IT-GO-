package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.MonthlySpendPoint
import com.example.ui.CategoryShare
import com.example.ui.theme.CategoryIcons
import com.example.util.CurrencyFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class TrendMetric(val label: String) {
    BALANCE("Balance"), INCOME("Income"), EXPENSES("Expenses")
}

@Composable
fun AnalyticsOverview(
    points: List<MonthlySpendPoint>,
    balances: List<Double>,
    selectedMonth: Long,
    currency: String,
    onSelectMonth: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var metric by remember { mutableStateOf(TrendMetric.BALANCE) }
    val colors = MaterialTheme.colorScheme
    val accent = when (metric) {
        TrendMetric.BALANCE -> colors.primary
        TrendMetric.INCOME -> Color(0xFF269F83)
        TrendMetric.EXPENSES -> Color(0xFFE78661)
    }
    val values = remember(points, balances, metric) {
        points.mapIndexed { index, point ->
            when (metric) {
                TrendMetric.BALANCE -> balances.getOrNull(index) ?: 0.0
                TrendMetric.INCOME -> point.income
                TrendMetric.EXPENSES -> point.spent
            }
        }
    }
    val selected = points.indexOfFirst { it.monthStartEpochDay == selectedMonth }
    val value = values.getOrNull(selected) ?: 0.0
    val previous = values.getOrNull(selected - 1)
    val change = previous?.let { value - it }
    val percent = if (previous != null && abs(previous) > .005 && change != null) {
        change / abs(previous) * 100
    } else null
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(metric, values) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    val selectedPosition by animateFloatAsState(
        targetValue = if (points.size > 1 && selected >= 0) selected.toFloat() / points.lastIndex else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing), label = "Selected month"
    )

    CalmCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceVariant).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                TrendMetric.values().forEach { option ->
                    val active = metric == option
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.primaryContainer else Color.Transparent)
                            .clickable { metric = option },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(option.label, color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${metric.label} · ${points.getOrNull(selected)?.monthLabel ?: "Selected month"}",
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Text(CurrencyFormatter.format(value, currency), color = colors.onSurface,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (change != null) {
                    val direction = if (change > 0) "↑" else if (change < 0) "↓" else "→"
                    val comparison = if (percent != null) "${"%.1f".format(java.util.Locale.US, abs(percent))}%"
                        else CurrencyFormatter.format(abs(change), currency)
                    Text("$direction $comparison vs previous month", color = accent,
                        style = MaterialTheme.typography.labelMedium)
                } else {
                    Text("No earlier month to compare", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            if (values.isNotEmpty()) {
                val rawLow = if (metric == TrendMetric.BALANCE) values.minOrNull() ?: 0.0 else 0.0
                val rawHigh = max(rawLow, values.maxOrNull() ?: 0.0)
                val padding = max(1.0, (rawHigh - rawLow) * .12)
                val low = if (metric == TrendMetric.BALANCE) rawLow - padding else minOf(0.0, values.minOrNull() ?: 0.0)
                val high = rawHigh + padding
                val span = max(1.0, high - low)
                fun axisLabel(v: Double): String = (if (v < 0) "−" else "") + CurrencyFormatter.formatCompact(abs(v), currency)
                Row(Modifier.fillMaxWidth().height(160.dp)) {
                    Column(Modifier.width(65.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                        listOf(high, (high + low) / 2, low).forEach { tick ->
                            Text(axisLabel(tick), Modifier.fillMaxWidth().padding(end = 6.dp),
                                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Canvas(Modifier.fillMaxSize()
                        .semantics { contentDescription = "${metric.label} trend by month. Tap a point to select a month." }
                        .pointerInput(points, onSelectMonth) {
                            detectTapGestures { tap ->
                                val index = if (points.size == 1) 0 else
                                    ((tap.x / size.width.coerceAtLeast(1)) * points.lastIndex).roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                onSelectMonth(points[index].monthStartEpochDay)
                            }
                        }) {
                        val inset = 6.dp.toPx()
                        val chartHeight = (size.height - inset * 2).coerceAtLeast(1f)
                        val width = (size.width - inset * 2).coerceAtLeast(1f)
                        for (i in 0..2) {
                            val y = inset + chartHeight * i / 2f
                            drawLine(colors.outline.copy(alpha = .35f), Offset(inset, y), Offset(size.width - inset, y), 1.dp.toPx())
                        }
                        val coords = values.mapIndexed { i, v ->
                            Offset(inset + width * i / max(1, values.lastIndex),
                                inset + chartHeight * (1f - ((v - low) / span).toFloat().coerceIn(0f, 1f)))
                        }
                        val path = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val a = coords[i - 1]
                                val b = coords[i]
                                val mid = (a.x + b.x) / 2
                                cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                            }
                        }
                        clipRect(right = inset + width * reveal.value) {
                            if (coords.size > 1) {
                                val area = Path().apply {
                                    addPath(path)
                                    lineTo(coords.last().x, size.height - inset)
                                    lineTo(coords.first().x, size.height - inset)
                                    close()
                                }
                                drawPath(area, Brush.verticalGradient(listOf(accent.copy(alpha = .27f), accent.copy(alpha = .02f))))
                                drawPath(path, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                            val x = inset + width * selectedPosition
                            drawLine(accent.copy(alpha = .55f), Offset(x, inset), Offset(x, size.height - inset),
                                1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                            coords.getOrNull(selected)?.let { point ->
                                drawCircle(colors.surface, 7.dp.toPx(), point)
                                drawCircle(accent, 4.5.dp.toPx(), point)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 65.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val indices = listOf(0, points.lastIndex / 3, points.lastIndex * 2 / 3, points.lastIndex).distinct()
                    indices.forEach { index ->
                        Text(points[index].monthLabel, color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("Tap the chart to explore a month", color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall)
            } else {
                Text("Your trend will appear when monthly data is available.", color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun CashFlowSummary(income: Double, expenses: Double, currency: String) {
    val finance = com.example.ui.theme.LocalFinanceColors.current
    val colors = MaterialTheme.colorScheme
    val largest = max(income, expenses).coerceAtLeast(1.0)
    val net = income - expenses
    CalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Text("Monthly cash flow", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            FlowBar("Income", income, currency, finance.income, (income / largest).toFloat())
            FlowBar("Expenses", expenses, currency, finance.overspend, (expenses / largest).toFloat())
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outline.copy(alpha = .3f)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Net cash flow", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Text(CurrencyFormatter.format(net, currency), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = if (net >= 0) finance.income else finance.overspend,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun FlowBar(label: String, amount: Double, currency: String, color: Color, ratio: Float) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(if (visible) ratio.coerceIn(0f, 1f) else 0f,
        tween(450, easing = FastOutSlowInEasing), label = "Cash flow bar")
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(CurrencyFormatter.format(amount, currency), color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = .65f), color))))
        }
    }
}

@Composable
fun CategorySpendingRow(share: CategoryShare, currency: String, onClick: () -> Unit) {
    val color = CategoryIcons.colorFor(share.category.colorHex)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(
        if (visible) (share.percentage / 100f).coerceIn(0f, 1f) else 0f,
        tween(420, easing = FastOutSlowInEasing), label = "Category share"
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
        .padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = .16f)),
                contentAlignment = Alignment.Center) {
                FinanceGlyph(share.category.iconKey, share.category.name, Modifier.size(30.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(share.category.name, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${share.percentage.roundToInt()}% of expenses", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(CurrencyFormatter.format(share.amount, currency), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
        }
    }
}
