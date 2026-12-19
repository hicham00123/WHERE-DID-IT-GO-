package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.math.*

private data class Sprite(
    val resource: Int,
    val leftEye: Offset,
    val rightEye: Offset,
    val poweredResource: Int? = null,
    val ultraInstinctResource: Int? = null
)
private val customArtSpecies = setOf(CompanionSpecies.SAIYAN, CompanionSpecies.SORCERER, CompanionSpecies.HOODED_BOT,
    CompanionSpecies.MONEY_CRAB, CompanionSpecies.MONEY_PIG, CompanionSpecies.USER)

private fun sprite(species: CompanionSpecies): Sprite {
    fun s(
        id: Int, x: Float, y: Float, right: Float,
        poweredResource: Int? = null, ultraInstinctResource: Int? = null
    ) = Sprite(id, Offset(x,y), Offset(right,y), poweredResource, ultraInstinctResource)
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
        CompanionSpecies.SAIYAN -> s(
            R.drawable.companion_saiyan, 0f, 0f, 0f,
            poweredResource = R.drawable.companion_saiyan_powered,
            ultraInstinctResource = R.drawable.companion_saiyan_ultra_instinct
        )
        CompanionSpecies.SORCERER -> s(R.drawable.companion_sorcerer, 0f, 0f, 0f)
        CompanionSpecies.HOODED_BOT -> s(R.drawable.companion_hooded_bot, 0f, 0f, 0f)
        CompanionSpecies.MONEY_CRAB -> s(R.drawable.companion_crab, 0f, 0f, 0f)
        CompanionSpecies.MONEY_PIG -> s(R.drawable.companion_pig, 0f, 0f, 0f)
        CompanionSpecies.USER -> s(R.drawable.companion_user, 0f, 0f, 0f)
    }
}

