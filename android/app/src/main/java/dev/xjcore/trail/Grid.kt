package dev.xjcore.trail

import java.io.DataInputStream
import java.io.InputStream

object Grid {
    const val W=6361
    const val H=4681
    private var cache=java.lang.ref.WeakReference<ShortArray>(null)
    @Synchronized fun load(open:()->InputStream):ShortArray{
        cache.get()?.let{return it}
        val v=ShortArray(W*H)
        val bytes=ByteArray(W*2)
        DataInputStream(open().buffered(65536)).use{input->
            for(j in 0 until H){
                input.readFully(bytes)
                var meters=0
                for(i in 0 until W){
                    meters+=(bytes[i*2].toInt() shl 8) or (bytes[i*2+1].toInt() and 255)
                    require(meters in 0..2200)
                    v[j*W+i]=meters.toShort()
                }
            }
            require(input.read()==-1)
        }
        cache=java.lang.ref.WeakReference(v)
        return v
    }
}
