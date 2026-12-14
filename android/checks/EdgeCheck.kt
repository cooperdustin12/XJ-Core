package dev.xjcore.trail
import java.io.File
import kotlin.math.*
fun main(args:Array<String>){
    val start=2000000000L
    for(deg in 0..90){
        val t=Tilt()
        val a=Math.toRadians(deg.toDouble())
        t.feed(start,false,Vec(9.81*cos(a),-9.81*sin(a),0.0))
        t.feed(start,true,Vec(0.0,0.0,0.0))
        check(abs(t.edgeAngle(start)!!-deg)<.001)
        check(t.edgeAngle(start+600000000L)==null)
    }
    val flat=Tilt()
    flat.feed(start,false,Vec(0.0,0.0,9.81));flat.feed(start,true,Vec(0.0,0.0,0.0))
    check(flat.edgeAngle(start)==null)
    for(file in args){
        val tilt=Tilt()
        val rows=File(file).readLines().drop(1).map{it.split(',')}
        val origin=rows.first()[2].toLong()
        for(r in rows){
            if(r[1] !in listOf("gyro_rad_s","accel_m_s2"))continue
            val ns=r[2].toLong()
            tilt.feed(ns,r[1]=="gyro_rad_s",Vec(r[3].toDouble(),r[4].toDouble(),r[5].toDouble()))
            if(r[1]=="accel_m_s2")println("${(ns-origin)/1e9},${tilt.edgeAngle(ns)?:Double.NaN}")
        }
    }
}
