package dev.xjcore.trail

import java.time.Instant
import kotlin.math.*

data class Fix(val t: Long, val lat: Double, val lon: Double, val accuracy: Float) {
    fun valid() = t > 0 && lat in -90.0..90.0 && lon in -180.0..180.0 && accuracy > 0 && accuracy <= 35
    fun distance(q: Fix): Double {
        val d = PI / 180
        val a = sin((q.lat-lat)*d/2).pow(2) + cos(lat*d)*cos(q.lat*d)*sin((q.lon-lon)*d/2).pow(2)
        return 12742000 * asin(sqrt(a.coerceIn(0.0,1.0)))
    }
    fun line() = "$t,$lat,$lon,$accuracy"
}

fun parseFix(s: String): Fix? {
    val v = s.split(',')
    if(v.size != 4) return null
    return Fix(v[0].toLongOrNull() ?: return null, v[1].toDoubleOrNull() ?: return null,
        v[2].toDoubleOrNull() ?: return null,v[3].toFloatOrNull() ?: return null).takeIf { it.valid() }
}

fun List<Fix>.gpx() = buildString {
    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    appendLine("""<gpx version="1.1" creator="XJ Trail" xmlns="http://www.topografix.com/GPX/1/1"><trk><name>XJ Trail</name><trkseg>""")
    for (p in this@gpx) appendLine("""<trkpt lat="${p.lat}" lon="${p.lon}"><time>${Instant.ofEpochMilli(p.t)}</time></trkpt>""")
    appendLine("</trkseg></trk></gpx>")
}
