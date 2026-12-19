package dev.xjcore.trail

import android.app.*
import android.hardware.*
import android.content.Intent
import android.location.*
import android.os.*
import java.io.File

// All callbacks and session state run on the main looper.
object Session {
    var movement=MotionWindow()
    fun ageMs():Long=if(fixTime==0L)SystemClock.elapsedRealtime()-since else (SystemClock.elapsedRealtimeNanos()-fixTime)/1000000L
    fun health()=recordingHealth(ageMs(),points.lastOrNull()?.accuracy)
    var since=0L
    var course:Float?=null
    var tilt=Tilt()
    var mountRequested=false
    var gyro=Channel("Gyro","°/s")
    var accel=Channel("Accel","m/s²")
    var baseline=Baseline()
    var fixTime=0L
    var error=""
    val points = mutableListOf<Fix>()
    var selected:File?=null
    var active = false
    var message = ""
    var listener: (() -> Unit)? = null
    fun show(text:String){ message=text; listener?.invoke() }
}

class TrailService : Service(), LocationListener, SensorEventListener {
    private var window=GyroWindow()
    private var sensors:SensorManager?=null
    private var writer:java.io.BufferedWriter?=null
    private lateinit var log:File
    private val heartbeat=Handler(Looper.getMainLooper())
    private var lastAttempt=0L
    private var lastState=""
    private var noteBuilder:Notification.Builder?=null
    private fun conditions(){
        val power=getSystemService(PowerManager::class.java)
        fun bit(b:Boolean)=if(b)1 else 0
        row("0.11.10,power_state,${SystemClock.elapsedRealtimeNanos()},${bit(power.isPowerSaveMode)},${bit(power.isDeviceIdleMode)},${bit(power.isIgnoringBatteryOptimizations(packageName))},${System.currentTimeMillis()}")
    }
    private val monitor=object:Runnable{
        override fun run(){
            if(!Session.active||writer==null)return
            val now=SystemClock.elapsedRealtime()
            val age=Session.ageMs()
            val state=Session.health()
            try{
                if(state!=lastState){
                    lastState=state
                    conditions()
                    row("0.11.10,gps_health,${SystemClock.elapsedRealtimeNanos()},$age,${Session.points.lastOrNull()?.accuracy?:""},${state.substringAfterLast(' ')},${System.currentTimeMillis()}")
                    runCatching{noteBuilder?.let{getSystemService(NotificationManager::class.java).notify(31,it.setContentText("$state • tap to review").setOnlyAlertOnce(true).build())}}
                }
                // Refresh the same listener. Never drop an existing subscription to retry.
                if(age>=30000 && now-lastAttempt>=60000){
                    lastAttempt=now
                    val result=runCatching{
                        if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER))"disabled"
                        else {gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000L,0f,this@TrailService);"requested"}
                    }.getOrElse{"failed"}
                    row("0.11.10,gps_retry,${SystemClock.elapsedRealtimeNanos()},$age,,$result,${System.currentTimeMillis()}")
                    writer?.flush()
                }
            }catch(e:java.io.IOException){finishTrail("Storage error • stopped");return}
            heartbeat.postDelayed(this,2000L)
        }
    }
    private var rows=0
    private val displayEvents=object:android.content.BroadcastReceiver(){
        override fun onReceive(context:android.content.Context,intent:Intent){
            if(!Session.active)return
            try{screen()}catch(e:java.io.IOException){finishTrail("Storage error • stopped")}
        }
    }
    private fun screen(){
        val mode=if(getSystemService(PowerManager::class.java).isInteractive)"interactive" else "noninteractive"
        val lock=if(getSystemService(KeyguardManager::class.java).isKeyguardLocked)"locked" else "unlocked"
        row("0.11.10,${mode}_$lock,${SystemClock.elapsedRealtimeNanos()},,,,${System.currentTimeMillis()}")
    }
    private val extras=mapOf(
        Sensor.TYPE_GRAVITY to "gravity_m_s2", Sensor.TYPE_LINEAR_ACCELERATION to "linear_m_s2",
        Sensor.TYPE_MAGNETIC_FIELD to "magnetic_uT", Sensor.TYPE_PRESSURE to "pressure_hPa")
    private val previous=mutableMapOf<Int,Long>()
    private val satellites=object:GnssStatus.Callback(){
        override fun onSatelliteStatusChanged(s:GnssStatus){
            if(!Session.active || writer==null)return
            val all=mutableSetOf<Pair<Int,Int>>();val used=mutableSetOf<Pair<Int,Int>>()
            for(i in 0 until s.satelliteCount){
                val id=s.getConstellationType(i) to s.getSvid(i)
                all.add(id);if(s.usedInFix(i))used.add(id)
            }
            try{row("0.11.10,gnss_counts,${SystemClock.elapsedRealtimeNanos()},${all.size},${used.size},${s.satelliteCount},")}
            catch(e:java.io.IOException){finishTrail("Storage error • stopped")}
        }
    }
    private fun startMotion(){
        Session.movement=MotionWindow()
        lastState=""
        lastAttempt=Session.since-60000L
        Session.tilt=Tilt()
        Session.mountRequested=false
        window=GyroWindow()
        Session.gyro=Channel("Gyro","°/s")
        Session.accel=Channel("Accel","m/s²")
        Session.baseline=Baseline()
        Session.fixTime=0L
        Session.error=""
        writer=log.motion().bufferedWriter()
        row("version,event,elapsed_ns,x,y,z,utc_ms")
        val manager=getSystemService(SensorManager::class.java)
        sensors=manager
        fun listen(type:Int,c:Channel){
            c.state=runCatching {
                val sensor=manager.getDefaultSensor(type)
                when {
                    sensor==null->"Unavailable"
                    manager.registerListener(this,sensor,50000)->"Waiting for samples"
                    else->"Registration failed"
                }
            }.getOrDefault("Sensor error")
        }
        listen(Sensor.TYPE_GYROSCOPE,Session.gyro)
        listen(Sensor.TYPE_ACCELEROMETER,Session.accel)
        row("0.11.10,start,${SystemClock.elapsedRealtimeNanos()},,,,${System.currentTimeMillis()}")
        registerReceiver(displayEvents,android.content.IntentFilter().apply{
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        screen()
        heartbeat.post(monitor)
        previous.clear()
        for(type in extras.keys)runCatching{
            manager.getDefaultSensor(type)?.let{manager.registerListener(this,it,if(type==6)500000 else 100000)}
        }
        runCatching{gps.registerGnssStatusCallback(satellites,Handler(Looper.getMainLooper()))}
        writer?.flush()
    }
    private fun row(value:String){
        writer?.apply {
            write(value)
            newLine()
            if(++rows%40==0)flush()
        }
    }
    private fun stopGyro(){
        heartbeat.removeCallbacks(monitor)
        noteBuilder=null
        runCatching{gps.unregisterGnssStatusCallback(satellites)}
        runCatching { unregisterReceiver(displayEvents) }
        runCatching { sensors?.unregisterListener(this) }
        runCatching { writer?.close() }.onFailure { Session.error="Motion file close failed" }
        writer=null
        sensors=null
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(event:SensorEvent){
        if(!Session.active)return
        val type=event.sensor.type
        extras[type]?.let{kind->
            val t=event.timestamp
            val v=event.values
            val pressure=type==Sensor.TYPE_PRESSURE
            if(t-(previous[type]?:0L)<(if(pressure)450000000L else 90000000L) ||
                v.size<(if(pressure)1 else 3) || v.any{!it.isFinite()})return
            previous[type]=t
            val fields=if(pressure)"${v[0]},," else "${v[0]},${v[1]},${v[2]}"
            try{row("0.11.10,$kind,$t,$fields,")}catch(e:java.io.IOException){finishTrail("Storage error • stopped")}
            return
        }
        val gyro=event.sensor.type==Sensor.TYPE_GYROSCOPE
        val c=if(gyro)Session.gyro else Session.accel
        val v=event.values
        val t=event.timestamp
        if(t<=c.last || v.size<3 || (0..2).any{!v[it].isFinite()})return
        c.add(t,v)
        Session.tilt.feed(t,gyro,Vec(v[0].toDouble(),v[1].toDouble(),v[2].toDouble()))
        if(gyro)window.add(t,v)
        try {
            if(gyro)Session.movement.gyro(t,v)?.let{row("0.11.10,rotation_window,$t,$it,")}
            else Session.movement.acceleration(t)
            val kind=if(gyro)"gyro_rad_s" else "accel_m_s2"
            row("0.11.10,$kind,$t,${v[0]},${v[1]},${v[2]},")
            Session.baseline.feed(t,gyro,v)?.let{
                Session.tilt.bias=Vec(it[0],it[1],it[2])
                if(Session.mountRequested){
                    Session.mountRequested=false
                    if(Session.tilt.mount(t)){
                        val up=Session.tilt.up!!
                        row("0.11.10,mount_up,$t,${up.x},${up.y},${up.z},")
                        Session.baseline.message="Mount zero saved for this trail"
                    }else Session.baseline.message="Mount rejected • face screen upward and retry"
                }
                row("0.11.10,bias_rad_s,$t,${it.joinToString(",")},")
                writer?.flush()
            }
        } catch(e:java.io.IOException){finishTrail("Motion storage error • stopped")}
    }
    private val gps by lazy { getSystemService(LocationManager::class.java) }

    override fun onBind(intent:Intent?) = null

    override fun onStartCommand(intent:Intent?, flags:Int, id:Int):Int {
        if(intent?.action=="STOP"){
            finishTrail("Stopped from notification")
            return START_NOT_STICKY
        }
        if(Session.active)return START_NOT_STICKY
        try {
            val nm=getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("trail","GPS recording",NotificationManager.IMPORTANCE_LOW))
            val open=PendingIntent.getActivity(this,1,Intent(this,MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE)
            val stop=PendingIntent.getService(this,2,Intent(this,TrailService::class.java)
                .setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
            val note=Notification.Builder(this,"trail").setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("XJ Drive • Recording").setContentText("GPS session active • tap to review fixes")
                .setContentIntent(open).setOngoing(true)
                .addAction(Notification.Action.Builder(null,"Stop & save",stop).build()).also{noteBuilder=it}.build()
            startForeground(31,note)
            check(gps.isProviderEnabled(LocationManager.GPS_PROVIDER))
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000L,0f,this)
            log=File.createTempFile("ride-",".csv",filesDir)
            Session.selected=log
            Session.points.clear()
            Session.since=SystemClock.elapsedRealtime()
            Session.course=null
            Session.active=true
            startMotion()
            Session.show("Acquiring GPS • find open sky")
        }catch(e:Exception){finishTrail("Start failed • check storage and permissions")}
        return START_NOT_STICKY
    }
    override fun onLocationChanged(loc:Location){
        if(!Session.active)return
        val f=Fix(loc.time,loc.latitude,loc.longitude,loc.accuracy,
            loc.speed.takeIf{loc.hasSpeed() && it.isFinite() && it>=0}, window.snapshot())
        if(!f.valid()||f.t<=(Session.points.lastOrNull()?.t?:0L)||
            SystemClock.elapsedRealtimeNanos()-loc.elapsedRealtimeNanos>10000000000L){
            Session.show("Waiting for a better fix");return
        }
        try {
            Session.fixTime=loc.elapsedRealtimeNanos
            row("0.11.10,fix,${loc.elapsedRealtimeNanos},,,,${loc.time}")
            val alt=loc.altitude.takeIf{loc.hasAltitude() && it.isFinite()}?.toString().orEmpty()
            val vertical=loc.verticalAccuracyMeters.takeIf{loc.hasVerticalAccuracy() && it.isFinite()}?.toString().orEmpty()
            row("0.11.10,fix_quality,${loc.elapsedRealtimeNanos},$alt,$vertical,${loc.accuracy},${loc.time}")
            log.appendText(f.line()+"\n") }
        catch(e:Exception){finishTrail("Storage error • stopped");return}
        window=GyroWindow()
        Session.course=loc.bearing.takeIf {loc.hasBearing() && it.isFinite() && (!loc.hasBearingAccuracy() || loc.bearingAccuracyDegrees<=35f)}
        Session.points.add(f)
        RescueCache.offer(this,loc)
        Session.show("Recording   •   ${Session.points.size} fixes")
    }
    private fun finishTrail(reason:String){
        Session.active=false
        stopGyro()
        runCatching{gps.removeUpdates(this)}
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Session.show(Session.error.ifEmpty { reason })
    }
    override fun onProviderDisabled(provider:String){finishTrail("GPS disabled • stopped")}
    override fun onProviderEnabled(provider:String){}
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onDestroy(){
        stopGyro()
        runCatching{gps.removeUpdates(this)}
        if(Session.active){Session.active=false;Session.show(Session.error.ifEmpty { "Stopped • saved locally" })}
        super.onDestroy()
    }
}
