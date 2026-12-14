package dev.xjcore.trail
import java.io.File
fun main(args:Array<String>){
 val graph=Roads(File("app/src/main/assets/wv/car.gz").inputStream())
 val pins=File(args.first()).readLines().map{val v=it.split(",");Mark(v[0].toDouble()/1e6,v[1].toDouble()/1e6)}
 check(pins.size>=2)
 check(runCatching{graph.plan(Mark(0.0,0.0),pins[0])}.isFailure)
 val t=RoadTrip(listOf(Mark(38.0,-81.0),Mark(38.001,-81.0),Mark(38.001,-80.999)),listOf("A","B"),pins[0],pins[1])
 check(t.steps[1].label.startsWith("Right"))
 check(t.match(Mark(38.0,-81.002),0.0).first>45)
 check(t.match(t.path[0],65.0).second>=65)
 println("PASS outside map, turn, deviation, monotone progress")
 for((a,b) in pins.zipWithNext()){
    runCatching{
        val trip=graph.plan(a,b)
        var at=0.0
        for(p in trip.path){val (d,x)=trip.match(p,at);check(d<35);at=x}
        check(trip.meters.last()-at<10)
        println("PASS "+trip.meters.last().toInt()+" m "+trip.steps.size+" steps")
    }.getOrThrow()
 }
}