@Composable
fun CompanionAvatar(
    species: CompanionSpecies, style: PuppyStyle, power: CompanionPower,
    modifier: Modifier = Modifier, powered: Boolean = false, animated: Boolean = true,
    mood: CompanionMood = CompanionMood.IDLE
) {
    val art = remember(species) { sprite(species) }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) { time = 0f; return@LaunchedEffect }
        var start = 0L
        var last = 0L
        while (true) withFrameMillis { now ->
            if (start == 0L) { start = now; last = now }
            if (now - last >= 50L) { time = ((now - start) % 60000L) / 1000f; last = now }
        }
    }
    val effect = power.forSpecies(species)
    val transformation by animateFloatAsState(
        targetValue = if (species == CompanionSpecies.SAIYAN && effect == CompanionPower.SUPER_SAIYAN && powered) 1f else 0f,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "super_saiyan_transformation"
    )
    val ultraInstinctTransformation by animateFloatAsState(
        targetValue = if (species == CompanionSpecies.SAIYAN && effect == CompanionPower.ULTRA_INSTINCT && powered) 1f else 0f,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "ultra_instinct_transformation"
    )
    Box(modifier.graphicsLayer {
        val t = time
        val flying = species == CompanionSpecies.BIRD || species == CompanionSpecies.DRAGON
        val bounce = if (mood == CompanionMood.HAPPY) abs(sin(t * 9f)) * .035f else 0f
        translationY = -size.height * ((if (flying) .035f else .018f) * (1f + sin(t * if (flying) 6f else 3.5f)) + bounce)
        translationX = if (mood == CompanionMood.ANGRY) sin(t * 28f) * size.width * .035f else 0f
        rotationZ = (sin(t * if (flying) 4f else 2.1f) * (if (flying) 3f else 1.4f)) +
            when (mood) { CompanionMood.HAPPY -> sin(t * 9f) * 3f; CompanionMood.ANGRY -> sin(t * 28f) * 5f; else -> 0f }
        val happyScale = if (mood == CompanionMood.HAPPY) 1f + abs(sin(t * 9f)) * .035f else 1f
        scaleX = happyScale
        scaleY = happyScale
    }) {
        val tint = remember(style, species) {
            if (style == PuppyStyle.HONEY || species in customArtSpecies) null else {
                val base = PuppyStyle.HONEY.fur
                val r = (style.fur.red - base.red) * 255f * .7f
                val g = (style.fur.green - base.green) * 255f * .7f
                val b = (style.fur.blue - base.blue) * 255f * .7f
                ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                    1f,0f,0f,0f,r, 0f,1f,0f,0f,g, 0f,0f,1f,0f,b, 0f,0f,0f,1f,0f
                )))
            }
        }
        Image(painterResource(art.resource), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
            alpha = (1f - transformation - ultraInstinctTransformation).coerceIn(0f, 1f), colorFilter = tint)
        art.poweredResource?.let { poweredResource ->
            Image(painterResource(poweredResource), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                alpha = transformation)
        }
        art.ultraInstinctResource?.let { ultraInstinctResource ->
            Image(painterResource(ultraInstinctResource), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                alpha = ultraInstinctTransformation)
        }
        Canvas(Modifier.fillMaxSize()) {
            val side = min(size.width, size.height)
            val left = (size.width - side) / 2
            val top = (size.height - side) / 2
            val t = time
            fun point(p: Offset) = Offset(left + p.x / 362f * side, top + p.y / 362f * side)
            if (species in customArtSpecies) {
                val torsoY = when (species) {
                    CompanionSpecies.SAIYAN -> .61f
                    CompanionSpecies.SORCERER -> .57f
                    CompanionSpecies.HOODED_BOT -> .63f
                    CompanionSpecies.MONEY_PIG -> .49f
                    CompanionSpecies.MONEY_CRAB -> .55f
                    CompanionSpecies.USER -> .57f
                    else -> .58f
                }
                val cx = left + side * .5f
                val y = top + side * torsoY
                val garmentColor = when (style) {
                    PuppyStyle.HONEY -> Color(0xff416da6)
                    PuppyStyle.COCOA -> Color(0xff485c42)
                    PuppyStyle.SNOW -> Color(0xff8a5e93)
                    PuppyStyle.CHARCOAL -> Color(0xff343744)
                    PuppyStyle.CARAMEL -> Color(0xffbb513f)
                    else -> style.dark
                }
                val outfit = Path().apply {
                    moveTo(cx - side * .115f, y - side * .055f)
                    quadraticTo(cx, y - side * .015f, cx + side * .115f, y - side * .055f)
                    lineTo(cx + side * .135f, y + side * .09f)
                    quadraticTo(cx, y + side * .125f, cx - side * .135f, y + side * .09f)
                    close()
                }
                drawPath(outfit, garmentColor.copy(alpha = .94f))
                drawPath(outfit, Color(0xff282334), style = Stroke(width = side * .008f))
                when (style) {
                    PuppyStyle.HONEY -> {
                        drawRoundRect(style.collar, Offset(cx - side * .055f, y + side * .035f),
                            androidx.compose.ui.geometry.Size(side * .11f, side * .035f), androidx.compose.ui.geometry.CornerRadius(side * .01f))
                    }
                    PuppyStyle.COCOA -> {
                        drawLine(Color(0xffffd678), Offset(cx, y - side * .005f), Offset(cx, y + side * .09f), side * .007f)
                        drawCircle(Color(0xffffd678), side * .009f, Offset(cx, y + side * .02f))
                        drawCircle(Color(0xffffd678), side * .009f, Offset(cx, y + side * .055f))
                    }
                    PuppyStyle.SNOW -> {
                        drawLine(style.cream, Offset(cx - side * .075f, y + side * .01f), Offset(cx + side * .075f, y + side * .01f), side * .012f)
                        drawCircle(Color(0xffffd678), side * .009f, Offset(cx, y + side * .045f))
                    }
                    PuppyStyle.CHARCOAL -> drawLine(style.collar, Offset(cx - side * .08f, y - side * .015f),
                        Offset(cx + side * .075f, y + side * .085f), side * .014f, StrokeCap.Round)
                    PuppyStyle.CARAMEL -> {
                        drawLine(Color(0xffffd678), Offset(cx - side * .07f, y - side * .02f), Offset(cx - side * .065f, y + side * .085f), side * .009f)
                        drawLine(Color(0xffffd678), Offset(cx + side * .07f, y - side * .02f), Offset(cx + side * .065f, y + side * .085f), side * .009f)
                    }
                    else -> Unit
                }
            }
            // A drifting catchlight gives the eyes a gentle, hand-animated shimmer.
            for (eye in listOf(art.leftEye, art.rightEye)) {
                val p = point(eye + Offset(sin(t * 1.8f) * 4f, cos(t * 1.8f) * 2f))
                if (species !in customArtSpecies && species != CompanionSpecies.ROBOT) {
                    drawCircle(Color(0xff30213b).copy(alpha = .52f), side * .010f, p)
                    drawCircle(Color.White.copy(alpha = .72f), side * .005f, p-Offset(side*.006f,side*.007f))
                } else if (species == CompanionSpecies.ROBOT) drawCircle(Color.White.copy(alpha = .5f), side * .005f, p)
            }
            val accent = style.collar
            val phase = t * 2f
            val center = Offset(left + side * .88f, top + side * (.16f + sin(phase) * .012f))
            val radius = side * (.055f + .003f * sin(phase))
            if (style != PuppyStyle.HONEY && species !in customArtSpecies) {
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
            if (mood != CompanionMood.IDLE) {
                val reactionColor = if (mood == CompanionMood.HAPPY) Color(0xffffd253) else Color(0xffff5c5c)
                val reactionCenter = Offset(left + side * .77f, top + side * .22f)
                if (mood == CompanionMood.HAPPY) {
                    for (i in 0..2) {
                        val angle = t * 3f + i * (2f * PI.toFloat() / 3f)
                        val center = reactionCenter + Offset(cos(angle) * side * .09f, sin(angle) * side * .07f)
                        drawCircle(reactionColor.copy(alpha = .8f), side * .025f, center)
                    }
                } else {
                    val anger = Path().apply {
                        moveTo(reactionCenter.x - side * .08f, reactionCenter.y + side * .02f)
                        lineTo(reactionCenter.x - side * .02f, reactionCenter.y - side * .055f)
                        lineTo(reactionCenter.x + side * .025f, reactionCenter.y + side * .025f)
                        lineTo(reactionCenter.x + side * .08f, reactionCenter.y - side * .045f)
                    }
                    drawPath(anger, reactionColor, style = Stroke(side * .018f))
                }
            }
        }
    }
}
