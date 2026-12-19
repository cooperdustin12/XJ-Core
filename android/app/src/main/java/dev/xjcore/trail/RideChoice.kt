package dev.xjcore.trail

import java.io.File
import java.util.*

data class RideChoice(val file:File,val time:Long,val description:String)
fun describeRide(f:File):RideChoice {
    var start=0L
    var end=0L
    var meters=0.0
    var previous:Fix?=null
    var gaps=0
    var missing=0L
    var count=0
    val motion=f.motion()
    if(motion.isFile)runCatching{
        motion.bufferedReader().use{reader->
            repeat(6){
                val line=reader.readLine()?:return@use
                if(line.contains(",start,")){
                    start=line.substringAfterLast(',').toLongOrNull()?:0L
                    return@use
                }
            }
        }
    }
    f.forEachLine{line->
        parseFix(line)?.let{fix->
            if(start==0L)start=fix.t
            previous?.let{p->if(fix.t-p.t in 1L..15000L)meters+=p.distance(fix) else if(fix.t-p.t>15000){gaps++;missing+=fix.t-p.t}}
            previous=fix;end=fix.t;count++
        }
    }
    val whenMs=if(start>0)start else maxOf(f.lastModified(),motion.lastModified())
    val stamp=java.text.SimpleDateFormat("MMM d, yyyy   h:mm:ss a",Locale.US).format(Date(whenMs))
    val seconds=maxOf(0L,end-start)/1000
    val detail=if(count==0)"No GPS fixes" else String.format(Locale.US,"%d:%02d  •  %.2f mi raw  •  %d fixes",seconds/60,seconds%60,meters/1609.344,count)
    val quality=when{
        count<2->"Insufficient GPS"
        gaps==0->"No internal GPS gaps >15s"
        else->"$gaps GPS gaps • ${missing/60000}m ${missing/1000%60}s"
    }
    val kind=if(motion.length()>0)"Motion" else "GPS only"
    return RideChoice(f,whenMs,"$stamp\n$detail\n$quality\n$kind  •  …"+f.nameWithoutExtension.takeLast(6))
}

// Bound work on the document picker path to a few lines, even for long recordings.
fun File.archiveName():String{
    val start=runCatching{motion().bufferedReader().useLines{lines->
        lines.take(6).firstOrNull{it.contains(",start,")}?.substringAfterLast(',')?.toLongOrNull()
    }}.getOrNull()?:runCatching{bufferedReader().use{it.readLine()?.substringBefore(',')?.toLongOrNull()}}.getOrNull()?:lastModified()
    val stamp=java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss",Locale.US).format(Date(start))
    return "XJ-${stamp}-${nameWithoutExtension.takeLast(6)}.zip"
}
