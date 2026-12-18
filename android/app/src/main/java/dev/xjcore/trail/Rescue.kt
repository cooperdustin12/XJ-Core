package dev.xjcore.trail

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.location.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.util.Locale
import kotlin.math.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.EncodeHintType

fun Activity.rescue(){startActivity(Intent(this,Rescue::class.java))}
fun Location.rescueFix()=runCatching{
    require(hasAccuracy() && elapsedRealtimeNanos>0)
    RescueFix(Mark(latitude,longitude),time,accuracy,elapsedRealtimeNanos/1000000)
}.getOrNull()

object RescueCache{
    private var written=0L
    fun offer(context:Context,l:Location,force:Boolean=false){
        val now=SystemClock.elapsedRealtime()
        if(!force && written>0 && now-written<10000L)return
        val p=context.getSharedPreferences("rescue",0)
        if(!p.getBoolean("remember",false))return
        val f=l.rescueFix()?:return
        if(!f.fresh(now)||f.accuracy>25)return
        p.edit().putString("last",f.encode()).apply()
        written=now
    }
}
class Rescue:Activity(),LocationListener{
    private val prefs by lazy{getSharedPreferences("rescue",0)}
    private val gps by lazy{getSystemService(LocationManager::class.java)}
    private val amber=0xffffc480.toInt()
    private val mint=Style.amber
    private val now get()=SystemClock.elapsedRealtime()
    private var recent:RescueFix?=null
    private var stored:RescueFix?=null
    private var anchor:RescueFix?=null
    private var problem=""
    private lateinit var state:TextView
    private lateinit var coord:TextView
    private lateinit var detail:TextView
    private lateinit var battery:TextView
    private lateinit var pin:TextView
    private lateinit var gpsBtn:Button
    private lateinit var setPin:Button
    private lateinit var returnBtn:Button
    private lateinit var remove:Button
    private val actions=mutableListOf<Button>()
    private fun dp(i:Int)=(i*resources.displayMetrics.density).roundToInt()
    private fun LinearLayout.label(s:String,size:Int=14,color:Int=Color.WHITE)=TextView(this@Rescue).also{
        it.text=s;it.textSize=size.toFloat();it.setTextColor(color);it.setPadding(dp(4),dp(6),dp(4),dp(6));addView(it)
    }
    private fun LinearLayout.row()=LinearLayout(this@Rescue).also{addView(it,-1,-2)}
    private fun LinearLayout.button(s:String,red:Boolean=false,fn:()->Unit)=Button(this@Rescue).also{
        it.isAllCaps=false;it.text=s;it.textSize=14f;it.setTextColor(if(red)Color.WHITE else mint)
        it.setPadding(dp(2),dp(6),dp(2),dp(6));it.minHeight=dp(50)
        it.background=Style.panel(resources.displayMetrics.density,if(red)Style.danger else Style.surface)
        it.setOnClickListener{fn()}
        addView(it,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun launch(intent:Intent){runCatching{startActivity(intent)}.onFailure{toast("No compatible app available")}}
    private fun current()=recent?:stored
    private fun reliable()=recent?.takeIf{it.fresh(now)&&it.accuracy<=25}
    private fun refresh(){
        val f=current()
        state.text=listOf(problem,f?.state(now)?:"NO POSITION").filter{it.isNotEmpty()}.joinToString("  /  ")
        state.setTextColor(if(reliable()!=null)mint else amber)
        coord.text=f?.coord()?:"—   /   —"
        detail.text=if(f==null)"No saved location. You can still open the phone dialer." else{
            val age=if(f.elapsed>=0)(now-f.elapsed)/1000 else (System.currentTimeMillis()-f.utc)/1000
            val ageText=when{age<0->"Check device clock";age<60->"$age s ago";age<3600->"${age/60} min ago";else->"${age/3600} h ago"}
            "${f.readback()}\n${f.radius()} estimated   •   $ageText\n${f.stamp()} UTC"
        }
        val pct=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        battery.text=if(pct in 0..100)"BATTERY   $pct%" else "Battery unavailable"
        for(b in actions)b.isEnabled=f!=null
        setPin.isEnabled=reliable()!=null
        returnBtn.isEnabled=anchor!=null
        remove.isEnabled=anchor!=null
        for(b in actions+listOf(setPin,returnBtn,remove))b.alpha=if(b.isEnabled)1f else .45f
        pin.text=anchor?.let{a->
            val heading=reliable()?.let{live->
                val p=live.p
                if(p.distance(a.p)<max(a.accuracy,live.accuracy))"Within reported GPS uncertainty"
                else String.format(Locale.US,"%.0f ft direct • %03d° from true north",p.distance(a.p)*3.28084,p.heading(a.p).roundToInt()%360)
            }?:"Waiting for precise GPS"
            "${a.coord()}\n${a.stamp()}\n$heading"
        }?:"Save a parked vehicle or meeting point here."
    }
    private lateinit var contacts:LinearLayout
    private fun speedDial(){
        contacts.removeAllViews()
        var free:Int?=null
        for(slot in 0..2){
            val phone=prefs.getString("phone$slot",null)
            if(phone==null){if(free==null)free=slot;continue}
            val name=prefs.getString("name$slot",null).orEmpty()
            contacts.label("$name   ·   $phone",16)
            contacts.row().apply{
                button("Call"){launch(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",phone,null)))}.contentDescription="Call $name"
                button("Text help"){draft(phone,SosDraft.HELP)}.contentDescription="Text help to $name"
                button("More"){
                    AlertDialog.Builder(this@Rescue).setTitle(name)
                        .setItems(arrayOf("Roadside help","Send a test draft","Edit contact","Remove contact")){_,which->
                            when(which){
                                0->draft(phone,SosDraft.ROADSIDE)
                                1->draft(phone,SosDraft.TEST)
                                2->editContact(slot)
                                3->AlertDialog.Builder(this@Rescue).setTitle("Remove $name from SOS?")
                                    .setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->
                                        prefs.edit().remove("phone$slot").remove("name$slot").apply();speedDial()
                                    }.show()
                            }
                        }.setNegativeButton("Cancel",null).show()
                }.contentDescription="More options for $name"
            }
        }
        free?.let{slot->contacts.row().button("Add trusted contact"){editContact(slot)}}
    }
    private fun editContact(slot:Int){
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),0)}
        val name=EditText(this).apply{
            hint="Name";setSingleLine();filters=arrayOf(android.text.InputFilter.LengthFilter(36))
            setText(prefs.getString("name$slot",""));box.addView(this)
        }
        val number=EditText(this).apply{
            hint="Phone number";inputType=android.text.InputType.TYPE_CLASS_PHONE
            setText(prefs.getString("phone$slot",""));box.addView(this)
        }
        box.label("Saved only in XJ Drive on this phone. Check the number before using it.",13,amber)
        val dialog=AlertDialog.Builder(this).setTitle("Trusted contact").setView(ScrollView(this).apply{addView(box)})
            .setNegativeButton("Cancel",null).setPositiveButton("Save",null).show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val label=name.text.toString().trim()
            if(label.isBlank()){name.error="Enter a name";return@setOnClickListener}
            val phone=dialNumber(number.text.toString())
            if(phone==null){number.error="Enter 7 to 15 digits, including area code";return@setOnClickListener}
            if((0..2).any{it!=slot&&prefs.getString("phone$it",null)==phone}){
                number.error="Already saved";return@setOnClickListener
            }
            prefs.edit().putString("phone$slot",phone).putString("name$slot",label).apply()
            dialog.dismiss();speedDial()
        }
    }
    private fun draft(phone:String,kind:SosDraft){
        fun compose(body:String){
            val uri=if(phone.isEmpty())Uri.parse("smsto:") else Uri.fromParts("smsto",phone,null)
            runCatching{startActivity(Intent(Intent.ACTION_SENDTO,uri).putExtra("sms_body",body))}
                .onFailure{AlertDialog.Builder(this).setTitle("No messaging app opened").setMessage(body)
                    .setPositiveButton("Copy"){_,_->getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("SOS draft",body))}
                    .setNegativeButton("Close",null).show()}
        }
        val f=current()
        if(f==null){
            AlertDialog.Builder(this).setTitle("No position available")
                .setMessage("This draft will have no map. Add a road name or landmark if you can.")
                .setPositiveButton("Draft without GPS"){_,_->compose(
                    (if(kind==SosDraft.TEST)"TEST ONLY - no emergency." else kind.opening)+"\nNo GPS position available.")}
                .setNegativeButton("Cancel",null).show()
            return
        }
        fun withFix(){compose(kind.opening+"\n"+f.locationCard(now))}
        if(reliable()!=null)withFix() else AlertDialog.Builder(this).setTitle("Check the position")
            .setMessage(f.locationCard(now)+"\nThis may be far from your current location.")
            .setNegativeButton("Cancel",null).setPositiveButton("Include this pin"){_,_->withFix()}
            .setNeutralButton("Omit pin"){_,_->compose(if(kind==SosDraft.TEST)"TEST ONLY - no emergency." else kind.opening)}.show()
    }
    private fun snapshot(fn:(RescueFix)->Unit){
        val f=current()?:return
        if(reliable()!=null)fn(f)
        else AlertDialog.Builder(this).setTitle("Check the position").setMessage(f.locationCard(now)+"\nThis may be far from your current location.")
            .setNegativeButton("Cancel",null).setPositiveButton("Use snapshot"){_,_->fn(f)}.show()
    }
    private fun qr(text:String){
        val body=text.replace("•","-").replace("±","+/-")
        val matrix=QRCodeWriter().encode(body,BarcodeFormat.QR_CODE,640,640,mapOf(EncodeHintType.MARGIN to 4))
        val bitmap=Bitmap.createBitmap(640,640,Bitmap.Config.RGB_565)
        bitmap.setPixels(IntArray(640*640){if(matrix[it%640,it/640])Color.BLACK else Color.WHITE},0,640,0,0,640,640)
        val image=ImageView(this).apply{setImageBitmap(bitmap);adjustViewBounds=true;setBackgroundColor(Color.WHITE)}
        AlertDialog.Builder(this).setTitle("Location snapshot • scan nearby").setView(image).setPositiveButton("Close",null).show()
    }
    private fun openPin(p:Place){launch(Intent(this,Drive::class.java).putExtra("dest",p.save()))}
    private fun nearby(kind:String){
        val f=reliable()
        if(f==null){toast("A fresh fix within 25 m is needed to rank locations.");return}
        Directory.worker.execute{
            val found=runCatching{Directory.nearby(applicationContext,kind,f.p,true)}
            runOnUiThread{
                if(isFinishing||isDestroyed)return@runOnUiThread
                val rows=found.getOrNull()
                if(rows.isNullOrEmpty()){toast("No listings available in this index");return@runOnUiThread}
                val labels=rows.map{String.format(Locale.US,"%.1f mi direct • %s\n%s",f.p.distance(it.p)/1609.344,it.name,it.detail)}.toTypedArray()
                AlertDialog.Builder(this).setTitle("$kind • unverified listings").setItems(labels){_,i->openPin(rows[i])}.setNegativeButton("Close",null).show()
            }
        }
    }
    override fun onCreate(saved:Bundle?){
        super.onCreate(saved)
        stored=RescueFix.decode(prefs.getString("last",null))
        anchor=RescueFix.decode(prefs.getString("anchor",null))
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(30))}
        setContentView(ScrollView(this).apply{
            setBackgroundColor(Style.ink);addView(root)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        })
        root.addView(pageHeader("Emergency"))
        root.row().apply{
            button("911 • Dialer",true){
                launch(Intent(Intent.ACTION_DIAL,Uri.parse("tel:911")))
            }
        }
        root.label("Confirm calls in Phone and tap Send in Messages. XJ cannot dispatch help or confirm delivery.",13,amber)
        root.label("TRUSTED CONTACTS",15,mint)
        contacts=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(contacts);speedDial()
        root.label("Text help opens a draft. More includes roadside help and a test message.",13,Style.muted)
        root.label("EMERGENCY   /   POSITION",17)
        state=root.label("",14,mint)
        coord=root.label("",24).apply{typeface=Typeface.DEFAULT_BOLD;setTextIsSelectable(true)}
        root.label("LATITUDE   /   LONGITUDE     •     WGS84",12,mint)
        detail=root.label("",15)
        root.row().apply{
            gpsBtn=button("GPS"){if(!allowed())requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION),8)
                else if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER))launch(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) else listen()}
            actions+=button("Copy"){snapshot{getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Location snapshot",it.locationCard(now)));toast("Snapshot copied")}}
            actions+=button("Share"){snapshot{launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,it.locationCard(now)),"Share position"))}}
        }
        root.row().apply{
            actions+=button("Show QR"){snapshot{qr(it.mapUrl())}}
            actions+=button("SMS draft"){draft("",SosDraft.HELP)}
            actions+=button("View fix"){current()?.let{openPin(Place("Position snapshot",it.payload(now),it.p))}}
        }
        root.label("QR shares a static map pin only. Opening the map may require internet. Confirm the timestamp before sharing.",13,amber)
        root.label("RETURN POINT",16,mint)
        pin=root.label("",15)
        root.row().apply{
            setPin=button("Set here"){
                val f=reliable()?:return@button
                AlertDialog.Builder(this@Rescue).setTitle("Save this return point?").setMessage(f.payload(now)+"\nReplaces the previous point on this phone.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->anchor=f;prefs.edit().putString("anchor",f.encode()).apply();refresh()}.show()
            }
            returnBtn=button("View pin"){anchor?.let{openPin(Place("Return point",it.stamp(),it.p))}}
            remove=button("Clear"){AlertDialog.Builder(this@Rescue).setMessage("Clear the return point?").setNegativeButton("Cancel",null)
                .setPositiveButton("Clear"){_,_->anchor=null;prefs.edit().remove("anchor").apply();refresh()}.show()}
        }
        root.label("Direct bearing ignores terrain and obstacles. Road planning is experimental.",13,amber)
        root.row().button("Backtrack active recording"){
            if(!Session.active || firstLegBack(Session.points).size<2)toast("Start a recording and collect a continuous GPS segment first.")
            else AlertDialog.Builder(this).setTitle("Create return trail?").setMessage("Saves a reversed copy of the latest recorded segment on this phone. Stops at gaps over 15 seconds. Check the terrain before following. Delete the copy in Trails.").setNegativeButton("Cancel",null).setPositiveButton("Create"){_,_->launch(Intent(this,TrailLibrary::class.java).putExtra("backtrack",true))}.show()
        }
        root.label("NEARBY   /   MAPPED LOCATIONS",16,mint)
        root.label("Listings may be outdated. Emergency departments, staffing and access are unverified. Distances are straight-line.",13,amber)
        for(group in listOf(listOf("Hospital","Police","Fire Station"),listOf("Pharmacy","Fuel","Drinking Water"))){
            root.row().apply{for(k in group)button(k){nearby(k)}}
        }
        battery=root.label("",14,mint)
        root.addView(CheckBox(this).apply{
            text="Remember last good fix on this phone"
            isChecked=prefs.getBoolean("remember",false)
            setOnCheckedChangeListener{_,on->
                prefs.edit().putBoolean("remember",on).apply()
                if(!on){stored=null;prefs.edit().remove("last").apply()}
                refresh()
            }
        })
        root.label("While using Emergency, Drive, Trails or recording. Switching off clears this cache. Return point and trip logs are separate.",13)
        root.addView(CheckBox(this).apply{
            text="Dim this screen to save battery"
            setOnCheckedChangeListener{_,on->window.attributes=window.attributes.apply{screenBrightness=if(on).14f else -1f}}
        })
        root.label("Map data © OpenStreetMap contributors • ODbL\nQR encoder • ZXing • Apache 2.0",12)
        refresh()
    }
    private fun allowed()=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
    private fun listen(){
        runCatching{gps.removeUpdates(this)}
        problem=when{
            !allowed()->"Precise location needed"
            !gps.isProviderEnabled(LocationManager.GPS_PROVIDER)->"Location off"
            else->runCatching{gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this);""}.getOrDefault("GPS unavailable")
        }
        gpsBtn.text=if(!allowed())"Allow GPS" else if(problem.isNotEmpty())"Settings" else "Refresh"
        refresh()
    }
    override fun onRequestPermissionsResult(code:Int,p:Array<out String>,results:IntArray){super.onRequestPermissionsResult(code,p,results);listen()}
    override fun onLocationChanged(l:Location){
        val f=l.rescueFix()?:return
        if(!f.fresh(now) || f.elapsed<=(recent?.elapsed?:-1))return
        recent=f;problem=""
        RescueCache.offer(this,l,true)
        refresh()
    }
    override fun onProviderDisabled(s:String){recent=recent?.copy(elapsed=-1);problem="GPS off";refresh()}
    override fun onProviderEnabled(s:String){listen()}
    override fun onStatusChanged(s:String?,code:Int,b:Bundle?){}
    private val timer=object:Runnable{override fun run(){refresh();coord.postDelayed(this,1000)}}
    override fun onStart(){super.onStart();listen();timer.run()}
    override fun onStop(){coord.removeCallbacks(timer);runCatching{gps.removeUpdates(this)};recent=recent?.copy(elapsed=-1);super.onStop()}
}
