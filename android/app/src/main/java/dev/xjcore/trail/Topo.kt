package dev.xjcore.trail

import kotlin.math.*

class Topo(val west:Double,val north:Double,val dx:Double,val dy:Double,
           val columns:Int,val rows:Int,val meters:(Int)->Double) {
    val east=west+dx*(columns-1)
    val south=north-dy*(rows-1)
    fun feet(p:Mark):Int? {
        val x=(p.lon-west)/dx;val y=(north-p.lat)/dy
        if(x !in 0.0..columns-1.0 || y !in 0.0..rows-1.0)return null
        val i=min(x.toInt(),columns-2);val j=min(y.toInt(),rows-2)
        fun row(k:Int)=meters(k*columns+i)*(1-(x-i))+meters(k*columns+i+1)*(x-i)
        return ((row(j)*(1-(y-j))+row(j+1)*(y-j))*3.28084).roundToInt()
    }
    // Interpolate intersections on two triangles per cell, including saddle cells.
    fun lines(o:Mark,s:Double,w:Float,h:Float,interval:Int,skip:Topo?=null,
              emit:(Float,Float,Float,Float)->Unit){
        val sy=s*111195;val sx=sy*cos(Math.toRadians(o.lat))
        val x0=w/2+(west-o.lon)*sx;val y0=h/2+(o.lat-north)*sy
        val ax=dx*sx;val ay=dy*sy
        if(min(ax,ay)<3)return
        val left=max(0,floor(-x0/ax).toInt());val right=min(columns-1,ceil((w-x0)/ax).toInt())
        val top=max(0,floor(-y0/ay).toInt());val bottom=min(rows-1,ceil((h-y0)/ay).toInt())
        val z=DoubleArray(4);val xx=DoubleArray(4);val yy=DoubleArray(4)
        fun triangle(a:Int,b:Int,c:Int){
            val u=z[a];val v=z[b];val t=z[c]
            var level=ceil(minOf(u,v,t)/interval)*interval
            while(level<maxOf(u,v,t)){
                var first=true;var px=0f;var py=0f
                fun edge(i:Int,j:Int){
                    if((z[i]>level)==(z[j]>level))return
                    val f=(level-z[i])/(z[j]-z[i])
                    val x=(xx[i]+f*(xx[j]-xx[i])).toFloat()
                    val y=(yy[i]+f*(yy[j]-yy[i])).toFloat()
                    if(first){px=x;py=y;first=false}else emit(px,py,x,y)
                }
                edge(a,b);edge(b,c);edge(c,a);level+=interval
            }
        }
        for(j in top until bottom)for(i in left until right){
            if(skip!=null && west+(i+.5)*dx in skip.west..skip.east && north-(j+.5)*dy in skip.south..skip.north)continue
            val k=j*columns+i
            z[0]=meters(k)*3.28084;z[1]=meters(k+1)*3.28084
            z[2]=meters(k+columns+1)*3.28084;z[3]=meters(k+columns)*3.28084
            xx[0]=x0+i*ax;xx[3]=xx[0];xx[1]=xx[0]+ax;xx[2]=xx[1]
            yy[0]=y0+j*ay;yy[1]=yy[0];yy[2]=yy[0]+ay;yy[3]=yy[2]
            triangle(0,1,2);triangle(0,2,3)
        }
    }
}
