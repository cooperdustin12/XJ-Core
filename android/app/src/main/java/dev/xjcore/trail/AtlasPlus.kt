package dev.xjcore.trail

import android.content.res.AssetManager
import android.graphics.*
import java.util.zip.GZIPInputStream
import kotlin.math.*

/** Match whole rings, never the nearest building across different OSM snapshots. */
class Ring(val xy:IntArray){
    override fun hashCode()=xy.contentHashCode()
    override fun equals(other:Any?)=other is Ring && xy.contentEquals(other.xy)
}
data class Roof(val ground:Int,val meters:Float)
class AtlasPlus(val south:Int,val west:Int,var image:Bitmap?){
    val roofs=HashMap<Ring,Roof>()
    val tracks=ArrayList<Shape>()
    val lanes=ArrayList<Shape>()
    companion object{
        fun read(a:AssetManager,key:String,files:Set<String>,image:Bitmap?=null):AtlasPlus{
            val (_,y,x)=key.split('_')
            val tile=AtlasPlus(y.toInt(),x.toInt(),image)
            if("$key.gz" in files)GZIPInputStream(a.open("wv/atlas/$key.gz")).bufferedReader().useLines{rows->
                rows.forEach{row->
                    val (type,label,raw)=row.split('\t')
                    val xy=raw.split(',').map{it.toInt()}.toIntArray()
                    when(type){
                        "B"->tile.roofs[Ring(xy)]=Roof(label.substringBefore(' ').toInt(),label.substringAfter(' ').toFloat())
                        "T"->tile.tracks.add(Shape(2,label,xy))
                        "L"->tile.lanes.add(Shape(37,label,xy))
                    }
                }
            }
            return tile
        }
    }
    fun photo(c:Canvas,x:(Int)->Float,y:(Int)->Float){
        val bitmap=image?:return
        val dst=RectF(x(west*100000),y((south+1)*100000),x((west+1)*100000),y(south*100000))
        c.drawBitmap(bitmap,null,dst,Paint(Paint.FILTER_BITMAP_FLAG).apply{alpha=196})
    }
}

class CityBlocks {
    private val wall=Path()
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    fun draw(c:Canvas,path:Path,xy:IntArray,roof:Roof?,s:Double,x:(Int)->Float,y:(Int)->Float){
        // Oblique projection with compressed vertical scale. Keep roads at map coordinates.
        val lift=((roof?.meters?.takeIf{it>0}?:5f)*s*.48).coerceIn(1.5,30.0).toFloat()
        val dx=lift*.34f
        val dy= -lift
        pen.style=Paint.Style.FILL
        pen.color=0x82050d13.toInt()
        c.save()
        c.translate(-lift*.6f,lift*.45f)
        c.drawPath(path,pen)
        c.restore()
        for(i in 2 until xy.size step 2){
            val a=x(xy[i-1]);val b=y(xy[i-2])
            val u=x(xy[i+1]);val v=y(xy[i])
            wall.rewind()
            wall.moveTo(a,b);wall.lineTo(u,v);wall.lineTo(u+dx,v+dy);wall.lineTo(a+dx,b+dy);wall.close()
            pen.color=if(abs(u-a)>abs(v-b))0xff405463.toInt() else 0xff253846.toInt()
            c.drawPath(wall,pen)
        }
        path.offset(dx,dy)
        val tone=((roof?.ground?:250)/35).coerceIn(0,32)
        pen.color=Color.rgb(83+tone,105+tone,120+tone)
        c.drawPath(path,pen)
        pen.style=Paint.Style.STROKE;pen.strokeWidth=.85f;pen.color=0xff9bb7c8.toInt()
        c.drawPath(path,pen)
    }
}

