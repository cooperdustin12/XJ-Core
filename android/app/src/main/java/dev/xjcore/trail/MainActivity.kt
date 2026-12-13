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
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val log by lazy { File(filesDir,"track.csv") }
    private val points = Session.points
    private val ink = Color.rgb(13,27,33)
    private val mint = Color.rgb(114,234,191)
    private val amber = Color.rgb(255,201,122)
    private val recording get()=Session.active
    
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
            cornerRadius=dp(12).toFloat();setColor(if(primary)mint else Color.rgb(34,58,66))
        }
        it.setOnClickListener { run() }
        addView(it,LinearLayout.LayoutParams(-1,dp(52)).apply{topMargin=dp(10)})
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        exporting=state?.getBoolean("export")?:false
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
        setContentView(scroll)
        left.label("XJ  /  FIELD     +     GPS",14,mint)
        left.label("Trail log",30)
        status=left.label("",15,amber)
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
                val scale=min(.8*w/max(r-l,1e-8),.8*h/max(t-b,1e-8))
                var x=0f;var y=0f
                for((i,q) in path.withIndex()){
                    val nx=w/2+((q.first-(l+r)/2)*scale).toFloat()
                    val ny=h/2-((q.second-(b+t)/2)*scale).toFloat()
                    p.color=mint;p.strokeWidth=dp(3).toFloat()
                    if(i==0)c.drawCircle(nx,ny,dp(5).toFloat(),p) else if(points[i].t-points[i-1].t<=15000)c.drawLine(x,y,nx,ny,p)
                    x=nx;y=ny
                }
                p.color=amber;c.drawCircle(x,y,dp(6).toFloat(),p)
            }
        }
        left.addView(plot,-1,dp(if(wide)210 else 230))
        left.label("North up  •  Amber marks the end  •  Auto scale",13)
        stats=right.label("",19)
        start=right.action("Start trail",true){if(recording)stopService(Intent(this@MainActivity,TrailService::class.java)) else begin()}
        save=right.action("Export GPX"){
            exporting=true;refresh()
            try {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                    addCategory(Intent.CATEGORY_OPENABLE);type="application/gpx+xml"
                    putExtra(Intent.EXTRA_TITLE,"XJ-${points.first().t}.gpx")
                },9)
            } catch(e:ActivityNotFoundException){exporting=false;refresh();status.text="No document picker available"}
        }
        clear=right.action("Delete local track"){
            AlertDialog.Builder(this).setMessage("Delete this trail? Exported copies will remain.")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
                    if(log.delete()){points.clear();Session.message="";status.text="Ready for another trail";refresh()}
                    else status.text="Could not remove track"
                }.show()
        }
        right.label("One trail at a time. Keep the recording notification active. Stop here or from the notification. Export before deleting. GPX contains precise locations and times.",15)
        right.label("Phone GPS only. Review while parked. This sketch is not a navigation map.",14,amber)
        status.text=when{
            failed->"Storage error • check local data"
            points.isEmpty()->"No usable fixes • delete empty log to retry"
            !log.exists()->"Ready • start outdoors"
            else->"Saved on device • recording stopped"
        }
        refresh()
        if(failed){start.isEnabled=false;save.isEnabled=false;clear.isEnabled=false}
    }
    private fun refresh(){
        val meters=points.zipWithNext{a,b->if(b.t-a.t<=15000)a.distance(b) else 0.0}.sum()
        val seconds=if(points.isEmpty())0L else (points.last().t-points.first().t)/1000
        stats.text=String.format(Locale.US,"%.2f mi    •    %d fixes    •    %02d:%02d",meters/1609.344,points.size,seconds/60,seconds%60)
        start.text=if(recording)"Stop & save" else "Start new trail"
        start.isEnabled=!exporting&&(recording||!log.exists())
        clear.isEnabled=!exporting&&!recording&&log.exists()
        save.isEnabled=!exporting&&!recording&&points.isNotEmpty()
        for(v in listOf(start,save,clear))v.alpha=if(v.isEnabled)1f else .45f
        plot.invalidate()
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
        Session.listener={status.text=Session.message;refresh()}
        if(Session.message.isNotEmpty())Session.listener?.invoke()
    }
    override fun onStop(){Session.listener=null;super.onStop()}
    override fun onSaveInstanceState(out:Bundle){out.putBoolean("export",exporting);super.onSaveInstanceState(out)}
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(request!=9)return
        exporting=false;refresh()
        val uri=data?.data?:return
        if(result!=RESULT_OK)return
        status.text=try{
            requireNotNull(contentResolver.openOutputStream(uri)).bufferedWriter().use{it.write(points.gpx())}
            "GPX exported"
        }catch(e:Exception){"Export failed • local track retained"}
    }
}
