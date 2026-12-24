package dev.xjcore.trail

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

class WeatherScreen:Activity(){
    private val d by lazy { resources.displayMetrics.density }
    private fun dp(i:Int)=(i*d).roundToInt()
    private lateinit var body:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var refresh:TextView
    private lateinit var countyMap:CountyMap
    private val point by lazy { Mark(intent.getDoubleExtra("lat",38.35),intent.getDoubleExtra("lon",-81.65)) }
    private val local by lazy { Weather.coarse(point) }
    private val names by lazy { Weather.counties(this).map{it.title} }
    private var county="Kanawha County"
    private var chosenDate:LocalDate?=null
    private var state:Forecast?=null
    private var spot:Forecast?=null
    private var useSpot=false
    private var loading=true
    private var notice=""
    private val main=Handler(Looper.getMainLooper())
    private val midnight=Runnable { draw();scheduleMidnight() }
    private fun scheduleMidnight(){
        main.removeCallbacks(midnight)
        val now=System.currentTimeMillis()
        val next=Weather.today(now).plusDays(1).atStartOfDay(Weather.zone).toInstant().toEpochMilli()
        main.postDelayed(midnight,max(1000L,next-now+500))
    }
    private fun box(vertical:Boolean=true)=LinearLayout(this).apply{
        orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        gravity=Gravity.CENTER_VERTICAL
    }
    private fun label(s:String,size:Int=14,tint:Int=Style.muted)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(tint);setPadding(dp(6),dp(5),dp(6),dp(5))
        gravity=Gravity.CENTER_VERTICAL
    }
    private fun button(s:String,hot:Boolean=false,click:()->Unit)=label(s,14,if(hot)Style.ink else Style.amber).apply{
        background=Style.panel(d,if(hot)Style.amber else Style.surface)
        minHeight=dp(48);minWidth=dp(48);typeface=Typeface.DEFAULT_BOLD
        isFocusable=true;gravity=Gravity.CENTER
        setOnClickListener{click()}
    }
    private fun LinearLayout.weighted(v:View,weight:Float=1f){
        addView(v,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(2),0,dp(2),0)})
    }
    private fun add(v:View,space:Int=6){
        body.addView(v,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(space)})
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val root=box().apply{
            setBackgroundColor(Style.ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        val top=box(false).apply{setPadding(dp(10),dp(6),dp(10),dp(6))}
        top.addView(button("‹ Back"){finish()})
        top.weighted(label("WV Weather",19,Color.WHITE).apply{gravity=Gravity.CENTER;typeface=Typeface.DEFAULT_BOLD})
        refresh=button("Refresh"){load(true,false)}
        top.addView(refresh)
        root.addView(top,-1,-2)
        body=box().apply{setPadding(dp(12),0,dp(12),dp(24))}
        scroll=ScrollView(this).apply{addView(body)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        add(label("Opening saved forecasts…"))
        county=b?.getString("county") ?: ""
        chosenDate=b?.getString("date")?.let{LocalDate.parse(it)}
        useSpot=b?.getBoolean("spot")?:false
        refresh.isEnabled=false
        val app=applicationContext
        Weather.worker.execute{
            val sites=FieldData.sites{app.assets.open(it)}
            val districts=FieldData.shapes(1){app.assets.open(it)}.filter{sites[it.index].group=="County"}
            val regions=districts.associateBy{sites[it.index].title}
            val selected=districts.firstOrNull{it.contains(point)}?.let{sites[it.index].title}
            main.post{
                if(isDestroyed||isFinishing)return@post
                if(county !in names)county=selected ?: getSharedPreferences("weather",0).getString("county",null)
                    ?.takeIf{it in names} ?: "Kanawha County"
                countyMap=CountyMap(this,regions){choose(it)}
                load(false,false)
                scheduleMidnight()
            }
        }
    }
    override fun onSaveInstanceState(out:Bundle){
        out.putString("county",county);out.putString("date",chosenDate?.toString());out.putBoolean("spot",useSpot)
        super.onSaveInstanceState(out)
    }
    override fun onDestroy(){main.removeCallbacks(midnight);super.onDestroy()}
    private fun load(force:Boolean,localOnly:Boolean){
        loading=true
        refresh.isEnabled=false
        notice=if(localOnly)"Updating local forecast…" else "Checking statewide forecast…"
        draw()
        val app=applicationContext
        val target=if(localOnly)local else null
        Weather.worker.execute{
            val saved=Weather.cached(app,null)
            val oldSpot=Weather.cached(app,local)
            val fetch=force || saved?.fresh(System.currentTimeMillis())!=true
            main.post{
                if(isDestroyed||isFinishing)return@post
                state=saved;spot=oldSpot
                if(!fetch){loading=false;notice="";refresh.isEnabled=true}
                draw()
            }
            if(!fetch)return@execute
            val result=runCatching { Weather.fetch(app,target) }.getOrNull()
            main.post{
                if(isDestroyed||isFinishing)return@post
                if(result!=null) {
                    if(localOnly){spot=result;useSpot=true}else state=result
                }
                notice=when {
                    result==null -> "Update unavailable · showing saved data where available"
                    localOnly -> "Local forecast saved"
                    else -> "All 55 counties saved"
                }
                loading=false
                refresh.isEnabled=true
                draw()
            }
        }
    }
    private fun choose(name:String){
        county=name;useSpot=false
        getSharedPreferences("weather",0).edit().putString("county",county).apply()
        draw()
    }
    private fun localRequest(){
        AlertDialog.Builder(this).setTitle("Local forecast")
            .setMessage("Send the rounded point "+Weather.key(local)+" to Open-Meteo once? This replaces your previous local forecast. Statewide updates use only public county points.")
            .setPositiveButton("Get forecast"){_,_->load(true,true)}
            .setNegativeButton("Cancel",null).show()
    }
    private fun draw(){
        body.removeAllViews()
        val time=System.currentTimeMillis()
        val today=Weather.today(time)
        val forecast=if(useSpot)spot else state
        val name=if(useSpot)Weather.key(local) else county
        val days=forecast?.days(name,time).orEmpty()
        val active=days.find{it.date==chosenDate} ?: days.firstOrNull()
        chosenDate=active?.date
        val summary=when {
            forecast==null -> "No saved forecast"
            days.isEmpty() -> "Forecast expired"
            !forecast.fresh(time) -> "Older forecast"
            else -> "Saved forecast"
        }
        val saved=forecast?.let{Instant.ofEpochMilli(it.saved).atZone(Weather.zone)
            .format(DateTimeFormatter.ofPattern("MMM d · h:mm a z",Locale.US))}
        add(label(if(saved==null)summary else "$summary · $saved",13,
            if(forecast?.fresh(time)==true)Style.muted else Style.amber),0)
        if(notice.isNotEmpty())add(label(notice,13,Style.amber).apply{accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE},0)
        val pick=box(false)
        pick.weighted(button(if(useSpot)"All counties" else "$county  ▾"){
            if(useSpot){useSpot=false;draw()}else {
                AlertDialog.Builder(this).setTitle("West Virginia · 55 counties")
                    .setItems(names.toTypedArray()){_,i->choose(names[i])}.show()
            }
        },1.5f)
        pick.weighted(button(if(useSpot)"Update local" else "Local point"){
            if(spot!=null && !useSpot){useSpot=true;draw()}else localRequest()
        }.apply{isEnabled=!loading})
        add(pick)
        if(useSpot){
            add(label((intent.getStringExtra("name")?:"Map center")+" · "+name,14,Color.WHITE))
        }else{
            val highs=state?.rows?.mapNotNull{(n,list)->list.find{it.date==active?.date}?.let{n to it.high}}?.toMap().orEmpty()
            countyMap.show(county,highs)
            body.addView(countyMap,-1,dp(if(resources.configuration.screenHeightDp<500)180 else 224))
            add(label("Daily high °F   ·   Tap a county or use the list",13).apply{gravity=Gravity.CENTER},0)
        }
        if(active!=null){
            val dayBar=box(false)
            for(day in days){
                val title=day.date.format(DateTimeFormatter.ofPattern("EEE\nd",Locale.US))
                dayBar.weighted(button(title,day==active){chosenDate=day.date;draw()}.apply{isSelected=day==active})
            }
            add(dayBar)
            val hero=box().apply{
                background=Style.panel(d,0xff1c303e.toInt())
                setPadding(dp(10),dp(7),dp(10),dp(9))
            }
            val title=if(active.date==today)"Today" else active.date.format(DateTimeFormatter.ofPattern("EEEE",Locale.US))
            hero.addView(label("$title · ${active.summary()}",18,Color.WHITE).apply{typeface=Typeface.DEFAULT_BOLD})
            hero.addView(label("${active.high}°  /  ${active.low}° F",32,Style.amber))
            val wet=active.wet?.let{"$it%"}?:"—"
            val wind=active.wind?.let{"$it mph"}?:"—"
            hero.addView(label("Precip. chance  $wet     Max wind  $wind",14,Color.WHITE))
            add(hero,10)
            add(label("High / low °F    ·    Precipitation chance",13))
            for(day in days){
                val line=box(false)
                line.minimumHeight=dp(48)
                line.weighted(label(day.date.format(DateTimeFormatter.ofPattern("EEE d",Locale.US)),14,if(day==active)Style.amber else Color.WHITE))
                line.weighted(label(day.summary(),14),1.6f)
                line.weighted(label("${day.high}° / ${day.low}°",14,Color.WHITE),1.3f)
                line.weighted(label(day.wet?.let{"$it%"}?:"—",13),.8f)
                add(line,0)
            }
        }else if(!loading) add(label("Connect to the internet to save the next five days.",16,Color.WHITE))
        add(label("One reference point per county. Conditions vary by elevation. Local point uses your pin, map center or phone fix.",13))
        val auto=Switch(this).apply{
            text="Update all counties every 6 hours"
            setTextColor(Color.WHITE);minHeight=dp(52)
            isChecked=Weather.auto(this@WeatherScreen)
            setOnClickListener{
                if(!Weather.schedule(this@WeatherScreen,isChecked)){
                    isChecked=Weather.auto(this@WeatherScreen)
                    Toast.makeText(context,"Scheduling unavailable",Toast.LENGTH_SHORT).show()
                }
            }
        }
        add(auto)
        add(label("Android schedules updates when connected. Local points refresh only on request.",13),0)
        add(button("Weather data by Open-Meteo  ↗"){
            runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")))}
        })
    }
}

private class CountyMap(ctx:Context,val regions:Map<String,District>,val choose:(String)->Unit):View(ctx){
    private var selected=""
    private var highs=emptyMap<String,Int>()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val paths=regions.mapValues{(_,area)->Path().apply{
        fillType=Path.FillType.EVEN_ODD
        for(r in area.rings){
            val a=r.xy
            for(i in a.indices step 2){
                val x=((a[i+1]/1e6+80.2)*.78).toFloat()
                val y=(38.95-a[i]/1e6).toFloat()
                if(i==0) moveTo(x,y) else lineTo(x,y)
            }
            close()
        }
    }}
    fun show(county:String,h:Map<String,Int>){selected=county; highs=h;invalidate()}
    private val scale get()=min(width/4.1f,height/3.6f)
    override fun onDraw(canvas:Canvas){
        canvas.translate(width/2f,height/2f)
        canvas.scale(scale,scale)
        for((key,path) in paths){
            val t=highs[key]
            paint.style=Paint.Style.FILL
            paint.color=if(t==null) 0xff344452.toInt() else Color.HSVToColor(floatArrayOf((220f-(t-20)*2.8f).coerceIn(12f,235f),.64f,.82f))
            canvas.drawPath(path,paint)
            paint.style=Paint.Style.STROKE
            paint.color=Color.BLACK
            paint.strokeWidth=1f/scale
            canvas.drawPath(path,paint)
        }
        paint.color=Color.WHITE
        paint.strokeWidth=3f/scale
        paths[selected]?.let{canvas.drawPath(it,paint)}
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.action==MotionEvent.ACTION_UP){
            performClick()
            val m=Mark(38.95-(e.y-height/2f)/scale,(e.x-width/2f)/scale/.78-80.2)
            regions.entries.firstOrNull{it.value.contains(m)}?.let{choose(it.key)}
        }
        return true
    }
    override fun performClick():Boolean{super.performClick();return true}
}
