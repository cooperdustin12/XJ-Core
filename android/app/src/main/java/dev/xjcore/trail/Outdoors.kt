package dev.xjcore.trail

import java.io.*
import java.util.zip.GZIPInputStream

class OutdoorArea(val type:Int,val label:Shape,val rings:List<Shape>){
    val park get()=type==1||type==2
    companion object{
        fun read(input:InputStream):List<OutdoorArea> = DataInputStream(BufferedInputStream(GZIPInputStream(input))).use{d->
            val result=ArrayList<OutdoorArea>()
            while(true){
                val k=d.readUnsignedByte()
                if(k==255)break
                require(k in 0..3)
                val size=d.readUnsignedShort()
                val n=d.readUnsignedShort()
                require(n>0)
                val anchor=intArrayOf(d.readInt(),d.readInt())
                val name=String(ByteArray(size).also{d.readFully(it)},Charsets.UTF_8)
                val rings=List(n){
                    val count=d.readInt()
                    require(count in 4..500000)
                    Shape(0,"",IntArray(2*count){d.readInt()})
                }
                result.add(OutdoorArea(k,Shape(if(k==1||k==2)9 else 0,name,anchor),rings))
            }
            require(d.read()==-1)
            result
        }
    }
}
