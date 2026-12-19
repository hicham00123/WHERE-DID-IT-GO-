package com.example.ui.components

import android.graphics.Canvas as NativeCanvas
import android.graphics.Color as NativeColor
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.*

private data class V(val x: Float, val y: Float, val z: Float) {
    operator fun plus(b: V) = V(x + b.x, y + b.y, z + b.z)
    operator fun minus(b: V) = V(x - b.x, y - b.y, z - b.z)
    operator fun times(n: Float) = V(x * n, y * n, z * n)
    fun cross(b: V) = V(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x)
    fun unit(): V { val length = sqrt(x*x + y*y + z*z).coerceAtLeast(.0001f); return this * (1f / length) }
    fun rotate(ax: Float, ay: Float, az: Float): V {
        val y1 = y*cos(ax) - z*sin(ax); val z1 = y*sin(ax) + z*cos(ax)
        val x2 = x*cos(ay) + z1*sin(ay); val z2 = -x*sin(ay) + z1*cos(ay)
        return V(x2*cos(az) - y1*sin(az), x2*sin(az) + y1*cos(az), z2)
    }
}

private class Rotation(ax: Float, ay: Float, az: Float) {
    private val x = V(1f,0f,0f).rotate(ax,ay,az)
    private val y = V(0f,1f,0f).rotate(ax,ay,az)
    private val z = V(0f,0f,1f).rotate(ax,ay,az)
    fun apply(v: V) = x*v.x + y*v.y + z*v.z
}

private data class Mesh(val vertices: List<V>, val faces: List<IntArray>)
private object Shapes {
    val sphere: Mesh = run {
        val vertices = mutableListOf<V>(); val faces = mutableListOf<IntArray>()
        val lat = 8; val lon = 12
        for (i in 0..lat) for (j in 0 until lon) {
            val a = PI * i / lat; val b = 2 * PI * j / lon
            vertices += V((sin(a)*cos(b)).toFloat(), cos(a).toFloat(), (sin(a)*sin(b)).toFloat())
        }
        for (i in 0 until lat) for (j in 0 until lon) {
            val a = i*lon+j; val b = i*lon+(j+1)%lon; val c = (i+1)*lon+j; val d = (i+1)*lon+(j+1)%lon
            if (i > 0) faces += intArrayOf(a,b,c)
            if (i < lat-1) faces += intArrayOf(b,d,c)
        }
        Mesh(vertices, faces)
    }
    val cone: Mesh = run {
        val v = mutableListOf<V>(); val f = mutableListOf<IntArray>()
        for (i in 0 until 12) { val a = 2 * PI * i / 12; v += V(cos(a).toFloat(), -1f, sin(a).toFloat()) }
        v += V(0f,1f,0f); v += V(0f,-1f,0f)
        for (i in 0 until 12) { val j = (i+1)%12; f += intArrayOf(i,12,j); f += intArrayOf(i,j,13) }
        Mesh(v,f)
    }
    val cube: Mesh = run {
        val v = listOf(V(-1f,-1f,-1f), V(1f,-1f,-1f), V(1f,1f,-1f), V(-1f,1f,-1f),
            V(-1f,-1f,1f), V(1f,-1f,1f), V(1f,1f,1f), V(-1f,1f,1f))
        val quads = listOf(intArrayOf(0,3,2,1), intArrayOf(4,5,6,7), intArrayOf(0,4,7,3),
            intArrayOf(1,2,6,5), intArrayOf(3,7,6,2), intArrayOf(0,1,5,4))
        Mesh(v, quads.flatMap { listOf(intArrayOf(it[0],it[1],it[2]), intArrayOf(it[0],it[2],it[3])) })
    }
}

