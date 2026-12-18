package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
internal fun BankMark(name: String, modifier: Modifier = Modifier) {
    val isSber = name.contains("sber", ignoreCase = true)
    Canvas(modifier.semantics { contentDescription = name }) {
        val side = size.minDimension
        withTransform({
            translate((size.width - side) / 2f, (size.height - side) / 2f)
            scale(side / 100f, side / 100f, Offset.Zero)
        }) {
            if (isSber) {
                drawCircle(
                    Brush.linearGradient(listOf(Color(0xFFA2D82B), Color(0xFF00A99B)), Offset(0f, 75f), Offset(100f, 20f)),
                    50f, Offset(50f, 50f)
                )
                drawArc(Color.White, 12f, 294f, false, Offset(23f, 22f),
                    androidx.compose.ui.geometry.Size(55f, 55f), style = Stroke(8f, cap = StrokeCap.Round))
                val check = Path().apply {
                    moveTo(36f, 47f); lineTo(48f, 59f); lineTo(77f, 34f)
                }
                drawPath(check, Color.White, style = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                drawCircle(Color(0xFF003B65), 50f, Offset(50f, 50f))
                val eagle = Path().apply {
                    moveTo(48f, 20f); lineTo(59f, 25f); lineTo(62f, 32f)
                    lineTo(76f, 25f); lineTo(82f, 35f); lineTo(78f, 52f)
                    lineTo(67f, 63f); lineTo(62f, 60f); lineTo(66f, 75f)
                    lineTo(54f, 81f); lineTo(48f, 70f); lineTo(39f, 76f)
                    lineTo(36f, 66f); lineTo(25f, 61f); lineTo(19f, 48f)
                    lineTo(20f, 33f); lineTo(29f, 26f); lineTo(36f, 38f)
                    lineTo(45f, 42f); lineTo(41f, 32f); lineTo(45f, 26f)
                    close()
                }
                drawPath(eagle, Color(0xFF00A9E0))
                val wing = Path().apply {
                    moveTo(58f, 39f); quadraticTo(69f, 44f, 64f, 57f)
                    lineTo(55f, 65f); lineTo(59f, 51f); close()
                }
                drawPath(wing, Color(0xFF0075A9))
            }
        }
    }
}
