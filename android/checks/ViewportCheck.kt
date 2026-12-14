package dev.xjcore.trail
import kotlin.math.*
fun main(){
    val v=Viewport()
    val cities=listOf(Mark(38.35,-81.63),Mark(39.63,-79.95),Mark(37.78,-81.19))
    v.fit(cities,360.0,340.0)
    for(p in cities){
        val (x,y)=v.project(p)
        check(abs(x)<160 && abs(y)<152)
        check(v.point(x,y).distance(p)<.01)
    }
    for(s in listOf(2.0,4.5,.25,10.0,.5)){
        val before=v.point(-76.0,85.0)
        v.scaleAt(-76.0,85.0,s)
        check(v.point(-76.0,85.0).distance(before)<.01)
    }
    check(locationQuery("38.35, -81.63")==cities.first())
    for(q in listOf("Walmart 25309","91,-81","NaN,-81","38.0,-199.3",""))check(locationQuery(q)==null)
    println("PASS map fit, point projection, pinch anchoring, coordinate parsing")
}
