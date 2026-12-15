package dev.xjcore.trail

import java.io.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.*
import java.util.zip.GZIPInputStream
import kotlin.math.*

data class FieldSite(val group:String,val title:String,val notes:String,val p:Mark,val url:String,val counties:List<String>,val bounds:List<Double>)
class District(val index:Int,val rings:List<Shape>){
    fun contains(p:Mark):Boolean{
        val x=p.lon*1e6;val y=p.lat*1e6
        var inside=false
        for(r in rings){
            if(x<r.minX||x>r.maxX||y<r.minY||y>r.maxY)continue
            val v=r.xy
            for(i in 2 until v.size step 2){
                if((v[i]>y)!=(v[i-2]>y) && x<v[i+1]+(y-v[i])*(v[i-1]-v[i+1])/(v[i-2]-v[i]))inside=!inside
            }
        }
        return inside
    }
}
object FieldData{
    val landColors=linkedMapOf("US forest" to 0xff63c994.toInt(),"State forest" to 0xffa6ce54.toInt(),"Park" to 0xff63c8fb.toInt(),"NPS" to 0xffc999ff.toInt(),"Refuge" to 0xff46e1d6.toInt(),"Wild" to 0xffeedb78.toInt(),"Hunt" to 0xffffac55.toInt(),"Review" to 0xfffa9292.toInt())
    val groups=linkedMapOf("Land" to "WV lands","County" to "County lines","Wild" to "USFS wilderness","Refuge" to "Wildlife refuges","NPS" to "National Park Service","Hunt" to "Hunting WMAs","Ramp" to "Boat ramps","Access" to "Fishing access","Lake" to "Lakes","Trout" to "Trout streams","Gauge" to "USGS gauges","US forest" to "National forests","State forest" to "State forests","Park" to "State parks","Basin" to "Watersheds","Review" to "Other WMAs")
    @Volatile private var loaded:List<FieldSite>?=null
    private val cached=mutableMapOf<Int,List<District>>()
    @Synchronized fun sites(open:(String)->InputStream):List<FieldSite> = loaded?:open("wv/field.psv").bufferedReader().useLines{seq->
        seq.map{line->
            val a=line.split('|')
            FieldSite(a[0],a[1],a[2],Mark(a[3].toInt()/1e6,a[4].toInt()/1e6),a[5],a[6].split(",").filter{it.isNotEmpty()},a[7].split(",").map{it.toDouble()})
        }.toList()
    }.also{loaded=it}
    @Synchronized fun shapes(level:Int,open:(String)->InputStream)=cached.getOrPut(level){
        val n=sites(open).size
        DataInputStream(BufferedInputStream(GZIPInputStream(open("wv/field$level.gz")))).use{d->
            val result=ArrayList<District>()
            while(true){
                val i=d.readInt()
                if(i==-1)break
                require(i in 0 until n)
                val rings=d.readInt();require(rings in 1..50000)
                result.add(District(i,List(rings){
                    val count=d.readInt();require(count in 2..1000000)
                    Shape(0,"",IntArray(count*2){d.readInt()})
                }))
            }
            check(d.read()==-1)
            result
        }
    }
}
fun sky(p:Mark,day:LocalDate=LocalDate.now(ZoneId.of("America/New_York"))):String{
    val tz=ZoneId.of("America/New_York")
    val noon=day.atTime(12,0).atZone(tz)
    val gamma=2*PI*(day.dayOfYear-1)/day.lengthOfYear()
    val eq=229.18*(.000075+.001868*cos(gamma)-.032077*sin(gamma)-.014615*cos(2*gamma)-.040849*sin(2*gamma))
    val dec=.006918-.399912*cos(gamma)+.070257*sin(gamma)-.006758*cos(2*gamma)+.000907*sin(2*gamma)-.002697*cos(3*gamma)+.00148*sin(3*gamma)
    val lat=Math.toRadians(p.lat)
    val arc=Math.toDegrees(acos(cos(Math.toRadians(90.833))/(cos(lat)*cos(dec))-tan(lat)*tan(dec)))
    val mid=720-4*p.lon-eq+noon.offset.totalSeconds/60
    fun stamp(m:Double)=day.atStartOfDay().plusMinutes(m.roundToLong()).format(DateTimeFormatter.ofPattern("h:mm a",Locale.US))
    val cycles=(noon.toEpochSecond()-947182440L)/(86400*29.530588853)
    val phase=cycles-floor(cycles)
    val name=listOf("New moon","Waxing crescent","First quarter","Waxing gibbous","Full moon","Waning gibbous","Last quarter","Waning crescent")[(phase*8).roundToInt()%8]
    val sun=if(arc.isFinite())"Sunrise ${stamp(mid-4*arc)}   •   Sunset ${stamp(mid+4*arc)}" else "Sun times unavailable"
    return "$day  •  Eastern estimates\n$sun\n$name  ·  ~${((1-cos(phase*2*PI))*50).roundToInt()}% lit"
}
