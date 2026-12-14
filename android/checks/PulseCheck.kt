package dev.xjcore.trail
import java.io.File
import kotlin.math.*
fun main(args:Array<String>){
    fun trial(rate:Int)=Pulse.analyze(List(rate*3){i->val t=i.toDouble()/rate;PulseSample(t,doubleArrayOf(0.0,9.81,sin(2*PI*37.5*t)))})!!
    check(!trial(80).usable)
    check(trial(200).peak==37.5 && !Pulse.candidate(trial(200),.02,1.0))
    for(path in args){
        val rows=File(path).readLines().drop(1).map{it.split(',')}
        val start=rows.first()[2].toLong()
        fun samples(type:String)=rows.filter{it[1]==type}.map{PulseSample((it[2].toLong()-start)*1e-9,DoubleArray(3){k->it[k+3].toDouble()})}
        val a=samples("accel_m_s2");val g=samples("gyro_rad_s")
        val gate=Pulse.Gate();val hits=mutableListOf<Int>();val peaks=mutableListOf<Double>()
        for(i in 3..a.last().sec.toInt()){
            val s=Pulse.analyze(a.filter{it.sec>i-3 && it.sec<=i})?:continue
            val spin=g.filter{it.sec>i-3 && it.sec<=i}.maxOfOrNull{sqrt(it.a.sumOf{v->v*v})}?:1.0
            if(gate.accept(Pulse.candidate(s,.02,spin))){hits.add(i);if(i in 105..185)peaks.add(s.peak)}
        }
        println("windows "+hits.size+" first "+hits.firstOrNull()+" last "+hits.lastOrNull()+" steady "+peaks.size+" median "+peaks.sorted().getOrNull(peaks.size/2))
        if(a.last().sec<100)check(hits.isEmpty()) else check(hits.all{it in 65..191} && peaks.size>=60)
    }
}
