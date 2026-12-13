package dev.xjcore.trail

import java.time.Instant
import kotlin.math.*

data class Fix(val t: Long, val lat: Double, val lon: Double, val accuracy: Float, val speed: Float?=null) {
    fun valid() = t > 0 && lat in -90.0..90.0 && lon in -180.0..180.0 && accuracy > 0 && accuracy <= 35
    fun distance(q: Fix): Double {
        val d = PI / 180
        val a = sin((q.lat-lat)*d/2).pow(2) + cos(lat*d)*cos(q.lat*d)*sin((q.lon-lon)*d/2).pow(2)
        return 12742000 * asin(sqrt(a.coerceIn(0.0,1.0)))
    }
    fun line() = "$t,$lat,$lon,$accuracy,${speed?:""}"
}

fun parseFix(s: String): Fix? {
    val v = s.split(',')
    if(v.size !in 4..5) return null
    return Fix(v[0].toLongOrNull() ?: return null, v[1].toDoubleOrNull() ?: return null,
        v[2].toDoubleOrNull() ?: return null,v[3].toFloatOrNull() ?: return null,v.getOrNull(4)?.toFloatOrNull()?.takeIf { it.isFinite() && it>=0 }).takeIf { it.valid() }
}

fun List<Fix>.gpx() = buildString {
    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    appendLine("""<gpx xmlns:xj="urn:xjcore:field:1" version="1.1" creator="XJ Trail" xmlns="http://www.topografix.com/GPX/1/1"><trk><name>XJ Trail</name><trkseg>""")
    for ((i,p) in this@gpx.withIndex()) {
        if(i>0 && p.t-this@gpx[i-1].t>15000) appendLine("</trkseg><trkseg>")
        appendLine("""<trkpt lat="${p.lat}" lon="${p.lon}"><time>${Instant.ofEpochMilli(p.t)}</time><extensions><xj:accuracy_m>${p.accuracy}</xj:accuracy_m>${p.speed?.let { "<xj:speed_mps>$it</xj:speed_mps>" } ?: ""}</extensions></trkpt>""")
    }
    appendLine("</trkseg></trk></gpx>")
}

data class Summary(val raw:Double, val adjusted:Double, val moving:Long,
                   val stopped:Long, val unknown:Long)

fun List<Fix>.summary():Summary {
    var raw=0.0
    var adjusted=0.0
    var moving=0L
    var stopped=0L
    var unknown=0L
    for(i in 1 until size){
        val a=this[i-1]; val b=this[i]; val ms=b.t-a.t
        if(ms<=0)continue
        if(ms>15000){unknown+=ms;continue}
        val d=a.distance(b)
        raw+=d
        // Keep real crawl distances. Suppress only mutually stationary
        // fixes whose reported uncertainty circles overlap.
        if(a.speed==0f && b.speed==0f && d<=a.accuracy+b.accuracy){
            stopped+=ms
        }else{
            adjusted+=d
            if(a.speed==null||b.speed==null||(a.speed==0f&&b.speed==0f)) unknown+=ms
            else moving+=ms
        }
    }
    return Summary(raw,adjusted,moving,stopped,unknown)
}

fun archiveCurrent(log:java.io.File) {
    if(!log.exists()) return
    val name="ride-${log.lastModified()}-${java.util.UUID.randomUUID()}.csv"
    val dest=java.io.File(log.parentFile,name)
    check(!dest.exists() && log.renameTo(dest))
}
