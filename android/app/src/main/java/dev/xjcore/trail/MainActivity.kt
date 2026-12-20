package dev.xjcore.trail

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.location.*
import android.os.*
import android.view.*
import android.widget.*
import java.io.File
import java.util.Locale
import kotlin.math.*

class MainActivity : Activity() {
    private lateinit var hud:Hud
    private lateinit var switcher:LinearLayout
    private lateinit var recordButton:Button
    private val phoneCompass by lazy{PhoneCompass(this)}
    private var started=false
    private var dash=true
    private fun navigate(show:Boolean){
        dash=show
        if(started && show)phoneCompass.start() else phoneCompass.stop()
        hud.visibility=if(show)View.VISIBLE else View.GONE
        switcher.getChildAt(1).visibility=if(show)View.GONE else View.VISIBLE
        recordButton.visibility=if(show)View.VISIBLE else View.GONE
        val nav=switcher.getChildAt(3) as LinearLayout
        nav.getChildAt(0).alpha=if(show)1f else .55f
        if(show)for(i in 0..4)(nav.getChildAt(i) as Button).setTextColor(if(i==0)Style.amber else 0xffd5e2ea.toInt())
        else for(i in 0..4)(nav.getChildAt(i) as Button).setTextColor(if(i==1)mint else 0xffd5e2ea.toInt())
        nav.getChildAt(1).alpha=if(show).55f else 1f
        if(show)hud.tick()
    }
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val log get()=Session.selected?:File(filesDir,"track.csv")
    private lateinit var history:Button
    private lateinit var readout:TextView
    private lateinit var detail:TextView
    private val points = Session.points
    private val ink = Style.ink
    private val mint = Style.amber
    private val amber = Color.rgb(255,201,122)
    private val recording get()=Session.active
    
