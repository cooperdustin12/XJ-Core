package dev.xjcore.trail

import android.app.job.*
import android.content.*
import android.os.Handler
import android.util.AtomicFile
import org.json.*
import java.io.*
import java.net.*
import java.time.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

data class Outlook(val date:LocalDate,val code:Int,val high:Int,val low:Int,val wet:Int?,val wind:Int?) {
    fun summary()=when(code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45,48 -> "Fog"
        51,53,55 -> "Drizzle"
        56,57 -> "Freezing drizzle"
        61,63,65 -> "Rain"
        66,67 -> "Freezing rain"
        71,73,75,77 -> "Snow"
        80,81,82 -> "Showers"
        85,86 -> "Snow showers"
        95,96,99 -> "Thunderstorms"
        else -> "Unknown"
    }
}

data class Forecast(val saved:Long,val rows:Map<String,List<Outlook>>) {
    fun days(name:String,now:Long)=rows[name].orEmpty().filter { !it.date.isBefore(Weather.today(now)) }
    fun fresh(now:Long)=now-saved in 0 until Weather.INTERVAL &&
        rows.values.first().first().date==Weather.today(now)
}

object Weather {
    const val INTERVAL=6*60*60*1000L
    const val JOB=1092
    val zone:ZoneId=ZoneId.of("America/New_York")
    val worker=Executors.newSingleThreadExecutor()
    fun today(ms:Long)=Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun counties(c:Context)=FieldData.sites{c.assets.open(it)}.filter{it.group=="County"}.sortedBy{it.title}
    fun url(points:List<Mark>):String {
        require(points.size in 1..55)
        fun coord(d:Double)=String.format(Locale.US,"%.6f",d)
        return "https://api.open-meteo.com/v1/forecast?latitude="+points.joinToString(","){coord(it.lat)}+
            "&longitude="+points.joinToString(","){coord(it.lon)}+
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max"+
            "&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=America%2FNew_York&forecast_days=5"
    }
    fun coarse(p:Mark)=Mark(round(p.lat*50)/50,round(p.lon*50)/50)
    fun key(p:Mark)=String.format(Locale.US,"%.2f, %.2f",p.lat,p.lon)
    private fun id(point:Mark?)=point?.let{key(it)}?:"WV"
    private fun file(c:Context,p:Mark?)=AtomicFile(File(c.noBackupFilesDir,if(p==null)"wv-weather-v1" else "point-weather-v1"))

    fun decode(raw:String,saved:Long,points:List<Pair<String,Mark>>):Forecast {
        require(points.isNotEmpty() && points.size<=55 && saved>0)
        val list=if(points.size==1) JSONArray().put(JSONObject(raw)) else JSONArray(raw)
        require(list.length()==points.size)
        val rows=linkedMapOf<String,List<Outlook>>()
        for(i in 0 until list.length()){
            val row=list.getJSONObject(i)
            // Open-Meteo omits the zero ID on the first batch result.
            val index=if(points.size==1 || (i==0 && !row.has("location_id")))0 else row.getInt("location_id")
            val (name,point)=points[index]
            require(name !in rows && row.getString("timezone")==zone.id)
            require(point.distance(Mark(row.getDouble("latitude"),row.getDouble("longitude")))<10000)
            val units=row.getJSONObject("daily_units")
            require(units.getString("temperature_2m_max")=="°F" && units.getString("temperature_2m_min")=="°F")
            require(units.getString("wind_speed_10m_max") in listOf("mp/h","mph") &&
                units.getString("precipitation_probability_max")=="%")
            val daily=row.getJSONObject("daily")
            val dates=daily.getJSONArray("time")
            require(dates.length()==5)
            rows[name]=List(5){ n->
                fun number(k:String,range:IntRange):Int? {
                    val series=daily.getJSONArray(k)
                    require(series.length()==5)
                    if(series.isNull(n))return null
                    val value=(series.get(n) as Number).toDouble()
                    require(value.isFinite() && value>=range.first && value<=range.last)
                    return value.roundToInt()
                }
                val date=LocalDate.parse(dates.getString(n))
                require(date==today(saved).plusDays(n.toLong()))
                val high=requireNotNull(number("temperature_2m_max",-150..160))
                val low=requireNotNull(number("temperature_2m_min",-150..160))
                require(low<=high)
                Outlook(date,requireNotNull(number("weather_code",0..99)),high,low,
                    number("precipitation_probability_max",0..100),number("wind_speed_10m_max",0..320))
            }
        }
        return Forecast(saved,rows)
    }

    private fun targets(c:Context,p:Mark?)=if(p==null) counties(c).map{it.title to it.p}.also{require(it.size==55)}
        else listOf(key(p) to p)
    // The worker serializes all cache reads, network requests and atomic commits.
    fun cached(c:Context,p:Mark?):Forecast?=runCatching {
        val obj=JSONObject(file(c,p).openRead().bufferedReader().use{it.readText()})
        require(obj.getString("id")==id(p))
        decode(obj.getString("raw"),obj.getLong("saved"),targets(c,p))
    }.getOrNull()

    fun store(c:Context,p:Mark?,raw:String,now:Long):Forecast {
        val result=decode(raw,now,targets(c,p))
        val bytes=JSONObject().put("saved",now).put("id",id(p)).put("raw",raw).toString().toByteArray()
        val dest=file(c,p)
        val out=dest.startWrite()
        try { out.write(bytes);dest.finishWrite(out) }
        catch(e:Exception){dest.failWrite(out);throw e}
        return result
    }

    fun fetch(c:Context,p:Mark?,cancelled:()->Boolean={false}):Forecast {
        val request=URL(url(targets(c,p).map{it.second})).openConnection() as HttpURLConnection
        try {
            request.connectTimeout=9000;request.readTimeout=12000
            request.useCaches=false;request.instanceFollowRedirects=false
            check(!cancelled() && request.responseCode==200)
            val bytes=ByteArrayOutputStream()
            request.inputStream.use{ input->
                val buf=ByteArray(8192)
                while(true){
                    val n=input.read(buf)
                    if(n<0)break
                    check(!cancelled() && bytes.size()+n<=256*1024)
                    bytes.write(buf,0,n)
                }
            }
            check(!cancelled())
            return store(c,p,bytes.toString("UTF-8"),System.currentTimeMillis())
        } finally { request.disconnect() }
    }

    fun auto(c:Context)=c.getSystemService(JobScheduler::class.java).getPendingJob(JOB)!=null
    fun schedule(c:Context,enable:Boolean):Boolean=runCatching {
        val js=c.getSystemService(JobScheduler::class.java)
        if(!enable){js.cancel(JOB);true}
        else js.schedule(JobInfo.Builder(JOB,ComponentName(c,WeatherJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
            .setPeriodic(INTERVAL).build())==JobScheduler.RESULT_SUCCESS
    }.getOrDefault(false)
}

class WeatherJob:JobService(){
    @Volatile private var active:JobParameters?=null
    override fun onStartJob(params:JobParameters):Boolean {
        active=params
        Weather.worker.execute{
            val ok=runCatching{
                if(active===params && Weather.cached(applicationContext,null)?.fresh(System.currentTimeMillis())!=true)
                    Weather.fetch(applicationContext,null){active!==params}
            }.isSuccess
            Handler(mainLooper).post{
                if(active===params){active=null;jobFinished(params,!ok)}
            }
        }
        return true
    }
    override fun onStopJob(params:JobParameters):Boolean {
        if(active===params)active=null
        return true
    }
}