private enum class Motion { STILL, LEFT_WING, RIGHT_WING, TAIL, FLAME, SPARK }
private data class Part(val mesh: Mesh, val color: Int, val pos: V, val scale: V,
                        val rotation: V = V(0f,0f,0f), val motion: Motion = Motion.STILL,
                        val seed: Float = 0f, val glow: Boolean = false) {
    val matrix = Rotation(rotation.x, rotation.y, rotation.z)
}
private data class Face(val depth: Float, val x1: Float, val y1: Float, val x2: Float, val y2: Float,
                        val x3: Float, val y3: Float, val color: Int)

class CompanionModel(species: CompanionSpecies, style: PuppyStyle) {
    private val parts = buildList {
        val fur = style.fur.toArgbCompat(); val cream = style.cream.toArgbCompat()
        val dark = style.dark.toArgbCompat(); val accent = style.collar.toArgbCompat()
        val ink = 0xff262338.toInt(); val white = 0xfffff4df.toInt(); val gold = 0xffffc65c.toInt()
        fun addPart(mesh: Mesh, color: Int, x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float,
                    rx: Float = 0f, ry: Float = 0f, rz: Float = 0f, motion: Motion = Motion.STILL,
                    seed: Float = 0f, glow: Boolean = false) {
            add(Part(mesh, color, V(x,y,z), V(sx,sy,sz), V(rx,ry,rz), motion, seed, glow))
        }
        fun ball(c: Int, x: Float, y: Float, z: Float, a: Float, b: Float, d: Float,
                 rz: Float = 0f, motion: Motion = Motion.STILL) = addPart(Shapes.sphere,c,x,y,z,a,b,d,rz=rz,motion=motion)
        fun cone(c: Int, x: Float, y: Float, z: Float, a: Float, b: Float, d: Float,
                 rx: Float = 0f, rz: Float = 0f, motion: Motion = Motion.STILL) =
            addPart(Shapes.cone,c,x,y,z,a,b,d,rx=rx,rz=rz,motion=motion)
        fun wings(dragon: Boolean) {
            for (side in listOf(-1f,1f)) {
                val m = if (side < 0) Motion.LEFT_WING else Motion.RIGHT_WING
                ball(dark, side*.67f, .02f, -.19f, .44f, if (dragon) .30f else .22f, .13f, side*.35f, m)
                for (i in 0..2) ball(if (dragon) accent else cream, side*(.63f+i*.14f),
                    -.03f-i*.08f, -.16f, .25f, .095f, .10f, side*(.25f+i*.18f), m)
            }
        }
        when (species) {
            CompanionSpecies.BIRD, CompanionSpecies.PENGUIN -> {
                val penguin = species == CompanionSpecies.PENGUIN
                ball(if (penguin) dark else fur, 0f,-.08f,0f,.52f,.70f,.43f)
                ball(cream,0f,-.22f,.30f,.34f,.43f,.19f)
                wings(false)
                for (s in listOf(-1f,1f)) ball(gold,s*.23f,-.68f,.17f,.20f,.10f,.24f)
                cone(gold,0f,.05f,.56f,.15f,.22f,.15f,rx=PI.toFloat()/2)
                if (!penguin) for (i in -1..1) cone(accent,i*.13f,.60f,-.02f,.09f,.23f,.09f,rz=-i*.28f)
            }
            CompanionSpecies.DRAGON -> {
                ball(fur,0f,-.30f,0f,.42f,.43f,.38f)
                ball(cream,0f,-.34f,.29f,.25f,.33f,.14f)
                wings(true)
                ball(fur,.48f,-.39f,-.20f,.38f,.15f,.17f,.5f,Motion.TAIL)
                cone(accent,.72f,-.22f,-.19f,.13f,.24f,.13f,rz=-.7f,motion=Motion.TAIL)
                ball(fur,0f,.27f,.16f,.52f,.44f,.43f)
                for (s in listOf(-1f,1f)) cone(gold,s*.32f,.64f,.06f,.12f,.25f,.12f,rz=-s*.35f)
                ball(cream,0f,.06f,.49f,.36f,.20f,.27f)
                for (s in listOf(-1f,1f)) ball(fur,s*.25f,-.65f,.15f,.16f,.13f,.22f)
            }
            CompanionSpecies.ROBOT -> {
                addPart(Shapes.cube,dark,0f,-.35f,0f,.38f,.36f,.30f)
                addPart(Shapes.cube,fur,0f,.25f,.08f,.51f,.39f,.37f)
                addPart(Shapes.cube,ink,0f,.25f,.45f,.39f,.26f,.06f)
                for (s in listOf(-1f,1f)) {
                    ball(accent,s*.48f,-.29f,0f,.17f,.28f,.18f)
                    addPart(Shapes.cube,accent,s*.21f,-.70f,.10f,.17f,.12f,.24f)
                }
                cone(gold,0f,.72f,0f,.07f,.20f,.07f)
            }
            else -> {
                ball(fur,0f,-.34f,0f,.40f,.39f,.33f)
                ball(cream,0f,-.35f,.26f,.25f,.29f,.13f)
                ball(fur,.43f,-.35f,-.18f,.27f,.14f,.15f,.35f,Motion.TAIL)
                for (s in listOf(-1f,1f)) ball(cream,s*.24f,-.65f,.20f,.18f,.15f,.24f)
                when (species) {
                    CompanionSpecies.CAT, CompanionSpecies.FOX -> for (s in listOf(-1f,1f)) {
                        cone(fur,s*.37f,.61f,.03f,.19f,.32f,.18f,rz=-s*.25f)
                        cone(accent,s*.38f,.63f,.15f,.09f,.19f,.08f,rz=-s*.25f)
                    }
                    CompanionSpecies.RABBIT -> for (s in listOf(-1f,1f)) {
                        ball(fur,s*.21f,.72f,0f,.15f,.45f,.15f,-s*.17f)
                        ball(accent,s*.21f,.76f,.11f,.07f,.29f,.06f,-s*.17f)
                    }
                    CompanionSpecies.BEAR, CompanionSpecies.PANDA -> for (s in listOf(-1f,1f)) {
                        ball(if (species == CompanionSpecies.PANDA) ink else dark,s*.40f,.53f,.02f,.22f,.22f,.18f)
                    }
                    else -> for (s in listOf(-1f,1f)) {
                        ball(dark,s*.50f,.22f,.01f,.19f,.40f,.18f,-s*.20f)
                        ball(fur,s*.51f,.19f,.13f,.12f,.28f,.10f,-s*.20f)
                    }
                }
                ball(fur,0f,.23f,.14f,.53f,.46f,.40f)
                ball(cream,0f,.04f,.43f,.30f,.19f,.19f)
                ball(ink,0f,.10f,.60f,.105f,.065f,.07f)
                ball(accent,0f,-.17f,.13f,.38f,.065f,.27f)
                ball(gold,0f,-.20f,.40f,.065f,.07f,.045f)
            }
        }
        val eyeY = if (species == CompanionSpecies.BIRD || species == CompanionSpecies.PENGUIN) .22f else .29f
        val eyeZ = when (species) { CompanionSpecies.ROBOT -> .52f; CompanionSpecies.DRAGON -> .53f
            CompanionSpecies.BIRD, CompanionSpecies.PENGUIN -> .39f; else -> .49f }
        for (s in listOf(-1f,1f)) {
            if (species == CompanionSpecies.PANDA) ball(ink,s*.21f,eyeY,eyeZ-.025f,.16f,.19f,.07f)
            ball(ink,s*.21f,eyeY,eyeZ,.115f,.16f,.075f)
            ball(accent,s*.21f,eyeY-.065f,eyeZ+.058f,.071f,.065f,.032f)
            ball(white,s*.21f-.035f,eyeY+.066f,eyeZ+.069f,.035f,.037f,.025f)
        }
        // A small accessory identifies each of the ten costumes.
        when (style) {
            PuppyStyle.HONEY -> cone(gold,.20f,.63f,.15f,.075f,.14f,.075f)
            PuppyStyle.COCOA -> { ball(gold,0f,.60f,.24f,.12f,.12f,.045f); ball(dark,.035f,.63f,.27f,.09f,.09f,.04f) }
            PuppyStyle.SNOW -> for (i in -1..1) ball(white,i*.10f,.61f,.18f,.12f,.10f,.08f)
            PuppyStyle.CHARCOAL -> ball(accent,0f,.50f,.42f,.46f,.06f,.08f)
            PuppyStyle.CARAMEL -> cone(accent,0f,.65f,.18f,.10f,.16f,.10f)
            PuppyStyle.ROSE -> for (i in 0..4) { val a = 2*PI*i/5; ball(accent,.22f+cos(a).toFloat()*.08f,.58f+sin(a).toFloat()*.08f,.22f,.055f,.055f,.05f) }
            PuppyStyle.LAVENDER -> cone(dark,0f,.67f,.12f,.17f,.24f,.17f)
            PuppyStyle.SKY -> for (s in listOf(-1f,1f)) ball(accent,s*.20f,.50f,.43f,.16f,.11f,.07f)
            PuppyStyle.MINT -> for (s in listOf(-1f,1f)) ball(accent,s*.09f,.62f,.13f,.07f,.17f,.06f,-s*.6f)
            PuppyStyle.PEACH -> for (s in listOf(-1f,1f)) ball(accent,s*.14f,.59f,.22f,.15f,.09f,.08f,s*.4f)
        }
    }

    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
    private val faces = ArrayList<Face>(4096)

