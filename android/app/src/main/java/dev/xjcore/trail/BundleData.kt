package dev.xjcore.trail

import java.io.*
import java.util.zip.*
import java.time.Instant

fun latestRide(dir:File)=dir.listFiles()?.filter{
    it.isFile && (it.name=="track.csv" || (it.name.startsWith("ride-") && it.extension=="csv"))
}?.maxByOrNull{maxOf(it.lastModified(),it.motion().lastModified())}

fun diagnosticArchive(output:OutputStream,ride:File,hardware:String,system:String){
    val source=ride.motion()
    val gpsSize=ride.length()
    val motionSize=source.length()
    require(gpsSize>0 || motionSize>0){"Empty recording"}
    val fixes=ArrayList<Fix>()
    var bad=0
    if(gpsSize>0)ride.forEachLine{parseFix(it)?.let(fixes::add)?:run{bad++}}
    val counts=sortedMapOf<String,Long>()
    var version="Unknown"
    var first=Long.MAX_VALUE
    var last=0L
    var start:Instant?=null
    if(motionSize>0)source.forEachLine{line->
        val a=line.indexOf(',')
        val b=line.indexOf(',',a+1)
        val c=line.indexOf(',',b+1)
        if(a>0 && b>a && c>b){
            val time=line.substring(b+1,c).toLongOrNull()
            if(time!=null){
                val event=line.substring(a+1,b)
                counts[event]=(counts[event]?:0L)+1
                version=line.substring(0,a)
                first=minOf(first,time);last=maxOf(last,time)
                if(event=="start")start=line.substringAfterLast(',').toLongOrNull()?.let{Instant.ofEpochMilli(it)}
            }
        }
    }
    val expected=listOf("accel_m_s2","gyro_rad_s","linear_m_s2","gravity_m_s2","magnetic_uT","pressure_hPa","gnss_counts","fix_quality")
    val report=buildString{
        appendLine("XJ Drive • single-session diagnostics • 0.11.3")
        appendLine("Recording: ${ride.nameWithoutExtension} • motion format $version")
        appendLine("Session start UTC: ${start?:fixes.firstOrNull()?.let{Instant.ofEpochMilli(it.t)}?:"Unavailable"}")
        if(last>=first)appendLine("Elapsed event span (seconds): ${(last-first)/1e9}")
        appendLine("Exported UTC: ${Instant.now()}")
        appendLine("GPS fixes: ${fixes.size} • unreadable GPS rows: $bad")
        if(fixes.isEmpty())appendLine("No usable GPS fixes. GPX omitted.")
        else with(fixes.summary()){
            appendLine("Distance meters: raw $raw / adjusted $adjusted")
            appendLine("Milliseconds: moving $moving / stopped $stopped / unknown $unknown")
        }
        if(motionSize==0L)appendLine("No motion log available.")
        appendLine("Event counts")
        counts.forEach{(k,v)->appendLine("$k $v")}
        appendLine("No samples: "+expected.filterNot{it in counts}.joinToString().ifEmpty{"none"})
        appendLine("motion.csv uses elapsed_ns for alignment. fix_quality = ellipsoid altitude, vertical and horizontal uncertainty in meters. gnss_counts = satellites reported, satellites used, signals. pressure_hPa uses x. Other vectors use phone axes.")
        appendLine("gps-raw.csv preserves original GPS records without an added header. UTC ms, latitude, longitude, accuracy m, speed m/s, optional gyro summary.")
        appendLine("Private location data. Hardware and system describe export time only.")
    }
    ZipOutputStream(output.buffered()).use{z->
        fun part(name:String,write:()->Unit){z.putNextEntry(ZipEntry(name));write();z.closeEntry()}
        if(motionSize>0)part("motion.csv"){source.inputStream().use{check(it.copyTo(z)==motionSize)}}
        if(gpsSize>0)part("gps-raw.csv"){ride.inputStream().use{check(it.copyTo(z)==gpsSize)}}
        if(fixes.isNotEmpty())part("track.gpx"){z.write(fixes.gpx().toByteArray())}
        part("hardware.txt"){z.write(hardware.toByteArray())}
        part("system.txt"){z.write(system.toByteArray())}
        part("summary.txt"){z.write(report.toByteArray())}
    }
}
