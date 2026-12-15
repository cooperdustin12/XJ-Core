package dev.xjcore.trail

import java.io.File
import java.util.*

data class RideChoice(val file:File,val time:Long,val description:String)
fun describeRide(f:File):RideChoice {
    var start=0L
    var end=0L
    var meters=0.0
    var previous:Fix?=null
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
            previous?.let{p->if(fix.t-p.t in 1L..15000L)meters+=p.distance(fix)}
            previous=fix;end=fix.t;count++
        }
    }
    val whenMs=if(start>0)start else maxOf(f.lastModified(),motion.lastModified())
    val stamp=java.text.SimpleDateFormat("MMM d, yyyy   h:mm:ss a",Locale.US).format(Date(whenMs))
    val seconds=maxOf(0L,end-start)/1000
    val detail=if(count==0)"No GPS fixes" else String.format(Locale.US,"%d:%02d  •  %.2f mi raw  •  %d fixes",seconds/60,seconds%60,meters/1609.344,count)
    val kind=if(motion.length()>0)"Motion" else "GPS only"
    return RideChoice(f,whenMs,"$stamp\n$detail\n$kind  •  …"+f.nameWithoutExtension.takeLast(6))
}
