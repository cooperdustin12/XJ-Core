package dev.xjcore.trail

import android.app.Activity
import android.hardware.*
import android.os.SystemClock
import android.view.Surface
import kotlin.math.*

data class Heading(val degrees:Double?,val axis:String,val source:String,val status:String,
                   val field:Double?=null,val error:Double?=null){
    fun title()=degrees?.let{CompassMath.label(it)+" magnetic · "+axis}?:status
}

object CompassMath {
    fun wrap(d:Double)=((d%360)+360)%360
    fun delta(from:Double,to:Double)=wrap(to-from+180)-180
    fun label(d:Double):String{
        val n=wrap(d).roundToInt()%360
        val wind="N NNE NE ENE E ESE SE SSE S SSW SW WSW W WNW NW NNW".split(" ")[(n/22.5).roundToInt()%16]
        return n.toString().padStart(3,'0')+"° "+wind
    }
    // Rows of R are east, north and up. Columns are the natural device axes.
    fun vector(r:FloatArray,rotation:Int,camera:Boolean):Pair<Double,Double>{
        val (col,sign)=when{
            camera->2 to -1.0
            rotation==Surface.ROTATION_90->0 to 1.0
            rotation==Surface.ROTATION_180->1 to -1.0
            rotation==Surface.ROTATION_270->0 to -1.0
            else->1 to 1.0
        }
        val east=r[col]*sign
        val north=r[3+col]*sign
        return wrap(Math.toDegrees(atan2(east,north))) to hypot(east,north)
    }
}

class HeadingFilter {
    private var previous:Double?=null
    private var reference=""
    private var last=0L
    private var camera=false
    fun reset(){previous=null;camera=false;last=0}
    fun project(r:FloatArray,rotation:Int,time:Long,source:String,field:Double?,error:Double?):Heading{
        val top=CompassMath.vector(r,rotation,false)
        if(top.second<.48)camera=true else if(top.second>.66)camera=false
        val axis=if(camera)"Rear camera" else "Screen top"
        val raw=if(camera)CompassMath.vector(r,rotation,true) else top
        if(!raw.first.isFinite() || raw.second !in .32..1.01){
            reset()
            return Heading(null,axis,source,"Reposition phone",field)
        }
        val key="$axis/$rotation/$source"
        val old=previous
        val angle=if(old==null || key!=reference || time-last !in 0L..1000L)raw.first
            else CompassMath.wrap(old+CompassMath.delta(old,raw.first)*(1-exp(-(time-last)/115.0)))
        previous=angle;reference=key;last=time
        return Heading(angle,axis,source,"Tracking",field,error)
    }
}

/** Foreground-only subscription. No game rotation vector, which has no north reference. */
class PhoneCompass(private val activity:Activity):SensorEventListener{
    private val manager=activity.getSystemService(SensorManager::class.java)
    private val registered=mutableSetOf<Int>()
    private data class Reading(val v:FloatArray,val at:Long,val quality:Int)
    private val samples=mutableMapOf<Int,Reading>()
    private val filter=HeadingFilter()
    private var gravity=Sensor.TYPE_GRAVITY
    private val mag=Sensor.TYPE_MAGNETIC_FIELD
    private val rv=Sensor.TYPE_ROTATION_VECTOR
    fun start(){
        if(registered.isNotEmpty())return
        fun add(type:Int):Boolean{
            val sensor=manager.getDefaultSensor(type)?:return false
            if(!manager.registerListener(this,sensor,40000))return false
            registered.add(type)
            return true
        }
        add(rv);add(mag)
        gravity=if(add(Sensor.TYPE_GRAVITY))Sensor.TYPE_GRAVITY else Sensor.TYPE_ACCELEROMETER.also{add(it)}
    }
    fun stop(){
        manager.unregisterListener(this)
        registered.clear();samples.clear();filter.reset()
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){
        sensor?.type?.let{t->samples[t]?.let{samples[t]=it.copy(quality=accuracy)}}
    }
    override fun onSensorChanged(e:SensorEvent){
        val type=e.sensor.type
        if(type !in registered || e.values.size<3 || e.values.take(3).any{!it.isFinite()})return
        val time=e.timestamp/1000000
        val old=samples[type]
        if(old!=null && time<old.at)return
        val v=e.values.clone()
        if(type==Sensor.TYPE_ACCELEROMETER && old!=null && time-old.at<300)
            for(i in 0..2)v[i]=.82f*old.v[i]+.18f*v[i]
        samples[type]=Reading(v,time,e.accuracy)
    }
    fun read():Heading{
        val now=SystemClock.elapsedRealtime()
        fun fresh(t:Int)=samples[t]?.takeIf{now-it.at in 0L..1200L}
        val m=fresh(mag)
        val field=m?.let{FieldMath.magnitude(it.v)}
        fun unavailable(msg:String):Heading{
            filter.reset()
            return Heading(null,"","",msg,field)
        }
        if(rv !in registered && mag !in registered)return unavailable("No compass sensor")
        if(field!=null && field !in 20.0..75.0)return unavailable("Magnetic interference")
        if(m!=null && m.quality<2)return unavailable("Low magnetic accuracy")
        if(mag in registered && m==null)return unavailable("Waiting for magnetic field")
        val r=FloatArray(9)
        val fused=fresh(rv)
        val error=fused?.v?.getOrNull(4)?.takeIf{it.isFinite() && it>=0}?.let{Math.toDegrees(it.toDouble())}
        val rotation=activity.window.decorView.display?.rotation?:Surface.ROTATION_0
        if(fused!=null && fused.quality>=2 && fused.v.take(4).all{it.isFinite()}){
            if(error!=null && error>35)return unavailable("Low heading accuracy")
            SensorManager.getRotationMatrixFromVector(r,fused.v)
            return filter.project(r,rotation,now,"Rotation vector",field,error)
        }
        val g=fresh(gravity)
        if(m==null || g==null)return unavailable("Waiting for orientation")
        if(abs(m.at-g.at)>300 || FieldMath.magnitude(g.v) !in 8.3..11.3)
            return unavailable("Hold steady")
        if(!SensorManager.getRotationMatrix(r,null,g.v,m.v))return unavailable("Weak horizontal field")
        return filter.project(r,rotation,now,if(gravity==1)"Filtered accel + field" else "Gravity + field",field,null)
    }
}
