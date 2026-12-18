package dev.xjcore.trail

import android.app.*
import android.content.*
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*
import org.json.*
import java.util.*
import kotlin.math.*

object HealthData{
    val units=linkedMapOf("rpm" to "RPM","coolant_C" to "Coolant °C","short_trim_pct" to "Short trim %","long_trim_pct" to "Long trim %","advance_deg" to "Timing °","map_kPa" to "MAP kPa","b1s1_V" to "Front O₂ V","load_pct" to "Load %","throttle_pct" to "Throttle %","intake_C" to "Intake °C","speed_kmh" to "Speed km/h","rms" to "Motion m/s²","spin" to "Rotation rad/s")
    fun Series(o:JSONObject,k:String):List<Double>{
        val arr=o.optJSONObject("samples")?.optJSONArray(k)?:return emptyList()
        return List(arr.length()){arr.getDouble(it).also{n->require(n.isFinite())}}
    }
    fun parse(raw:String):JSONObject{
        val o=JSONObject(raw)
        require(o.getString("format")=="xj-health-1"&&o.get("demo")==false)
        java.time.OffsetDateTime.parse(o.getString("utc"))
        require(o.getDouble("seconds") in 0.1..3600.0)
        val samples=o.getJSONObject("samples")
        require(samples.length()>0)
        for(k in samples.keys()){
            require(k in units&&k!="rms"&&k!="spin")
            require(Series(o,k).isNotEmpty())
        }
        for(k in listOf("stored","pending")){
            require(o.has(k))
            if(!o.isNull(k)){
                val arr=o.getJSONArray(k)
                for(i in 0 until arr.length())require(arr.getString(i).matches(Regex("[PCBU][0-3][0-9A-F]{3}")))
            }
        }
        return JSONObject().put("source","OBD").put("utc",o.getString("utc")).put("seconds",o.getDouble("seconds"))
            .put("samples",samples).put("stored",o.get("stored")).put("pending",o.get("pending"))
    }
    fun codes(o:JSONObject,k:String):String{
        val a=o.optJSONArray(k)?:return "Unavailable"
        return List(a.length()){
            val code=a.getString(it)
            when{
                code=="P0300"->"P0300 random/multiple misfire"
                code.matches(Regex("P030[1-6]"))->"$code cylinder ${code.last()} misfire"
                else->code
            }
        }.joinToString().ifEmpty{"None reported"}
    }
    fun save(ctx:Context,o:JSONObject){
        ctx.getSharedPreferences("healthLog",0).edit().putString(o.getString("source")+o.getString("utc"),o.toString()).apply()
    }
}
class Health:Activity(){
    private val prefs by lazy{getSharedPreferences("healthLog",0)}
    private val density get()=resources.displayMetrics.density
    private fun dp(n:Int)=(density*n).roundToInt()
    private fun box()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun label(s:String,size:Int=15,color:Int=Style.muted)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(color);setPadding(dp(10),dp(8),dp(10),dp(8))
    }
    private fun LinearLayout.button(s:String,f:()->Unit){
        addView(label(s,16,Style.amber).apply{
            gravity=Gravity.CENTER;minHeight=dp(48);isFocusable=true;background=Style.panel(density);setOnClickListener{f()}
        },LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)})
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun entries()=prefs.all.values.map{JSONObject(it.toString())}.sortedByDescending{it.getString("utc")}
    private fun title(o:JSONObject)=o.getString("source")+" · "+o.getString("utc").take(19).replace("T"," ")+" UTC"
    override fun onCreate(b:Bundle?){super.onCreate(b)}
    override fun onResume(){super.onResume();render()}
    private fun render(){
        val root=box().apply{setBackgroundColor(Style.ink);setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(10)+i.systemWindowInsetLeft,i.systemWindowInsetTop,dp(10)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}}
        root.addView(pageHeader("Vehicle health"))
        val body=box()
        root.addView(ScrollView(this).apply{addView(body)})
        setContentView(root)
        val list=entries()
        with(body){
            addView(label("1997 XJ   /   4.0 L     •     PARKED TEST",13,Style.amber))
            addView(label("Use the same mount, gear, warm-up and accessory load. Record notes for each repair. Phone vibration alone cannot identify a misfire."))
            button("Record phone baseline or retest"){startActivity(Intent(this@Health,Vehicle::class.java))}
            button("Import OBD report"){
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),8)
            }
            button("Add maintenance or test note"){
                val input=EditText(this@Health).apply{hint="Mileage, work, conditions, symptoms"}
                AlertDialog.Builder(this@Health).setTitle("Service history").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                    val msg=input.text.toString().trim().take(1500)
                    if(msg.isNotBlank()){
                        HealthData.save(this@Health,JSONObject().put("source","Service").put("utc",java.time.Instant.now().toString()).put("note",msg))
                        render()
                    }
                }.show()
            }
            addView(label("Import health.json from the DragonOS logger. Stored and pending codes depend on PCM support. No live USB connection here."))
            if(list.isNotEmpty())button("Export history · JSON"){
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"XJ-health.json"),9)
            }
            addView(label("HISTORY   /   ${list.size}",14,Style.amber))
            for(o in list){
                val panel=box()
                panel.background=Style.panel(density)
                panel.addView(label(title(o),16,Color.WHITE))
                if(o.has("note"))panel.addView(label(o.getString("note"))) else{
                    if(o.getString("source")=="OBD")panel.addView(label("Stored   "+HealthData.codes(o,"stored")+"\nPending   "+HealthData.codes(o,"pending")))
                    panel.addView(label("${o.getDouble("seconds")} s   "+o.optString("mount","")))
                    panel.button("Review measurements"){review(o,null)}
                    val earlier=list.filter{it.getString("utc")<o.getString("utc")&&it.getString("source")==o.getString("source")&&it.optString("mount")==o.optString("mount")}
                    if(earlier.isNotEmpty())panel.button("Compare with earlier test"){
                        AlertDialog.Builder(this@Health).setTitle("Choose baseline").setItems(earlier.map{title(it)}.toTypedArray()){_,i->review(o,earlier[i])}.show()
                    }
                }
                addView(panel,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
            }
        }
    }
    private fun review(o:JSONObject,b:JSONObject?){
        val body=box()
        body.addView(label((if(b!=null)"Before   "+title(b)+"\nAfter   " else "")+title(o)))
        body.addView(label("Sample means and change · each plot uses its own scale. Compare only matching conditions. SD measures variation."))
        for((k,name) in HealthData.units){
            val a=HealthData.Series(o,k)
            val old=b?.let{HealthData.Series(it,k)}.orEmpty()
            if(a.isEmpty()&&old.isEmpty())continue
            fun num(x:Double)="%.3f".format(Locale.US,x)
            fun summary(v:List<Double>):String{
                if(v.isEmpty())return "Missing"
                val m=v.average()
                return num(m)+"   SD "+num(sqrt(v.sumOf{(it-m)*(it-m)}/v.size))+"   n="+v.size
            }
            body.addView(label(name,16,Style.amber))
            if(b!=null)body.addView(label("Before   "+summary(old)))
            body.addView(label((if(b!=null)"After   " else "")+summary(a)))
            if(old.isNotEmpty()&&a.isNotEmpty())body.addView(label("Change   "+num(a.average()-old.average()),15,Color.WHITE))
            val both=a+old
            val low=both.min();val span=(both.max()-low).coerceAtLeast(.00001)
            body.addView(object:View(this){
                override fun onDraw(c:Canvas){
                    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=dp(2).toFloat();style=Paint.Style.STROKE}
                    for(v in listOf(old,a)){
                        p.color=if(v===a)Style.amber else Style.muted
                        val path=Path()
                        v.forEachIndexed{i,x->
                            val xx=width.toFloat()*i/max(1,v.lastIndex)
                            val yy=(height*(.9-.8*(x-low)/span)).toFloat()
                            if(i==0)path.moveTo(xx,yy) else path.lineTo(xx,yy)
                        }
                        c.drawPath(path,p)
                    }
                }
            },-1,dp(52))
        }
        AlertDialog.Builder(this).setTitle(if(b==null)"Test detail" else "Gray before · amber after").setView(ScrollView(this).apply{addView(body)}).setPositiveButton("Close",null).show()
    }
    override fun onActivityResult(r:Int,c:Int,d:Intent?){
        super.onActivityResult(r,c,d)
        val uri=d?.data?:return
        if(c!=RESULT_OK)return
        Thread{
            val result=runCatching{
                if(r==8){
                    val raw=checkNotNull(contentResolver.openInputStream(uri)).bufferedReader().use{reader->
                        val s=StringBuilder();val buf=CharArray(4096)
                        while(true){val n=reader.read(buf);if(n<0)break;s.append(buf,0,n);require(s.length<=500000)}
                        s.toString()
                    }
                    HealthData.save(this,HealthData.parse(raw))
                }else if(r==9)checkNotNull(contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use{it.write(JSONArray(entries()).toString())}
            }
            runOnUiThread{if(!isDestroyed&&!isFinishing){
                toast(if(result.isSuccess)"History updated" else if(r==8)"Select a real logger health.json under 500 KB. Demo files are excluded." else "Export failed")
                render()
            }}
        }.start()
    }
}
