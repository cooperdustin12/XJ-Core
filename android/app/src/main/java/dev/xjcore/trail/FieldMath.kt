package dev.xjcore.trail

import kotlin.math.*

object FieldMath {
    fun deltaFeet(base:Double, pressure:Double) =
        44330.0 * (1 - (pressure/base).pow(0.190295)) * 3.28084
    fun magnitude(v:FloatArray)=sqrt(v.take(3).sumOf{it.toDouble()*it})
    fun tilt(g:FloatArray, axis:Int)=Math.toDegrees(asin((g[axis]/magnitude(g)).coerceIn(-1.0,1.0)))
    fun point(az:Float,el:Float):Pair<Float,Float>{
        val a=Math.toRadians(az.toDouble())
        val radius=1-el.coerceIn(0f,90f)/90
        return radius*sin(a).toFloat() to -radius*cos(a).toFloat()
    }
}
