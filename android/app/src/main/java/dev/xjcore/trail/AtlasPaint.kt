package dev.xjcore.trail
import android.graphics.*
import kotlin.math.*

fun Atlas.draw(c:Canvas,origin:Mark,s:Double,x0:Float,y0:Float,w:Float,h:Float,
    areas:List<OutdoorArea> = emptyList(),water:Boolean=true,neri:Boolean=false,other:Boolean=false){
    val sx=s*.111195*cos(Math.toRadians(origin.lat))
    val sy=s*.111195
    fun x(v:Int)=(x0+(v-origin.lon*1e6)*sx).toFloat()
    fun y(v:Int)=(y0-(v-origin.lat*1e6)*sy).toFloat()
    val colors=intArrayOf(0xff174e70.toInt(),0xff3588ae.toInt(),0xffeda955.toInt(),0xff667e89.toInt(),0xffa1afb1.toInt(),Color.WHITE,0x80305d43.toInt(),0xff42505a.toInt(),0xffaf9fb3.toInt())
    val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    val path=Path()
    val labels=ArrayList<Shape>()
    pen.strokeJoin=Paint.Join.ROUND
    val dotted=DashPathEffect(floatArrayOf(4f,4f),0f)
    for(area in areas){
        if(area.type==1&&!neri || area.type==2&&!other)continue
        val outer=area.rings.first()
        if(x(outer.minX)>w || x(outer.maxX)<0 || y(outer.maxY)>h || y(outer.minY)<0)continue
        val span=max(x(outer.maxX)-x(outer.minX),y(outer.minY)-y(outer.maxY))
        if(!area.park && span<2)continue
        path.rewind();path.fillType=Path.FillType.EVEN_ODD
        for(r in area.rings){
            val v=r.xy
            path.moveTo(x(v[1]),y(v[0]))
            for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
            path.close()
        }
        pen.style=Paint.Style.FILL
        pen.color=when(area.type){1->0x483bd990;2->0x38c8e877;else->colors[0]}
        c.drawPath(path,pen)
        if(area.park){
            pen.style=Paint.Style.STROKE;pen.strokeWidth=1.7f
            pen.color=if(area.type==1)0xff57e3a1.toInt() else 0xffc2d96b.toInt()
            c.drawPath(path,pen)
        }
        if(area.park || water && span>=22){
            val a=area.label
            if(x(a.minX) in 0f..w && y(a.minY) in 0f..h)labels.add(a)
            else if(span>=80)labels.add(Shape(a.kind,a.label,outer.xy))
        }
    }
    path.fillType=Path.FillType.WINDING
    for(f in items){
        val k=f.kind
        if(x(f.minX)>w || x(f.maxX)<0 || y(f.maxY)>h || y(f.minY)<0)continue
        if(k==7 && s<.3 || k==8 && s<.04 || k==2 && s<.07 || k==3 && s<.022)continue
        // Detail tiles contain many small streams and commercial points.
        if(k==1 && s<.027 && f.maxX-f.minX<16000 && f.maxY-f.minY<16000)continue
        if(k==5 && s<.14 && " · " in f.label && !f.label.startsWith("Peak") &&
            !f.label.startsWith("Waterfall") && !f.label.startsWith("Trailhead"))continue
        if(f.label.isNotEmpty() && (k==5 || k==4 && s>.016 || water && k==1 && s>.004 || k in 2..3 && s>.12))labels.add(f)
        if(k==5)continue
        path.rewind()
        val v=f.xy
        path.moveTo(x(v[1]),y(v[0]))
        for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
        pen.style=if(k==0 || k==6 || k==7)Paint.Style.FILL else Paint.Style.STROKE
        pen.pathEffect=if(k==2 || k==8)dotted else null
        pen.strokeWidth=when(k){1->if(s<.025)0.9f else 1.6f;4->if(s>.1)3f else 1.6f;3->if(s>.15)2f else 1f;else->1.1f}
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
    var hydro=0
    val cap=if(s<.01)4 else 8
    val ordered=labels.sortedBy{when(it.kind){9->0;0->1;1->2;else->10-it.kind}}
    for(f in ordered){
        if(taken.size>=(if(s<.01)12 else 18))break
        if(f.label in used)continue
        val wet=f.kind in 0..1
        if(wet && hydro>=cap)continue
        val text=if(wet||f.kind==9)f.label else f.label.take(25)
        pen.textSize=if(f.kind==5||f.kind==9)12f else if(wet)11f else 10f
        val half=pen.measureText(text)/2+4
        val v=f.xy
        val mid=(v.size/4)*2
        var px=x(v[mid+1]);var py=y(v[mid])-4
        fun fits(a:Float,b:Float)=a>=half && a<=w-half && b>=14 && b<=h-6 &&
            taken.none{it.intersects(a-half,b-13,a+half,b+5)}
        if(!fits(px,py)){
            if((!wet && f.kind!=9) || v.size<4){
                val at=(v.indices step 2).firstOrNull{fits(x(v[it+1]),y(v[it])-4)}?:continue
                px=x(v[at+1]);py=y(v[at])-4
            }else{
                var best=Float.POSITIVE_INFINITY
                for(i in 2 until v.size step 2){
                    val ax=x(v[i-1]);val ay=y(v[i-2])
                    val dx=x(v[i+1])-ax;val dy=y(v[i])-ay
                    val t=(((w/2-ax)*dx+(h/2-ay)*dy)/(dx*dx+dy*dy).coerceAtLeast(.001f)).coerceIn(0f,1f)
                    val a=ax+dx*t;val b=ay+dy*t-4
                    val cost=abs(a-w/2)+abs(b-h/2)
                    if(cost<best&&fits(a,b)){best=cost;px=a;py=b}
                }
                if(!best.isFinite())continue
            }
        }
        if(wet)hydro++
        taken.add(RectF(px-half,py-13,px+half,py+5));used.add(f.label)
        pen.color=0xff0d161e.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=3f
        c.drawText(text,px,py,pen)
        pen.color=when(f.kind){9->0xffb3ffc7.toInt();0,1->0xff85cef1.toInt();2->0xffffc87c.toInt();5->Color.WHITE;else->0xffd1deda.toInt()};pen.style=Paint.Style.FILL
        c.drawText(text,px,py,pen)
    }
}
