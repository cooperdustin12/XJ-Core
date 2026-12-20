package dev.xjcore.trail

import android.graphics.*
import android.location.Location
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.*

/** Geometry context only. Neither GPS nor the routing graph is snapped to these lines. */
fun nearbyRoads(items:List<Shape>,p:Mark,radius:Double):List<String>{
    val sx=.111195*cos(Math.toRadians(p.lat))
    val sy=.111195
    val lon=p.lon*1e6
    val lat=p.lat*1e6
    val names=mutableMapOf<String,Double>()
    for(f in items){
        if(f.kind !in 3..4 || f.label.isBlank() || f.label.startsWith("Restricted ",true))continue
        if((f.minX-lon)*sx>radius || (lon-f.maxX)*sx>radius ||
            (f.minY-lat)*sy>radius || (lat-f.maxY)*sy>radius)continue
        val v=f.xy
        var best=Double.MAX_VALUE
        for(i in 2 until v.size step 2){
            val ax=(v[i-1]-lon)*sx
            val ay=(v[i-2]-lat)*sy
            val dx=(v[i+1]-v[i-1])*sx
            val dy=(v[i]-v[i-2])*sy
            val t=(-(ax*dx+ay*dy)/max(.0001,dx*dx+dy*dy)).coerceIn(0.0,1.0)
            best=min(best,hypot(ax+t*dx,ay+t*dy))
        }
        if(best<=radius)names[f.label]=min(best,names[f.label]?:Double.MAX_VALUE)
    }
    val ordered=names.entries.sortedBy{it.value}
    return ordered.take(2).filter{it.value<=ordered.first().value+12}.map{it.key}
}

fun drawRoadCaption(c:Canvas,w:Float,bottom:Float,names:List<String>){
    if(names.isEmpty() || w<160 || bottom<65)return
    val ink=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.DEFAULT_BOLD;textSize=12f}
    val text=TextUtils.ellipsize("Near  "+names.joinToString("  ·  "),ink,w-48,TextUtils.TruncateAt.END).toString()
    val half=ink.measureText(text)/2+12
    ink.color=0xf00c202a.toInt()
    c.drawRoundRect(w/2-half,bottom-25,w/2+half,bottom,9f,9f,ink)
    ink.color=0xff9eecd9.toInt()
    ink.textAlign=Paint.Align.CENTER
    c.drawText(text,w/2,bottom-8,ink)
}

fun driveFix(l:Location?,nowMs:Long):Mark?=l?.takeIf{
    it.hasAccuracy() && it.accuracy in .01f..25f && it.elapsedRealtimeNanos>0 &&
        nowMs-it.elapsedRealtimeNanos/1000000 in 0L..6000L &&
        it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
}?.let{Mark(it.latitude,it.longitude)}

fun followScale(speed:Float,distance:Double):Double=when{
    distance<=120 -> .95
    distance<=300 -> .72
    speed>=23f -> .28
    speed>=12f -> .48
    else -> .75
}
