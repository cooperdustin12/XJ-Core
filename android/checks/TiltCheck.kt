package dev.xjcore.trail
import kotlin.math.*
import java.io.File
fun main(args:Array<String>){
    val up=Vec(0.0,0.0,1.0)
    check(up.advance(Vec(0.0,PI,0.0),1.0).z<-.9999)
    check(up.advance(Vec(0.0,0.0,2*PI),1.0).z>.9999)
    val a=Tilt()
    val t0=2000000000L
    a.feed(t0,false,Vec(0.0,4.905,9.81*sqrt(.75)))
    a.feed(t0,true,Vec(0.0,0.0,0.0))
    check(abs(a.pitch-30)<.01 && a.mount(t0) && abs(a.pitch)<.01)
    check(a.status(t0+600000000L)=="Stale")
    val f=File.createTempFile("motion",".imu")
    f.writeText("example")
    for(points in listOf(emptyList(),listOf(Fix(1L,0.0,0.0,2f)))){
        val out=java.io.ByteArrayOutputStream()
        writeSession(out,f,points)
        java.util.zip.ZipInputStream(out.toByteArray().inputStream()).use{
            check(it.nextEntry.name=="motion.csv" && it.readBytes().decodeToString()=="example")
            check((it.nextEntry?.name=="track.gpx")==points.isNotEmpty())
        }
    }
    f.delete()
    println("PASS tilt, mount, stale, ZIP with and without GPS")
    if(args.isEmpty())return
    val stream=File(args[0]).readLines().drop(1).map{it.split(',')}
    val origin=stream.first{it[1]=="fix"}[2].toLong()
    val h=Tilt()
    val at=listOf(18,31,42,53,62,70,78,98,119,126,160,182)
    val expected=listOf(1,-1,1,-1,1,1,-1,1,1,-1,-1,1)
    var i=0
    for(row in stream){
        val t=row[2].toLong()
        if(row[1] !in listOf("gyro_rad_s","accel_m_s2","bias_rad_s"))continue
        val v=Vec(row[3].toDouble(),row[4].toDouble(),row[5].toDouble())
        if(row[1]=="bias_rad_s")h.bias=v else h.feed(t,row[1]=="gyro_rad_s",v)
        if(i<at.size && t-origin>=at[i]*1000000000L){
            println("${at[i]}  ${h.up?.z}")
            check(h.up!!.z*expected[i]>.94)
            i++
        }
    }
    check(i==at.size)
}