object AddressBook {
    private val suffix=mapOf("st" to "street","ave" to "avenue","rd" to "road","blvd" to "boulevard",
        "ln" to "lane","dr" to "drive","ct" to "court","hwy" to "highway","pkwy" to "parkway")
    private val split=Regex("[^a-z0-9]+")
    private fun words(s:String)=s.lowercase().split(split).filter{it.isNotEmpty() && it!="wv"}.map{suffix[it]?:it}
    @Volatile private var index:Map<String,List<String>>?=null
    @Synchronized private fun load(a:AssetManager)=index?:GZIPInputStream(a.open("wv/atlas/addresses.gz"))
        .bufferedReader().useLines{lines->lines.groupBy{it.substringBefore('\t').lowercase()}}.also{index=it}
    fun matches(query:String,street:String,city:String,zip:String):Boolean{
        val tokens=words(query)
        if(tokens.isEmpty() || '#' in query)return false
        val address=words(street)
        val postal=words(zip)
        val locality=words(city)
        // Complete street first, then optional locality and ZIP in source order.
        // Only the final alphabetic word can be a type-ahead prefix.
        return listOf(address+locality+postal,address+postal).any{candidate->
            tokens.size<=candidate.size && tokens.indices.all{i->
                val t=tokens[i]
                candidate[i]==t || (i==tokens.lastIndex && t.length>=3 &&
                    t.all{it.isLetter()} && candidate[i].startsWith(t))
            }
        }
    }
    fun find(a:AssetManager,q:String,origin:Mark?):List<Place>{
        val number=q.trim().substringBefore(' ').lowercase()
        if(number.firstOrNull()?.isDigit()!=true || ' ' !in q.trim())return emptyList()
        val tokens=words(q.trim().substringAfter(' '))
        if(tokens.isEmpty())return emptyList()
        return load(a)[number].orEmpty().mapNotNull{row->
            val f=row.split('\t')
            if(!matches(q.trim().substringAfter(' '),f[1],f[2],f[3]))null else
                Place(f[0]+" "+f[1],listOf(f[2],f[3],"Mapped address").filter{it.isNotEmpty()}.joinToString(" · "),
                    Mark(f[4].toDouble()/1e6,f[5].toDouble()/1e6))
        }.sortedWith(compareByDescending<Place>{words(it.name.substringAfter(' '))==tokens}
            .thenBy{origin?.distance(it.p)?:0.0}).take(12)
    }
}

// Nearest footprints for the rotating HUD. Coordinates are local meters, never HTML or OSM text.
fun hudBlocks(a:AssetManager,origin:Mark):String{
    val files=a.list("wv/atlas").orEmpty().filter{it.endsWith(".gz")}.toSet()
    val found=HashMap<Ring,Roof>()
    for(key in cells(origin,3200.0,3200.0)){
        found.putAll(AtlasPlus.read(a,key,files).roofs)
    }
    fun point(v:IntArray,i:Int)=Mark(v[i]/1e6,v[i+1]/1e6)
    return found.entries.asSequence().filter{it.key.xy.size in 8..128}
        .map{origin.distance(point(it.key.xy,0)) to it}.filter{it.first<=1500}
        .sortedBy{it.first}.take(350).joinToString(",","[","]"){(_,entry)->
            val v=entry.key.xy
            val h=entry.value.meters.takeIf{it>0}?:5f
            (v.indices step 2).joinToString(",","[$h,","]"){i->
                val p=point(v,i)
                "${origin.east(p).roundToInt()},${-origin.north(p).roundToInt()}"
            }
        }
}

// Require an unambiguous endpoint and matching inbound road bearing.
fun approachLanes(tiles:List<AtlasPlus>,from:Mark,to:Mark):String?{
    if(from.distance(to)<6)return null
    val heading=from.heading(to)
    val codes=listOf("N","NE","E","SE","S","SW","W","NW")
    return tiles.asSequence().flatMap{it.lanes.asSequence()}.filter{
        val road=codes.indexOf(it.label.substringBefore(' '))
        road>=0 && abs((heading-road*45+540)%360-180)<=24 &&
            to.distance(Mark(it.minY/1e6,it.minX/1e6))<=8
    }.map{it.label}.singleOrNull()
}

fun laneIndex(a:AssetManager):AtlasPlus{
    val index=AtlasPlus(0,0,null)
    a.open("wv/lanes.tsv").bufferedReader().useLines{rows->
        rows.forEach{row->
            val (kind,label,point)=row.split('\t')
            val pair=point.split(',').map{it.toInt()}
            require(kind=="L" && pair.size==2 && label.isNotBlank())
            index.lanes.add(Shape(37,label,pair.toIntArray()))
        }
    }
    require(index.lanes.size==821)
    return index
}
