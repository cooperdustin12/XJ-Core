package dev.xjcore.trail

import android.content.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import java.util.concurrent.Executors

// Persist file references only. Imports, removals and grant changes are serialized.
object DeviceAudio {
    val worker=Executors.newSingleThreadExecutor()
    private fun prefs(c:Context)=c.getSharedPreferences("deviceAudio",Context.MODE_PRIVATE)
    fun read(c:Context):List<Station>{
        val data=runCatching{JSONArray(prefs(c).getString("songs","[]"))}.getOrElse{return emptyList()}
        return (0 until data.length()).mapNotNull{i->
            val a=data.optJSONArray(i)?:return@mapNotNull null
            Station(a.optString(1),"","","","",0,"",a.optString(0),a.optString(2),a.optInt(3))
                .takeIf{it.device && it.durationMs>0}
        }
    }
    private fun write(c:Context,items:List<Station>){
        val a=JSONArray()
        for(s in items)a.put(JSONArray(listOf(s.url,s.name,s.artist,s.durationMs)))
        prefs(c).edit().putString("songs",a.toString()).apply()
    }
    private const val READ=Intent.FLAG_GRANT_READ_URI_PERMISSION
    fun remove(c:Context,s:Station){
        write(c,read(c).filterNot{it.url==s.url})
        runCatching{c.contentResolver.releasePersistableUriPermission(Uri.parse(s.url),READ)}
    }
    fun add(c:Context,uris:List<Uri>):String{
        val all=read(c).associateByTo(linkedMapOf()){it.url}
        var added=0;var failed=0
        val resolver=c.contentResolver
        for(uri in uris.distinct()){
            if(uri.scheme!="content"){failed++;continue}
            val key=uri.toString()
            val known=key in all
            var retained=false
            runCatching{
                resolver.takePersistableUriPermission(uri,READ);retained=true
                val file=resolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{
                    if(it.moveToFirst())it.getString(0) else null
                }
                val meta=MediaMetadataRetriever()
                try{
                    meta.setDataSource(c,uri)
                    val duration=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull()?:0
                    require(duration>0 && meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes")
                    val name=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim().orEmpty()
                        .ifBlank{file?.substringBeforeLast('.')?:"Untitled"}
                    val artist=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                    all[key]=Station(name.take(200),"","","","",0,"",key,artist.take(160),duration)
                    if(!known)added++
                }finally{runCatching{meta.release()}}
            }.onFailure{
                if(retained && !known)runCatching{resolver.releasePersistableUriPermission(uri,READ)}
                failed++
            }
        }
        write(c,all.values.toList())
        return if(failed>0)"Added $added • $failed unavailable or unsupported" else if(added==0)"Already in your library" else "Added $added"
    }
}
