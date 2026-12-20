package dev.xjcore.trail
import android.graphics.*
import kotlin.math.*

@JvmOverloads
fun Atlas.draw(c:Canvas,origin:Mark,s:Double,x0:Float,y0:Float,w:Float,h:Float,
    areas:List<OutdoorArea> = emptyList(),water:Boolean=true,neri:Boolean=false,other:Boolean=false,venues:Boolean=true,landuse:Boolean=true,geo:Boolean=true,
    streetPoints:List<Shape> = emptyList(),plus:List<AtlasPlus> = emptyList(),
    blocks:Boolean=false,tracks:Boolean=false,lanes:Boolean=false,satellite:Boolean=false,review:Boolean=false){
    val sx=s*.111195*cos(Math.toRadians(origin.lat))
    val sy=s*.111195
    fun x(v:Int)=(x0+(v-origin.lon*1e6)*sx).toFloat()
    fun y(v:Int)=(y0-(v-origin.lat*1e6)*sy).toFloat()
    if(satellite)plus.forEach{it.photo(c,::x,::y)}
    val city=if(blocks && s>=StreetDetail.MIN)CityBlocks() else null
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
    val fills=intArrayOf(0x423a5563,0x5a795f58,0x544c6376,0x48537b49,0x60318087,0x75418b5b,0x67546370,0x646a658c,0x68526860)
    val dots=intArrayOf(0xffffbb70.toInt(),0xff85e3a1.toInt(),0xffff9292.toInt(),0xff8fd1ff.toInt(),0xffdbbe92.toInt())
    val reviewDash=DashPathEffect(floatArrayOf(5f,4f),0f)
    for(f in items){
        val k=f.kind
        if(x(f.minX)>w || x(f.maxX)<0 || y(f.maxY)>h || y(f.minY)<0)continue
        if(k==15){
            if(!review)continue
            val v=f.xy
            path.rewind()
            path.moveTo(x(v[1]),y(v[0]))
            for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=2.1f
            pen.pathEffect=reviewDash
            pen.color=0xffd8a6ff.toInt()
            c.drawPath(path,pen)
            if(s>=.09)labels.add(f)
            continue
        }
        if(k in 10..14){
            if(if(k==14)geo&&s>=.035 else venues&&s>=when(k){11->.085;12->.13;else->.22})labels.add(f)
            continue
        }
        if(k>=20&&(!landuse||s<.04||k==26&&s<.24))continue
        if(k==7 && s<.3 || k==8 && s<.04 || k==2 && s<.07 || k==3 && s<.022 && (s<.005 || f.label.isBlank()))continue
        // Detail tiles contain many small streams and commercial points.
        if(k==1 && s<.027 && f.maxX-f.minX<16000 && f.maxY-f.minY<16000)continue
        if(k==5 && s<.14 && " · " in f.label && !f.label.startsWith("Peak") &&
            !f.label.startsWith("Waterfall") && !f.label.startsWith("Trailhead"))continue
        if(f.label.isNotEmpty() && (k==5 || k==4 && s>.016 || water && k==1 && s>.004 || k==3 && s>=.036 || k==2 && s>.12))labels.add(f)
        if(k==5)continue
        path.rewind()
        val v=f.xy
        path.moveTo(x(v[1]),y(v[0]))
        for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
        if(k==7 && city!=null && v.size>=8){
            val key=Ring(v)
            city.draw(c,path,v,plus.firstNotNullOfOrNull{it.roofs[key]},s,::x,::y)
            continue
        }
        pen.style=if(k>=20||k==0 || k==6 || k==7)Paint.Style.FILL else Paint.Style.STROKE
        pen.pathEffect=if(k==2 || k==8)dotted else null
        pen.strokeWidth=when(k){1->if(s<.025)0.9f else 1.6f;4->if(s>.1)3f else 1.6f;3->if(s>.15)2f else if(s<.022).75f else 1f;else->1.1f}
        if(s>=StreetDetail.MIN && k in 2..4) {
            pen.strokeCap=Paint.Cap.ROUND
            pen.strokeWidth=when(k){4->(5+s*2).coerceAtMost(17.0).toFloat();3->(2.8+s*1.4).coerceAtMost(11.0).toFloat();else->1.15f}
        }
        if(k in 3..4 && s>=StreetDetail.MIN || k==4 && s>.015){
            val roadWidth=pen.strokeWidth
            pen.strokeWidth=roadWidth+2f;pen.color=0xff091318.toInt()
            c.drawPath(path,pen);pen.strokeWidth=roadWidth
        }
        pen.color=when { k==3 && s<.022->0x905e7886.toInt(); k>=20->fills[k-20]; k==2 && s>=StreetDetail.MIN->0xffb99464.toInt(); else->colors[k] }
        c.drawPath(path,pen)
        if(k==7 && s>=StreetDetail.MIN){
            pen.color=0xff718493.toInt();pen.strokeWidth=.85f;pen.style=Paint.Style.STROKE
            c.drawPath(path,pen)
        }
    }
    if(tracks && s>=.04){
        pen.style=Paint.Style.STROKE
        pen.strokeWidth=1.6f
        pen.pathEffect=DashPathEffect(floatArrayOf(6f,3f),0f)
        pen.color=0xffefb566.toInt()
        for(tile in plus)for(f in tile.tracks){
            if(x(f.minX)>w || x(f.maxX)<0 || y(f.maxY)>h || y(f.minY)<0)continue
            val v=f.xy
            path.rewind()
            path.moveTo(x(v[1]),y(v[0]))
            for(i in 2 until v.size step 2)path.lineTo(x(v[i+1]),y(v[i]))
            c.drawPath(path,pen)
            if(s>=.12)labels.add(f)
        }
    }
    pen.pathEffect=null
    pen.textAlign=Paint.Align.CENTER
    val taken=ArrayList<RectF>()
    if(lanes && s>=StreetDetail.MIN){
        pen.textSize=11f
        pen.typeface=Typeface.DEFAULT_BOLD
        pen.style=Paint.Style.FILL
        for(tile in plus)for(f in tile.lanes){
            val a=x(f.minX);val b=y(f.minY)
            if(a !in 0f..w || b !in 0f..h)continue
            val half=pen.measureText(f.label)/2+6
            val r=RectF(a-half,b-31,a+half,b-10)
            if(r.left<0 || r.top<0 || r.right>w || taken.any{RectF.intersects(it,r)})continue
            pen.color=0xff103e42.toInt()
            c.drawRoundRect(r,5f,5f,pen)
            c.drawCircle(a,b,2.8f,pen)
            c.drawRect(a-1,b-11,a+1,b,pen)
            pen.color=0xff99ffda.toInt()
            c.drawText(f.label,a,b-17,pen)
            taken.add(r)
        }
    }
    val used=HashSet<String>()
    var hydro=0
    val cap=if(s<.01)4 else 8
    val ordered=labels.sortedBy{if(it.kind==15)6 else if(s>=.036 && it.kind in 3..4) 4-it.kind else when(it.kind){9->0;0->1;1->2;14->7;in 10..13->5;else->10-it.kind}}
    for(f in ordered){
        if(taken.size>=(if(s<.01)12 else 18))break
        if(f.label in used)continue
        if(f.kind in 10..14 && f.label.lowercase() in used)continue
        val wet=f.kind in 0..1
        if(wet && hydro>=cap)continue
        val road=f.kind==15 || f.kind==4 || (s>=.036 && f.kind in 2..3)
        val name=if(f.kind==15)"? "+f.label else if(s>=StreetDetail.MIN && f.kind==5)f.label.substringAfter(" · ") else f.label
        if(name.lowercase() in used)continue
        val text=if(wet||f.kind==9||road||name.length<=28)name else name.take(27).trimEnd()+"…"
        pen.typeface=if(road)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        pen.textSize=if(road)12f else if(f.kind==5||f.kind==9)12f else if(wet)11f else 10f
        val half=pen.measureText(text)/2+4
        val v=f.xy
        val mid=(v.size/4)*2
        var px=x(v[mid+1]);var py=y(v[mid])-4
        fun fits(a:Float,b:Float)=a>=half && a<=w-half && b>=14 && b<=h-25 &&
            taken.none{it.intersects(a-half,b-13,a+half,b+5)}
        if(road){
            var best=Float.POSITIVE_INFINITY
            for(i in 2 until v.size step 2){
                val (a,b)=StreetDetail.anchor(x(v[i-1]),y(v[i-2]),x(v[i+1]),y(v[i]),w,h,half)?:continue
                val cost=abs(a-w/2)+abs(b-h/2)
                if(cost<best && fits(a,b)){best=cost;px=a;py=b}
            }
            if(!best.isFinite())continue
        }else if(!fits(px,py)){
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
        if(f.kind in 10..14){
            pen.style=Paint.Style.FILL;pen.color=dots[f.kind-10]
            c.drawCircle(px,py+4,2.6f,pen)
            used.add(f.label.lowercase())
        }
        if(wet)hydro++
        taken.add(RectF(px-half,py-13,px+half,py+5));used.add(f.label);used.add(name.lowercase())
        pen.color=0xff0d161e.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=3f
        c.drawText(text,px,py,pen)
        pen.color=when(f.kind){15->0xffdfbfff.toInt();3,4->if(road)0xfff4f8ff.toInt() else 0xffd1deda.toInt();9->0xffb3ffc7.toInt();0,1->0xff85cef1.toInt();2->0xffffc87c.toInt();5->Color.WHITE;in 10..14->dots[f.kind-10];else->0xffd1deda.toInt()};pen.style=Paint.Style.FILL
        c.drawText(text,px,py,pen)
    }
    StreetDetail.draw(c,streetPoints,s,w,h,::x,::y,taken)
}
