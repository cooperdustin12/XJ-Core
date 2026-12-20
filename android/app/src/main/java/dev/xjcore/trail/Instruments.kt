package dev.xjcore.trail

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.hardware.*
import android.location.*
import android.media.MediaCodecList
import android.os.*
import android.view.*
import android.widget.*
import java.util.Locale
import kotlin.math.*

class Instruments:Activity(), SensorEventListener {
    private val sm by lazy { getSystemService(SensorManager::class.java) }
    private val lm by lazy { getSystemService(LocationManager::class.java) }
    private val handler=Handler(Looper.getMainLooper())
    private val tabs=listOf("Motion","Sky","System","Hardware","Compass")
    private val compass by lazy{PhoneCompass(this)}
    private var dial:CompassDial?=null
    private var locked:Double?=null
    private var useTrue=false
    private var tab=4
    private lateinit var stack:LinearLayout
    private lateinit var strip:LinearLayout
    private lateinit var scroll:ScrollView
    private val fields=mutableMapOf<String,TextView>()
    private var active=false
    private var report=""
    private var output=""
    private var gravityType=Sensor.TYPE_GRAVITY
    private val samples=mutableMapOf<Int,FloatArray>()
    private val timestamps=mutableMapOf<Int,Long>()
    private val quality=mutableMapOf<Int,Int>()
    private var base=0.0
    private var zero:FloatArray?=null
    private var recent=ArrayDeque<Pair<Long,Double>>()
    private var pressure=0.0
    private var fix:Location?=null
    private var status:GnssStatus?=null
    private var seen=0L
    private var gpsState=""
    private var sky:Sky?=null
    private fun now()=SystemClock.elapsedRealtime()
    private fun px(i:Int)=(resources.displayMetrics.density*i).roundToInt()
    private fun Double.f()=String.format(Locale.US,"%.1f",this)
    private fun label(s:String,size:Int,c:Int)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(c);setPadding(px(12),px(8),px(12),px(8))
    }
    private fun button(s:String,go:()->Unit)=label(s,14,Style.amber).apply{
        gravity=Gravity.CENTER;minHeight=px(48);isFocusable=true
        background=Style.panel(resources.displayMetrics.density);setOnClickListener{go()}
    }
    private fun card(name:String){
        stack.addView(label(name.uppercase(),12,Style.muted).apply{letterSpacing=.1f})
        val value=label("—",16,Color.WHITE).apply{
            background=Style.panel(resources.displayMetrics.density);setLineSpacing(px(3).toFloat(),1f)
        }
        stack.addView(value);fields[name]=value
    }
    private fun set(name:String,s:String){fields[name]?.let{if(it.text!=s)it.text=s}}
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        tab=b?.getInt("tab")?:4
        useTrue=b?.getBoolean("trueNorth")?:false
        if(b?.containsKey("lock")==true)locked=b.getDouble("lock")
        base=b?.getDouble("base")?:0.0
        zero=b?.getFloatArray("zero")
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setBackgroundColor(Style.ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(px(12)+i.systemWindowInsetLeft,i.systemWindowInsetTop,px(12)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        setContentView(root)
        root.addView(pageHeader("Instruments"))
        strip=LinearLayout(this)
        root.addView(HorizontalScrollView(this).apply{addView(strip)})
        listOf(4,0,1,2,3).forEach{i->strip.addView(button(tabs[i]){if(i!=tab){stop();tab=i;show();start()}})}
        stack=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,px(8),0,px(20))}
        scroll=ScrollView(this).apply{addView(stack)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))

        Thread{
            val data=runCatching{hardwareInventory()}.getOrElse{"Inventory unavailable"}
            runOnUiThread{if(!isDestroyed){report=data;set("Device report",data)}}
        }.start()
    }
    override fun onSaveInstanceState(b:Bundle){
        super.onSaveInstanceState(b);b.putInt("tab",tab);b.putBoolean("trueNorth",useTrue);locked?.let{b.putDouble("lock",it)};b.putDouble("base",base);b.putFloatArray("zero",zero)
    }
    private fun show(){
        fields.clear();sky=null;dial=null;stack.removeAllViews();scroll.scrollTo(0,0)
        listOf(4,0,1,2,3).forEachIndexed{index,it->
            val t=strip.getChildAt(index) as TextView
            t.isSelected=it==tab;t.setTextColor(if(t.isSelected)Style.ink else Style.muted)
            t.background=Style.panel(resources.displayMetrics.density,if(t.isSelected)Style.amber else Style.ink)
            if(t.isSelected)t.post{t.requestRectangleOnScreen(Rect(0,0,t.width,t.height))}
        }
        when(tab){
            0->{
                card("Phone tilt")
                stack.addView(button("Zero tilt here"){val g=sample(gravityType)
                    if(g!=null && FieldMath.magnitude(g) in 9.5..10.1 && (sample(4)?.let{FieldMath.magnitude(it)}?:0.0)<0.05)zero=g.clone() else toast("Wait for steady gravity")
                })
                card("Pressure");stack.addView(button("Set elevation reference"){if(sample(6)!=null)base=pressure else toast("No recent pressure")})
                card("Movement");card("Magnetic field")
                stack.addView(label("Hold still to zero. Axes follow the phone’s natural orientation. Tilt is relative to gravity, unsuitable for rollover warnings. Pressure changes can mimic climbing. References last until you leave Instruments.",13,Style.muted))
                stack.addView(button("Clear both references"){zero=null;base=0.0})
            }
            1->{
                if(checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
                    stack.addView(button("Allow precise location"){requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION),7)})
                card("GNSS");sky=Sky();stack.addView(sky,-1,px(224))
                stack.addView(label("North up   ·   Amber used in fix   ·   Gray tracked",13,Style.muted))
                card("Position quality");card("Signals")
            }
            4->{
                dial=CompassDial(this)
                stack.addView(dial,-1,px(292))
                card("Heading")
                val row=LinearLayout(this)
                fun add(name:String,action:()->Unit){
                    row.addView(button(name,action),LinearLayout.LayoutParams(0,-2,1f))
                }
                add(if(locked==null)"Lock bearing" else "Clear bearing"){
                    if(locked!=null)locked=null else {
                        locked=compass.read().degrees
                        if(locked==null){toast("Wait for a reliable heading");return@add}
                    }
                    show()
                }
                add(if(useTrue)"Use magnetic" else "Use true north"){
                    useTrue=!useTrue
                    if(useTrue && checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
                        requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION),7)
                    stop();show();start()
                }
                stack.addView(row)
                card("Sensor check")
                stack.addView(label("Flat • point the screen’s top edge forward. Upright • aim the rear camera. The amber pointer is forward. A mint dot marks a locked bearing.\n\nIf the reading drifts, step away from vehicles, steel and magnetic mounts. Remove magnetic accessories and slowly turn the phone through several orientations. Compare against a known direction. Magnetic interference can go undetected.",14,Style.muted))
            }
            2->{card("Power");card("Thermal status");card("Surroundings")}
            else->{
                stack.addView(button("Export hardware report"){
                    if(report.isBlank())toast("Preparing report") else {
                        output=report
                        runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"XJ-hardware.txt"),9)}.onFailure{toast("File picker unavailable")}
                    }
                })
                stack.addView(label("Includes device model and reported capabilities. Excludes coordinates, sensor samples and unique device IDs.",13,Style.muted))
                card("Device report");set("Device report",report.ifBlank{"Reading hardware…"})
            }
        }
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code!=9 || result!=RESULT_OK)return
        val uri=data?.data?:return
        val content=output.ifBlank{report}
        if(content.isBlank()){toast("Please retry export");return}
        Thread{
            val ok=runCatching{requireNotNull(contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use{it.write(content)}}.isSuccess
            runOnUiThread{toast(if(ok)"Report saved" else "Unable to save report")}
        }.start()
    }
    private val listener=object:LocationListener{
        override fun onLocationChanged(l:Location){if(active && (tab==1 || tab==4))fix=l}
        override fun onProviderDisabled(p:String){fix=null;status=null;gpsState="Location disabled"}
        override fun onProviderEnabled(p:String){gpsState="Waiting for satellites"}
        override fun onStatusChanged(p:String?,s:Int,b:Bundle?){}
    }
    private val callback=object:GnssStatus.Callback(){
        override fun onSatelliteStatusChanged(s:GnssStatus){if(active&&tab==1){status=s;seen=now();sky?.invalidate()}}
        override fun onStopped(){status=null;fix=null;gpsState="GNSS stopped"}
    }
    override fun onResume(){super.onResume();if(fields.isEmpty() || tab==1 || tab==4)show();start()}
    override fun onPause(){stop();super.onPause()}
    private val tick=object:Runnable{
        override fun run(){
            if(!active)return
            when(tab){0->motion();1->satellites();2->system();4->heading()}
            if(tab!=3)handler.postDelayed(this,when(tab){4->80L;0->250L;else->1000L})
        }
    }
    private fun start(){
        active=true
        gravityType=if(sm.getDefaultSensor(9)!=null)9 else 1
        val types=when(tab){0->listOf(gravityType,6,10,4);2->listOf(5,8);else->emptyList()}
        for(type in types)sm.getDefaultSensor(type)?.let{sm.registerListener(this,it,50000)}
        if(tab==4 || tab==0)compass.start()
        if(tab==4 && useTrue && checkSelfPermission(ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED){
            runCatching{lm.requestLocationUpdates("gps",2000L,0f,listener)}
        }
        if(tab==1){
            gpsState=when{
                checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED->"Precise location required"
                else->runCatching{
                    lm.requestLocationUpdates("gps",1000L,0f,listener)
                    val registered=lm.registerGnssStatusCallback(callback,handler)
                    when{!lm.isProviderEnabled("gps")->"Location disabled";!registered->"Satellite status unavailable";else->"Waiting for satellites"}
                }.getOrDefault("GPS unavailable")
            }
        }
        tick.run()
    }
    private fun stop(){
        active=false;handler.removeCallbacks(tick);sm.unregisterListener(this)
        compass.stop()
        if(tab==1 || tab==4)runCatching{lm.removeUpdates(listener)}
        if(tab==1)runCatching{lm.unregisterGnssStatusCallback(callback)}
        samples.clear();timestamps.clear();quality.clear();recent.clear();pressure=0.0;fix=null;status=null
    }
    override fun onAccuracyChanged(s:Sensor?,a:Int){}
    override fun onSensorChanged(e:SensorEvent){
        if(!active || e.values.any{!it.isFinite()})return
        val t=e.sensor.type
        val v=e.values.clone()
        if(t==6){
            if(v[0] !in 250f..1150f)return
            pressure=if(pressure==0.0)v[0].toDouble() else .9*pressure+.1*v[0]
        }
        if(t==1)samples[t]?.let{old->for(i in 0..2)v[i]=.9f*old[i]+.1f*v[i]}
        samples[t]=v;timestamps[t]=e.timestamp/1000000;quality[t]=e.accuracy
        if(t==10){
            recent.addLast(e.timestamp/1000000 to FieldMath.magnitude(v))
            while(recent.size>200)recent.removeFirst()
        }
    }
    private fun sample(type:Int)=samples[type]?.takeIf{now()-(timestamps[type]?:0)<3000}
    private fun motion(){
        val g=sample(gravityType)
        val z=zero
        set("Phone tilt",if(g==null || FieldMath.magnitude(g) !in 8.8..10.8)"Waiting for steady gravity" else {
            fun axis(i:Int)=(FieldMath.tilt(g,i)-(z?.let{FieldMath.tilt(it,i)}?:0.0)).f()+"°"
            "Right edge   "+axis(0)+"     Top   "+axis(1)+"\n"+(if(z==null)"Absolute" else "Zero applied")+" • "+(if(gravityType==1)"Filtered acceleration" else "Gravity sensor")
        })
        set("Pressure",if(sample(6)==null)"No recent pressure" else pressure.f()+" hPa\n"+if(base>0)"Relative elevation   "+FieldMath.deltaFeet(base,pressure).f()+" ft" else "Reference unset")
        val w=recent.filter{now()-it.first<3000}.map{it.second}
        val rms=if(w.isEmpty())"—" else sqrt(w.map{it*it}.average()).f()
        val spin=sample(4)?.let{Math.toDegrees(FieldMath.magnitude(it)).f()}?:"—"
        set("Movement","Rotation   $spin °/s\nLinear RMS   $rms m/s²   •   last 3 s")
        val h=compass.read()
        set("Magnetic field",h.title()+(h.field?.let{" · ${it.f()} μT"}?:""))
    }
    private fun heading(){
        val h=compass.read()
        val l=fix
        val fresh=l?.takeIf{driveFix(it,now())!=null}
        val correction=if(useTrue && fresh!=null)GeomagneticField(fresh.latitude.toFloat(),fresh.longitude.toFloat(),
            if(fresh.hasAltitude())fresh.altitude.toFloat() else 0f,System.currentTimeMillis()).declination.toDouble() else null
        val reference=if(correction!=null)"TRUE" else "MAGNETIC"
        val offset=correction?:0.0
        val angle=h.degrees?.let{CompassMath.wrap(it+offset)}
        dial?.update(angle,reference,locked?.let{CompassMath.wrap(it+offset)})
        val lock=locked
        val line=when{
            angle==null->h.status
            lock==null->"${h.axis}  ·  ${CompassMath.label(angle)} ${reference.lowercase()}"
            else->{
                val turn=CompassMath.delta(angle,lock+offset)
                val action=if(abs(turn)<3)"Aligned" else "${abs(turn).roundToInt()}° "+if(turn>0)"right" else "left"
                "${h.axis} · Locked ${CompassMath.label(lock+offset)} · $action"
            }
        }
        val note=when{
            !useTrue->"Magnetic north · no GPS needed"
            correction!=null->"True north · declination ${correction.f()}°"
            checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED->"Magnetic · precise location permission needed for true north"
            else->"Magnetic · waiting for fresh GPS for true north"
        }
        set("Heading",line+"\n"+note)
        val course=fresh?.takeIf{it.hasSpeed() && it.speed>=1.5f && it.accuracy<=15 && it.hasBearing() &&
            (!it.hasBearingAccuracy() || it.bearingAccuracyDegrees in 0f..25f)}
        set("Sensor check",listOfNotNull(h.source.takeIf{it.isNotBlank()},h.field?.let{"${it.f()} μT"},
            h.error?.let{"Estimated error ${it.f()}°"}).joinToString(" · ")+
            if(useTrue)"\nGPS course · "+(course?.let{CompassMath.label(it.bearing.toDouble())+" true"}?:"needs movement and a good fix") else "")
    }
    private fun system(){
        val b=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val temp=b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)
        val pm=getSystemService(PowerManager::class.java)
        set("Power",(if(level in 0..100)"$level%" else "—")+"   •   "+(if((b?.getIntExtra("plugged",0)?:0)>0)"Plugged in" else "Battery")+"\nPower saver   "+if(pm.isPowerSaveMode)"On" else "Off")
        val state=if(Build.VERSION.SDK_INT>=29)listOf("None","Light","Moderate","Severe","Critical","Emergency","Shutdown").getOrNull(pm.currentThermalStatus) else null
        set("Thermal status","System throttling   "+(state?:"Unknown")+"\nBattery   "+if(temp!=null && temp!=Int.MIN_VALUE)(temp/10.0).f()+" °C" else "—")
        fun last(t:Int)=samples[t]?.let{it[0].toDouble().f()}?:"—"
        set("Surroundings","Last reported\nLight   "+last(5)+" lux\nProximity   "+last(8)+" cm • may be binary")
    }
    private fun satellites(){
        if(now()-seen>5000 && status!=null){status=null;gpsState="Satellite data stale";sky?.invalidate()}
        val s=status
        val ids=0 until (s?.satelliteCount?:0)
        set("GNSS",if(s==null)gpsState else "${ids.count{s.usedInFix(it)}} used / ${ids.count()} signals   •   ${(now()-seen)/1000}s ago")
        set("Position quality",fix?.let{l->
            val age=(now()-l.elapsedRealtimeNanos/1000000)/1000
            if(age>=5)"Stale fix   •   $age s ago" else {
                val h=if(l.hasAccuracy())"±${l.accuracy} m" else "—"
                val v=if(l.hasVerticalAccuracy())"±${l.verticalAccuracyMeters} m" else "—"
                val sp=if(l.hasSpeedAccuracy())"±"+l.speedAccuracyMetersPerSecond.toDouble().f()+" m/s" else "—"
                val course=if(l.hasBearingAccuracy())"±"+l.bearingAccuracyDegrees.toDouble().f()+"°" else "—"
                "Fix age   $age s\nHorizontal   $h   /   Vertical   $v\nSpeed   $sp   /   Course   $course"
            }
        }?:"No current fix")
        set("Signals",if(s==null || ids.isEmpty())"No live signals" else ids.sortedByDescending{s.getCn0DbHz(it)}.joinToString("\n"){i->
            val name=listOf("Other","GPS","SBAS","GLONASS","QZSS","BeiDou","Galileo","NavIC").getOrNull(s.getConstellationType(i))?:"Other"
            val band=if(s.hasCarrierFrequencyHz(i))"   "+(s.getCarrierFrequencyHz(i)/1e6).f()+" MHz" else ""
            (if(s.usedInFix(i))"✓ " else "")+name+" "+s.getSvid(i)+"   "+s.getCn0DbHz(i).toDouble().f()+" dB-Hz"+band
        })
    }
    private inner class Sky:View(this@Instruments){
        private val p=Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c:Canvas){
            val x=width/2f;val y=height/2f;val radius=min(x,y)-px(22)
            if(radius<=0)return
            p.color=0xff435463.toInt();p.style=Paint.Style.STROKE;p.strokeWidth=px(1).toFloat()
            for(i in 1..3)c.drawCircle(x,y,radius*i/3,p)
            c.drawLine(x-radius,y,x+radius,y,p);c.drawLine(x,y-radius,x,y+radius,p)
            p.style=Paint.Style.FILL;p.textSize=px(12).toFloat();p.textAlign=Paint.Align.CENTER;p.color=Style.muted
            "NESW".forEachIndexed{i,ch->val (a,b)=FieldMath.point(i*90f,0f);c.drawText(ch.toString(),x+a*(radius+px(12)),y+b*(radius+px(12))+px(4),p)}
            val s=status?:return
            for(i in 0 until s.satelliteCount){
                val (a,b)=FieldMath.point(s.getAzimuthDegrees(i),s.getElevationDegrees(i))
                p.color=if(s.usedInFix(i))Style.amber else Style.muted
                c.drawCircle(x+a*radius,y+b*radius,px(if(s.usedInFix(i))5 else 3).toFloat(),p)
            }
        }
    }
}

