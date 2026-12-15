package dev.xjcore.trail

import android.content.Context

object FieldSearch{
    private val question=Regex("^where(?: is|'s|’s) (?:the )?")
    private val state=Regex("[, ]+(wv|west virginia)$")
    private val breaks=Regex("[^\\p{L}\\p{N}]+")
    fun clean(s:String)=s.trim().lowercase().replace(question,"")
        .trimEnd('?','!','.',' ').replace(state,"").trim()
    fun tokens(s:String)=clean(s).split(breaks).filter{it.isNotEmpty()}
    private val order=listOf("Lake","Park","Ramp","Access","Trout","NPS","US forest","State forest","Refuge","Wild","Hunt","Review","County","Gauge","Basin","Hiking")
    private data class Entry(val title:String,val group:String,val content:String,val place:Place)
    @Volatile private var entries:List<Entry>?=null
    private fun index(ctx:Context)=entries?:FieldData.sites{ctx.assets.open(it)}.map{a->
        val area=when(a.group){
            "Lake","Trout"->a.notes.substringBefore(" • ")
            "Ramp","Access"->a.notes.split(" • ").getOrNull(1).orEmpty()
            else->a.counties.joinToString(", ")
        }
        val label=when(a.group){
            "Lake"->"Lake • map only"
            "Ramp"->"Boat ramp"
            "Access"->"Fishing access"
            "Park"->"State park"
            "Gauge","Basin","Trout","County"->FieldData.groups.getValue(a.group)+" • Map reference only"
            else->FieldData.groups.getValue(a.group)
        }
        val extra=if(a.title=="Summersville Lake State Park")" • 36 Park Rd, Summersville" else ""
        val region=when{
            area.isEmpty()->"WV"
            area.contains(",")||area.contains("County")->"$area, WV"
            else->"$area County, WV"
        }
        val p=Place(a.title,"$label • $region$extra",a.p)
        Entry(clean(a.title),a.group,(a.title+" "+a.notes+" "+p.detail).lowercase(),p)
    }.plus(Hiking.lines(ctx).map{a->
        val p=Hiking.place(a)
        Entry(clean(a.title),"Hiking",(p.name+" "+p.detail).lowercase(),p)
    }).also{entries=it}
    fun search(ctx:Context,input:String):List<Place>{
        val q=clean(input)
        if(q.length<2)return emptyList()
        val words=tokens(input)
        if(words.isEmpty())return emptyList()
        return index(ctx).filter{a->a.title==q||words.all{it in a.content}}
            .sortedWith(compareBy<Entry>{when{it.title==q->0;it.title.startsWith(q)->1;words.all{w->w in it.title}->2;else->3}}
                .thenBy{order.indexOf(it.group)}.thenBy{it.title}).take(60).map{it.place}
    }
}
fun Place.mapOnly()=detail.startsWith("Lake • map only")||detail.contains("Map reference only",true)
