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
    val windows=sortedMapOf<Long,SensorSlice>()
    var originNs:Long?=null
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
                if(event=="start")originNs=time
                if(event=="linear_m_s2"||event=="gyro_rad_s"){
                    val dt=time-(originNs?:time)
                    if(originNs!=null && dt in 0L..604800000000000L){
                        val slice=windows.getOrPut(dt/10000000000L){SensorSlice()}
                        slice.add(event=="gyro_rad_s",line.substring(c+1))
                    }
                }
                if(event=="start")start=line.substringAfterLast(',').toLongOrNull()?.let{Instant.ofEpochMilli(it)}
            }
        }
    }
    val expected=listOf("accel_m_s2","gyro_rad_s","linear_m_s2","gravity_m_s2","magnetic_uT","pressure_hPa","gnss_counts","fix_quality")
    val report=buildString{
        appendLine("XJ Drive • single-session diagnostics • 0.11.10")
        appendLine("Recording: ${ride.nameWithoutExtension} • motion format $version")
        appendLine("Session start UTC: ${start?:fixes.firstOrNull()?.let{Instant.ofEpochMilli(it.t)}?:"Unavailable"}")
        if(last>=first)appendLine("Elapsed event span (seconds): ${(last-first)/1e9}")
        appendLine("Exported UTC: ${Instant.now()}")
        appendLine("GPS fixes: ${fixes.size} • unreadable GPS rows: $bad")
        if(fixes.isEmpty())appendLine("No usable GPS fixes. GPX omitted.")
        else with(fixes.summary()){
            val gaps=fixes.interruptions()
            appendLine("Internal GPS gaps >15s: ${gaps.size} • total ms ${gaps.sumOf{it.second-it.first}} • excludes startup and tail")
            gaps.forEach{(a,b)->appendLine("Gap ${Instant.ofEpochMilli(a)} to ${Instant.ofEpochMilli(b)} • ${b-a} ms")}
            appendLine("Distance meters: raw $raw / adjusted $adjusted")
            appendLine("Milliseconds: moving $moving / stopped $stopped / unknown $unknown")
        }
        if(motionSize==0L)appendLine("No motion log available.")
        appendLine("gps_health = fix age ms, accuracy m, state. gps_retry = age ms, blank, re-registration outcome.")
        appendLine("power_state = battery saver, device idle, battery optimization exemption (1=yes).")
        appendLine("rotation_window = gyro RMS rad/s, accumulated rotation rad, estimated accelerometer Hz. Motion alone cannot identify handling.")
        if(windows.isNotEmpty())appendLine("motion-windows.csv groups phone readings by elapsed 10s. GPS is matched by approximate UTC. Rotation and acceleration reflect phone and vehicle movement, not trail difficulty.")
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
        if(windows.isNotEmpty() && start!=null)part("motion-windows.csv"){
            val base=start!!.toEpochMilli()
            val out=z.bufferedWriter()
            out.appendLine("elapsed_s,approx_utc,gps_fixes,mean_speed_m_s,linear_samples,linear_rms_m_s2,peak_linear_m_s2,gyro_samples,gyro_rms_rad_s,quality")
            val gps=fixes.filter{it.t>=base}.groupBy{(it.t-base)/10000L}
            for((index,slice) in windows){
                val pts=gps[index].orEmpty()
                val speed=pts.mapNotNull{it.speed}.average().takeIf{it.isFinite()}
                val quality=when{
                    pts.size<3->"sparse_gps"
                    slice.n<60||slice.g<60->"sparse_motion"
                    slice.spin()>.25->"high_rotation"
                    speed==null->"speed_unknown"
                    speed<.5->"low_speed"
                    else->"moving"
                }
                out.appendLine("${index*10},${Instant.ofEpochMilli(base+index*10000)},${pts.size},${speed?:""},${slice.values()},$quality")
            }
            out.flush()
        }
        part("hardware.txt"){z.write(hardware.toByteArray())}
        part("system.txt"){z.write(system.toByteArray())}
        part("summary.txt"){z.write(report.toByteArray())}
    }
}

private class SensorSlice{
    var n=0
    var g=0
    private var linear=0.0
    private var gyro=0.0
    private var peak=0.0
    fun add(rotation:Boolean,fields:String){
        val parts=fields.split(',',limit=4)
        if(parts.size<3)return
        var p=0.0
        for(i in 0..2){val v=parts[i].toDoubleOrNull()?:return;p+=v*v}
        if(!p.isFinite())return
        if(rotation){gyro+=p;g++}else{linear+=p;n++;peak=maxOf(peak,p)}
    }
    fun spin()=kotlin.math.sqrt(gyro/g)
    fun values()=listOf(n,if(n>0)kotlin.math.sqrt(linear/n) else "",if(n>0)kotlin.math.sqrt(peak) else "",g,if(g>0)spin() else "").joinToString(",")
}