internal fun Context.hardwareInventory()=buildString{
        val lm=getSystemService(LocationManager::class.java)
        val sm=getSystemService(SensorManager::class.java)
        appendLine("XJ Drive 0.14.0 • ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}")
        val pm=packageManager
        for((name,id) in mapOf("USB host" to "android.hardware.usb.host","Bluetooth" to "android.hardware.bluetooth","BLE" to "android.hardware.bluetooth_le","Wi-Fi" to "android.hardware.wifi","GPS" to "android.hardware.location.gps"))
            appendLine("$name   "+if(pm.hasSystemFeature(id))"Reported" else "Not reported")
        if(Build.VERSION.SDK_INT>=31)runCatching{
            val c=lm.gnssCapabilities
            appendLine("Raw GNSS measurements   "+c.hasMeasurements())
            appendLine("Navigation messages   "+c.hasNavigationMessages())
        }
        val all=sm.getSensorList(Sensor.TYPE_ALL)
        appendLine("\nSENSORS   /   ${all.size}")
        for(s in all.sortedBy{it.name}){
            appendLine("\n${s.name} • ${s.vendor}")
            appendLine(s.stringType)
            appendLine("Range ${s.maximumRange} • Step ${s.resolution} • ${s.power} mA")
            if(s.minDelay>0)appendLine("Min interval ${s.minDelay} μs • nominal ceiling "+String.format(Locale.US,"%.1f",1e6/s.minDelay)+" Hz")
            else appendLine("Event driven")
        }
        appendLine("\nAUDIO DECODERS • reported, untested")
        runCatching{for(c in MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filterNot{it.isEncoder}){
            val types=c.supportedTypes.filter{it.startsWith("audio/")}
            if(types.isNotEmpty())appendLine("\n"+types.joinToString()+"\n"+c.name)
        }}.onFailure{appendLine("Decoder list unavailable")}
    }