    fun draw(canvas: NativeCanvas, width: Float, height: Float, time: Float, powered: Boolean, power: CompanionPower) {
        faces.clear()
        val scale = min(width,height) * .36f
        val yaw = sin(time*1.1f)*.17f + .18f
        val pitch = cos(time*1.5f)*.045f
        val bob = sin(time*2.2f)*.035f
        val camera = Rotation(pitch,yaw,0f)
        for (part in parts) {
            val flap = sin(time * if (powered) 12f else 5f) * if (powered) .72f else .43f
            val wingAngle = when (part.motion) { Motion.LEFT_WING -> -flap; Motion.RIGHT_WING -> flap; else -> 0f }
            val tailAngle = if (part.motion == Motion.TAIL) sin(time*4f)*.30f else 0f
            val pivot = when (part.motion) { Motion.LEFT_WING -> V(-.34f,0f,0f); Motion.RIGHT_WING -> V(.34f,0f,0f); else -> part.pos }
            val articulated = Rotation(0f,0f,wingAngle+tailAngle)
            val pos = articulated.apply(part.pos-pivot)+pivot
            val world = part.mesh.vertices.map { v ->
                val local = part.matrix.apply(V(v.x*part.scale.x,v.y*part.scale.y,v.z*part.scale.z))
                camera.apply(articulated.apply(local)+pos)+V(0f,bob,0f)
            }
            for (f in part.mesh.faces) {
                val a = world[f[0]]; val b = world[f[1]]; val c = world[f[2]]
                val normal = (b-a).cross(c-a).unit()
                if (normal.z <= .015f) continue
                val light = (normal.x*-.38f + normal.y*.65f + normal.z*.66f).coerceIn(0f,1f)
                val shade = if (part.glow) 1f else when { light > .78f -> 1.12f; light > .38f -> .92f; else -> .70f }
                val color = shade(part.color, shade)
                fun px(v: V) = width*.5f + v.x*scale*(4f/(4f-v.z))
                fun py(v: V) = height*.51f - v.y*scale*(4f/(4f-v.z))
                faces += Face((a.z+b.z+c.z)/3f,px(a),py(a),px(b),py(b),px(c),py(c),color)
            }
        }
        faces.sortBy { it.depth }
        for (f in faces) {
            path.reset(); path.moveTo(f.x1,f.y1); path.lineTo(f.x2,f.y2); path.lineTo(f.x3,f.y3); path.close()
            paint.color = f.color; paint.style = Paint.Style.FILL_AND_STROKE; paint.strokeWidth = .65f
            canvas.drawPath(path,paint)
        }
        if (powered && power != CompanionPower.NONE) drawEnergy(canvas,width,height,time,power)
    }

