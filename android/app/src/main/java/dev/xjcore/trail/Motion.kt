package dev.xjcore.trail

import java.util.Locale
import java.io.File
import kotlin.math.*

fun File.motion()=File(parentFile,nameWithoutExtension+".imu")

class Channel(val label:String,val unit:String) {
    var state="Unavailable"
    var last=0L
    var count=0L
    private var first=0L
    private var xyz=""
    fun add(t:Long,v:FloatArray){
        if(count==0L)first=t
        last=t
        count++
        val f=if(unit=="°/s")180/PI else 1.0
        xyz=String.format(Locale.US,"%+.2f   %+.2f   %+.2f",v[0]*f,v[1]*f,v[2]*f)
    }
    fun display(now:Long):String{
        if(count==0L)return "$label   •   $state"
        val hz=if(last>first)(count-1)*1e9/(last-first) else 0.0
        val health=if(now-last>1500000000L)"STALE" else "Live"
        return String.format(Locale.US,"%s   •   %s   %.1f Hz   •   %d\n%s   %s",label,health,hz,count,xyz,unit)
    }
}

// Estimate a stationary gyro baseline only. Preserve raw data without correction.
class Baseline {
    var message="Set phone on a stable surface"
    private var start=0L
    private val sum=DoubleArray(3)
    private val last=LongArray(2)
    private val n=IntArray(2)
    private val ref=DoubleArray(3)
    fun begin(now:Long){
        start=now
        n.fill(0)
        last.fill(now)
        sum.fill(0.0)
        message="Hold still for 5 seconds"
    }
    fun tick(now:Long){
        if(start!=0L && last.any{now-it>600000000L})fail("Missing samples")
    }
    private fun fail(reason:String){start=0;message="$reason • retry"}
    fun feed(t:Long,gyro:Boolean,v:FloatArray):DoubleArray?{
        if(start==0L || t<start)return null
        val k=if(gyro)0 else 1
        if(t-last[k]>600000000L){fail("Sensor gap");return null}
        last[k]=t
        val norm=sqrt((0..2).sumOf{v[it].toDouble()*v[it]})
        if(!gyro && n[k]==0)for(i in 0..2)ref[i]=v[i].toDouble()
        if(if(gyro)norm>0.05 else abs(norm-9.81)>0.45 || (0..2).any{abs(v[it]-ref[it])>0.35}){
            fail("Movement detected")
            return null
        }
        n[k]++
        if(gyro)for(i in 0..2)sum[i]+=v[i].toDouble()
        if(last.minOrNull()!!-start<5000000000L)return null
        start=0
        if(n.any{it<60}){fail("Too few samples");return null}
        val b=DoubleArray(3){sum[it]/n[0]}
        message=String.format(Locale.US,"Baseline saved • %.3f / %.3f / %.3f °/s",Math.toDegrees(b[0]),Math.toDegrees(b[1]),Math.toDegrees(b[2]))
        return b
    }
}

// Rotation is evidence of movement, not proof the phone has been picked up.
class MotionWindow {
    var state="Collecting motion";private set
    private var start=0L
    private var last=0L
    private var n=0
    private var energy=0.0
    private var angle=0.0
    private var rate=0.0
    private var count=0
    private var prior=0L
    fun acceleration(t:Long){
        if(prior>0 && t>prior){
            if(t-prior>2000000000L){count=0;rate=0.0}
            else if(++count>=20){rate=count*1e9/(t-prior);count=0;prior=t}
        }else prior=t
        if(rate==0.0&&count==0)prior=t
    }
    fun display(t:Long):String{
        val hz=if(t-prior in 0..2000000000L)rate.roundToInt() else 0
        return (if(last==0L||t-last>2000000000L)"Motion unavailable" else state)+
            "  ·  "+if(hz>0)"Accel $hz Hz" else "Accel —"
    }
    fun gyro(t:Long,v:FloatArray):String?{
        if(t<=last)return null
        val gap=t-last
        if(start==0L||gap>500000000L){start=t;n=0;energy=0.0;angle=0.0;state="Collecting motion"}
        val p=(0..2).sumOf{v[it].toDouble().pow(2)}
        if(n>0)angle+=sqrt(p)*gap/1e9
        energy+=p;n++;last=t
        if(t-start<3000000000L)return null
        val spin=sqrt(energy/n)
        state=when{
            n<15->"Sparse motion"
            angle>1.2->"Possible handling"
            spin>.08->"Rotating"
            else->"Low rotation"
        }
        n=0;energy=0.0;angle=0.0;start=t
        return "$spin,$angle,$rate"
    }
}
