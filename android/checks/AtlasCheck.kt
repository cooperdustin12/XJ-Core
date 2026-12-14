package dev.xjcore.trail
import java.io.*
import java.util.zip.GZIPOutputStream
fun main(args:Array<String>){
    val bytes=ByteArrayOutputStream()
    DataOutputStream(GZIPOutputStream(bytes)).use{
        it.writeBytes("XJM1")
        listOf(0,0,1000000,1000000).forEach(it::writeInt)
        it.writeByte(5);it.writeShort(3);it.writeInt(1);it.writeBytes("Oak")
        it.writeInt(12345);it.writeInt(12345);it.writeByte(255)
    }
    val raw=bytes.toByteArray()
    val sample=Atlas.read(raw.inputStream())
    check(sample.items.single().label=="Oak" && sample.covers(Mark(.5,.5)) && !sample.covers(Mark(2.0,.5)))
    check(runCatching{Atlas.read(raw.copyOf(raw.size-6).inputStream())}.isFailure)
    if(args.isEmpty())return
    val a=Atlas.read(File(args[0]).inputStream())
    val p=File(args[1]).readLines().map{val v=it.split(',');Mark(v[0].toDouble(),v[1].toDouble())}
    check(p.all{a.covers(it)})
    println("PASS map decode, corruption rejection, ${a.items.size} shapes and ${p.size} fixes within extent")
}
