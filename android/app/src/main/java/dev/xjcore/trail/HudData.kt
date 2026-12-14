package dev.xjcore.trail
import kotlin.math.*

fun direction(fixes:List<Fix>,bearing:Float?,fresh:Boolean):Double?{
    val end=fixes.lastOrNull()?:return null
    if(!fresh || (end.speed?:0f)<1.5f || end.accuracy>15f)return null
    if(bearing!=null && bearing.isFinite())return (bearing.toDouble()+360)%360
    for(i in fixes.lastIndex-1 downTo 0){
        val from=fixes[i]
        if(end.t-from.t>10000)break
        if(from.accuracy>15f || from.distance(end)<max(6.0,(end.accuracy+from.accuracy).toDouble()))continue
        val dx=sin(Math.toRadians(end.lon-from.lon))*cos(Math.toRadians(end.lat))
        val dy=sin(Math.toRadians(end.lat-from.lat))+sin(Math.toRadians(from.lat))*cos(Math.toRadians(end.lat))*(1-cos(Math.toRadians(end.lon-from.lon)))
        return (Math.toDegrees(atan2(dx,dy))+360)%360
    }
    return null
}
fun trace(fixes:List<Fix>):String{
    if(fixes.isEmpty())return "[]"
    val origin=fixes.first()
    val m=111194.93
    val stride=ceil(fixes.size/1200.0).toInt()
    return buildString{
        append('[')
        var gap=false
        for((i,f) in fixes.withIndex()){
            if(i>0 && f.t-fixes[i-1].t>15000)gap=true
            if(i%stride!=0 && i!=fixes.lastIndex)continue
            val east=(((f.lon-origin.lon+540)%360)-180)*m*cos(Math.toRadians(origin.lat))
            val north=(f.lat-origin.lat)*m
            if(i>0)append(',')
            append("[${east.roundToInt()},${north.roundToInt()},${if(gap)1 else 0}]")
            gap=false
        }
        append(']')
    }
}