    private fun drawEnergy(canvas: NativeCanvas, w: Float, h: Float, t: Float, power: CompanionPower) {
        val colors = when (power) {
            CompanionPower.FIRE -> intArrayOf(0xffff5b24.toInt(),0xffffc64d.toInt(),0xffffed9e.toInt())
            CompanionPower.LIGHTNING -> intArrayOf(0xff75b9ff.toInt(),0xffe3f6ff.toInt(),0xffb18aff.toInt())
            CompanionPower.STAR -> intArrayOf(0xffffd268.toInt(),0xfffff1a8.toInt(),0xfff6a4e2.toInt())
            CompanionPower.SUPER_SAIYAN -> intArrayOf(0xffffc928.toInt(),0xfffff3a5.toInt(),0xffff8c24.toInt())
            CompanionPower.ULTRA_INSTINCT -> intArrayOf(0xffb7ccff.toInt(),0xfff3f7ff.toInt(),0xffa995ff.toInt())
            else -> intArrayOf(0xff71efff.toInt(),0xffd9e8ff.toInt(),0xffac96ff.toInt())
        }
        paint.style = Paint.Style.STROKE; paint.strokeWidth = w*.012f
        paint.color = colors[0]; paint.alpha = 140
        val cy = h*.52f; val radius = min(w,h)*(.37f + sin(t*4f)*.015f)
        canvas.drawOval(w*.5f-radius,cy-radius*.27f,w*.5f+radius,cy+radius*.27f,paint)
        paint.style = Paint.Style.FILL
        if (power == CompanionPower.FIRE) {
            val x = w*.53f; val y = h*.49f
            val reach = w*(.36f + sin(t*15f)*.025f)
            for (layer in 0..2) {
                val r = h*(.09f - layer*.024f)
                val end = x + reach*(1f-layer*.18f)
                paint.color = colors[layer]; paint.alpha = 235
                path.reset(); path.moveTo(x,y)
                path.cubicTo(x+w*.12f,y-r, end-w*.06f,y-r*1.4f, end,y-r*.3f)
                path.quadTo(end-w*.07f,y-r*.12f,end+w*.02f,y+r*.45f)
                path.cubicTo(end-w*.09f,y+r, x+w*.09f,y+r, x,y)
                path.close(); canvas.drawPath(path,paint)
            }
        }
        for (i in 0 until 24) {
            val p = ((t*.34f+i*.618f)%1f+1f)%1f
            val a = i*2.399f+t*.8f
            val x = w*.5f + cos(a)*w*(.23f+.18f*p)
            val y = h*(.83f-.68f*p)
            paint.color = colors[i%colors.size]; paint.alpha = (220*(1-p)).toInt().coerceIn(0,255)
            val r = w*(.008f+.012f*(1-p))
            if (power == CompanionPower.FIRE) {
                path.reset(); path.moveTo(x,y-r*2.5f); path.quadTo(x+r*2,y,x,y+r*1.5f)
                path.quadTo(x-r*2,y,x,y-r*2.5f); path.close(); canvas.drawPath(path,paint)
            } else canvas.drawCircle(x,y,r,paint)
        }
        paint.alpha = 255
    }

    private fun shade(color: Int, n: Float) = NativeColor.rgb((NativeColor.red(color)*n).toInt().coerceIn(0,255),
        (NativeColor.green(color)*n).toInt().coerceIn(0,255), (NativeColor.blue(color)*n).toInt().coerceIn(0,255))
}

private fun androidx.compose.ui.graphics.Color.toArgbCompat(): Int =
    (alpha*255).toInt().coerceIn(0,255) shl 24 or ((red*255).toInt().coerceIn(0,255) shl 16) or
        ((green*255).toInt().coerceIn(0,255) shl 8) or (blue*255).toInt().coerceIn(0,255)
