package dev.xjcore.trail

import android.content.Context
import org.json.*
import java.io.*
import java.net.*
import java.time.LocalDate
import java.util.*
import java.util.zip.*

object TripPlan {
    fun towns(ctx:Context)=ctx.assets.open("towns.psv").bufferedReader().useLines{seq->
        seq.map{line->
            val p=line.split('|')
            Place(p[1].replace(Regex(" (city|town|village|borough|CDP)$"),"")+", "+p[0],"Census place reference • "+p[1],Mark(p[2].toDouble(),p[3].toDouble()))
        }.toList()
    }
    fun search(towns:List<Place>,term:String):List<Place>{
        locationQuery(term)?.let{return listOf(Place(it.coords(),"Coordinates",it))}
        val parts=term.lowercase().split(Regex("[ ,]+")).filter{it.isNotEmpty()}
        if(parts.isEmpty())return emptyList()
        return towns.filter{p->parts.all{p.name.contains(it,true)}}.sortedBy{
            when{it.name.substringBefore(",").equals(parts.first(),true)->0;it.name.startsWith(parts.first(),true)->1;else->2}
        }.take(60)
    }
    fun parse(raw:String,places:List<Place>):JSONObject{
        val data=JSONObject(raw)
        require(data.optString("code")=="Ok")
        val points=data.getJSONArray("waypoints")
        require(points.length()==places.size&&places.size in 2..5)
        val route=data.getJSONArray("routes").getJSONObject(0)
        val coords=route.getJSONObject("geometry").getJSONArray("coordinates")
        val legs=route.getJSONArray("legs")
        require(coords.length() in 2..150000 && legs.length()==places.size-1)
        fun mark(v:JSONArray)=Mark(v.getDouble(1),v.getDouble(0))
        val gaps=places.mapIndexed{i,p->p.p.distance(mark(points.getJSONObject(i).getJSONArray("location")))}
        require(gaps.max()<2000){"A stop is over 2 km from a mapped road. Choose a closer pin."}
        val xy=JSONArray()
        for(i in 0 until coords.length()){
            val p=mark(coords.getJSONArray(i))
            xy.put((p.lat*1e6).toInt()).put((p.lon*1e6).toInt())
        }
        val turns=mutableListOf<String>()
        for(i in 0 until legs.length()){
            val steps=legs.getJSONObject(i).getJSONArray("steps")
            require(steps.length()>0)
            for(j in 0 until steps.length()){
                val step=steps.getJSONObject(j);val m=step.getJSONObject("maneuver")
                val p=mark(m.getJSONArray("location"))
                val instruction=listOf(m.getString("type").replaceFirstChar{it.uppercase()},m.optString("modifier"),
                    if(m.has("exit"))"exit "+m.getInt("exit") else "",step.optString("ref"),step.optString("name"),step.optString("destinations"))
                    .filter{it.isNotBlank()}.joinToString(" ").replace(Regex("[|\\r\\n]")," ")
                turns.add("${p.lat}|${p.lon}|$instruction")
            }
        }
        val miles=route.getDouble("distance")/1609.344
        require(miles.isFinite()&&miles>0)
        val info=String.format(Locale.US,"%.1f mi • OSRM • saved %s",miles,LocalDate.now())+"\n"+
            places.mapIndexed{i,p->"${i+1}. ${p.name} • ${kotlin.math.ceil(gaps[i]).toInt()} m to route"}.joinToString("\n")
        return JSONObject().put("stops",JSONArray(places.map{it.save()})).put("xy",xy).put("turns",turns.joinToString("\n")).put("details",info)
    }
    fun stops(obj:JSONObject):List<Place>{
        val a=obj.getJSONArray("stops")
        return List(a.length()){Place.read(a.getString(it))}
    }
    fun line(obj:JSONObject):RegionalLine{
        val places=stops(obj)
        val a=obj.getJSONArray("xy")
        require(a.length() in 4..300000&&a.length()%2==0)
        return RegionalLine("Routes","Custom",places.first().name+" → "+places.last().name,obj.getString("details"),obj.getString("turns"),"",listOf(Shape(0,"",IntArray(a.length()){a.getInt(it)})))
    }
    private fun dir(ctx:Context)=File(ctx.noBackupFilesDir,"custom-routes").apply{mkdirs()}
    fun files(ctx:Context)=dir(ctx).listFiles().orEmpty().filter{it.extension=="gz"}.sortedByDescending{it.lastModified()}
    fun read(f:File)=JSONObject(GZIPInputStream(f.inputStream()).bufferedReader().use{it.readText()})
    fun save(ctx:Context,obj:JSONObject):File{
        val tmp=File.createTempFile("trip",".tmp",dir(ctx))
        try{
            GZIPOutputStream(tmp.outputStream()).bufferedWriter().use{it.write(obj.toString())}
            val file=File(tmp.parentFile,tmp.nameWithoutExtension+".gz")
            check(tmp.renameTo(file))
            return file
        }finally{tmp.delete()}
    }
    fun request(places:List<Place>):JSONObject{
        val path=places.joinToString(";"){String.format(Locale.US,"%.6f,%.6f",it.p.lon,it.p.lat)}
        val c=URL("https://router.project-osrm.org/route/v1/driving/$path?overview=full&geometries=geojson&steps=true").openConnection() as HttpURLConnection
        try{
            c.instanceFollowRedirects=false;c.connectTimeout=10000;c.readTimeout=25000;c.useCaches=false
            c.setRequestProperty("User-Agent","XJDrive-RegionalPreview/0.11.10")
            if(c.responseCode!=200)throw IOException()
            val raw=c.inputStream.bufferedReader().use{r->
                val buf=CharArray(8192)
                buildString{while(true){val n=r.read(buf);if(n<0)break;append(buf,0,n);if(length>12000000)throw IOException()}}
            }
            return parse(raw,places)
        }finally{c.disconnect()}
    }
}
