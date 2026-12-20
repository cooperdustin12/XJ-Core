package dev.xjcore.trail

import android.content.res.AssetManager
import android.graphics.Canvas
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.*

class WestVirginia(private val assets:AssetManager){
    val extent=Atlas(Mark(37.0,-82.7),Mark(40.7,-77.6),emptyList())
    private val worker=Executors.newSingleThreadExecutor()
    private val levels=HashMap<Int,List<OutdoorArea>>()
    private var outdoors=emptyList<OutdoorArea>()
    private val known by lazy{assets.open("wv/index.txt").bufferedReader().useLines{lines->lines.map{it.substringBefore(" ")}.toSet()}}
    private val contextKeys by lazy{assets.open("wv/details.txt").bufferedReader().use{it.readLines().toSet()}}
    private val roadKeys by lazy{assets.list("wv/roads").orEmpty().toSet()}
    private fun tile(key:String):Atlas{
        val original=if(key in known)Atlas.read(assets.open("wv/$key.xjmap")) else Atlas(extent.sw,extent.ne,emptyList())
        val base=if("$key.gz" in roadKeys){
            val extra=Atlas.read(assets.open("wv/roads/$key.gz")).items
            // Overview lines come from the same OSM atlas. Detail files are review-only.
            val additions=if(key.startsWith("m_"))extra else extra.map{Shape(15,it.label,it.xy)}
            Atlas(original.sw,original.ne,original.items+additions)
        }else original
        if(key !in contextKeys)return base
        val shapes=ArrayList<Shape>()
        java.io.DataInputStream(java.util.zip.GZIPInputStream(assets.open("wv/$key.ctx")).buffered()).use{d->
            while(true){
                val k=d.readUnsignedByte()
                if(k==255)break
                val len=d.readUnsignedShort()
                val count=d.readInt()
                require((k in 10..14||k in 20..28)&&count in 1..30000&&len<=512)
                val b=ByteArray(len)
                d.readFully(b)
                shapes.add(Shape(k,String(b,Charsets.UTF_8),IntArray(count*2){d.readInt()}))
            }
        }
        return Atlas(base.sw,base.ne,base.items+shapes)
    }
    private val streetKeys by lazy {
        assets.open("wv/streets/index.txt").bufferedReader().useLines { lines ->
            lines.map { it.substringBefore(" ") }.toSet()
        }
    }
    private val streetCache = android.util.LruCache<String,List<Shape>>(8)
    private var streetPoints:List<Shape>? = emptyList()
    private var needStreets=false
    private var loadedStreets=false
    private val files by lazy{assets.list("wv/atlas").orEmpty().toSet()}
    private val extras=android.util.LruCache<String,AtlasPlus>(6)
    private val images=object:android.util.LruCache<String,android.graphics.Bitmap>(4*1024*1024){
        override fun sizeOf(key:String,value:android.graphics.Bitmap)=value.allocationByteCount
    }
    private var wantPhotos=false
    private var loadedPhotos=false
    private val directions by lazy{runCatching{listOf(laneIndex(assets))}.getOrDefault(emptyList())}
    private var guidance=emptyList<AtlasPlus>()
    private var plus=emptyList<AtlasPlus>()
    private var requested=listOf<String>()
    private var visible:Atlas?=null
    private var mode=""
    private var field:FieldLayer?=null
    private var busy=false
    private var closed=false
    private var drawn=listOf<String>()
    private val cache=object:android.util.LruCache<String,Atlas>(12000000){
        override fun sizeOf(key:String,value:Atlas)=value.items.sumOf{128+it.xy.size*4+2*it.label.length}+64
    }
    private var roadSource:Atlas?=null
    private var roadPoint:Mark?=null
    private var roadNames=emptyList<String>()
    fun near(p:Mark):List<String>{
        val a=visible ?:return emptyList()
        if(requested!=drawn || drawn.none{it.startsWith("d_")})return emptyList()
        if(a!==roadSource || roadPoint!=p){
            roadNames=nearbyRoads(a.items,p,35.0)
            roadPoint=p
            roadSource=a
        }
        return roadNames
    }
    fun laneLabel(from:Mark,to:Mark)=approachLanes(guidance,from,to)
    fun close(){closed=true;worker.shutdownNow()}
    private fun load(view:View){
        val desired=view.context.getSharedPreferences("outdoorLayers",0).getString("field","").orEmpty()
        if(closed || busy || drawn==requested && mode==desired && loadedStreets==needStreets && wantPhotos==loadedPhotos)return
        val keys=requested
        val streetRequest=needStreets
        val photos=wantPhotos
        busy=true
        worker.execute{
            val level=when{keys.firstOrNull()=="state"->0;keys.firstOrNull()?.startsWith("m_")==true->1;else->2}
            val overlay=runCatching{levels.getOrPut(level){
                OutdoorArea.read(assets.open("wv/outdoors$level.gz"))
            }}.getOrDefault(emptyList())
            val extra=if(desired.isEmpty())null else runCatching{
                val all=FieldData.sites{assets.open(it)}
                val key=desired.substringBefore('|')
                val county=desired.substringAfter('|',"")
                val polygons=if(desired in listOf("Ramp","Gauge","Access"))emptyList() else FieldData.shapes(level){assets.open(it)}.filter{
                    val a=all[it.index]
                    if(key=="Land")a.group in FieldData.landColors || a.group=="County" && (county.isEmpty()||a.title==county)
                    else a.group==key
                }.let{if(key=="Land")it.sortedBy{area->FieldData.landColors.keys.indexOf(all[area.index].group).let{if(it<0)99 else it}} else it}
                FieldLayer(desired,all,polygons)
            }.getOrNull()
            val result=runCatching{
                val shapes=ArrayList<Shape>()
                val used=HashSet<ShapeKey>()
                for(key in keys){
                    if(key !in known && key !in contextKeys && "$key.gz" !in roadKeys)continue
                    val tile=cache.get(key)?:tile(key).also{cache.put(key,it)}
                    for(f in tile.items)if(used.add(ShapeKey(f)))shapes.add(f)
                }
                Atlas(extent.sw,extent.ne,shapes.sortedBy{when(it.kind){in 20..28->it.kind-40;6->-2;7->-1;else->it.kind}})
            }.getOrNull()
            val points=if(!streetRequest) emptyList() else runCatching {
                keys.filter { it in streetKeys }.flatMap { key ->
                    streetCache.get(key) ?: StreetDetail.read(assets.open("wv/streets/$key.xjs"))
                        .also { streetCache.put(key,it) }
                }.sortedBy { when(it.kind){31,32,33->0;36->1;30->3;else->2} }
            }.getOrNull()
            val index=directions
            if(!photos)images.evictAll()
            val detail=keys.filter{it.startsWith("d_")}.mapNotNull{key->
                val tile=runCatching{extras.get(key)?:AtlasPlus.read(assets,key,files).also{extras.put(key,it)}}.getOrNull()?:return@mapNotNull null
                val bitmap=if(photos && "$key.jpg" in files)runCatching{
                    images.get(key)?:assets.open("wv/atlas/$key.jpg").use{
                        android.graphics.BitmapFactory.decodeStream(it)
                    }?.also{images.put(key,it)}
                }.getOrNull() else null
                tile to bitmap
            }
            view.post{
                if(!closed){
                    guidance=index
                    loadedPhotos=photos
                    plus.forEach{it.image=null}
                    plus=detail.map{(tile,bitmap)->tile.apply{image=bitmap}}
                    drawn=keys;mode=desired;field=extra
                    streetPoints=points;loadedStreets=streetRequest
                    roadSource=null
                    visible=result;outdoors=overlay
                    busy=false
                    load(view)
                    view.invalidate()
                }
            }
        }
    }
    private class ShapeKey(val s:Shape){
        override fun hashCode()=s.xy.contentHashCode()*31+s.kind
        override fun equals(other:Any?)=other is ShapeKey && s.kind==other.s.kind && s.label==other.s.label && s.xy.contentEquals(other.s.xy)
    }
    fun draw(view:View,c:Canvas,o:Mark,s:Double,x0:Float,y0:Float,w:Float,h:Float):String{
        val lat=o.lat+(y0-h/2)/(s*111195)
        val lon=o.lon+(w/2-x0)/(s*111195*cos(Math.toRadians(o.lat)).coerceAtLeast(.1))
        if(lat !in -90.0..90.0 || lon !in -180.0..180.0)return "Outside coverage"
        requested=cells(Mark(lat,lon),w/s,h/s)
        val layers=view.context.getSharedPreferences("outdoorLayers",0)
        needStreets=s>=StreetDetail.MIN && layers.getBoolean("streets",true)
        wantPhotos=layers.getBoolean("satellite",false)
        load(view)
        val points=if(needStreets && drawn==requested)streetPoints.orEmpty() else emptyList()
        val satellite=layers.getBoolean("satellite",false)
        val review=view is FieldMap && layers.getBoolean("roadReview",false)
        fun render(a:Atlas)=a.draw(c,o,s,x0,y0,w,h,outdoors,layers.getBoolean("water",true),
            layers.getBoolean("neri",false),layers.getBoolean("other",false),layers.getBoolean("venues",true),layers.getBoolean("landuse",true),layers.getBoolean("geo",true),points,plus,
            layers.getBoolean("blocks",true),layers.getBoolean("tracks",true),layers.getBoolean("lanes",true),satellite,review)
        if(requested!=drawn){visible?.let{render(it)};return "Loading map…"}
        val a=visible?:return "Map unavailable"
        if(a.items.isEmpty())return "No mapped features"
        render(a)
        if(mode==layers.getString("field","")&&mode.isNotEmpty()){
            val active=field?:return "Layer unavailable"
            active.draw(c,o,s,x0,y0,w,h)
        }
        if(needStreets && !loadedStreets)return "Loading street detail…"
        if(needStreets && streetPoints==null)return "Street detail unavailable"
        if(review)return when{
            requested.none{it.startsWith("d_")}->"Zoom in for Census comparison"
            a.items.none{it.kind==15}->"No Census candidates in loaded tiles"
            else->"Violet · Census 2025 · unverified"
        } + if(satellite && plus.any{it.image!=null})" · Oct 2026" else ""
        if(satellite && !loadedPhotos)return "Loading satellite…"
        if(satellite && plus.none{it.image!=null})return if(requested.firstOrNull()?.startsWith("d_")==true)"Outside satellite coverage" else "Zoom in for satellite"
        if(satellite)return if(plus.count{it.image!=null}<requested.size)"Satellite edge · 22 Oct 2026" else "Sentinel-2 · 22 Oct 2026"
        return ""
    }
}
