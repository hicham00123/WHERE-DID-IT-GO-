package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.ui.MonthlySpendPoint
import kotlin.math.max
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import com.example.ui.theme.CategoryIcons

@Composable
fun MonthStrip(months: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    val selectedIndex = months.indexOf(selected).coerceAtLeast(0)
    val scroll = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 4).coerceAtLeast(0))
    LaunchedEffect(selectedIndex) { scroll.animateScrollToItem((selectedIndex - 4).coerceAtLeast(0)) }
    LazyRow(
        state = scroll,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        items(months) { month ->
            Box(
                Modifier.clip(CircleShape)
                    .background(if (month == selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(month) }.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    DateUtils.formatMonthFull(month),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (month == selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (month == selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun HeroAmount(amount: Double, currency: String, modifier: Modifier = Modifier) {
    val parts = CurrencyFormatter.formatParts(amount, currency)
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = buildAnnotatedString {
            append(parts.primaryPart)
            withStyle(SpanStyle(color = secondaryColor)) { append(parts.fractionPart) }
            withStyle(SpanStyle(fontSize = 18.sp)) { append(parts.suffixPart) }
        },
        modifier = modifier,
        style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun BalanceTrendChart(points: List<MonthlySpendPoint>, balances: List<Double>, selected: Long) {
    if (points.isEmpty() || balances.size != points.size) return
    val line = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val selectedIndex = points.indexOfFirst { it.monthStartEpochDay == selected }
    val expenseMarker = points.indices.maxByOrNull { points[it].spent }
    val incomeMarker = points.indices.maxByOrNull { points[it].income }
    val expenseColor = Color(0xFFFF806D)
    val incomeColor = Color(0xFF4FD1C5)
    val low = balances.minOrNull() ?: 0.0
    val range = max(1.0, (balances.maxOrNull() ?: 0.0) - low)
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(88.dp)) {
            val step = size.width / max(1, points.lastIndex)
            val coords = balances.mapIndexed { index, value ->
                Offset(index * step, size.height * (.88f - .72f * ((value - low) / range).toFloat()))
            }
            listOf(expenseMarker to expenseColor, incomeMarker to incomeColor).forEach { (index, color) ->
                if (index != null) drawLine(color.copy(alpha = .65f), Offset(index * step, 0f),
                    Offset(index * step, size.height), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
            }
            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val before = coords[(i - 1).coerceAtLeast(0)]
                    val a = coords[i]
                    val b = coords[i + 1]
                    val after = coords[(i + 2).coerceAtMost(coords.lastIndex)]
                    cubicTo(a.x + (b.x - before.x) / 6f, a.y + (b.y - before.y) / 6f,
                        b.x - (after.x - a.x) / 6f, b.y - (after.y - a.y) / 6f, b.x, b.y)
                }
            }
            drawPath(path, line, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
        }
        Row(Modifier.fillMaxWidth()) {
            points.forEachIndexed { index, point ->
                Text(point.monthLabel, Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (index == selectedIndex) line else muted, maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.Center) {
            Text("┈ Max expense", Modifier.padding(end = 14.dp), color = expenseColor,
                style = MaterialTheme.typography.labelSmall)
            Text("┈ Max income", color = incomeColor, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun FinanceGlyph(key: String, label: String, modifier: Modifier = Modifier) {
    val name = label.lowercase()
    when {
        name.contains("sber") || name.contains("barclays") -> BankMark(label, modifier)
        else -> {
            val tint = when (key) {
                "salary", "cash", "groceries", "savings" -> Color(0xFF55CBA5)
                "food", "coffee", "gift" -> Color(0xFFF2A47F)
                "transport", "travel", "bank", "vault", "tech" -> Color(0xFF78B8F5)
                "shopping", "entertainment", "freelance" -> Color(0xFFC19AF5)
                "health", "fitness" -> Color(0xFFF18EA5)
                "bills", "home", "education" -> Color(0xFFEDBE70)
                else -> Color(0xFF9DA9D4)
            }
            Box(modifier, contentAlignment = Alignment.Center) {
                val visibleTint = if (MaterialTheme.colorScheme.background.luminance() > .5f)
                    lerp(tint, Color.Black, .38f) else tint
                FinanceIcon(key, label, Modifier.fillMaxSize(.48f), visibleTint)
            }
        }
    }
}

@Composable
fun FinanceIcon(key: String, label: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface) {
    val emoji = remember(key) { CategoryIcons.emojiFor(key) }
    if (emoji != null) {
        Text(emoji, modifier = modifier, textAlign = TextAlign.Center, color = tint,
            style = MaterialTheme.typography.titleLarge, maxLines = 1)
    } else {
        Icon(CategoryIcons.iconFor(key), contentDescription = label, tint = tint, modifier = modifier)
    }
}
