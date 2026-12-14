package dev.xjcore.trail

import kotlin.math.*

class Viewport(var center:Mark=Mark(38.65,-80.55),var zoom:Double=.00072){
    fun project(p:Mark)=center.east(p)*zoom to -center.north(p)*zoom
    fun point(x:Double,y:Double)=Mark((center.lat-y/zoom/111195).coerceIn(-89.0,89.0),
        ((center.lon+x/zoom/111195/cos(Math.toRadians(center.lat))+540)%360)-180)
    fun scaleAt(x:Double,y:Double,ratio:Double){
        val anchor=point(x,y)
        zoom=(zoom*ratio).coerceIn(.00028,5.0)
        center=Mark((anchor.lat+y/zoom/111195).coerceIn(-89.0,89.0),anchor.lon)
        center=point(-x,0.0)
    }
    fun fit(points:List<Mark>,width:Double,height:Double){
        if(points.isEmpty())return
        val lo=Mark(points.minOf{it.lat},points.minOf{it.lon})
        val hi=Mark(points.maxOf{it.lat},points.maxOf{it.lon})
        center=lo.mix(hi,.5)
        zoom=min((width-84).coerceAtLeast(50.0)/max(160.0,lo.east(hi)),(height-84).coerceAtLeast(50.0)/max(160.0,lo.north(hi))).coerceIn(.00028,.55)
    }
}
fun locationQuery(q:String):Mark?{
    val parts=q.trim().split(Regex("\\s*,\\s*|\\s+"))
    if(parts.size!=2)return null
    return runCatching{Mark(parts[0].toDouble(),parts[1].toDouble())}.getOrNull()
}
