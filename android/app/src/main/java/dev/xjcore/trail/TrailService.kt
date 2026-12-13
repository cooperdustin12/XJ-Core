package dev.xjcore.trail

import android.app.*
import android.hardware.*
import android.content.Intent
import android.location.*
import android.os.*
import java.io.File

// All callbacks and session state run on the main looper.
object Session {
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
    private fun startGyro(){
        window=GyroWindow()
        runCatching {
            val manager=getSystemService(SensorManager::class.java)
            val gyro=manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return
            sensors=manager
            manager.registerListener(this,gyro,50000)
        }
    }
    private fun stopGyro(){
        runCatching { sensors?.unregisterListener(this) }
        sensors=null
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onSensorChanged(event:SensorEvent){
        if(Session.active) window.add(event.timestamp,event.values)
    }
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val log by lazy { File(filesDir,"track.csv") }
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
                .setContentTitle("XJ Trail Lab").setContentText("GPS session active • tap to review fixes")
                .setContentIntent(open).setOngoing(true)
                .addAction(Notification.Action.Builder(null,"Stop & save",stop).build()).build()
            startForeground(31,note)
            check(gps.isProviderEnabled(LocationManager.GPS_PROVIDER))
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000L,0f,this)
            archiveCurrent(log)
            Session.selected=null
            Session.points.clear()
            Session.active=true
            startGyro()
            Session.show("Acquiring GPS • find open sky")
        }catch(e:Exception){finishTrail("Start failed • check location and permissions")}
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
        try { log.appendText(f.line()+"\n") }
        catch(e:Exception){finishTrail("Storage error • stopped");return}
        window=GyroWindow()
        Session.points.add(f)
        Session.show("Recording   •   ${Session.points.size} fixes")
    }
    private fun finishTrail(reason:String){
        Session.active=false
        stopGyro()
        runCatching{gps.removeUpdates(this)}
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Session.show(reason)
    }
    override fun onProviderDisabled(provider:String){finishTrail("GPS disabled • stopped")}
    override fun onProviderEnabled(provider:String){}
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onDestroy(){
        stopGyro()
        runCatching{gps.removeUpdates(this)}
        if(Session.active){Session.active=false;Session.show("Stopped • saved locally")}
        super.onDestroy()
    }
}
