package dev.xjcore.trail
fun main(){
 val a=Fix(1L,0.0,0.0,3f,8f)
 val b=a.copy(t=2001,lon=.0003)
 check(direction(listOf(a,b),null,true)==90.0)
 check(direction(listOf(a,b),46f,false)==null)
 check(direction(listOf(a,b.copy(speed=0f)),46f,true)==null)
 check(direction(listOf(a,b.copy(accuracy=17f)),46f,true)==null)
 check(direction(listOf(a,b.copy(t=20000)),null,true)==null)
 check(trace(listOf(a,b.copy(t=20000)))=="[[0,0,0],[33,0,1]]")
 check(trace(List(10000){a.copy(t=it.toLong())}).count{it=='['}<1203)
 println("PASS course, stale, stationary, accuracy, trace gaps and size")
}
