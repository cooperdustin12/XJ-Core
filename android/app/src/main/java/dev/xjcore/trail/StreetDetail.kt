package dev.xjcore.trail

import android.graphics.*
import java.io.DataInputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.*

object StreetDetail {
    const val MIN = .65
    const val BLOCK = 3.0
    fun read(input: InputStream): List<Shape> =
        DataInputStream(GZIPInputStream(input.buffered()).buffered()).use { data ->
            require(data.readInt() == 0x584a5331)
            val rows = ArrayList<Shape>()
            while (true) {
                val kind = data.readUnsignedByte()
                if (kind == 255) break
                require(kind in 30..36 && rows.size < 100000)
                val y = data.readInt()
                val x = data.readInt()
                val len = data.readUnsignedByte()
                require(len <= 96 && y in 36900000..40900000 && x in -82900000..-77400000)
                val text = ByteArray(len).also { data.readFully(it) }.toString(Charsets.UTF_8)
                if (kind == 36) require(text.toInt() in 0..359)
                rows.add(Shape(kind, text, intArrayOf(y,x)))
            }
            require(data.read() == -1)
            rows
        }

    // Clip a segment against the available label rectangle, including both-offscreen endpoints.
    fun anchor(ax: Float, ay: Float, bx: Float, by: Float, width: Float, height: Float, pad: Float): Pair<Float,Float>? {
        var lo = 0f
        var hi = 1f
        fun clip(a: Float, d: Float, min: Float, max: Float): Boolean {
            if (max < min) return false
            if (d == 0f) return a in min..max
            val t = (min-a)/d
            val u = (max-a)/d
            lo = maxOf(lo,minOf(t,u))
            hi = minOf(hi,maxOf(t,u))
            return hi >= lo
        }
        if (!clip(ax,bx-ax,pad,width-pad) || !clip(ay,by-ay,16f,height-28f)) return null
        val t = (lo+hi)/2
        return ax+(bx-ax)*t to ay+(by-ay)*t
    }

    fun draw(c:Canvas, points:List<Shape>, zoom:Double, w:Float,h:Float,
             x:(Int)->Float,y:(Int)->Float, taken:MutableList<RectF>) {
        if (zoom < MIN || points.isEmpty()) return
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign=Paint.Align.CENTER
            typeface=Typeface.DEFAULT_BOLD
            textSize=11f
            strokeJoin=Paint.Join.ROUND
        }
        val arrow=Path().apply {
            moveTo(0f,-8f);lineTo(5f,0f);lineTo(1.6f,0f);lineTo(1.6f,7f)
            lineTo(-1.6f,7f);lineTo(-1.6f,0f);lineTo(-5f,0f);close()
        }
        var count=0
        for (point in points) {
            if (count>=140) break
            val kind=point.kind
            if (zoom < when(kind){30->1.65;32,33,34->1.25;else->MIN}) continue
            val px=x(point.minX);val py=y(point.minY)
            if (px !in 0f..w || py !in 12f..h-30) continue
            val half=if(kind==30) pen.measureText(point.label)/2+3 else 9f
            if (px<half || px>w-half || taken.any{it.intersects(px-half,py-9,px+half,py+9)}) continue
            taken.add(RectF(px-half,py-9,px+half,py+9))
            count++
            pen.style=Paint.Style.FILL
            pen.color=0xff091621.toInt()
            when(kind){
                30->{
                    pen.style=Paint.Style.STROKE;pen.strokeWidth=3f
                    c.drawText(point.label,px,py+4,pen)
                    pen.style=Paint.Style.FILL;pen.color=0xfff0d7ac.toInt()
                    c.drawText(point.label,px,py+4,pen)
                }
                36->{
                    c.save();c.rotate(point.label.toFloat(),px,py);c.translate(px,py)
                    pen.style=Paint.Style.STROKE;pen.strokeWidth=2.5f;c.drawPath(arrow,pen)
                    pen.style=Paint.Style.FILL;pen.color=Color.WHITE;c.drawPath(arrow,pen);c.restore()
                }
                31->{ // A fixed signal icon, never an indication of signal phase.
                    c.drawRoundRect(px-4,py-9,px+4,py+9,3f,3f,pen)
                    pen.color=0xffffbd63.toInt()
                    for(offset in -5..5 step 5)c.drawCircle(px,py+offset,1.8f,pen)
                }
                32->{
                    c.drawRect(px-7,py-5,px+7,py+5,pen)
                    pen.color=Color.WHITE
                    for(offset in -5..4 step 3)c.drawRect(px+offset,py-4,px+offset+2,py+4,pen)
                }
                33->{
                    c.drawCircle(px,py,6f,pen);pen.color=0xfffa877a.toInt()
                    c.drawCircle(px,py,4.5f,pen)
                }
                34->{
                    c.drawRect(px-5,py-6,px+5,py+6,pen)
                    pen.color=0xff7ce4c8.toInt();pen.strokeWidth=2f
                    c.drawLine(px-3,py+4,px-3,py-4,pen);c.drawLine(px-3,py-4,px+3,py-4,pen)
                    c.drawLine(px+3,py-4,px+3,py+4,pen)
                }
                35->{
                    pen.color=0xff91dafe.toInt()
                    c.drawRoundRect(px-7,py-7,px+7,py+7,3f,3f,pen)
                    pen.color=0xff081522.toInt();c.drawText("B",px,py+4,pen)
                }
            }
        }
    }
}
