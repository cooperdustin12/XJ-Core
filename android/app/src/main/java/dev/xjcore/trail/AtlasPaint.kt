package dev.xjcore.trail
import android.graphics.*
import kotlin.math.*

fun Atlas.draw(c:Canvas,origin:Mark,s:Double,x0:Float,y0:Float,w:Float,h:Float){
    val sx=s*.111195*cos(Math.toRadians(origin.lat))
    val sy=s*.111195
    fun x(v:Int)=(x0+(v-origin.lon*1e6)*sx).toFloat()
    fun y(v:Int)=(y0-(v-origin.lat*1e6)*sy).toFloat()
    val colors=intArrayOf(0xff164764.toInt(),0xff297095.toInt(),0xffeda955.toInt(),0xff546a77.toInt(),0xff8397a1.toInt(),Color.WHITE,0xff193b32.toInt(),0xff27333b.toInt(),0xffaf9fb3.toInt())
    val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    val path=Path()
    val labels=ArrayList<Shape>()
    pen.strokeJoin=Paint.Join.ROUND
    val dotted=DashPathEffect(floatArrayOf(4f,4f),0f)
    for(f in items){
        val k=f.kind
        if(x(f.minX)>w || x(f.maxX)<0 || y(f.maxY)>h || y(f.minY)<0)continue
        if(k==7 && s<.3 || k==8 && s<.04 || k==2 && s<.07 || k==3 && s<.022 || k==1 && s<.012)continue
        if(f.label.isNotEmpty() && (k==5 || k==4 && s>.016 || k in 1..3 && s>.12))labels.add(f)
        if(k==5)continue
        path.rewind()
        val v=f.xy
        path.moveTo(x(v[1]),y(v[0]))
        for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
        pen.style=if(k==0 || k==6 || k==7)Paint.Style.FILL else Paint.Style.STROKE
        pen.pathEffect=if(k==2 || k==8)dotted else null
        pen.strokeWidth=when(k){4->if(s>.1)3f else 1.6f;3->if(s>.15)2f else 1f;else->1.1f}
        if(k==4 && s>.015){
            val roadWidth=pen.strokeWidth
            pen.strokeWidth=roadWidth+2f;pen.color=0xff091318.toInt()
            c.drawPath(path,pen);pen.strokeWidth=roadWidth
        }
        pen.color=colors[k]
        c.drawPath(path,pen)
    }
    pen.pathEffect=null
    pen.textAlign=Paint.Align.CENTER
    val taken=ArrayList<RectF>()
    val used=HashSet<String>()
    for(f in labels.asReversed()){
        if(taken.size>=18)break
        if(f.label in used)continue
        val text=f.label.take(25)
        pen.textSize=if(f.kind==5)12f else 10f
        val half=pen.measureText(text)/2+4
        val v=f.xy
        val mid=(v.size/4)*2
        var at=mid
        if(x(v[at+1]) !in 0f..w || y(v[at]) !in 0f..h){
            at=(v.indices step 2).firstOrNull{x(v[it+1]) in 0f..w && y(v[it]) in 0f..h}?:continue
        }
        val px=x(v[at+1]);val py=y(v[at])-4
        val box=RectF(px-half,py-13,px+half,py+5)
        if(box.left<0 || box.right>w || box.top<0 || box.bottom>h || taken.any{RectF.intersects(it,box)})continue
        taken.add(box);used.add(f.label)
        pen.color=0xff0d161e.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=3f
        c.drawText(text,px,py,pen)
        pen.color=if(f.kind==5)Color.WHITE else 0xffd1deda.toInt();pen.style=Paint.Style.FILL
        c.drawText(text,px,py,pen)
    }
}
