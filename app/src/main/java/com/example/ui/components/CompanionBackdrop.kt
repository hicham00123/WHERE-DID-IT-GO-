package com.example.ui.components

import android.graphics.Canvas as NC
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as NativePath
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.*

enum class CompanionBackdropStyle(val label: String) {
    CLASSIC("Classic"), CHRISTMAS("Christmas"), FIRE("Fire realm"), SAKURA("Sakura"),
    GALAXY("Galaxy"), OCEAN("Ocean")
}

private class BackdropArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = NativePath()
    private fun color(c: Long) = c.toInt()
    private fun fill(c: Long) { paint.shader = null; paint.style = Paint.Style.FILL; paint.color = color(c) }
    private fun hill(canvas: NC, c: Long, y: Float, amplitude: Float, phase: Float) {
        fill(c); path.reset(); path.moveTo(0f,720f); path.lineTo(0f,y)
        for (x in 0..360 step 4) path.lineTo(x.toFloat(), y + sin(x*.016f+phase)*amplitude)
        path.lineTo(360f,720f); path.close(); canvas.drawPath(path,paint)
    }
    private fun tree(canvas: NC, x: Float, y: Float, s: Float) {
        fill(0xff173d43); path.reset(); path.moveTo(x,y-50*s)
        path.lineTo(x-17*s,y-20*s); path.lineTo(x-10*s,y-20*s); path.lineTo(x-25*s,y); path.lineTo(x+25*s,y)
        path.lineTo(x+10*s,y-20*s); path.lineTo(x+17*s,y-20*s); path.close(); canvas.drawPath(path,paint)
        fill(0xffd8edf1); path.reset(); path.moveTo(x,y-50*s); path.lineTo(x-9*s,y-34*s)
        path.lineTo(x+1*s,y-38*s); path.lineTo(x+10*s,y-33*s); path.close(); canvas.drawPath(path,paint)
        for (i in 0..3) { fill(listOf(0xffffc76cL,0xfffc8197L,0xff85dcd0L)[i%3]); canvas.drawCircle(x+sin(i*2.3f)*12*s,y-(10+i*8)*s,2.4f*s,paint) }
    }
    fun draw(canvas: NC, w: Float, h: Float, theme: CompanionBackdropStyle, subtle: Boolean, light: Boolean) {
        val colors = when (theme) {
            CompanionBackdropStyle.CLASSIC -> 0xff30305bL to 0xff141829L
            CompanionBackdropStyle.CHRISTMAS -> 0xff172b55L to 0xff37666cL
            CompanionBackdropStyle.FIRE -> 0xff251b38L to 0xffa53d2dL
            CompanionBackdropStyle.SAKURA -> 0xff493560L to 0xffdc859dL
            CompanionBackdropStyle.GALAXY -> 0xff11142dL to 0xff543b86L
            CompanionBackdropStyle.OCEAN -> 0xff102b4cL to 0xff168a9aL
        }
        canvas.save(); canvas.scale(w/360f,h/720f)
        paint.style = Paint.Style.FILL; paint.color = -1
        paint.shader = LinearGradient(0f,0f,360f,720f,color(colors.first),color(colors.second),Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,360f,720f,paint); paint.shader = null
        when (theme) {
            CompanionBackdropStyle.CHRISTMAS -> {
                fill(0xffe5edcc); canvas.drawCircle(280f,110f,34f,paint)
                hill(canvas,0xff34556a,410f,42f,1f); hill(canvas,0xff60848e,490f,32f,2f)
                for (i in 0..7) tree(canvas, i*55f-15f, 510f+sin(i*2f)*20, .7f+(i%3)*.24f)
                hill(canvas,0xffa9c5d1,565f,30f,1f); hill(canvas,0xffe0eaf1,636f,25f,2f)
                fill(0xffeafaff); for (i in 0..89) canvas.drawCircle((i*73%359).toFloat(),(i*137%690).toFloat(),1f+(i%3)*.6f,paint)
            }
            CompanionBackdropStyle.FIRE -> {
                paint.shader = RadialGradient(180f,480f,260f,0xffffa849.toInt(),0x00ff562a,Shader.TileMode.CLAMP)
                canvas.drawRect(0f,0f,360f,720f,paint); paint.shader = null
                hill(canvas,0xff692a32,480f,55f,1f); hill(canvas,0xff361e2d,570f,40f,2f)
                for (i in 0..65) { fill(if (i%3==0) 0xffffc45c else 0xfff36b43); val x=(i*73%360).toFloat(); val y=(i*113%700).toFloat(); canvas.drawCircle(x,y,1f+(i%3)*.6f,paint) }
            }
            CompanionBackdropStyle.SAKURA -> {
                fill(0xffffd7c9); canvas.drawCircle(265f,120f,39f,paint)
                hill(canvas,0xff795879,390f,50f,1f); hill(canvas,0xffa36783,520f,35f,2f)
                for (i in 0..90) { fill(if (i%2==0) 0xffffb7d1 else 0xfff3d3df); val x=(i*83%360).toFloat(); val y=(i*127%720).toFloat(); canvas.drawOval(x,y,x+5,y+3,paint) }
            }
            CompanionBackdropStyle.GALAXY, CompanionBackdropStyle.CLASSIC -> {
                if (theme == CompanionBackdropStyle.GALAXY) {
                    fill(0xffb2a3e9); canvas.drawCircle(278f,120f,36f,paint)
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f; paint.color = color(0xffe2c3ef)
                    canvas.save(); canvas.rotate(-18f,278f,120f); canvas.drawOval(225f,110f,331f,132f,paint); canvas.restore()
                }
                for (i in 0..105) { fill(if (i%3==0) 0xffdfbaff else 0xffc9ddff); canvas.drawCircle((i*79%360).toFloat(),(i*139%720).toFloat(),.7f+(i%3)*.5f,paint) }
                hill(canvas,0xff29264e,610f,35f,2f)
            }
            CompanionBackdropStyle.OCEAN -> {
                fill(0xffb7eff1); canvas.drawCircle(275f,105f,32f,paint)
                hill(canvas,0xff176b85,390f,25f,1f); hill(canvas,0xff135673,485f,32f,2f); hill(canvas,0xff123c60,605f,38f,3f)
                fill(0xff78d8d8); for (i in 0..50) canvas.drawCircle((i*71%360).toFloat(),(i*131%680).toFloat(),1f+(i%3)*.4f,paint)
            }
        }
        if (subtle) { fill(if (light) 0xeef8f7fc else 0xd5121522); canvas.drawRect(0f,0f,360f,720f,paint) }
        canvas.restore()
    }
}

