package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val outline = Color(0xFF68432F)
private val fur = Color(0xFFE5A45D)
private val cream = Color(0xFFFFE6BC)
private val darkFur = Color(0xFFAA6339)
private val ink = Color(0xFF33251F)
private val pink = Color(0xFFF29491)
private val collar = Color(0xFF54C8B1)

private fun shapePath(block: Path.() -> Unit) = Path().apply(block)

private fun DrawScope.filled(path: Path, color: Color, edge: Boolean = true) {
    drawPath(path, color)
    if (edge) drawPath(path, outline, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
}

private fun DrawScope.oval(color: Color, x: Float, y: Float, w: Float, h: Float) {
    drawOval(color, Offset(x, y), Size(w, h))
}

private fun DrawScope.star(x: Float, y: Float, r: Float, color: Color) {
    val p = shapePath {
        moveTo(x, y-r); quadraticTo(x+1.5f, y-1.5f, x+r, y)
        quadraticTo(x+1.5f, y+1.5f, x, y+r); quadraticTo(x-1.5f, y+1.5f, x-r, y)
        quadraticTo(x-1.5f, y-1.5f, x, y-r); close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawPuppyCostume(style: PuppyStyle, wave: Float) {
    val accent = style.collar
    val gold = Color(0xFFFFD678)
    when (style) {
        PuppyStyle.HONEY -> {
            rotate(wave * 5f, Offset(119f, 31f)) {
                star(119f, 29f, 11f, gold)
                drawCircle(Color.White, 2f, Offset(118f, 27f))
            }
        }
        PuppyStyle.COCOA -> {
            drawCircle(gold, 10f, Offset(91f, 25f))
            drawCircle(style.dark, 8f, Offset(95f, 22f))
            star(107f, 22f, 4f, accent)
        }
        PuppyStyle.SNOW -> {
            for ((x, y, r) in listOf(Triple(76f, 29f, 7f), Triple(85f, 23f, 9f), Triple(96f, 26f, 8f), Triple(105f, 30f, 6f)))
                drawCircle(style.cream, r, Offset(x, y))
            star(108f, 19f, 4f, accent)
        }
        PuppyStyle.CHARCOAL -> {
            filled(shapePath {
                moveTo(45f, 40f); quadraticTo(90f, 27f, 135f, 40f)
                lineTo(134f, 48f); quadraticTo(90f, 37f, 46f, 48f); close()
            }, accent)
            filled(shapePath { moveTo(130f, 43f); lineTo(156f, 33f + wave * 2); lineTo(145f, 46f); close() }, accent)
            drawCircle(style.dark, 3f, Offset(90f, 38f))
        }
        PuppyStyle.CARAMEL -> {
            filled(shapePath {
                moveTo(90f, 33f); cubicTo(76f, 27f, 83f, 19f, 88f, 13f)
                quadraticTo(88f, 23f, 95f, 20f); quadraticTo(106f, 29f, 90f, 33f); close()
            }, accent)
            star(91f, 26f, 4f, gold)
        }
        PuppyStyle.ROSE -> {
            val c = Offset(112f, 29f)
            for (i in 0..4) {
                val a = i * 2 * PI / 5 + wave * .06
                drawCircle(accent, 4.5f, Offset(c.x + cos(a).toFloat() * 6, c.y + sin(a).toFloat() * 6))
            }
            drawCircle(gold, 3.5f, c)
        }
        PuppyStyle.LAVENDER -> {
            filled(shapePath {
                moveTo(73f, 31f); quadraticTo(82f, 18f, 90f, 5f)
                quadraticTo(96f, 20f, 109f, 31f); quadraticTo(90f, 36f, 73f, 31f); close()
            }, style.dark)
            star(91f, 22f, 6f, gold)
        }
        PuppyStyle.SKY -> {
            for (x in listOf(72f, 105f)) {
                drawCircle(style.dark, 10f, Offset(x, 33f))
                drawCircle(accent, 7.5f, Offset(x, 33f))
                drawLine(Color.White.copy(alpha = .8f), Offset(x - 4, 31f), Offset(x + 1, 28f), 2f, StrokeCap.Round)
            }
            drawLine(style.dark, Offset(81f, 33f), Offset(96f, 33f), 3f, StrokeCap.Round)
        }
        PuppyStyle.MINT -> {
            filled(shapePath {
                moveTo(90f, 33f); quadraticTo(73f, 29f, 73f, 17f)
                quadraticTo(88f, 16f, 90f, 33f); close()
            }, accent)
            filled(shapePath {
                moveTo(90f, 33f); quadraticTo(90f, 18f, 105f, 16f)
                quadraticTo(107f, 29f, 90f, 33f); close()
            }, style.dark)
        }
        PuppyStyle.PEACH -> {
            filled(shapePath {
                moveTo(103f, 31f); quadraticTo(89f, 16f, 83f, 21f)
                quadraticTo(82f, 33f, 102f, 34f); close()
            }, accent)
            filled(shapePath {
                moveTo(104f, 31f); quadraticTo(116f, 17f, 123f, 21f)
                quadraticTo(125f, 33f, 105f, 34f); close()
            }, accent)
            drawCircle(gold, 4f, Offset(104f, 32f))
        }
    }
}

@Composable
fun PuppyMascot(modifier: Modifier = Modifier, interactive: Boolean = false,
                style: PuppyStyle = PuppyStyle.HONEY, animated: Boolean = true) {
    val fur = style.fur
    val cream = style.cream
    val darkFur = style.dark
    val collar = style.collar
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var start = 0L
        var last = 0L
        while (true) {
            withFrameMillis { frame ->
                if (start == 0L) { start = frame; last = frame }
                if (frame - last >= 32L) {
                    phase = ((frame - start) % 2400L) / 2400f * (2 * PI).toFloat()
                    last = frame
                }
            }
        }
    }
    var playing by remember { mutableStateOf(false) }
    val excitement by animateFloatAsState(if (playing) 1f else 0f, tween(220), label = "puppy play")
    LaunchedEffect(playing) { if (playing) { delay(1500); playing = false } }
    val touch = if (interactive) Modifier.clickable { playing = true }
        .semantics { contentDescription = "Play with the assistant puppy" } else Modifier
    Canvas(modifier.then(touch)) {
        val factor = min(size.width / 180f, size.height / 160f)
        translate((size.width - 180f * factor) / 2f, (size.height - 160f * factor) / 2f) {
            scale(factor, factor, pivot = Offset.Zero) {
                val wave = sin(phase)
                val bounce = (1f - cos(phase * 2f)) * (1.6f + 2.6f * excitement)
                oval(Color(0x334A332B), 42f, 143f, 100f, 10f)
                translate(0f, -bounce) {
                    rotate(sin(phase * 4f) * (13f + 15f * excitement), pivot = Offset(126f, 116f)) {
                        filled(shapePath {
                            moveTo(122f, 119f); cubicTo(143f, 122f, 153f, 106f, 150f, 98f)
                            cubicTo(146f, 92f, 141f, 103f, 137f, 106f)
                            quadraticTo(130f, 112f, 121f, 110f); close()
                        }, fur)
                        oval(cream, 143f, 98f, 6f, 9f)
                    }
                    filled(shapePath {
                        moveTo(53f, 135f); cubicTo(48f, 109f, 61f, 89f, 88f, 88f)
                        cubicTo(117f, 87f, 134f, 107f, 129f, 135f)
                        quadraticTo(92f, 151f, 53f, 135f); close()
                    }, fur)
                    oval(cream, 70f, 103f, 43f, 37f)
                    // Collar and brass tag
                    filled(shapePath {
                        moveTo(58f, 100f); quadraticTo(91f, 111f, 121f, 100f)
                        lineTo(119f, 108f); quadraticTo(88f, 118f, 60f, 108f); close()
                    }, collar)
                    drawCircle(Color(0xFFF5C75E), 5.5f, Offset(91f, 112f))
                    drawCircle(outline, 5.5f, Offset(91f, 112f), style = Stroke(1.2f))
                    rotate(wave * 2f, pivot = Offset(89f, 91f)) {
                        rotate(-wave * 5f - excitement * 8f, pivot = Offset(52f, 48f)) {
                            filled(shapePath {
                                moveTo(59f, 38f); cubicTo(43f, 26f, 29f, 37f, 24f, 56f)
                                cubicTo(17f, 77f, 22f, 91f, 34f, 94f)
                                cubicTo(45f, 98f, 52f, 80f, 57f, 65f); close()
                            }, darkFur)
                            oval(fur, 26f, 46f, 15f, 34f)
                        }
                        rotate(wave * 5f + excitement * 8f, pivot = Offset(123f, 48f)) {
                            filled(shapePath {
                                moveTo(119f, 38f); cubicTo(135f, 26f, 150f, 39f, 155f, 57f)
                                cubicTo(162f, 80f, 155f, 94f, 145f, 95f)
                                cubicTo(134f, 95f, 127f, 78f, 121f, 64f); close()
                            }, darkFur)
                            oval(fur, 138f, 45f, 14f, 34f)
                        }
                        val head = shapePath {
                            moveTo(42f, 65f); cubicTo(40f, 40f, 60f, 26f, 88f, 26f)
                            cubicTo(117f, 25f, 137f, 41f, 136f, 65f)
                            cubicTo(141f, 88f, 123f, 104f, 90f, 105f)
                            cubicTo(60f, 105f, 41f, 91f, 42f, 65f); close()
                        }
                        drawPath(head, Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(fur, cream, .35f), fur), 27f, 105f))
                        drawPath(head, outline, style = Stroke(1.8f))
                        // Cream blaze down the forehead
                        filled(shapePath {
                            moveTo(84f, 29f); quadraticTo(88f, 43f, 77f, 61f)
                            quadraticTo(70f, 76f, 58f, 81f); quadraticTo(89f, 99f, 121f, 81f)
                            quadraticTo(105f, 70f, 100f, 54f); quadraticTo(94f, 39f, 94f, 29f)
                            quadraticTo(90f, 26f, 84f, 29f); close()
                        }, cream, false)
                        val blink = (1f - abs(phase - 3.4f) / .16f).coerceIn(0f, 1f)
                        val eyeH = (13f * (1f - blink)).coerceAtLeast(1.7f)
                        for (x in listOf(60f, 105f)) {
                            oval(ink, x, 57f + (13f-eyeH)/2f, 12f, eyeH)
                            if (blink < .5f) {
                                oval(collar, x+2f, 65f, 8f, 4f)
                                drawCircle(Color.White, 2.5f, Offset(x+3.5f, 60f))
                                drawCircle(Color.White, 1f, Offset(x+9f, 63f))
                            }
                        }
                        oval(pink.copy(alpha = .75f), 48f, 72f, 13f, 6f)
                        oval(pink.copy(alpha = .75f), 117f, 72f, 13f, 6f)
                        oval(cream, 68f, 70f, 23f, 20f)
                        oval(cream, 88f, 70f, 23f, 20f)
                        filled(shapePath {
                            moveTo(82f, 71f); quadraticTo(89f, 67f, 97f, 71f)
                            quadraticTo(97f, 75f, 90f, 79f); quadraticTo(83f, 76f, 82f, 71f); close()
                        }, ink, false)
                        oval(Color(0xFF8D6657), 85f, 70f, 5f, 2f)
                        filled(shapePath {
                            moveTo(85f, 86f); quadraticTo(90f, 89f, 96f, 85f)
                            quadraticTo(96f, 96f, 90f, 96f); quadraticTo(85f, 94f, 85f, 86f); close()
                        }, pink, false)
                        val smile = shapePath {
                            moveTo(90f, 78f); lineTo(90f, 82f); quadraticTo(85f, 88f, 80f, 83f)
                            moveTo(90f, 82f); quadraticTo(95f, 88f, 100f, 82f)
                        }
                        drawPath(smile, outline, style = Stroke(1.7f, cap = StrokeCap.Round))
                        drawPuppyCostume(style, wave)
                    }
                    // Front paws
                    for (x in listOf(58f, 103f)) {
                        filled(shapePath {
                            moveTo(x, 126f); quadraticTo(x+12f, 119f, x+22f, 127f)
                            quadraticTo(x+26f, 141f, x+13f, 143f)
                            quadraticTo(x-2f, 145f, x, 126f); close()
                        }, cream)
                        for (toe in listOf(8f, 15f)) {
                            drawLine(outline.copy(alpha = .65f), Offset(x+toe, 137f), Offset(x+toe-1f, 141f),
                                1.1f, StrokeCap.Round)
                        }
                    }
                }
                star(17f, 39f + wave * 2f, 4f, Color(0xFFF5C75E).copy(alpha = .8f))
                star(163f, 38f - wave * 2f, 5f, collar.copy(alpha = .9f))
            }
        }
    }
}
