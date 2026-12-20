package dev.xjcore.trail

import java.io.*
import kotlin.math.*

data class Mark(val lat:Double,val lon:Double,val gap:Boolean=false){
    init { require(lat in -90.0..90.0 && lon in -180.0..180.0) }
    fun east(p:Mark)=((p.lon-lon+540)%360-180)*111195*cos(Math.toRadians(lat))
    fun north(p:Mark)=(p.lat-lat)*111195
    fun distance(p:Mark)=hypot(east(p),north(p))
    fun heading(p:Mark)=(Math.toDegrees(atan2(east(p),north(p)))+360)%360
    fun mix(p:Mark,t:Double)=Mark(lat+(p.lat-lat)*t,((lon+((p.lon-lon+540)%360-180)*t+540)%360)-180)
}
data class Route(val name:String,val color:Int,val points:List<Mark>){
    init {require(name.isNotBlank() && name.length<=60 && points.size in 2..100000)}
    val length=(1 until points.size).sumOf{if(points[it].gap)0.0 else points[it-1].distance(points[it])}
    fun write(out:OutputStream){
        DataOutputStream(out.buffered()).use{d->
            d.writeUTF(name);d.writeInt(color);d.writeInt(points.size)
            for(p in points){
                d.writeInt((p.lat*1e7).roundToInt());d.writeInt((p.lon*1e7).roundToInt());d.writeBoolean(p.gap)
            }
        }
    }
    companion object {
        fun read(input:InputStream)=DataInputStream(input.buffered()).use{d->
            val name=d.readUTF();val color=d.readInt();val n=d.readInt()
            require(n in 2..100000)
            Route(name,color,List(n){Mark(d.readInt()/1e7,d.readInt()/1e7,d.readBoolean())})
        }
    }
}
fun List<Mark>.backwards()=indices.reversed().map{i->this[i].copy(gap=getOrNull(i+1)?.gap==true)}
data class Cue(val label:String,val target:Mark?=null,val turn:String="")
class Guide(val path:List<Mark>){
    var index=0
    var fraction=0.0
    var done=false
    var blocked=false
    fun step(pos:Mark):Cue{
        if(done)return Cue("Finish reached")
        if(index==0){
            if(pos.distance(path.first())>16)return Cue("To start • direct",path.first())
            index=1
        }
        if(blocked)return Cue("Gap in recording • guidance paused")
        var best=Double.MAX_VALUE
        var segment=index
        var f=fraction
        var ahead=0.0
        for(i in index..path.lastIndex){
            val a=path[i-1];val b=path[i]
            if(b.gap || ahead>65)break
            val dx=a.east(b);val dy=a.north(b)
            val t=((dx*a.east(pos)+dy*a.north(pos))/max(0.001,dx*dx+dy*dy)).coerceIn(if(i==index)fraction else 0.0,1.0)
            val dist=pos.distance(a.mix(b,t))
            if(dist<best-0.05){best=dist;segment=i;f=t}
            ahead+=hypot(dx,dy)*(if(i==index)1-fraction else 1.0)
        }
        if(best==Double.MAX_VALUE){blocked=true;return Cue("Gap in recording • guidance paused")}
        if(best>25)return Cue("Off trace • check map")
        index=segment;fraction=f
        val here=path[index-1].mix(path[index],f)
        fun aheadAt(m:Double):Mark{
            var remaining=m;var prev=here
            for(i in index..path.lastIndex){
                if(path[i].gap)break
                val d=prev.distance(path[i])
                if(d>remaining)return prev.mix(path[i],remaining/d)
                remaining-=d;prev=path[i]
            }
            return prev
        }
        val next=aheadAt(12.0);val far=aheadAt(42.0)
        if(here.distance(next)<9 && pos.distance(next)<14 && here.distance(far)<10){
            var left=here.distance(path[index]);var i=index
            while(i<path.lastIndex && !path[i+1].gap && left<=10){left+=path[i].distance(path[i+1]);i++}
            if(left<=10){
                if(i==path.lastIndex){done=true;return Cue("Finish reached")}
                blocked=true;return Cue("Gap in recording • guidance paused")
            }
        }
        val change=(next.heading(far)-here.heading(next)+540)%360-180
        val bend=when{
            next.distance(far)<9 || here.distance(next)<8 || abs(change)<32 -> ""
            abs(change)>145 -> "Sharp bend"
            change>0 -> "Bends right"
            else -> "Bends left"
        }
        return Cue("On trace",aheadAt(24.0),bend)
    }
}

// Approximate straight-line distances. A GPS uncertainty circle has no useful bearing inside it.
fun Mark.directLabel(destination: Mark, accuracy: Float? = null): String {
    val meters = distance(destination)
    if (accuracy != null && meters <= accuracy) return "Within GPS accuracy"
    if (meters < 3) return "At reference point"
    val compass = listOf("N","NE","E","SE","S","SW","W","NW")
    val direction = compass[(heading(destination)/45).roundToInt() % 8]
    val range = if (meters < 160.9344) {
        "${(meters * 3.28084 / 10).roundToInt()*10} ft"
    } else String.format(java.util.Locale.US, "%.1f mi", meters/1609.344)
    return "$range $direction · direct"
}
