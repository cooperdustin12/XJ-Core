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

class MainActivity : Activity(), LocationListener {
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val log by lazy { File(filesDir,"track.csv") }
    private val points = mutableListOf<Fix>()
    private val ink = Color.rgb(13,27,33)
    private val mint = Color.rgb(114,234,191)
    private val amber = Color.rgb(255,201,122)
    private var recording=false
    private var demo=false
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
            if(log.exists()) log.forEachLine { s->parseFix(s)?.let { points.add(it) } }
        }.isFailure
        demo=points.isEmpty()&&!log.exists()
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
        left.label("XJ / CORE     •     OFFLINE",14,mint)
        left.label("Trail recorder",30)
        status=left.label("",15,amber)
        plot=object:View(this) {
            override fun onDraw(c:Canvas) {
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                val w=width.toFloat(); val h=height.toFloat()
                p.color=Color.rgb(23,43,51); c.drawRoundRect(0f,0f,w,h,24f,24f,p)
                p.color=Color.rgb(39,66,74)
                for(i in 1..9){c.drawLine(i*w/10,0f,i*w/10,h,p);c.drawLine(0f,i*h/10,w,i*h/10,p)}
                val path=if(demo) (0..100).map{ Pair(it.toDouble(),it*.46+sin(it*.13)*13) }
                else points.map{Pair((it.lon-points.first().lon)*cos(Math.toRadians(points.first().lat)),it.lat-points.first().lat)}
                if(path.isEmpty())return
                val l=path.minOf{it.first};val r=path.maxOf{it.first}
                val b=path.minOf{it.second};val t=path.maxOf{it.second}
                val scale=min(.8*w/max(r-l,1e-8),.8*h/max(t-b,1e-8))
                var x=0f;var y=0f
                for((i,q) in path.withIndex()){
                    val nx=w/2+((q.first-(l+r)/2)*scale).toFloat()
                    val ny=h/2-((q.second-(b+t)/2)*scale).toFloat()
                    p.color=mint;p.strokeWidth=dp(3).toFloat()
                    if(i==0)c.drawCircle(nx,ny,dp(5).toFloat(),p) else c.drawLine(x,y,nx,ny,p)
                    x=nx;y=ny
                }
                p.color=amber;c.drawCircle(x,y,dp(6).toFloat(),p)
            }
        }
        left.addView(plot,-1,dp(if(wide)210 else 230))
        left.label("North up  •  Amber marks the end  •  Auto scale",13)
        stats=right.label("",19)
        start=right.action("Start trail",true){if(recording)stop("Stopped • saved locally") else begin()}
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
                    if(log.delete()){points.clear();status.text="Ready for another trail";refresh()}
                    else status.text="Could not remove track"
                }.show()
        }
        right.label("One trail at a time. Recording stops when you leave the app, rotate or lock the screen. Export before deleting. GPX contains precise locations and times.",15)
        right.label("Phone GPS only. Review while parked. This sketch is not a navigation map.",14,amber)
        status.text=when{
            failed->"Storage error • check local data"
            demo->"SIMULATED PREVIEW • start for phone GPS"
            points.isEmpty()->"No usable fixes • delete empty log to retry"
            else->"Saved on device • recording stopped"
        }
        refresh()
        if(failed){start.isEnabled=false;save.isEnabled=false;clear.isEnabled=false}
    }
    private fun refresh(){
        val meters=points.zipWithNext{a,b->a.distance(b)}.sum()
        stats.text=String.format(Locale.US,"%.2f mi    •    %d fixes",meters/1609.344,points.size)
        start.text=if(recording)"Stop & save" else "Start new trail"
        start.isEnabled=!exporting&&(recording||!log.exists())
        clear.isEnabled=!exporting&&!recording&&log.exists()
        save.isEnabled=!exporting&&!recording&&points.isNotEmpty()
        for(v in listOf(start,save,clear))v.alpha=if(v.isEnabled)1f else .45f
        plot.invalidate()
    }
    private fun begin(){
        if(checkSelfPermission(ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION),7);return
        }
        try {
            if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){status.text="Turn on phone location first";return}
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000L,3f,this)
            recording=true;demo=false;status.text="Waiting for GPS • try open sky";refresh()
        } catch(e:Exception){status.text="GPS unavailable • check permissions"}
    }
    override fun onRequestPermissionsResult(code:Int,perms:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,perms,results)
        status.text=if(checkSelfPermission(ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)
            "GPS ready • tap Start again" else "Precise location needed • check app settings"
    }
    override fun onLocationChanged(loc:Location){
        if(!recording)return
        val f=Fix(loc.time,loc.latitude,loc.longitude,loc.accuracy)
        if(!f.valid()||f.t<=(points.lastOrNull()?.t?:0L)){status.text="Waiting for a better fix";return}
        try{log.appendText(f.line()+"\n")}catch(e:Exception){stop("Storage error • stopped");return}
        points.add(f);status.text="Recording • GPS ±${loc.accuracy.roundToInt()} m";refresh()
    }
    private fun stop(msg:String){
        recording=false;gps.removeUpdates(this);status.text=msg;refresh()
    }
    override fun onProviderDisabled(provider:String){if(recording)stop("GPS disabled • stopped")}
    override fun onProviderEnabled(provider:String){}
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onStop(){if(recording)stop("Recording stopped");super.onStop()}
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
