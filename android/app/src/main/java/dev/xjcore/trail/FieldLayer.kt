package dev.xjcore.trail
import android.graphics.*
import kotlin.math.*

class FieldLayer(val key:String,val sites:List<FieldSite>,val shapes:List<District>){
    fun draw(c:Canvas,p:Mark,s:Double,x0:Float,y0:Float,w:Float,h:Float){
        val sx=s*.111195*cos(Math.toRadians(p.lat))
        fun x(n:Int)=(x0+(n-p.lon*1e6)*sx).toFloat()
        fun y(n:Int)=(y0-(n-p.lat*1e6)*s*.111195).toFloat()
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        val base=FieldData.landColors[key]?:when(key){
            "Hunt"->0xffffac55.toInt()
            "Review"->0xfffa9292.toInt()
            "Basin","Lake","Gauge","Trout","Access","Ramp"->0xff60dcff.toInt()
            else->0xff98db96.toInt()
        }
        val path=Path().apply{fillType=Path.FillType.EVEN_ODD}
        for(area in shapes){
            val group=sites[area.index].group
            val county=group=="County"
            val color=if(county)0xffe1eaf1.toInt() else FieldData.landColors[group]?:base
            val r=area.rings.first()
            if(x(r.minX)>w||x(r.maxX)<0||y(r.maxY)>h||y(r.minY)<0)continue
            path.rewind()
            for(ring in area.rings){
                val v=ring.xy;path.moveTo(x(v[1]),y(v[0]))
                for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
                if(key!="Trout")path.close()
            }
            if(key!="Trout"&&!county){
                pen.style=Paint.Style.FILL;pen.color=color;pen.alpha=if(key.startsWith("Land"))65 else 45;c.drawPath(path,pen)
            }
            pen.style=Paint.Style.STROKE;pen.color=color;pen.strokeWidth=when{county&&key=="Land"->.65f;county||key=="Trout"->2.4f;else->1.35f}
            if(county&&key=="Land")pen.alpha=105
            c.drawPath(path,pen)
        }
        pen.style=Paint.Style.FILL
        if(key in listOf("Ramp","Gauge","Access")){
            val bins=HashSet<Long>()
            for(a in sites){
                if(a.group!=key)continue
                val px=(x0+p.east(a.p)*s).toFloat();val py=(y0-p.north(a.p)*s).toFloat()
                if(px !in 0f..w||py !in 0f..h||!bins.add((px/14).toLong()*10000+(py/14).toLong()))continue
                pen.color=Color.BLACK;c.drawCircle(px,py,5f,pen)
                pen.color=base;c.drawCircle(px,py,3.5f,pen)
            }
        }
        val title=if(key.startsWith("Land"))key.substringAfter('|',"WV lands")+" • verify access" else if(key=="Hunt")"WMA • verify access & closures" else FieldData.groups[key]?:key
        pen.textSize=11f;pen.color=0xee101b22.toInt()
        c.drawRoundRect(7f,60f,pen.measureText(title)+23,82f,5f,5f,pen)
        pen.color=base;c.drawText(title,15f,75f,pen)
    }
}
