package dev.xjcore.trail

import kotlin.math.*

data class Vec(val x:Double,val y:Double,val z:Double) {
    operator fun plus(b:Vec)=Vec(x+b.x,y+b.y,z+b.z)
    operator fun times(k:Double)=Vec(x*k,y*k,z*k)
    fun dot(b:Vec)=x*b.x+y*b.y+z*b.z
    fun cross(b:Vec)=Vec(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x)
    val length get()=sqrt(dot(this))
    fun unit()=this*(1/length.coerceAtLeast(1e-9))
    // Rotate world up into the new phone frame via inverse delta quaternion.
    fun advance(rate:Vec,dt:Double):Vec{
        val half=-rate.length*dt/2
        val q=rate.unit()*sin(half)
        val tmp=q.cross(this)*2.0
        return (this+tmp*cos(half)+q.cross(tmp)).unit()
    }
}
class Tilt {
    var up:Vec?=null
        private set
    var bias=Vec(0.0,0.0,0.0)
    private var vertical=Vec(0.0,0.0,1.0)
    private var right=Vec(1.0,0.0,0.0)
    private var forward=Vec(0.0,1.0,0.0)
    private var gyro=0L
    private var accel=0L
    private var disturbed=0L
    var mounted=false
        private set
    fun status(now:Long)=when{
        up==null || gyro==0L || accel==0L -> "Waiting for both sensors"
        now-min(gyro,accel)>500000000L -> "Stale"
        now-disturbed<800000000L -> "Motion • uncertain"
        abs(up!!.dot(forward))>0.996 -> "Near vertical • roll uncertain"
        else -> "Tracking"
    }
    fun mount(now:Long):Boolean{
        val v=up?:return false
        if(status(now)!="Tracking" || v.z<0.45)return false
        vertical=v
        right=Vec(0.0,1.0,0.0).cross(v).unit()
        forward=v.cross(right).unit()
        mounted=true
        return true
    }
    // Phone on its long edge. Avoid the singularity of roll at vertical pitch.
    fun edgeAngle(now:Long):Double?{
        val v=up?:return null
        if(status(now) !in listOf("Tracking","Near vertical • roll uncertain") || abs(v.z)>.17)return null
        return Math.toDegrees(atan2(abs(v.y),abs(v.x)))
    }
    val pitch get()=Math.toDegrees(asin((up?.dot(forward)?:0.0).coerceIn(-1.0,1.0)))
    val roll get()=up?.let{ Math.toDegrees(atan2(-it.dot(right),it.dot(vertical))) }?:0.0
    fun feed(t:Long,isGyro:Boolean,v:Vec){
        if(isGyro){
            if(t<=gyro)return
            val dt=(t-gyro)*1e-9
            if(gyro!=0L && dt>0.25){up=null;disturbed=t}
            else if(gyro!=0L)up=up?.advance(v+bias*(-1.0),dt)
            gyro=t
        }else{
            if(t<=accel)return
            val dt=((t-accel)*1e-9).coerceAtMost(.1)
            accel=t
            if(abs(v.length-9.81)>1.0){disturbed=t;return}
            val measured=v.unit()
            val prev=up
            if(prev==null){up=measured;return}
            if(t-disturbed<250000000L)return
            val k=1-exp(-dt/0.65)
            up=if(prev.dot(measured)<-0.98)measured else (prev*(1-k)+measured*k).unit()
        }
    }
}
