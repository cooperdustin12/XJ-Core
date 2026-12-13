package dev.xjcore.trail
fun main(){
    val b=Baseline()
    val still=floatArrayOf(0f,0f,9.81f)
    val gyro=floatArrayOf(.001f,0f,0f)
    val c=Channel("Gyro","°/s")
    b.begin(1)
    var saved:DoubleArray?=null
    for(i in 0..100){
        val t=1L+i*50000000L
        c.add(t,gyro)
        b.feed(t,true,gyro)
        saved=b.feed(t,false,still)
    }
    check(kotlin.math.abs(saved!![0]-.001)<1e-8)
    check("20.0 Hz" in c.display(c.last))
    check("STALE" in c.display(c.last+2000000000L))
    b.begin(1)
    b.feed(2,true,floatArrayOf(1f,0f,0f))
    check("Movement" in b.message)
    b.begin(1)
    b.tick(800000001)
    check("Missing" in b.message)
    b.begin(1)
    b.feed(2,false,still)
    b.feed(3,false,floatArrayOf(9.81f,0f,0f))
    check("Movement" in b.message)
    println("PASS stationary bias, motion rejection, starvation, stale and rate")
}
