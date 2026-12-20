package dev.xjcore.trail

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

class CompassDial(ctx:Context):View(ctx){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;typeface=Typeface.DEFAULT_BOLD}
    private val mint=0xff7ee8d2.toInt()
    private val amber=0xffffbb66.toInt()
    private val pale=0xffd8e6ed.toInt()
    private var angle:Double?=null
    private var target:Double?=null
    private var north="MAGNETIC"
    fun update(degrees:Double?,reference:String,lock:Double?){
        if(angle==degrees && north==reference && target==lock)return
        angle=degrees;north=reference;target=lock
        contentDescription=degrees?.let{"${CompassMath.label(it)} $north"}?:"Compass unavailable"
        invalidate()
    }
    override fun onDraw(c:Canvas){
        val unit=min(width,height)/320f
        c.translate(width/2f,height/2f)
        c.scale(unit,unit)
        fun ring(radius:Float,color:Int,stroke:Float){
            pen.color=color;pen.style=Paint.Style.STROKE;pen.strokeWidth=stroke
            c.drawCircle(0f,0f,radius,pen)
            pen.style=Paint.Style.FILL
        }
        fun text(s:String,x:Float,y:Float,size:Float,color:Int){
            pen.color=color;pen.textSize=size
            c.drawText(s,x,y,pen)
        }
        pen.color=0xff101e28.toInt()
        c.drawCircle(0f,0f,146f,pen)
        ring(146f,0xff314959.toInt(),1.5f)
        ring(94f,0xff304553.toInt(),1f)
        val a=angle
        if(a!=null){
            c.save()
            c.rotate(-a.toFloat())
            for(i in 0 until 72){
                val major=i%9==0
                pen.color=if(i==0)amber else if(major)pale else 0xff587486.toInt()
                pen.strokeWidth=if(major)2.8f else 1.2f
                c.drawLine(0f,-140f,0f,if(major)-126f else if(i%3==0)-130f else -135f,pen)
                c.rotate(5f)
            }
            c.restore()
            for((i,name) in listOf("N","NE","E","SE","S","SW","W","NW").withIndex()){
                val theta=Math.toRadians(i*45-a)
                text(name,(112*sin(theta)).toFloat(),(-112*cos(theta)).toFloat()+5f,
                    if(i%2==0)18f else 12f,if(i==0)amber else pale)
            }
            target?.let{
                c.save();c.rotate((it-a).toFloat())
                pen.color=mint;c.drawCircle(0f,-146f,5f,pen);c.restore()
            }
            val label=CompassMath.label(a)
            text(label.substringBefore(' '),0f,10f,44f,Color.WHITE)
            text(label.substringAfter(' '),0f,-35f,21f,mint)
        }else text("—",0f,10f,40f,pale)
        text(north,0f,38f,11f,0xff99b3c4.toInt())
        pen.color=amber
        c.drawPath(Path().apply{moveTo(-7f,-157f);lineTo(7f,-157f);lineTo(0f,-143f);close()},pen)
    }
}
