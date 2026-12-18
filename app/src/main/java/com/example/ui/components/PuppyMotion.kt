package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class PuppyMotionFrame(val x: Float = 0f, val y: Float = 0f, val rotation: Float = 0f, val scale: Float = 1f)

fun PuppyStyle.motionFrame(progress: Float): PuppyMotionFrame {
    val p = progress.coerceIn(0f, 1f)
    fun wave(cycles: Float) = sin(PI * cycles * p).toFloat()
    val envelope = wave(1f)
    return when (this) {
        PuppyStyle.HONEY -> PuppyMotionFrame(y = -abs(wave(3f)) * 22, rotation = wave(6f) * 5)
        PuppyStyle.COCOA -> PuppyMotionFrame(y = -envelope * 15, rotation = -envelope * 9)
        PuppyStyle.SNOW -> PuppyMotionFrame(y = -envelope * 27, rotation = wave(4f) * 3, scale = 1 + envelope * .05f)
        PuppyStyle.CHARCOAL -> PuppyMotionFrame(x = wave(6f) * 8 * envelope, y = -envelope * 8, rotation = 12 * envelope)
        PuppyStyle.CARAMEL -> PuppyMotionFrame(y = -abs(wave(4f)) * 26, scale = 1 + abs(wave(4f)) * .08f)
        PuppyStyle.ROSE -> PuppyMotionFrame(x = wave(4f) * 10 * envelope, y = -envelope * 11, rotation = wave(4f) * 12)
        PuppyStyle.LAVENDER -> PuppyMotionFrame(y = -envelope * 18, rotation = 360 * p, scale = 1 + envelope * .08f)
        PuppyStyle.SKY -> PuppyMotionFrame(y = -envelope * 13, rotation = wave(2f) * 22)
        PuppyStyle.MINT -> PuppyMotionFrame(x = wave(4f) * 6 * envelope, y = -abs(wave(5f)) * 18, rotation = wave(5f) * 5)
        PuppyStyle.PEACH -> PuppyMotionFrame(x = wave(4f) * 9 * envelope, y = -abs(wave(3f)) * 14, rotation = wave(6f) * 11)
    }
}

@Composable
fun PuppyMotionPreview(style: PuppyStyle) {
    val transition = rememberInfiniteTransition(label = "Puppy preview")
    val progress by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "Puppy motion")
    val density = LocalDensity.current
    Box(Modifier.size(150.dp, 110.dp), contentAlignment = Alignment.Center) {
        PuppyMascot(Modifier.size(106.dp, 90.dp).graphicsLayer {
            val frame = style.motionFrame(progress)
            translationX = with(density) { frame.x.dp.toPx() }
            translationY = with(density) { frame.y.dp.toPx() }
            rotationZ = frame.rotation
            scaleX = frame.scale
            scaleY = frame.scale
        }, style = style)
    }
}
