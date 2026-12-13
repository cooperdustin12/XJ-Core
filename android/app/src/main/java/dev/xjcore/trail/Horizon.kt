package dev.xjcore.trail
import android.content.Context
import android.graphics.*
import android.view.View
import android.os.SystemClock
import java.util.Locale

class Horizon(ctx:Context):View(ctx){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    override fun onDraw(c:Canvas){
        val a=Session.tilt
        val state=a.status(SystemClock.elapsedRealtimeNanos())
        val live=Session.active && a.up!=null && state!="Stale" && !state.startsWith("Waiting")
        val w=width.toFloat()
        val h=height.toFloat()
        val x=w/2
        val y=h*.46f
        val mint=0xff78efd0.toInt()
        val amber=0xffffca79.toInt()
        c.drawColor(0xff152d36.toInt())
        p.textAlign=Paint.Align.CENTER
        p.typeface=Typeface.DEFAULT_BOLD
        p.textSize=13*d
        if(live){
            c.save()
            c.clipRect(0f,30*d,w,h-48*d)
            c.translate(x,y)
            c.rotate(-a.roll.toFloat())
            c.translate(0f,a.pitch.toFloat()*2*d)
            p.color=0xff21556b.toInt()
            c.drawRect(-2*w,-3*h,2*w,0f,p)
            p.color=0xff654932.toInt()
            c.drawRect(-2*w,0f,2*w,3*h,p)
            p.color=Color.WHITE
            for(i in -90..90 step 5){
                val len=if(i==0)w else if(i%10==0)34*d else 17*d
                val yy=-i*2*d
                p.strokeWidth=if(i==0)2*d else d
                c.drawLine(-len,yy,len,yy,p)
            }
            c.restore()
            p.color=amber
            p.strokeWidth=3*d
            c.drawLine(x-58*d,y,x-10*d,y,p)
            c.drawLine(x+10*d,y,x+58*d,y,p)
            c.drawCircle(x,y,4*d,p)
            p.color=Color.WHITE
            p.textSize=16*d
            c.drawText(String.format(Locale.US,"PITCH  %+.1f°     ROLL  %+.1f°",a.pitch,a.roll),x,h-18*d,p)
        }else{
            p.color=Color.WHITE
            c.drawText(if(Session.active)state else "Start a trail to see tilt",x,y,p)
        }
        p.textSize=13*d
        p.color=if(state=="Tracking")mint else amber
        c.drawText(if(!Session.active)"TILT   /   PREVIEW" else (if(a.mounted)"MOUNT" else "PHONE")+"   •   "+state,x,20*d,p)
        if(Session.active)postInvalidateDelayed(50)
    }
}
