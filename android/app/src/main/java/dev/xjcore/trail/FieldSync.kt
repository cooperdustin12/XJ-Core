package dev.xjcore.trail

import android.app.job.*
import android.content.*
import android.util.Xml
import org.json.*
import org.xmlpull.v1.XmlPullParser
import java.net.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object FieldSync {
    const val DAY=86400000L
    val feeds=linkedMapOf("00065" to "Stage","00060" to "Flow","00010" to "Temperature","stock" to "Stocking","news" to "WVDNR news")
    val busy=AtomicBoolean()
    fun prefs(c:Context)=c.getSharedPreferences("fieldSync",0)
    fun schedule(c:Context):Boolean=runCatching {
        val js=c.getSystemService(JobScheduler::class.java)
        if(!prefs(c).getBoolean("auto",true)){
            js.cancel(1090); js.cancel(1091);return true
        }
        fun job(id:Int)=JobInfo.Builder(id,ComponentName(c,FieldJob::class.java))
            .setBackoffCriteria(3600000,JobInfo.BACKOFF_POLICY_EXPONENTIAL).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        if(js.getPendingJob(1090)==null)
            check(js.schedule(job(1090).setPeriodic(DAY,3600000L).build())==JobScheduler.RESULT_SUCCESS)
        if(System.currentTimeMillis()-prefs(c).getLong("attempt",0)>=DAY && js.getPendingJob(1091)==null)
            check(js.schedule(job(1091).setMinimumLatency(0).build())==JobScheduler.RESULT_SUCCESS)
        true
    }.getOrDefault(false)

    fun stamp(ms:Long):String=if(ms<=0)"Never" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a z",Locale.US))
    private fun fetch(key:String):String {
        val address=when(key){
            "stock"->"https://docs.google.com/spreadsheets/d/1jSvuo0wXsiUPg0Qppb_XGDqe4SqPP8KRQXIYytCkgHY/export?format=csv"
            "news"->"https://wvdnr.gov/feed/"
            else->"https://api.waterdata.usgs.gov/ogcapi/v0/collections/latest-continuous/items?state_code=54&parameter_code=$key&limit=10000&f=json"
        }
        val conn=URL(address).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout=8000;conn.readTimeout=12000;conn.useCaches=false
            conn.setRequestProperty("User-Agent","XJDrive/0.11.10 (WV field guide)")
            check(conn.responseCode==200 && conn.url.protocol=="https")
            return conn.inputStream.bufferedReader().use { reader ->
                val buf=CharArray(8192)
                buildString{while(true){val n=reader.read(buf);if(n<0)break;append(buf,0,n);require(length<=2000000)}}
            }
        }finally{conn.disconnect()}
    }
    fun stock(raw:String):Set<String>{
        val csv=raw.trimStart('\uFEFF').replace("\r","").trim()
        require(csv.startsWith("Date,Location\n"))
        val rows=mutableSetOf<String>()
        val fmt=DateTimeFormatter.ofPattern("M/d/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT)
        var pos=csv.indexOf('\n')+1
        val row=Regex("""(\d{1,2}/\d{1,2}/\d{4}),("(?:""|[^"])*"|[^"\n]*)(?:\n|$)""")
        while(pos<csv.length){
            if(csv.startsWith(",\n",pos)){pos+=2;continue}
            val m=requireNotNull(row.matchAt(csv,pos));pos=m.range.last+1
            val day=LocalDate.parse(m.groupValues[1],fmt)
            if(day.year<2026||day>LocalDate.now(ZoneId.of("America/New_York")))continue
            for(line in m.groupValues[2].removeSurrounding("\"").replace("\"\"","\"").lines()){
                val name=line.trim().replace(Regex("\\s+")," ").replace('|',' ')
                if(name.isNotBlank()){require(name.length<=250);rows.add("$day|$name")}
            }
        }
        require(rows.isNotEmpty())
        return rows
    }
    fun news(raw:String):String{
        require(!raw.contains("<!DOCTYPE",true))
        val x=Xml.newPullParser();x.setInput(raw.reader())
        val list=JSONArray()
        var item:JSONObject?=null
        while(x.next()!=XmlPullParser.END_DOCUMENT){
            if(x.eventType==XmlPullParser.START_TAG){
                if(x.name=="item")item=JSONObject()
                else if(item!=null&&x.name in listOf("title","link","pubDate"))item.put(x.name,x.nextText().trim())
            }else if(x.eventType==XmlPullParser.END_TAG&&x.name=="item"){
                val a=requireNotNull(item)
                if(a.optString("link").startsWith("https://wvdnr.gov/")&&a.optString("title").isNotBlank()&&list.length()<20)list.put(a)
                item=null
            }
        }
        require(list.length()>0);return list.toString()
    }
    fun readings(key:String,raw:String):Map<String,String>{
        val rows=JSONObject(raw).getJSONArray("features")
        val unit=mapOf("00010" to "degC","00065" to "ft","00060" to "ft^3/s").getValue(key)
        val latest=mutableMapOf<String,Pair<Long,String>>()
        for(i in 0 until rows.length()){
            val a=rows.getJSONObject(i).getJSONObject("properties")
            val id=a.optString("monitoring_location_id")
            val v=a.optDouble("value")
            if(!id.matches(Regex("USGS-[0-9]+"))||a.optString("parameter_code")!=key||a.optString("unit_of_measure")!=unit||!v.isFinite()||v<=-999||key=="00010"&&v !in -5.0..60.0)continue
            val t=Instant.parse(a.getString("time")).toEpochMilli()
            if(t>System.currentTimeMillis()+300000||t<=(latest[id]?.first?:0L))continue
            val label=when(key){
                "00010"->String.format(Locale.US,"Water %.1f °F  /  %.1f °C",32+v*1.8,v)
                "00060"->"Flow $v ft³/s"
                else->"Stage $v ft"
            }
            latest[id]=t to "$t|$label • ${a.optString("approval_status")}"
        }
        require(latest.isNotEmpty())
        return latest.mapValues{it.value.second}
    }
    fun gauge(c:Context,id:String):String{
        val p=prefs(c)
        val lines=listOf("00065","00060","00010").mapNotNull{k->
            val s=p.getString("$k$id",null)?:return@mapNotNull null
            val t=s.substringBefore('|').toLong()
            val age=(System.currentTimeMillis()-t)/60000
            val tag=when{age<0->"Check clock";age>=1440->"STALE • ${age/1440}d old";age>=60->"${age/60}h old";else->"$age min old"}
            s.substringAfter('|')+"\n"+stamp(t)+" • "+tag
        }
        return lines.joinToString("\n\n").ifEmpty{"No observations saved for this station."}
    }
    fun update(c:Context,manual:Boolean=false,stopped:()->Boolean={false}):String{
        if(!busy.compareAndSet(false,true))return "Update already running"
        try{
            val p=prefs(c)
            var failed=0
            for(key in feeds.keys){
                if(stopped()||(!manual&&!p.getBoolean("auto",true)))return "Stopped"
                if(!manual&&System.currentTimeMillis()-p.getLong(key,0) in 0 until DAY-3600000)continue
                runCatching{
                    val raw=fetch(key)
                    val edit=p.edit()
                    when(key){
                        "stock"->edit.putString("dates",(p.getString("dates","").orEmpty().lines()+stock(raw)).filter{it.isNotEmpty()}.distinct().sortedDescending().joinToString("\n"))
                        "news"->edit.putString("items",news(raw))
                        else->for((id,s) in readings(key,raw)){
                            val old=p.getString(key+id,null)?.substringBefore('|')?.toLongOrNull()?:0L
                            if(s.substringBefore('|').toLong()>=old)edit.putString(key+id,s)
                        }
                    }
                    if(stopped())return "Stopped"
                    check(edit.putLong(key,System.currentTimeMillis()).remove("fail$key").commit())
                }.onFailure{failed++;p.edit().putBoolean("fail$key",true).apply()}
            }
            p.edit().putLong("attempt",System.currentTimeMillis()).apply()
            return if(failed==0)"Updated" else "$failed feeds unavailable • previous data retained"
        }finally{busy.set(false)}
    }
}

class FieldJob:JobService(){
    private val running=mutableMapOf<Int,AtomicBoolean>()
    override fun onStartJob(params:JobParameters):Boolean{
        val stop=AtomicBoolean();running[params.jobId]=stop
        Thread{
            val result=runCatching{FieldSync.update(applicationContext){stop.get()}}.getOrDefault("Failed")
            mainLooper.let{android.os.Handler(it).post{
                if(!stop.get()){running.remove(params.jobId);jobFinished(params,result.startsWith("5 feeds"))}
            }}
        }.start()
        return true
    }
    override fun onStopJob(params:JobParameters):Boolean{
        running.remove(params.jobId)?.set(true)
        return FieldSync.prefs(this).getBoolean("auto",true)
    }
}
