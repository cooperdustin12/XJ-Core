package dev.xjcore.trail

import android.graphics.*
import android.util.AtomicFile
import java.io.*
import java.net.URL
import kotlin.math.*

object Detail {
    private const val N=768
    private fun lat(j:Int)=Math.toDegrees(atan(sinh(PI*(1-2*j/4096.0))))
    private fun map(x:Int,y:Int,v:ShortArray):Topo{
        require(x in 0..4093 && y in 0..4093)
        val dx=360.0/1048576;val dy=(lat(y)-lat(y+3))/N
        return Topo(x*360.0/4096-180+dx/2,lat(y)-dy/2,dx,dy,N,N){v[it].toDouble()}
    }
    fun read(file:File)=DataInputStream(AtomicFile(file).openRead().buffered()).use{input->
        val x=input.readInt();val y=input.readInt()
        map(x,y,ShortArray(N*N){input.readShort()})
    }
    fun download(p:Mark,file:File):Topo{
        require(p.lat in 36.9..40.8 && p.lon in -82.8..-77.5)
        val x=floor((p.lon+180)/360*4096).toInt()-1
        val y=floor((1-asinh(tan(Math.toRadians(p.lat)))/PI)*2048).toInt()-1
        val data=ShortArray(N*N)
        for(j in 0..2)for(i in 0..2){
            val conn=URL("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/12/${x+i}/${y+j}.png").openConnection()
            conn.connectTimeout=10000;conn.readTimeout=15000
            val bytes=conn.getInputStream().use{input->
                val out=ByteArrayOutputStream();val buf=ByteArray(8192)
                while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=1048576);out.write(buf,0,n)}
                out.toByteArray()
            }
            val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
            require(opts.outWidth==256 && opts.outHeight==256)
            val bmp=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
            val rgb=IntArray(65536);bmp.getPixels(rgb,0,256,0,0,256,256);bmp.recycle()
            for(k in rgb.indices){
                val m=((rgb[k] ushr 8) and 65535)-32768
                require(m in -50..2200)
                data[(j*256+k/256)*N+i*256+k%256]=m.toShort()
            }
        }
        val af=AtomicFile(file);val stream=af.startWrite()
        try{
            val out=DataOutputStream(stream.buffered())
            out.writeInt(x);out.writeInt(y);data.forEach{out.writeShort(it.toInt())};out.flush()
            af.finishWrite(stream)
        }catch(e:Exception){af.failWrite(stream);throw e}
        return map(x,y,data)
    }
}
