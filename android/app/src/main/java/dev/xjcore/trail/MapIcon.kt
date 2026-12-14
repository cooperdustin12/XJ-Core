package dev.xjcore.trail

import android.graphics.*
import android.graphics.drawable.Drawable

/** Thin, density-independent symbols on a 24 unit grid. */
class MapIcon(private val key:String,private val size:Int,color:Int):Drawable(){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        style=Paint.Style.STROKE;strokeWidth=1.8f;strokeJoin=Paint.Join.ROUND
        strokeCap=Paint.Cap.ROUND;this.color=color
    }
    override fun getIntrinsicWidth()=size
    override fun getIntrinsicHeight()=size
    override fun setAlpha(alpha:Int){pen.alpha=alpha}
    override fun setColorFilter(filter:ColorFilter?){pen.colorFilter=filter}
    override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun draw(c:Canvas){
        c.save();c.translate(bounds.left.toFloat(),bounds.top.toFloat());c.scale(bounds.width()/24f,bounds.height()/24f)
        fun line(vararg p:Int){
            val path=Path()
            path.moveTo(p[0].toFloat(),p[1].toFloat())
            for(i in 2 until p.size step 2)path.lineTo(p[i].toFloat(),p[i+1].toFloat())
            c.drawPath(path,pen)
        }
        fun ring(x:Int,y:Int,r:Int)=c.drawCircle(x.toFloat(),y.toFloat(),r.toFloat(),pen)
        when(key){
            "Gauge"->{c.drawArc(2f,3f,22f,23f,145f,250f,false,pen);line(12,14,17,9);ring(12,14,1);line(7,19,17,19)}
            "Emergency"->{ring(12,12,10);line(7,12,17,12);line(12,7,12,17)}
            "Explore"->{line(2,5,9,2,15,5,22,2,22,19,15,22,9,19,2,22,2,5);line(9,2,9,19);line(15,5,15,22)}
            "Saved"->line(5,3,19,3,19,21,12,16,5,21,5,3)
            "Trails"->{line(2,20,10,4,14,12,17,7,22,20,2,20);line(7,10,10,12,13,10)}
            "Radio"->{ring(12,10,2);line(8,21,12,12,16,21);line(10,18,14,18)
                for(r in listOf(6f,10f))for(a in listOf(-39f,141f))c.drawArc(12-r,10-r,12+r,10+r,a,78f,false,pen)}
            "Music"->{ring(6,18,3);ring(17,15,3);line(9,18,9,6,20,3,20,15);line(9,9,20,6)}
            "Live"->line(2,12,6,12,10,3,14,21,18,12,22,12)
            "Menu"->for(y in listOf(6,12,18))line(3,y,21,y)
            "GPS"->{ring(12,12,7);ring(12,12,2);line(12,2,12,5);line(12,19,12,22);line(2,12,5,12);line(19,12,22,12)}
            "Nearby"->{ring(10,10,7);line(15,15,21,21)}
            "Drive"->line(12,2,21,21,12,17,3,21,12,2)
            "Drop pin"->{ring(12,9,2);c.drawArc(5f,2f,19f,16f,145f,250f,false,pen);line(6,13,12,22,18,13)}
        }
        c.restore()
    }
}
