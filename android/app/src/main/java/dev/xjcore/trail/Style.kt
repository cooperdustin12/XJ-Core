package dev.xjcore.trail

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.view.Gravity
import android.widget.*

object Style{
    val ink=0xff0b1015.toInt()
    val surface=0xff1b252e.toInt()
    val amber=0xffffb55a.toInt()
    val muted=0xffabbac4.toInt()
    val danger=0xffad303e.toInt()
    fun panel(density:Float,color:Int=surface):Drawable{
        val shape=GradientDrawable().apply{cornerRadius=12*density;setColor(color)}
        return RippleDrawable(ColorStateList.valueOf(0x32ffffff),shape,null)
    }
}
fun Activity.toMap(){
    startActivity(Intent(this,Home::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
}
fun Activity.pageHeader(name:String,extra:String?=null,click:()->Unit={}):LinearLayout{
    val ctx=this
    fun px(n:Int)=(resources.displayMetrics.density*n+.5f).toInt()
    val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setBackgroundColor(Style.ink)}
    fun nav(title:String,go:()->Unit){
        row.addView(TextView(ctx).apply{
            text=title;textSize=14f;gravity=Gravity.CENTER;minHeight=px(48);minWidth=px(48)
            setPadding(px(8),0,px(8),0);setTextColor(Style.amber);isFocusable=true
            background=Style.panel(resources.displayMetrics.density,Style.ink)
            setOnClickListener{go()}
        })
    }
    nav("‹ Back"){finish()}
    row.addView(TextView(ctx).apply{
        text=name;gravity=Gravity.CENTER;textSize=18f;typeface=Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE);setPadding(px(3),px(6),px(3),px(6))
    },LinearLayout.LayoutParams(0,-2,1f))
    if(extra!=null)nav(extra,click)
    nav("Map"){toMap()}
    return row
}