@Composable
fun CompanionBackdrop(theme: CompanionBackdropStyle, modifier: Modifier = Modifier, subtle: Boolean = false, light: Boolean = false) {
    val art = remember { BackdropArt() }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) { drawIntoCanvas { art.draw(it.nativeCanvas,size.width,size.height,theme,subtle,light) } }
        if (theme != CompanionBackdropStyle.CLASSIC) AnimatedWeather(theme, subtle, light)
    }
}

@Composable
private fun AnimatedWeather(theme: CompanionBackdropStyle, subtle: Boolean, light: Boolean) {
    var seconds by remember(theme) { mutableFloatStateOf(0f) }
    LaunchedEffect(theme) {
        var start = 0L
        var last = 0L
        while (true) withFrameMillis { now ->
            if (start == 0L) { start = now; last = now }
            if (now - last >= 50L) { seconds = ((now - start) % 120000L) / 1000f; last = now }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = seconds
        val strength = if (!subtle) 1f else if (light) .30f else .48f
        val w = size.width; val h = size.height
        when (theme) {
            CompanionBackdropStyle.CHRISTMAS, CompanionBackdropStyle.SAKURA -> {
                val snow = theme == CompanionBackdropStyle.CHRISTMAS
                for (i in 0 until 55) {
                    val p = ((i * .6180339f + t * (.045f + (i % 5) * .009f)) % 1f)
                    val x = ((i * .754877f * w + sin(t*1.4f+i)*w*.035f) % w + w) % w
                    val y = p*h
                    val r = w*(.0018f+(i%4)*.0009f)
                    if (snow) drawCircle(Color(0xffedfaff).copy(alpha = strength*(.35f+(i%4)*.15f)), r, Offset(x,y))
                    else {
                        val petal = Path().apply {
                            moveTo(x-r*2,y); quadraticTo(x,y-r*2,x+r*2,y)
                            quadraticTo(x,y+r*2,x-r*2,y); close()
                        }
                        drawPath(petal, Color(0xffffb4d3).copy(alpha = strength*.8f))
                    }
                }
            }
            CompanionBackdropStyle.FIRE -> {
                for (layer in 0..2) {
                    val wave = Path().apply {
                        moveTo(0f,h*(.76f+layer*.08f))
                        for (i in 0..40) {
                            val x = w*i/40f
                            lineTo(x, h*(.76f+layer*.08f) + sin(i*.36f+t*1.7f+layer)*h*.017f)
                        }
                    }
                    drawPath(wave, Color(0xffff6c28).copy(alpha = strength*(.64f-layer*.12f)), style = Stroke(w*(.009f-layer*.002f)))
                    drawPath(wave, Color(0xffffd96e).copy(alpha = strength*.65f), style = Stroke(w*.002f))
                }
                for (i in 0 until 38) {
                    val p = (i*.618f+t*(.07f+(i%4)*.012f))%1f
                    val x = ((i*.731f*w+sin(t*2+i)*w*.025f)%w+w)%w
                    drawCircle(Color(0xffffb343).copy(alpha = strength*(1-p)), w*(.002f+(i%3)*.0015f), Offset(x,h*(1-p)))
                }
            }
            CompanionBackdropStyle.GALAXY, CompanionBackdropStyle.OCEAN -> {
                for (i in 0 until 24) {
                    val x = (i*.618f%1f)*w; val y = (i*.414f%1f)*h
                    val a = strength*(.35f+.30f*sin(t*2+i))
                    drawCircle(Color(0xffaeeaff).copy(alpha = a), w*(.002f+(i%3)*.001f), Offset(x,y))
                }
            }
            CompanionBackdropStyle.CLASSIC -> Unit
        }
    }
}
