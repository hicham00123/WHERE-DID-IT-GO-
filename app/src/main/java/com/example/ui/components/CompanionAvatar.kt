package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.math.*

private data class Sprite(val resource: Int, val leftEye: Offset, val rightEye: Offset)
private fun sprite(species: CompanionSpecies): Sprite {
    fun s(id: Int, x: Float, y: Float, right: Float) = Sprite(id, Offset(x,y), Offset(right,y))
    return when (species) {
        CompanionSpecies.PUPPY -> s(R.drawable.companion_puppy, 136f, 150f, 235f)
        CompanionSpecies.CAT -> s(R.drawable.companion_cat, 127f, 143f, 230f)
        CompanionSpecies.FOX -> s(R.drawable.companion_fox, 126f, 143f, 229f)
        CompanionSpecies.RABBIT -> s(R.drawable.companion_rabbit, 131f, 185f, 226f)
        CompanionSpecies.BIRD -> s(R.drawable.companion_bird, 127f, 150f, 227f)
        CompanionSpecies.DRAGON -> s(R.drawable.companion_dragon, 136f, 137f, 240f)
        CompanionSpecies.PENGUIN -> s(R.drawable.companion_penguin, 128f, 151f, 230f)
        CompanionSpecies.BEAR -> s(R.drawable.companion_bear, 130f, 148f, 229f)
        CompanionSpecies.PANDA -> s(R.drawable.companion_panda, 127f, 150f, 229f)
        CompanionSpecies.ROBOT -> s(R.drawable.companion_robot, 135f, 151f, 233f)
        CompanionSpecies.MAGICAL -> s(R.drawable.companion_magical, 132f, 146f, 226f)
        CompanionSpecies.KNIGHT -> s(R.drawable.companion_knight, 132f, 148f, 226f)
    }
}

