package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MonthlySpendPoint
import com.example.util.AssistantLanguage
import com.example.util.FinanceUiText

@Composable
fun BalanceOverviewCard(
    balance: Double,
    income: Double,
    expenses: Double,
    trend: List<MonthlySpendPoint>,
    currency: String,
    language: AssistantLanguage = AssistantLanguage.ENGLISH,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    val white = Color.White
    Box(
        modifier.clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF6555E8), Color(0xFF3C3AAE), Color(0xFF292D83))))
            .border(1.dp, white.copy(alpha = .12f), shape)
            .clickable(onClick = onOpenAnalytics)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * .94f, size.height * .04f)
            for (i in 0..4) {
                drawCircle(white.copy(alpha = .07f), (54 + i * 24).dp.toPx(), center,
                    style = Stroke(1.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(FinanceUiText.label("Total balance", language), Modifier.weight(1f), color = white.copy(alpha = .82f),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Box(Modifier.size(32.dp).clip(CircleShape).background(white.copy(alpha = .14f)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.NorthEast, "Open analytics", Modifier.size(17.dp), tint = white)
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(FinanceUiText.money(balance, currency, language), Modifier.weight(1f),
                    color = white, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, letterSpacing = (-1).sp)
                Spacer(Modifier.width(8.dp))
                NetFlowSparkline(trend, Modifier.width(78.dp).height(34.dp))
            }
            Text(FinanceUiText.label("Across all accounts", language), color = white.copy(alpha = .72f), fontSize = 11.sp)
            Spacer(Modifier.height(15.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(white.copy(alpha = .18f)))
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FlowStat(FinanceUiText.label("Income", language), FinanceUiText.money(income, currency, language), true, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(35.dp).background(white.copy(alpha = .18f)))
                Spacer(Modifier.width(14.dp))
                FlowStat(FinanceUiText.label("Expenses", language), FinanceUiText.money(expenses, currency, language), false, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FlowStat(label: String, amount: String, incoming: Boolean, modifier: Modifier) {
    val accent = if (incoming) Color(0xFF91F0CD) else Color(0xFFFFB9A9)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = .17f)),
            contentAlignment = Alignment.Center) {
            Icon(if (incoming) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = Color.White.copy(alpha = .75f), fontSize = 11.sp)
            Text(amount, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NetFlowSparkline(trend: List<MonthlySpendPoint>, modifier: Modifier) {
    val values = remember(trend) { trend.map { it.income - it.spent } }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
    Canvas(modifier.semantics { contentDescription = "Monthly net cash flow trend" }) {
        if (values.size < 2) return@Canvas
        val low = values.minOrNull() ?: 0.0
        val range = ((values.maxOrNull() ?: 0.0) - low).coerceAtLeast(1.0)
        val points = values.mapIndexed { i, value ->
            Offset(size.width * i / values.lastIndex, size.height * (.88f - .72f * ((value - low) / range).toFloat()))
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val a = points[i - 1]
                val b = points[i]
                val mid = (a.x + b.x) / 2
                cubicTo(mid, a.y, mid, b.y, b.x, b.y)
            }
        }
        clipRect(right = size.width * reveal.value) {
            drawPath(line, Color(0xFFB9F5E3), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
