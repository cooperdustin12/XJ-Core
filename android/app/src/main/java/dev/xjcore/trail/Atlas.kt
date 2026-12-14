package dev.xjcore.trail

import java.io.*
import java.util.zip.GZIPInputStream

class Shape(val kind:Int,val label:String,val xy:IntArray){
    var minY=Int.MAX_VALUE;var minX=Int.MAX_VALUE
    var maxY=Int.MIN_VALUE;var maxX=Int.MIN_VALUE
    init{
        for(i in xy.indices step 2){
            minY=minOf(minY,xy[i]);maxY=maxOf(maxY,xy[i])
            minX=minOf(minX,xy[i+1]);maxX=maxOf(maxX,xy[i+1])
        }
    }
}
class Atlas(val sw:Mark,val ne:Mark,val items:List<Shape>){
    val center=sw.mix(ne,.5)
    fun covers(p:Mark)=p.lat in sw.lat..ne.lat && p.lon in sw.lon..ne.lon
    companion object {
        fun read(input:InputStream):Atlas=DataInputStream(BufferedInputStream(GZIPInputStream(input.buffered()))).use{d->
            require(d.readInt()==0x584a4d31)
            fun point()=Mark(d.readInt()/1e6,d.readInt()/1e6)
            val sw=point();val ne=point()
            require(ne.lat>sw.lat && ne.lon>sw.lon)
            val items=ArrayList<Shape>()
            var total=0
            while(true){
                val k=d.readUnsignedByte()
                if(k==255)break
                val len=d.readUnsignedShort();val count=d.readInt()
                require(k<=8 && len<=512 && count in 1..50000 && items.size<150000)
                total+=count
                require(total<=3000000)
                val bytes=ByteArray(len);d.readFully(bytes)
                val coords=IntArray(count*2){i->
                    val v=d.readInt()
                    val limit=if(i%2==0)90000000 else 180000000
                    require(v in -limit..limit)
                    v
                }
                items.add(Shape(k,String(bytes,Charsets.UTF_8),coords))
            }
            require(d.read()==-1 && items.isNotEmpty())
            Atlas(sw,ne,items.sortedBy{when(it.kind){6->-2;7->-1;else->it.kind}})
        }
    }
}

// Asset ids are integer cells. Floor division keeps western longitudes aligned with the builder.
fun cells(center:Mark,widthMeters:Double,heightMeters:Double):List<String>{
    val width=widthMeters/(111195*kotlin.math.cos(Math.toRadians(center.lat)).coerceAtLeast(.1))
    val height=heightMeters/111195
    val span=maxOf(width,height)
    if(span>1.05)return listOf("state")
    val step=if(span>.21)2 else 10
    val prefix=if(step==2)"m" else "d"
    fun cell(v:Double)=kotlin.math.floor(v*step).toInt()
    val keys=mutableListOf<String>()
    for(y in cell(center.lat-height/2)..cell(center.lat+height/2))
        for(x in cell(center.lon-width/2)..cell(center.lon+width/2))keys.add("${prefix}_${y}_$x")
    return keys
}
