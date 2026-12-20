package dev.xjcore.trail
import android.app.*
import android.graphics.*
import android.content.res.AssetManager
import android.view.View

import kotlin.math.*

class Relief(assets:AssetManager){
    private val grid=Grid.load{assets.open("relief.bin")}
    private val image=assets.open("relief.webp").use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inPreferredConfig=Bitmap.Config.RGB_565})}!!
    private val brush=Paint(Paint.FILTER_BITMAP_FLAG)
    val base=Topo(-82.8,40.8,1.0/1200,1.0/1200,Grid.W,Grid.H){grid[it].toDouble()}
    var detail:Topo?=null
    fun feet(p:Mark)=detail?.feet(p)?:base.feet(p)
    private val curves=Path()
    private val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0x99eed29e.toInt();style=Paint.Style.STROKE;strokeWidth=.8f}
    private var last:List<Any?>?=null
    fun interval(s:Double)=when{ s>=.45->50;s>=.20->100;s>=.08->200;s>=.045->500;else->0 }
    fun draw(c:Canvas,o:Mark,s:Double,w:Float,h:Float){
        val x=s*111195*cos(Math.toRadians(o.lat));val y=s*111195
        c.drawBitmap(image,null,RectF((w/2+(-82.8-o.lon)*x).toFloat(),(h/2+(o.lat-40.8)*y).toFloat(),
            (w/2+(-77.5-o.lon)*x).toFloat(),(h/2+(o.lat-36.9)*y).toFloat()),brush)
        val step=interval(s)
        if(step==0)return
        val local=detail.takeIf{s>=.20}
        val key=listOf(o,s,w,h,local)
        if(last!=key){
            curves.rewind()
            val trace={a:Float,b:Float,x:Float,y:Float->curves.moveTo(a,b);curves.lineTo(x,y)}
            base.lines(o,s,w,h,step,local,trace)
            local?.lines(o,s,w,h,step,null,trace)
            last=key
        }
        c.drawPath(curves,line)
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
        dialog.setMessage("Approx. $lo – $hi ft   •   start → finish\nSampled terrain, ~90 m base, ~30 m in detail area. Gaps indicate breaks or missing coverage. Short slopes and road cuts may be missed.\nUSGS via Mapzen / AWS Terrain Tiles").setView(chart).show()
    }
}
