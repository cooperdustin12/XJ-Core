package dev.xjcore.trail
import java.time.Instant
import java.util.Locale
import kotlin.math.*

data class RescueFix(val p:Mark,val utc:Long,val accuracy:Float,val elapsed:Long=-1){
    init{require(utc>0 && accuracy.isFinite() && accuracy>0)}
    fun encode()="${p.lat},${p.lon},$utc,$accuracy"
    fun fresh(now:Long)=elapsed>=0 && now-elapsed in 0..10000L
    fun state(now:Long)=when{
        !fresh(now)->"LAST KNOWN • NOT LIVE"
        accuracy>25f->"RECENT • LOW ACCURACY"
        else->"RECENT GPS FIX"
    }
    fun stamp()=Instant.ofEpochMilli(utc).toString()
    fun coord()=String.format(Locale.US,"%.6f, %.6f",p.lat,p.lon)
    fun radius()="±${ceil(accuracy.toDouble()).toInt()} m"
    fun readback():String{
        fun one(x:Double,positive:String,negative:String):String{
            val total=round(abs(x)*36000).toInt()
            return String.format(Locale.US,"%d° %02d′ %04.1f″ %s",total/36000,total/600%60,total%600/10.0,if(x<0)negative else positive)
        }
        return one(p.lat,"N","S")+"\n"+one(p.lon,"E","W")
    }
    fun payload(now:Long)="XJ location snapshot • ${state(now)}\nWGS84 latitude, longitude\n${coord()}\nGPS accuracy estimate ${radius()}\nFix time UTC ${stamp()}"
    companion object{
        fun decode(raw:String?):RescueFix?=runCatching{
            val f=raw!!.split(',')
            require(f.size==4)
            RescueFix(Mark(f[0].toDouble(),f[1].toDouble()),f[2].toLong(),f[3].toFloat())
        }.getOrNull()
    }
}
fun firstLegBack(points:List<Fix>):List<Mark>{
    if(points.isEmpty())return emptyList()
    var start=points.lastIndex
    while(start>0 && points[start].t-points[start-1].t in 1..15000)start--
    return (points.lastIndex downTo start).map{Mark(points[it].lat,points[it].lon)}
}