@Composable
fun CompanionAvatar(
    species: CompanionSpecies, style: PuppyStyle, power: CompanionPower,
    modifier: Modifier = Modifier, powered: Boolean = false, animated: Boolean = true
) {
    val art = remember(species) { sprite(species) }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var start = 0L
        var last = 0L
        while (true) withFrameMillis { now ->
            if (start == 0L) { start = now; last = now }
            if (now - last >= 40L) { time = ((now - start) % 60000L) / 1000f; last = now }
        }
    }
    val effect = power.forSpecies(species)
    Box(modifier.graphicsLayer {
        val t = time
        val flying = species == CompanionSpecies.BIRD || species == CompanionSpecies.DRAGON
        translationY = -size.height * (if (flying) .035f else .018f) * (1f + sin(t * if (flying) 6f else 3.5f))
        rotationZ = sin(t * if (flying) 4f else 2.1f) * if (flying) 3f else 1.4f
    }) {
        val tint = remember(style) {
            if (style == PuppyStyle.HONEY) null else {
                val base = PuppyStyle.HONEY.fur
                val r = (style.fur.red - base.red) * 255f * .7f
                val g = (style.fur.green - base.green) * 255f * .7f
                val b = (style.fur.blue - base.blue) * 255f * .7f
                ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                    1f,0f,0f,0f,r, 0f,1f,0f,0f,g, 0f,0f,1f,0f,b, 0f,0f,0f,1f,0f
                )))
            }
        }
        Image(painterResource(art.resource), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = tint)
        Canvas(Modifier.fillMaxSize()) {
            val side = min(size.width, size.height)
            val left = (size.width - side) / 2
            val top = (size.height - side) / 2
            val t = time
            fun point(p: Offset) = Offset(left + p.x / 362f * side, top + p.y / 362f * side)
            // A drifting catchlight gives the eyes a gentle, hand-animated shimmer.
            for (eye in listOf(art.leftEye, art.rightEye)) {
                val p = point(eye + Offset(sin(t * 1.8f) * 4f, cos(t * 1.8f) * 2f))
                if (species != CompanionSpecies.ROBOT) {
                    drawCircle(Color(0xff30213b).copy(alpha = .52f), side * .010f, p)
                    drawCircle(Color.White.copy(alpha = .72f), side * .005f, p-Offset(side*.006f,side*.007f))
                } else drawCircle(Color.White.copy(alpha = .5f), side * .005f, p)
            }
            val accent = style.collar
            val phase = t * 2f
            val center = Offset(left + side * .88f, top + side * (.16f + sin(phase) * .012f))
            val radius = side * (.055f + .003f * sin(phase))
            if (style != PuppyStyle.HONEY) {
                drawCircle(Color(0xff282238), radius*1.35f, center)
                drawCircle(accent, radius*1.18f, center)
                val mark = Color(0xfffff1ce)
                when (style) {
                    PuppyStyle.COCOA -> {
                        drawCircle(mark, radius*.72f, center)
                        drawCircle(accent, radius*.63f, center+Offset(radius*.38f,-radius*.25f))
                    }
                    PuppyStyle.SNOW -> {
                        drawCircle(mark, radius*.48f, center)
                        drawCircle(mark, radius*.35f, center+Offset(-radius*.55f,radius*.17f))
                        drawCircle(mark, radius*.35f, center+Offset(radius*.55f,radius*.17f))
                    }
                    PuppyStyle.ROSE -> {
                        for (i in 0..4) {
                            val a = i*2*PI.toFloat()/5
                            drawCircle(mark, radius*.33f, center+Offset(cos(a)*radius*.49f,sin(a)*radius*.49f))
                        }
                        drawCircle(Color(0xffffbc59),radius*.25f,center)
                    }
                    PuppyStyle.CARAMEL -> {
                        val flame = Path().apply {
                            moveTo(center.x,center.y-radius*.85f)
                            quadraticTo(center.x+radius*1.1f,center.y,center.x,center.y+radius*.72f)
                            quadraticTo(center.x-radius*1.1f,center.y,center.x,center.y-radius*.85f); close()
                        }
                        drawPath(flame, mark)
                    }
                    PuppyStyle.MINT -> {
                        drawOval(mark, center-Offset(radius*.45f,radius*.65f), androidx.compose.ui.geometry.Size(radius*.9f,radius*1.3f))
                        drawLine(accent,center+Offset(0f,radius*.55f),center-Offset(0f,radius*.45f),radius*.16f)
                    }
                    else -> Unit
                }
                val star = Path().apply {
                    moveTo(center.x, center.y-radius); lineTo(center.x+radius*.30f, center.y-radius*.30f)
                    lineTo(center.x+radius, center.y); lineTo(center.x+radius*.30f, center.y+radius*.30f)
                    lineTo(center.x, center.y+radius); lineTo(center.x-radius*.30f, center.y+radius*.30f)
                    lineTo(center.x-radius, center.y); lineTo(center.x-radius*.30f, center.y-radius*.30f); close()
                }
                if (style in setOf(PuppyStyle.CHARCOAL, PuppyStyle.LAVENDER, PuppyStyle.SKY, PuppyStyle.PEACH))
                    drawPath(star, mark)
            }
            if (powered && effect != CompanionPower.NONE) {
                val color = when (effect) {
                    CompanionPower.FIRE -> Color(0xffff8138)
                    CompanionPower.STAR -> Color(0xffffd76b)
                    CompanionPower.AURORA -> Color(0xffa994ff)
                    else -> Color(0xff63cfff)
                }
                val c = Offset(left + side*.5f, top + side*.53f)
                drawCircle(color.copy(alpha = .17f), side*(.43f + sin(t*8f)*.012f), c, style = Stroke(side*.025f))
                for (i in 0..11) {
                    val a = i * PI.toFloat()/6 + t*1.8f
                    val r = side*(.40f + .035f*sin(t*5+i))
                    drawCircle(color.copy(alpha = .75f), side*.008f, c + Offset(cos(a)*r, sin(a)*r))
                }
                if (effect == CompanionPower.KAMEHAMEHA) {
                    val orb = Offset(left+side*.70f, top+side*.67f)
                    val beam = Path().apply {
                        moveTo(orb.x,orb.y-side*.055f); lineTo(left+side*.99f,top+side*.42f)
                        lineTo(left+side*.99f,top+side*.53f); lineTo(orb.x,orb.y+side*.055f); close()
                    }
                    drawPath(beam, Brush.linearGradient(listOf(Color.White, color.copy(alpha = .75f), color.copy(alpha = 0f)),
                        orb, Offset(left+side*.99f,top+side*.46f)))
                    drawCircle(Brush.radialGradient(listOf(Color.White, color, color.copy(alpha=0f)), orb, side*.22f), side*.22f, orb)
                    drawCircle(Color.White, side*.065f, orb)
                }
            }
        }
    }
}
