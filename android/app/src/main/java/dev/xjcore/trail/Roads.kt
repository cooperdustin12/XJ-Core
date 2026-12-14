package dev.xjcore.trail

import java.io.*
import java.util.PriorityQueue
import java.util.zip.GZIPInputStream
import kotlin.math.*

data class Step(val index:Int,val label:String)
class RoadTrip(val path:List<Mark>,val streets:List<String>,val origin:Mark,val destination:Mark){
    val meters=DoubleArray(path.size)
    val steps=ArrayList<Step>()
    init{
        for(i in 1..path.lastIndex)meters[i]=meters[i-1]+path[i-1].distance(path[i])
        steps.add(Step(0,"Start • "+streets.first()))
        for(i in 1 until streets.size){
            if(streets[i]==streets[i-1])continue
            var a=i-1;var b=i+1
            while(a>0 && meters[i]-meters[a]<15 && streets[a-1]==streets[i-1])a--
            while(b<path.lastIndex && meters[b]-meters[i]<15 && streets[b]==streets[i])b++
            val change=(path[i].heading(path[b])-path[a].heading(path[i])+540)%360-180
            val verb=when{
                abs(change)>150->"Sharp bend"
                change>32->"Right"
                change< -32->"Left"
                else->"Continue"
            }
            steps.add(Step(i,"$verb • "+streets[i]))
        }
        steps.add(Step(path.lastIndex,"End of mapped route"))
    }
    fun match(p:Mark,progress:Double):Pair<Double,Double>{
        var best=Double.MAX_VALUE
        var at=progress
        for(i in 1..path.lastIndex){
            if(meters[i]<progress-15)continue
            if(meters[i-1]>progress+180)break
            val a=path[i-1];val b=path[i]
            val x=a.east(b);val y=a.north(b)
            val f=((x*a.east(p)+y*a.north(p))/max(.001,x*x+y*y)).coerceIn(0.0,1.0)
            val dist=p.distance(a.mix(b,f))
            if(dist<best-.4){best=dist;at=meters[i-1]+f*(meters[i]-meters[i-1])}
        }
        return best to max(progress,at)
    }
}

class Roads(input:InputStream){
    private val xy:IntArray
    private val end:IntArray
    private val edges:IntArray
    private val names:Array<String>
    private val forbidden=HashMap<Int,MutableList<Pair<Int,Int>>>()
    init{
        val d=DataInputStream(GZIPInputStream(input.buffered(),65536).buffered(65536))
        val n=d.readInt();val e=d.readInt();val k=d.readInt();val b=d.readInt()
        xy=IntArray(n*2){d.readInt()}
        end=IntArray(n){d.readInt()}
        edges=IntArray(e*3){d.readInt()}
        repeat(b){
            val from=d.readInt();val via=d.readInt();val to=d.readInt()
            forbidden.getOrPut(via){ArrayList()}.add(from to to)
        }
        names=Array(k){val bytes=ByteArray(d.readInt());d.readFully(bytes);String(bytes,Charsets.UTF_8)}
        check(d.read()==-1)
        d.close()
    }
    private fun mark(i:Int)=Mark(xy[i*2]/1e6,xy[i*2+1]/1e6)
    private fun first(i:Int)=if(i==0)0 else end[i-1]
    private fun nearest(p:Mark,start:Boolean):Int{
        var best=Double.MAX_VALUE;var ix=-1
        val y=(p.lat*1e6).toInt();val x=(p.lon*1e6).toInt()
        for(i in end.indices){
            val dy=xy[2*i]-y;val dx=xy[2*i+1]-x
            if(abs(dy)>2500 || abs(dx)>3200 || (start && end[i]==first(i)))continue
            val dist=dy.toDouble()*dy+dx.toDouble()*dx*.61
            if(dist<best){ix=i;best=dist}
        }
        require(ix>=0 && mark(ix).distance(p)<=250){"No mapped car road within 250 m of "+if(start)"start" else "destination"}
        return ix
    }
    private class Node(val vertex:Int,val edge:Int,val time:Int,val score:Int):Comparable<Node>{
        override fun compareTo(other:Node)=score.compareTo(other.score)
    }
    // Incoming edges are distinct search states at restricted junctions.
    fun plan(a:Mark,b:Mark):RoadTrip{
        val start=nearest(a,true);val goal=nearest(b,false)
        require(start!=goal){"Both pins match the same road point"}
        val cost=IntArray(edges.size/3){Int.MAX_VALUE}
        val prev=IntArray(cost.size)
        val q=PriorityQueue<Node>()
        q.add(Node(start,-1,0,0))
        var count=0
        while(q.isNotEmpty()){
            if(++count%4096==0 && Thread.currentThread().isInterrupted)throw InterruptedException()
            val n=q.poll()!!
            if(n.edge>=0 && cost[n.edge]!=n.time)continue
            val u=n.vertex
            if(u==goal){
                val path=ArrayList<Mark>();val roads=ArrayList<String>()
                var e=n.edge
                while(e>=0){
                    path.add(mark(edges[e*3]));roads.add(names[edges[e*3+1]])
                    e=prev[e]
                }
                path.add(mark(start));path.reverse();roads.reverse()
                return RoadTrip(path,roads,a,b)
            }
            val parent=if(n.edge<0)-1 else if(prev[n.edge]<0)start else edges[prev[n.edge]*3]
            val bans=forbidden[u]
            for(i in first(u) until end[u]){
                val v=edges[3*i]
                if(v==parent || bans?.any{it.first==parent && it.second==v}==true)continue
                val time=n.time+edges[i*3+2]+if(n.edge>=0 && edges[i*3+1]!=edges[n.edge*3+1])45 else 0
                if(time>=cost[i])continue
                cost[i]=time;prev[i]=n.edge
                val dy=(xy[2*v]-xy[2*goal])*.111
                val dx=(xy[2*v+1]-xy[2*goal+1])*.087
                q.add(Node(v,i,time,time+(sqrt(dx*dx+dy*dy)/3.2).toInt()))
            }
        }
        error("No connected car route found • try a nearby road pin")
    }
}
