package dev.xjcore.trail

import android.app.*
import android.graphics.*
import android.hardware.*
import android.os.*
import android.view.*
import android.widget.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

class Vehicle:Activity(),SensorEventListener {
    private val sensors by lazy{getSystemService(SensorManager::class.java)}
    private val prefs by lazy{getSharedPreferences("vibration",0)}
    private val mounts=listOf("Console","Dashboard","Windshield","Custom")
    private var mount=0
    private var cylinders=6
    private var gate=Pulse.Gate()
    private val samples=ArrayDeque<PulseSample>()
    private val rotations=ArrayDeque<Pair<Double,Double>>()
    private val worker=Executors.newSingleThreadExecutor()
    private val handler=Handler(Looper.getMainLooper())
    private var generation=0
    private var busy=false
    private var state=""
    private var level=0.0
    private var baseline=0.02
    private val history=ArrayDeque<String>()
    private var latest: Spectrum?=null
    private lateinit var display:TextView
    private lateinit var info:TextView
    private lateinit var events:TextView
    private lateinit var setup:TextView
    private lateinit var graph:View
    private fun px(v:Int)=(resources.displayMetrics.density*v).roundToInt()
    private fun field(size:Int,color:Int)=TextView(this).apply{
        textSize=size.toFloat();setTextColor(color);setPadding(px(10),px(8),px(10),px(8))
    }
    private fun control(s:String,fn:()->Unit)=field(15,Style.amber).apply{
        text=s;gravity=Gravity.CENTER;minHeight=px(48);background=Style.panel(resources.displayMetrics.density)
        isFocusable=true;setOnClickListener{fn()}
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        mount=prefs.getInt("mount",0);cylinders=prefs.getInt("cyl",6)
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setBackgroundColor(Style.ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(px(12)+i.systemWindowInsetLeft,i.systemWindowInsetTop,px(12)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        setContentView(root);root.addView(pageHeader("Vehicle"))
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(ScrollView(this).apply{addView(body)})
        body.addView(field(12,Style.muted).apply{text="PARKED TEST   /   PHONE SENSORS"})
        display=field(27,Color.WHITE);body.addView(display)
        graph=object:View(this){
            val pen=Paint(1)
            override fun onDraw(c:Canvas){
                c.drawColor(Style.surface)
                pen.textSize=px(11).toFloat()
                for(i in 1..6){
                    val x=width*i/6.5f
                    pen.color=0xff364653.toInt();c.drawLine(x,0f,x,height.toFloat(),pen)
                    pen.color=Style.muted;c.drawText((i*10).toString(),x-px(6),height-px(4).toFloat(),pen)
                }
                val s=latest?:return
                val hi=s.bins.max().coerceAtLeast(1e-9)
                pen.color=Style.amber;pen.strokeWidth=width/260f
                val y=height-px(20).toFloat()
                for(i in s.bins.indices){val x=i*width/260f;c.drawLine(x,y,x,y-y*.9f*sqrt(s.bins[i]/hi).toFloat(),pen)}
            }
        }
        body.addView(graph,-1,px(128))
        body.addView(field(12,Style.muted).apply{text="Relative amplitude   /   Hz   •   3 s window"})
        info=field(15,Color.WHITE);body.addView(info)
        setup=control("") {
            AlertDialog.Builder(this).setTitle("Mount profile").setItems(mounts.toTypedArray()){_,i->
                mount=i;prefs.edit().putInt("mount",i).apply();reset()
            }.show()
        };body.addView(setup)
        body.addView(control("Four-stroke cylinder count"){
            val options=listOf(3,4,5,6,8,10,12)
            AlertDialog.Builder(this).setTitle("Cylinders").setItems(options.map{it.toString()}.toTypedArray()){_,i->
                cylinders=options[i];prefs.edit().putInt("cyl",cylinders).apply();reset()
            }.show()
        })
        capture=control("Record 30 s · steady idle"){
            if(started!=0L)cancelCapture()
            else{
                started=SystemClock.elapsedRealtime()
                capture.text="Recording · tap to cancel"
            }
        }
        body.addView(capture)
        body.addView(control("Vehicle health history"){startActivity(android.content.Intent(this,Health::class.java))})
        body.addView(control("Save engine-off baseline"){
            if(level>0 && level<.08 && state=="Quiet" && fresh()){
                prefs.edit().putFloat("base$mount",level.toFloat()).apply();reset()
            }else Toast.makeText(this,"Wait for a quiet window with engine off",Toast.LENGTH_SHORT).show()
        })
        body.addView(field(13,Style.muted).apply{text="OBD-II   /   Disconnected\nUse only while parked with phone secured. RPM assumes the strongest vibration matches combustion frequency. Other sources can mimic idle. No diagnostic or ignition confirmation."})
        events=field(14,Style.muted);body.addView(events)
    }
    private val levels=ArrayList<Double>()
    private val spins=ArrayList<Double>()
    private var started=0L
    private lateinit var capture:TextView
    private fun cancelCapture(){
        started=0L;levels.clear();spins.clear()
        capture.text="Record 30 s · steady idle"
    }
    private fun reset(){
        cancelCapture()
        generation++;samples.clear();rotations.clear();latest=null;graph.invalidate()
        baseline=prefs.getFloat("base$mount",.02f).toDouble()
        gate=Pulse.Gate();state="";level=0.0
        setup.text="Mount   /   "+mounts[mount]+"   •   $cylinders cylinders"
        info.text="Quiet reference   %.3f m/s²".format(Locale.US,baseline)
        display.text="Collecting…"
    }
    override fun onResume(){
        super.onResume();reset()
        for(type in listOf(1,4))sensors.getDefaultSensor(type)?.let{sensors.registerListener(this,it,if(type==1)5000 else 50000)}
        handler.postDelayed(loop,1000)
    }
    override fun onPause(){generation++;handler.removeCallbacks(loop);sensors.unregisterListener(this);super.onPause()}
    override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
    override fun onAccuracyChanged(s:Sensor?,a:Int){}
    override fun onSensorChanged(e:SensorEvent){
        val t=e.timestamp*1e-9
        if(e.values.any{!it.isFinite()})return
        if(e.sensor.type==1){
            samples.addLast(PulseSample(t,DoubleArray(3){e.values[it].toDouble()}))
            while(samples.first().sec<t-3 || samples.size>900)samples.removeFirst()
        }else{
            rotations.addLast(t to FieldMath.magnitude(e.values))
            while(rotations.first().first<t-3 || rotations.size>500)rotations.removeFirst()
        }
    }
    private fun fresh():Boolean{
        val t=SystemClock.elapsedRealtimeNanos()*1e-9
        return t-(samples.lastOrNull()?.sec?:0.0)<.5 && t-(rotations.lastOrNull()?.first?:0.0)<.5
    }
    private val loop=object:Runnable{
        override fun run(){
            handler.postDelayed(this,1000)
            if(!fresh()){reset();display.text="Waiting for sensors";return}
            if(busy)return
            val data=samples.toList();val spin=rotations.maxOf{it.second};val token=generation
            busy=true
            worker.execute{
                val result=Pulse.analyze(data)
                runOnUiThread{
                    busy=false
                    if(token==generation && fresh())update(result,spin)
                }
            }
        }
    }
    private fun update(s:Spectrum?,spin:Double){
        latest=s;graph.invalidate()
        if(started!=0L){
            val elapsed=(SystemClock.elapsedRealtime()-started)/1000.0
            capture.text="Recording   ${elapsed.toInt()} / 30 s · Cancel"
            if(spin>=.08){
                cancelCapture()
                Toast.makeText(this,"Phone moved. Repeat with a fixed mount.",Toast.LENGTH_LONG).show()
            }else if(elapsed>=3&&s!=null){
                levels.add(s.rms);spins.add(spin)
            }
            if(started!=0L&&elapsed>=30){
                if(levels.size>=20){
                    HealthData.save(this,org.json.JSONObject().put("source","Phone").put("utc",java.time.Instant.now().toString())
                        .put("mount",mounts[mount]).put("seconds",elapsed.roundToInt())
                        .put("samples",org.json.JSONObject().put("rms",org.json.JSONArray(levels)).put("spin",org.json.JSONArray(spins))))
                    Toast.makeText(this,"Saved to Vehicle health",Toast.LENGTH_LONG).show()
                }else Toast.makeText(this,"Too few samples. Repeat test.",Toast.LENGTH_LONG).show()
                cancelCapture()
            }
        }
        if(s==null){gate=Pulse.Gate();display.text="Collecting…";return}
        level=s.rms
        val match=gate.accept(Pulse.candidate(s,baseline,spin))
        val next=when{
            spin>=.08->"Motion detected"
            !s.usable && s.rms>=.08->"Uncertain signal"
            match->"Possible idle"
            s.rms<.08->"Quiet"
            else->"Checking vibration"
        }
        if(state!=next){
            state=next
            history.addFirst(java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(java.util.Date())+"   "+state+"   •   "+mounts[mount])
            if(history.size>8)history.removeLast()
            events.text="SESSION EVENTS\n"+history.joinToString("\n")
        }
        display.text=if(match)"≈ "+(s.peak*120/cylinders).roundToInt()+" RPM\nEstimated idle" else "$state\n— RPM"
        val peak=if(s.usable)"%.2f Hz".format(Locale.US,s.peak) else "Unavailable"
        info.text="Peak   $peak   •   %.0f%% band power\nRMS   %.3f m/s²   •   %.1f Hz effective\nQuiet reference   %.3f m/s²".format(Locale.US,s.quality*100,s.rms,s.rate,baseline)
    }
}
