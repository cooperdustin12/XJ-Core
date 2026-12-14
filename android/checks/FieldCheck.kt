package dev.xjcore.trail
import kotlin.math.*
fun main(){
    for(i in -90..90){
        val a=Math.toRadians(i.toDouble())
        val g=floatArrayOf((sin(a)*9.81).toFloat(),0f,(cos(a)*9.81).toFloat())
        check(abs(FieldMath.tilt(g,0)-i)<0.001)
        check(FieldMath.tilt(g,1)==0.0)
    }
    check(FieldMath.deltaFeet(1000.0,1000.0)==0.0)
    check(FieldMath.deltaFeet(1013.25,898.75) in 3278.0..3284.0)
    check(FieldMath.deltaFeet(950.0,960.0)<0)
    for(i in 0..359){
        val (x,y)=FieldMath.point(i.toFloat(),0f)
        check(abs(x*x+y*y-1)<1e-5)
        check(FieldMath.point(i.toFloat(),90f).let{it.first==0f&&it.second==0f})
    }
    check(FieldMath.point(0f,0f).second == -1f)
    check(FieldMath.point(90f,0f).first == 1f)
    println("PASS synthetic tilt, pressure change and sky coordinates")
}