    private lateinit var bundle:Button
    private lateinit var mount:Button
    private lateinit var horizon:Horizon
    private lateinit var motion:Button
    private lateinit var panel:TextView
    private lateinit var zero:Button
    private val pulse=object:Runnable {
        override fun run(){
            if(recording){
                val now=SystemClock.elapsedRealtimeNanos()
                Session.baseline.tick(now)
                val gpsState=if(Session.fixTime==0L)"Waiting for GPS" else if(now-Session.fixTime>6000000000L)"GPS stale • last fix shown" else "GPS live"
                panel.text=listOf(gpsState,Session.gyro.display(now),Session.accel.display(now),Session.baseline.message).joinToString("\n")
            }
            if(dash){
                hud.compass(phoneCompass.read())
                hud.tick()
            }
            panel.postDelayed(this,250)
        }
    }
    private var resumeHud=false
    private var exporting=false
    private lateinit var status: TextView
    private lateinit var stats: TextView
    private lateinit var plot: View
    private lateinit var start: Button
    private lateinit var save: Button
    private lateinit var clear: Button
    private fun dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun box()=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    private fun LinearLayout.label(value:String,size:Int,color:Int=Color.WHITE)=TextView(context).also {
        it.text=value; it.textSize=size.toFloat(); it.setTextColor(color)
        it.setPadding(0,dp(6),0,dp(6));addView(it)
    }
    private fun LinearLayout.action(name:String, primary:Boolean=false,run:()->Unit)=Button(context).also {
        it.text=name; it.isAllCaps=false
        it.setTextColor(if(primary) ink else mint)
        it.background=GradientDrawable().apply {
            cornerRadius=dp(12).toFloat();setColor(if(primary)mint else Style.surface)
        }
        it.setOnClickListener { run() }
        addView(it,LinearLayout.LayoutParams(-1,dp(52)).apply{topMargin=dp(10)})
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        exporting=state?.getBoolean("export")?:false
        if(!recording && points.isEmpty() && state?.getString("ride")!=null){
            val name=File(state.getString("ride")!!).name
            if(name.startsWith("ride-") && name.endsWith(".csv")) Session.selected=File(filesDir,name)
        }
        val failed=runCatching {
            if(points.isEmpty() && log.exists()) log.forEachLine { s->parseFix(s)?.let { points.add(it) } }
        }.isFailure
        val wide=resources.configuration.screenWidthDp>=650
        val body=box().apply { if(wide) orientation=LinearLayout.HORIZONTAL }
        val left=box(); val right=box()
        for(v in listOf(left,right)){
            v.setPadding(dp(16),dp(12),dp(16),dp(12))
            body.addView(v, if(wide) LinearLayout.LayoutParams(0,-2,1f) else LinearLayout.LayoutParams(-1,-2))
        }
        val scroll=ScrollView(this).apply {
            setBackgroundColor(ink);addView(body)
            setOnApplyWindowInsetsListener { v,i ->
                v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i
            }
        }
        scroll.setOnApplyWindowInsetsListener(null)
        switcher=box().apply{
            setBackgroundColor(ink)
            setOnApplyWindowInsetsListener{v,i->
                v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom)
                i
            }
        }
        hud=Hud(this)
        switcher.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        switcher.addView(hud,LinearLayout.LayoutParams(-1,0,1f))
        val nav=LinearLayout(this)
        fun tab(label:String,fn:()->Unit)=Button(this).apply{
            text=label
            textSize=12f
            isAllCaps=false
            setTextColor(mint)
            setBackgroundColor(ink)
            setPadding(0,0,0,0)
            setOnClickListener{fn()}
            nav.addView(this,LinearLayout.LayoutParams(0,dp(52),1f))
        }
        tab("HUD"){navigate(true)}
        tab("Diag"){navigate(false)}
        tab("Trails"){startActivity(Intent(this,TrailLibrary::class.java))}
        tab("Drive"){startActivity(Intent(this,Drive::class.java))}
        tab("Radio"){startActivity(Intent(this,Radio::class.java))}.setTextColor(0xff83caff.toInt())
        tab("SOS"){rescue()}.setTextColor(0xffff8c82.toInt())
        recordButton=tab("Start"){
            if(recording)stopService(Intent(this,TrailService::class.java))
            else {
                navigate(false)
                resumeHud=true
                begin()
            }
        }
        recordButton.setBackgroundColor(Style.amber)
        recordButton.setTextColor(ink)
        switcher.addView(nav)
        switcher.addView(pageHeader("Instruments"),0)
        setContentView(switcher)
        navigate(state?.getBoolean("dash")?:!intent.getBooleanExtra("diag",false))
        left.label("XJ   /   DIAGNOSTICS     •     0.14.0      +      OFFLINE",14,mint)
        readout=left.label("",30).apply{typeface=Typeface.DEFAULT_BOLD}
        status=left.label("",15,amber)
        horizon=Horizon(this)
        left.addView(horizon,-1,dp(234))
        left.label("Experimental tilt • check while parked. On level ground, secure phone face-up with physical top toward vehicle front.",13,amber)
        mount=left.action("Zero mount for this trail  •  5 s"){
            Session.mountRequested=true
            Session.baseline.begin(SystemClock.elapsedRealtimeNanos())
        }
        left.label("MOTION    /    X       Y       Z",14,mint)
        panel=left.label("",15)
        zero=left.action("Measure stationary gyro baseline"){
            Session.mountRequested=false
            Session.baseline.begin(SystemClock.elapsedRealtimeNanos())
        }
        plot=object:View(this) {
            override fun onDraw(c:Canvas) {
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                val w=width.toFloat(); val h=height.toFloat()
                p.color=Color.rgb(23,43,51); c.drawRoundRect(0f,0f,w,h,24f,24f,p)
                p.color=Color.rgb(39,66,74)
                for(i in 1..9){c.drawLine(i*w/10,0f,i*w/10,h,p);c.drawLine(0f,i*h/10,w,i*h/10,p)}
                val path=points.map{Pair((it.lon-points.first().lon)*cos(Math.toRadians(points.first().lat)),it.lat-points.first().lat)}
                if(path.isEmpty()){
                    p.color=mint;p.textSize=dp(15).toFloat();p.textAlign=Paint.Align.CENTER
                    c.drawText(if(recording)"Waiting for satellites" else "No trail recorded",w/2,h/2,p)
                    return
                }
                val l=path.minOf{it.first};val r=path.maxOf{it.first}
                val b=path.minOf{it.second};val t=path.maxOf{it.second}
                val scale=min(.8*w/max(r-l,0.00024),.8*h/max(t-b,0.00024))
                var x=0f;var y=0f
                for((i,q) in path.withIndex()){
                    val nx=w/2+((q.first-(l+r)/2)*scale).toFloat()
                    val ny=h/2-((q.second-(b+t)/2)*scale).toFloat()
                    p.color=mint;p.strokeWidth=dp(3).toFloat()
                    if(i==0){p.style=Paint.Style.STROKE;c.drawCircle(nx,ny,dp(8).toFloat(),p);p.style=Paint.Style.FILL} else if(points[i].t-points[i-1].t<=15000)c.drawLine(x,y,nx,ny,p)
                    x=nx;y=ny
                }
                p.color=amber;c.drawCircle(x,y,dp(6).toFloat(),p)
            }
        }
        left.addView(plot,-1,dp(if(wide)210 else 230))
        left.label("N ↑    ○ Start     • Amber end     / Auto scale",13)
        stats=right.label("",18,mint)
        detail=right.label("",14)
        start=right.action("Start trail",true){if(recording)stopService(Intent(this@MainActivity,TrailService::class.java)) else begin()}
        history=right.action("Saved trails"){showHistory()}
        save=right.action("Export raw GPX"){
            exporting=true;refresh()
            try {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                    addCategory(Intent.CATEGORY_OPENABLE);type="application/gpx+xml"
                    putExtra(Intent.EXTRA_TITLE,"XJ-${points.first().t}.gpx")
                },9)
            } catch(e:ActivityNotFoundException){exporting=false;refresh();status.text="No document picker available"}
        }
        bundle=right.action("Export complete session ZIP",true){
            exporting=true
            refresh()
            try {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type="application/zip"
                    putExtra(Intent.EXTRA_TITLE,log.archiveName())
                },11)
            } catch(e:ActivityNotFoundException){exporting=false;refresh();status.text="No document picker available"}
        }
        right.label("Session ZIP includes GPS coordinates when available. Motion CSV omits coordinates.",13,amber)
        motion=right.action("Export motion CSV"){
            exporting=true;refresh()
            try {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type="text/csv"
                    putExtra(Intent.EXTRA_TITLE,"XJ-motion-${log.nameWithoutExtension}.csv")
                },10)
            } catch(e:ActivityNotFoundException){exporting=false;refresh();status.text="No document picker available"}
        }
        clear=right.action("Delete selected trail"){
            AlertDialog.Builder(this).setMessage("Delete this trail and motion data? Exported copies will remain.")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
                    if((!log.motion().exists() || log.motion().delete()) && log.delete()){
                        points.clear();Session.selected=null;Session.message=""
                        if(log.exists())openRide(log) else {status.text="Ready for another trail";refresh()}
                    }
                    else status.text="Could not remove track"
                }.show()
        }
        right.label("Starting another trail keeps previous trips. Distance excludes likely stationary drift. GPX contains all recorded fixes and times.",15)
        right.label("Phone GPS only. Review while parked. This sketch is not a navigation map.",14,amber)
        status.text=when{
            failed->"Storage error • check local data"
            !log.exists()->"Ready • start outdoors"
            points.isEmpty()->"No GPS fixes • check motion export"
            else->"Saved on device • recording stopped"
        }
        refresh()
        if(failed){start.isEnabled=false;save.isEnabled=false;clear.isEnabled=false}
    }
    private fun refresh(){
        val info=points.summary()
        val last=points.lastOrNull()
        fun clock(ms:Long)=String.format(Locale.US,"%02d:%02d",ms/60000,ms/1000%60)
        fun distance(m:Double)=if(m<402)String.format(Locale.US,"%.0f ft",m*3.28084)
            else String.format(Locale.US,"%.2f mi",m/1609.344)
        val speed=last?.speed?.let{String.format(Locale.US,"%.1f mph",it*2.23694)}?:"— mph"
        readout.text=when {
            recording->speed
            last==null->"Trail recorder"
            else->distance(info.adjusted)
        }
        val quality=last?.let{"±${it.accuracy.roundToInt()} m"}?:"No fix"
        stats.text="${distance(info.adjusted)}   /   ${clock(info.moving+info.stopped+info.unknown)}   /   $quality"
        detail.text="Moving ${clock(info.moving)}    Stopped ${clock(info.stopped)}    Unknown ${clock(info.unknown)}\nRaw ${distance(info.raw)}   •   ${points.size} fixes\nGyro samples at last fix   ${last?.gyro?.n ?: 0}"
        history.isEnabled=!exporting&&!recording
        if(info.reboundMeters>0)detail.append(String.format(Locale.US,
            "\nGPS rebound excluded  •  %.1f m",info.reboundMeters))
        start.text=if(recording)"Stop & save" else "Start new trail"
        recordButton.text=if(recording)"Stop" else "Start"
        recordButton.isEnabled=!exporting
        if(resumeHud && recording){resumeHud=false;navigate(true)}
        start.isEnabled=!exporting
        clear.isEnabled=!exporting&&!recording&&log.exists()
        save.isEnabled=!exporting&&!recording&&points.isNotEmpty()
        motion.isEnabled=!recording&&!exporting&&log.motion().exists()
        bundle.isEnabled=motion.isEnabled || (!recording && !exporting && log.length()>0)
        mount.visibility=if(recording)View.VISIBLE else View.GONE
        horizon.invalidate()
        zero.visibility=if(recording)View.VISIBLE else View.GONE
        if(!recording)panel.text=if(log.motion().exists())"Motion file • ${log.motion().length()/1024} KB" else "Start a trail to see live sensors"
        for(v in listOf(start,save,clear,history,motion,bundle))v.alpha=if(v.isEnabled)1f else .45f
        plot.invalidate()
    }
    private fun showHistory(){
        val files=filesDir.listFiles()?.filter{it.name=="track.csv"||
            (it.name.startsWith("ride-")&&it.name.endsWith(".csv"))}?.sortedByDescending{it.lastModified()}.orEmpty()
        val labels=files.mapIndexed{i,file->
            val date=java.text.SimpleDateFormat("MMM d, yyyy   HH:mm:ss",Locale.US)
            "${i+1}   ${date.format(java.util.Date(file.lastModified()))}"
        }.toTypedArray()
        AlertDialog.Builder(this).setTitle(if(files.isEmpty())"No saved trails" else "Trails by last update")
            .setItems(labels){_,i->openRide(files[i])}.setNegativeButton("Close",null).show()
    }
    private fun openRide(file:File){
        if(recording||exporting)return
        val loaded=runCatching {file.readLines().mapNotNull(::parseFix)}.getOrNull()
        if(loaded==null){status.text="Unable to read selected trail";return}
        Session.selected=file
        points.clear();points.addAll(loaded)
        Session.show("Saved   •   "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified())))
        refresh()
    }
    private fun begin(ask:Boolean=true){
        val needed=mutableListOf<String>()
        if(checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            needed.addAll(listOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION))
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            needed.add(android.Manifest.permission.POST_NOTIFICATIONS)
        if(needed.isNotEmpty()){
            if(ask)requestPermissions(needed.toTypedArray(),7)
            else status.text="Allow precise location and notifications to start"
            return
        }
        if(!getSystemService(NotificationManager::class.java).areNotificationsEnabled()){
            status.text="Enable recording notifications in Settings";return
        }
        if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){status.text="Turn on phone location first";return}
        try{
            start.isEnabled=false
            startForegroundService(Intent(this,TrailService::class.java))
        }catch(e:Exception){status.text="Start failed • check permissions";refresh()}
    }
    override fun onRequestPermissionsResult(code:Int,perms:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,perms,results)
        if(code==7&&!recording)begin(false)
    }
    override fun onStart(){
        super.onStart()
        started=true
        if(dash)phoneCompass.start()
        pulse.run()
        Session.listener={status.text=Session.message;refresh()}
        if(Session.message.isNotEmpty())Session.listener?.invoke()
    }
    override fun onStop(){started=false;phoneCompass.stop();panel.removeCallbacks(pulse);Session.listener=null;super.onStop()}
    override fun onSaveInstanceState(out:Bundle){out.putBoolean("dash",dash);out.putString("ride",Session.selected?.name);out.putBoolean("export",exporting);super.onSaveInstanceState(out)}
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(request!=9 && request!=10 && request!=11)return
        exporting=false;refresh()
        val uri=data?.data?:return
        if(result!=RESULT_OK)return
        if(request==10 || request==11){
            val ride=log
            val source=ride.motion()
            exporting=true
            refresh()
            Thread {
                val ok=runCatching {
                    requireNotNull(contentResolver.openOutputStream(uri)).use{output->
                        if(request==11)exportRide(ride,output)
                        else source.inputStream().use{input->input.copyTo(output)}
                    }
                }.isSuccess
                runOnUiThread {
                    exporting=false
                    refresh()
                    status.text=if(ok)(if(request==11)"Session ZIP exported" else "Motion CSV exported") else "Export failed • local data retained"
                }
            }.start()
            return
        }
        status.text=try{
            requireNotNull(contentResolver.openOutputStream(uri)).bufferedWriter().use{it.write(points.gpx())}
            "GPX exported"
        }catch(e:Exception){"Export failed • local track retained"}
    }
}
