package dev.xjcore.trail

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.text.Normalizer

data class Station(val name:String,val country:String,val region:String,val language:String,val tags:String,val rate:Int,val codec:String,val url:String,val artist:String="",val durationMs:Int=0){
    val device get()=url.startsWith("content://")
    val local get()=device || url.startsWith("campfire/")
    fun origin()=if(device)artist.ifBlank{"On device"} else if(local)"Josh Woodward" else Locale("",country).getDisplayCountry(Locale.ENGLISH).ifBlank{country}
    fun quality()=if(local)"Offline" else if(rate>0)"$codec · $rate kbps" else "$codec · rate unknown"
}
object Stations{
    val worker=Executors.newSingleThreadExecutor()
    private var db:SQLiteDatabase?=null
    private fun open(ctx:Context):SQLiteDatabase{
        db?.let{return it}
        val file=File(ctx.noBackupFilesDir,"world-090.db")
        if(!file.exists()){
            val tmp=File(ctx.noBackupFilesDir,"world-090.tmp")
            ctx.assets.open("world.db").use{input->tmp.outputStream().use{input.copyTo(it)}}
            check(tmp.renameTo(file))
        }
        return SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).also{db=it}
    }
    fun countries(ctx:Context)=open(ctx).rawQuery("select code,count(*) from streams group by code",null).use{c->
        val result=mutableListOf<Pair<String,Int>>()
        while(c.moveToNext())result+=c.getString(0) to c.getInt(1)
        result.sortedBy{Locale("",it.first).getDisplayCountry(Locale.ENGLISH)}
    }
    fun find(ctx:Context,query:String,code:String,genre:String,low:Boolean,urls:List<String>?,offset:Int):List<Station>{
        if(urls!=null && urls.isEmpty())return emptyList()
        val where=mutableListOf("1=1")
        val args=mutableListOf<String>()
        if(low)where+="rate between 8 and 64"
        if(code.isNotEmpty()){where+="code=?";args+=code}
        if(urls!=null){
            where+="url in ("+urls.joinToString(","){"?"}+")";args.addAll(urls)
        }
        if(genre.isNotBlank()){
            where+="instr(words,?)>0";args+=genre.lowercase()
        }
        val q=Normalizer.normalize(query.trim().lowercase(),Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"")
        for(term in q.split(Regex("\\s+")).filter{it.isNotBlank()}.take(8)){
            where+="instr(words,?)>0";args+=term
        }
        val sql="select name,code,region,lang,tags,rate,codec,url from streams where "+where.joinToString(" and ")+
            " order by featured desc,id limit 81 offset "+offset
        val list=mutableListOf<Station>()
        open(ctx).rawQuery(sql,args.toTypedArray()).use{c->
            while(c.moveToNext())list+=Station(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getInt(5),c.getString(6),c.getString(7))
        }
        return if(urls==null)list else list.sortedBy{urls.indexOf(it.url)}
    }
}
