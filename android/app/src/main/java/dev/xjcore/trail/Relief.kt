package dev.xjcore.trail
import android.app.*
import android.graphics.*
import android.content.res.AssetManager
import android.view.View
import java.nio.ByteBuffer
import kotlin.math.*

class Relief(assets:AssetManager){
    private val grid=ByteBuffer.wrap(assets.open("relief.bin").use{it.readBytes()}).asShortBuffer()
    private val image=assets.open("relief.webp").use{BitmapFactory.decodeStream(it)}!!
    private val brush=Paint(Paint.FILTER_BITMAP_FLAG)
    fun feet(p:Mark):Int?{
        val x=(p.lon+82.8)*2400/5.3;val y=(40.8-p.lat)*2200/3.9
        if(x !in 0.0..2400.0 || y !in 0.0..2200.0)return null
        val i=x.toInt().coerceAtMost(2399);val j=y.toInt().coerceAtMost(2199)
        fun row(k:Int)=grid[k*2401+i]*(1-(x-i))+grid[k*2401+i+1]*(x-i)
        return ((row(j)*(1-(y-j))+row(j+1)*(y-j))*3.28084).roundToInt()
    }
    fun draw(c:Canvas,o:Mark,s:Double,w:Float,h:Float){
        val x=s*111195*cos(Math.toRadians(o.lat));val y=s*111195
        c.drawBitmap(image,null,RectF((w/2+(-82.8-o.lon)*x).toFloat(),(h/2+(o.lat-40.8)*y).toFloat(),
            (w/2+(-77.5-o.lon)*x).toFloat(),(h/2+(o.lat-36.9)*y).toFloat()),brush)
    }
    fun profile(ctx:Activity,r:Route){
        val samples=mutableListOf<Pair<Double,Int?>>()
        var length=0.0
        val step=max(100.0,r.length/600)
        var next=0.0
        for(i in 1 until r.points.size){
            val a=r.points[i-1];val b=r.points[i]
            if(b.gap){samples.add(length to null);next=length;continue}
            val len=a.distance(b)
            if(len<=0)continue
            while(next<=length+len){
                samples.add(next to feet(a.mix(b,(next-length)/len)));next+=step
            }
            length+=len
            if(i==r.points.lastIndex||r.points[i+1].gap)samples.add(length to feet(b))
        }
        val values=samples.mapNotNull{it.second}
        val dialog=AlertDialog.Builder(ctx).setTitle("Terrain profile").setPositiveButton("Close",null)
        if(values.size<2 || length<200){dialog.setMessage("Select a longer trail inside the WV elevation grid.").show();return}
        val lo=values.min();val hi=values.max()
        val chart=object:View(ctx){
            override fun onMeasure(w:Int,h:Int){setMeasuredDimension(MeasureSpec.getSize(w),(150*resources.displayMetrics.density).toInt())}
            override fun onDraw(c:Canvas){
                c.drawColor(Style.ink)
                val paint=Paint(1).apply{color=Style.amber;strokeWidth=5f;style=Paint.Style.STROKE}
                val path=Path();var start=true
                for((d,z) in samples){
                    if(z==null){start=true;continue}
                    val x=(width*(.05+.9*d/length)).toFloat()
                    val y=height*(.9f-.8f*(z-lo)/max(1,hi-lo))
                    if(start)path.moveTo(x,y) else path.lineTo(x,y)
                    start=false
                }
                c.drawPath(path,paint)
            }
        }
        dialog.setMessage("Approx. $lo – $hi ft   •   start → finish\nSampled terrain, ~200 m grid. Gaps indicate breaks or missing coverage. Short slopes and road cuts may be missed.\nUSGS via Mapzen / AWS Terrain Tiles").setView(chart).show()
    }
}
