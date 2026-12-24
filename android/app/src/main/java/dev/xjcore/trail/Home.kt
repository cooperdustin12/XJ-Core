package dev.xjcore.trail

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.location.*
import android.os.*
import android.text.*
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import java.io.File
import java.util.Locale
import org.json.JSONArray
import kotlin.math.*

private val downloading=java.util.concurrent.atomic.AtomicBoolean()
class Home:Activity(),LocationListener{
    private val mint=Style.amber
    private val ink=Style.ink
    private val soft=Style.muted
    private val slate=Style.surface
    private val gps by lazy{getSystemService(LocationManager::class.java)}
    private val pins by lazy{getSharedPreferences("roadPins",0)}
    private val hist by lazy{getSharedPreferences("nearbyHistory",0)}
    private val radio by lazy{getSharedPreferences("radio",0)}
    private val pairs by lazy{RadioPairs(frequencies)}
    private val frequencies by lazy{assets.open("radio.psv").bufferedReader().useLines{seq->seq.map{it.split('|')}.toList()}}
    private val viewport=Viewport()
    private lateinit var map:FieldMap
    private lateinit var sheet:LinearLayout
    private lateinit var mini:LinearLayout
    private lateinit var song:TextView
    private val playerChanged:()->Unit={
        mini.visibility=if(Airwaves.active)View.VISIBLE else View.GONE
        song.text="♫  "+Airwaves.station?.name.orEmpty()+"   ·   "+Airwaves.state
    }
    private lateinit var clearSearch:TextView
    private lateinit var lower:LinearLayout
    private var landscape=false
    private lateinit var pages:LinearLayout
    private lateinit var hints:HintStrip
    private fun predict(){
        if(section!="Explore"||!query.hasFocus()){hints.reset();return}
        hints.suggest(query.text.toString(),recent()){hint->
            if(hint.place!=null)focus(hint.place)
            else{
                query.setText(hint.action);query.setSelection(query.length())
                hide();render()
            }
        }
    }
    private lateinit var query:EditText
    private lateinit var status:TextView
    private lateinit var telemetry:TextView
    private lateinit var scroll:ScrollView
    private var wasActive=Session.active
    private var follow=false
    private var selected:Place?=null
    private var section="Explore"
    @Volatile private var ticket=0
    private var filter=""
    private var manual=false
    private var meter:LivePanel?=null
    private var cachedPanel:LivePanel?=null
    private lateinit var mapFrame:FrameLayout
    private lateinit var liveTitle:TextView
    private lateinit var liveMap:TextView
    private var splitLive=false
    private var last:Location?=null
    private var ignore=false
    private var anchor:Mark?=null
    private var trailFile:File?=null
    private fun dp(n:Int)=(resources.displayMetrics.density*n).roundToInt()
    private fun shape(color:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(12).toFloat()}
    private fun box(vertical:Boolean=true)=LinearLayout(this).apply{orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL}
    private fun label(s:String,size:Int=14,color:Int=Color.WHITE)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(color);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(10),dp(4),dp(10),dp(4))
    }
    private fun action(s:String,highlight:Boolean=false,fn:()->Unit)=label(s,14,if(highlight)ink else Color.WHITE).apply{
        gravity=Gravity.CENTER;typeface=Typeface.DEFAULT_BOLD;minHeight=dp(48);minWidth=dp(48)
        background=Style.panel(resources.displayMetrics.density,if(highlight)mint else slate);isFocusable=true;setOnClickListener{fn()}
    }
    private fun LinearLayout.flex(v:View){addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)})}
    private fun row()=box(false).also{sheet.addView(it,-1,-2)}
    private fun chips(items:List<String>,active:String="",click:(String)->Unit){
        val line=box(false)
        for(s in items)line.addView(action(s,s==active){click(s)},LinearLayout.LayoutParams(-2,-2).apply{marginEnd=dp(6)})
        sheet.addView(HorizontalScrollView(this).apply{addView(line);isHorizontalScrollBarEnabled=false})
    }
    private fun card(title:String,body:String,fn:()->Unit){
        val tile=box().apply{
            background=shape(slate);isFocusable=true;setPadding(dp(4),dp(5),dp(4),dp(6))
            addView(label(title,16).apply{typeface=Typeface.DEFAULT_BOLD})
            if(body.isNotBlank())addView(label(body,13,soft))
            setOnClickListener{fn()}
        }
        sheet.addView(tile,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)})
    }
    private fun open(cls:Class<*>) {
        val target=Intent(this,cls)
        if(cls==MainActivity::class.java){
            val pt=selected?.p?:viewport.center
            target.putExtra("terrainLat",pt.lat).putExtra("terrainLon",pt.lon)
                .putExtra("terrainPin",selected!=null)
        }
        startActivity(target)
    }
    @Suppress("DEPRECATION")
    private val release by lazy {
        val info=packageManager.getPackageInfo(packageName,0)
        val code=if(Build.VERSION.SDK_INT>=28)info.longVersionCode else info.versionCode.toLong()
        "Version ${info.versionName}  ·  Build $code"
    }
    private fun weather(){
        val point=selected?.p ?: if(manual && !follow) viewport.center else reference()
        val name=selected?.name ?: if(manual && !follow)"Map center" else if(anchor!=null)"Search area" else if(!manual || follow) {
            if(live()!=null)"Phone GPS" else "Map center"
        } else "Map center"
        startActivity(Intent(this,WeatherScreen::class.java).putExtra("lat",point.lat)
            .putExtra("lon",point.lon).putExtra("name",name))
    }
    private fun menu(){
        hide()
        val dialog=Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root=box().apply{setBackgroundColor(ink);setPadding(dp(12),dp(10),dp(12),dp(12))}
        val head=box(false).apply{gravity=Gravity.CENTER_VERTICAL}
        head.flex(label("XJ   /   DRIVE",19,mint).apply{typeface=Typeface.DEFAULT_BOLD})
        head.addView(action("Close"){dialog.dismiss()})
        root.addView(head)
        val about=box(false).apply{
            gravity=Gravity.CENTER_VERTICAL
            flex(label(release,13,soft))
            addView(action("Field guide"){dialog.dismiss();fieldGuide()})
            addView(action("About",true){aboutDrive()})
        }
        root.addView(about)
        val list=box()
        fun group(name:String){
            list.addView(label(name,12,mint).apply{letterSpacing=.12f;setPadding(dp(10),dp(22),0,dp(6))})
        }
        fun item(name:String,detail:String,go:()->Unit){
            val tile=box(false).apply{
                gravity=Gravity.CENTER_VERTICAL
                setBackgroundResource(android.R.drawable.list_selector_background)
                val symbol=when(name){
                    "Dashboard","Instruments"->"Gauge";"Live telemetry","Diagnostics"->"Live"
                    "Trails","Trail library"->"Trails";"Saved places"->"Saved"
                    "Drive"->"Drive";"Emergency"->"Emergency";"Radio guide"->"Radio"
                    "Internet music","Offline music"->"Music";else->"Explore"
                }
                addView(ImageView(this@Home).apply{
                    setImageDrawable(MapIcon(symbol,dp(21),if(symbol=="Emergency")0xffff8676.toInt() else soft))
                },dp(38),dp(26))
                isFocusable=true
                val copy=box()
                copy.addView(label(name,16).apply{typeface=Typeface.DEFAULT_BOLD;setPadding(dp(10),dp(8),0,0)})
                copy.addView(label(detail,13,soft).apply{setPadding(dp(10),0,0,dp(8))})
                flex(copy)
                addView(label("›",24,mint).apply{importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO})
                setOnClickListener{dialog.dismiss();go()}
            }
            list.addView(tile,-1,-2)
            list.addView(View(this).apply{setBackgroundColor(slate)},LinearLayout.LayoutParams(-1,dp(1)).apply{marginStart=dp(48)})
        }
        group("DRIVE & RECORD")
        item("Dashboard","3D terrain, GPS and customizable gauges"){open(MainActivity::class.java)}
        item("Live telemetry","Record a trail and watch the sensors"){show("Live")}
        item("Instruments","Compass, satellites, motion and device report"){open(Instruments::class.java)}
        item("Diagnostics","Calibration, trip history and exports"){
            startActivity(Intent(this,MainActivity::class.java).putExtra("diag",true))
        }
        item("Vehicle health","Before and after • service history • OBD reports"){open(Health::class.java)}
        item("Vehicle intelligence","Parked vibration and experimental RPM"){open(Vehicle::class.java)}
        item("Export diagnostics","Choose ride by date and distance • includes GPS"){pickRide()}
        group("MAP & TRAILS")
        item("Weather","Five days across all 55 WV counties"){weather()}
        item("Explore","Search the map and nearby places"){show("Explore")}
        item("Saved places","Favorites and recent destinations"){show("Saved")}
        item("Trails","Browse saved routes on the map"){show("Trails")}
        item("Trail library","Manage recordings and import GPX"){open(TrailLibrary::class.java)}
        item("Drive","Plan a route with offline road guidance"){open(Drive::class.java)}
        item("Emergency","Location and SOS tools"){rescue()}
        item("Hiking trails","West Virginia • offline Forest Service maps"){startActivity(Intent(this@Home,Regional::class.java).putExtra("hike",""))}
        item("Regional routes","WV and five neighboring states • roads and off-road trails"){open(Regional::class.java)}
        item("WV lands","55 counties • parks, forests, refuges and WMAs"){fieldGuide("Land")}
        item("All West Virginia","Reset the map to statewide coverage"){
            show("Explore");manual=true;follow=false;viewport.center=Mark(38.65,-80.55)
            viewport.zoom=.00072;updateStatus();map.invalidate()
        }
        group("RADIO & MUSIC")
        item("Radio guide","Frequencies and West Virginia stations"){show("Radio")}
        item("Internet music","Stream international stations"){open(Music::class.java)}
        item("Offline music","Campfire Sessions and your device files"){open(Campfire::class.java)}
        root.addView(ScrollView(this).apply{addView(list)},LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(root)
        dialog.show()
        dialog.window?.apply{
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(min(dp(480),resources.displayMetrics.widthPixels-dp(16)),WindowManager.LayoutParams.MATCH_PARENT)
        }
    }
    private fun fieldGuide(tab:String="Hunt",lookup:String=""){
        val pt=selected?.p?:viewport.center
        val alt=map.relief?.feet(pt)?.let{"Estimated elevation $it ft"}?:"Enable Terrain to view elevation"
        startActivityForResult(Intent(this,FieldGuide::class.java).putExtra("y",pt.lat).putExtra("x",pt.lon).putExtra("alt",alt).putExtra("tab",tab).putExtra("lookup",lookup),308)
    }
    private fun aboutDrive(){
        val name=applicationInfo.loadLabel(packageManager).toString()
        val summary="$name\n$release\n$packageName\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val info=box().apply{
            setBackgroundColor(ink);setPadding(dp(12),dp(12),dp(12),dp(12))
            addView(label(name,21))
            addView(label(release,17,mint))
            addView(label("PACKAGE",12,soft))
            addView(label(packageName,14).apply{setTextIsSelectable(true)})
            addView(label("DEVICE SOFTWARE",12,soft))
            addView(label(summary.substringAfterLast('\n')))
            addView(label("Copy includes only the app name, version, build, package and Android version.",13,soft))
            addView(action("Offline map sources"){
                AlertDialog.Builder(this@Home).setTitle("WV offline atlas").setMessage("© OpenStreetMap contributors · ODbL 1.0\nUSGS Geographic Names · Census counties\nOverture Maps Foundation · 2026-12-16 places with selected records and simplified categories. Sources include Meta, Microsoft, Foursquare and other contributors.\n\nBusiness details may change. Check access and posted hours. Points can mark building centers or landscape features.").setPositiveButton("Close",null).setNeutralButton("Licenses"){_,_->
                    val terms=listOf("Atlas-CDLA.txt","Atlas-Apache.txt").joinToString("\n"){assets.open(it).bufferedReader().use{r->r.readText()}}
                    AlertDialog.Builder(this@Home).setMessage(terms).setPositiveButton("Close",null).show()
                }.show()
            })
            addView(action("Copy version details",true){
                getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("XJ Drive",summary))
                if(Build.VERSION.SDK_INT<33)Toast.makeText(this@Home,"Version details copied",Toast.LENGTH_SHORT).show()
            })
        }
        AlertDialog.Builder(this).setTitle("About XJ Drive").setView(ScrollView(this).apply{addView(info)})
            .setPositiveButton("Done",null).show()
    }
    private fun hide(){
        hints.reset()
        query.clearFocus()
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(query.windowToken,0)
    }
    private fun locate(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION),11);return
        }
        if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){
            startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS));return
        }
        follow=true;manual=false;listen()
        live()?.let{viewport.center=it.p;viewport.zoom=.34;map.invalidate()}
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        FieldSync.schedule(this)
        pendingZip=b?.getString("pendingZip")
        val root=box().apply{
            setBackgroundColor(ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        val top=box(false).apply{setPadding(dp(8),dp(5),dp(8),dp(5));gravity=Gravity.CENTER_VERTICAL}
        top.addView(action("Menu"){menu()}.apply{
            text="";contentDescription="Menu";background=null;setPadding(dp(12),dp(12),dp(12),dp(12))
            setCompoundDrawablesWithIntrinsicBounds(MapIcon("Menu",dp(24),Color.WHITE),null,null,null)
        })
        query=EditText(this).apply{
            setSingleLine();textSize=15f;setHintTextColor(soft);setTextColor(Color.WHITE)
            background=shape(slate);setPadding(dp(12),0,dp(8),0);minHeight=dp(48)
            setCompoundDrawablesWithIntrinsicBounds(MapIcon("Nearby",dp(18),soft),null,null,null)
            compoundDrawablePadding=dp(9)
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener{_,_,_->hide();true}
        }
        top.addView(query,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(8)})
        liveTitle=label("Live telemetry",18).apply{typeface=Typeface.DEFAULT_BOLD;visibility=View.GONE}
        top.addView(liveTitle,LinearLayout.LayoutParams(0,-2,1f))
        liveMap=action("Map"){splitLive=!splitLive;render()}.apply{visibility=View.GONE}
        top.addView(liveMap,LinearLayout.LayoutParams(-2,-2).apply{marginEnd=dp(6)})
        clearSearch=action("×"){show(section)}.apply{contentDescription="Clear search";background=null;textSize=21f}
        top.addView(clearSearch)
        top.addView(action("SOS"){rescue()}.apply{setTextColor(0xffff9e92.toInt());background=shape(0xff40242a.toInt())})
        root.addView(top)
        hints=HintStrip(this)
        root.addView(hints,LinearLayout.LayoutParams(-1,-2).apply{marginStart=dp(8);marginEnd=dp(8)})
        telemetry=label("",11,soft).apply{gravity=Gravity.CENTER;minHeight=dp(26);letterSpacing=.04f}
        root.addView(box(false).apply{
            gravity=Gravity.CENTER_VERTICAL
            flex(telemetry)
            addView(action("Weather"){weather()}.apply{
                background=Style.panel(resources.displayMetrics.density,ink)
                setTextColor(mint)
            })
        })
        val wide=resources.configuration.screenWidthDp>resources.configuration.screenHeightDp
        landscape=wide
        val body=box(!wide)
        root.addView(body,LinearLayout.LayoutParams(-1,0,1f))
        val frame=FrameLayout(this)
        mapFrame=frame
        map=FieldMap(this,viewport).apply{
            choose={focus(it)}
            moved={showExtent=false;follow=false;manual=true;updateStatus()}
        }
        frame.addView(map)
        val layer=action("Terrain"){ }
        val terrainPrefs=getSharedPreferences("terrainDisplay",0)
        val detailFile=File(filesDir,"terrain12.dat")
        val areas=action("Areas"){terrainArea(detailFile)}
        areas.visibility=View.GONE
        areas.setPadding(dp(9),0,dp(9),0)
        layer.setPadding(dp(10),0,dp(10),0)
        fun toggle(){
            map.showExtent=false
            map.terrain=!map.terrain
            terrainPrefs.edit().putBoolean("enabled",map.terrain).apply()
            areas.visibility=if(map.terrain)View.VISIBLE else View.GONE
            layer.text=if(map.terrain)"✓ Terrain" else "Terrain"
            map.invalidate()
        }
        layer.setOnClickListener{
            if(map.relief!=null)toggle() else {
                layer.isEnabled=false;layer.text="Loading…"
                Thread{
                    val result=runCatching{Relief(assets).also{it.detail=runCatching{Detail.read(detailFile)}.getOrNull()}}.getOrNull()
                    runOnUiThread{if(!isDestroyed){
                        layer.isEnabled=true;map.relief=result
                        if(result!=null)toggle() else layer.text="Retry terrain"
                    }}
                }.start()
            }
        }
        val layers=action("Layers"){
            val prefs=getSharedPreferences("outdoorLayers",0)
            val keys=listOf("water","neri","other","venues","landuse","geo","streets","blocks","tracks","lanes","satellite","roadReview")
            val names=arrayOf("Water names","New River Gorge National Park & Preserve","Other NPS boundaries • 5 units across WV","Places · food, parks, services","Land use · parks, fields, parking","Landforms · ridges, gaps, valleys","Street detail · addresses, crossings & arrows","3D buildings · heights approximate","Backcountry tracks · verify access","Turn lanes · by approach heading","Satellite · Charleston region · Oct 2026","Explore · Census road gaps (unverified)")
            val selectedLayers=BooleanArray(keys.size){prefs.getBoolean(keys[it],it==0||it in 3..9)}
            val layerDialog=AlertDialog.Builder(this).setTitle("Map layers")
                .setMultiChoiceItems(names,selectedLayers){_,i,on->selectedLayers[i]=on}
                .setNeutralButton("WV lands"){_,_->fieldGuide("Land")}
                .setView(label("Violet dashes are unverified Census lines, excluded from routing. Contains modified Copernicus Sentinel data 2026. Lane arrows are map references only. NPS boundaries are approximate. Check access and fishing rules separately.\nBlock zoom · numbers are mapped addresses. White arrows show mapped one-way streets, stripes mark crossings, amber dots mark signals, red dots mark stops, green doors mark entrances and B marks bus stops. Check posted signs.",13,soft))
                .setNegativeButton("Cancel",null).setPositiveButton("Apply"){_,_->
                    prefs.edit().apply{keys.forEachIndexed{i,key->putBoolean(key,selectedLayers[i])}}.apply()
                    map.invalidate()
                }.show()
            selectedLayers.forEachIndexed{i,on->layerDialog.listView.setItemChecked(i,on)}
        }
        frame.addView(box(false).apply{addView(layer);addView(areas);addView(layers)},FrameLayout.LayoutParams(-2,-2,Gravity.START or Gravity.TOP).apply{leftMargin=dp(6);topMargin=dp(6)})
        val controls=box().apply{
            background=shape(slate);elevation=dp(3).toFloat()
            addView(action(""){locate()}.apply{
                contentDescription="Center on GPS";background=null;setPadding(dp(12),dp(12),dp(12),dp(12))
                setCompoundDrawablesWithIntrinsicBounds(MapIcon("GPS",dp(24),mint),null,null,null)
            })
            addView(action("Block"){
                follow=false;manual=true
                viewport.zoom=StreetDetail.BLOCK
                getSharedPreferences("outdoorLayers",0).edit().putBoolean("streets",true).apply()
                map.invalidate();updateStatus()
            }.apply{textSize=12f;contentDescription="Zoom to street detail";setPadding(dp(4),0,dp(4),0)})
            for(z in listOf(2.0,.5))addView(action(if(z>1)"+" else "−"){
                viewport.scaleAt(0.0,0.0,z);map.invalidate()
            }.apply{background=null;textSize=22f;contentDescription=if(z>1)"Zoom in" else "Zoom out"})
        }
        frame.addView(controls,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_VERTICAL or Gravity.END).apply{rightMargin=dp(7)})
        val panel=box().apply{setPadding(dp(12),0,dp(12),0);setBackgroundColor(0xff111920.toInt())}
        lower=panel
        status=label("",12,soft).apply{minHeight=dp(32)}
        // Keep dashboard access outside scrolling results and clear of map status messages.
        panel.addView(box(false).apply{
            setPadding(0,dp(8),0,dp(8))
            gravity=Gravity.CENTER_VERTICAL
            flex(status)
            addView(action("Dashboard",true){open(MainActivity::class.java)}.apply{
                minHeight=dp(48);contentDescription="Dashboard, open full HUD"
                setCompoundDrawablesWithIntrinsicBounds(MapIcon("Gauge",dp(20),ink),null,null,null)
                compoundDrawablePadding=dp(7)
            })
        })
        sheet=box()
        scroll=ScrollView(this).apply{addView(sheet)}
        panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        if(wide){
            body.addView(frame,LinearLayout.LayoutParams(0,-1,1.2f));body.addView(panel,LinearLayout.LayoutParams(0,-1,1f))
        }else{
            body.addView(frame,LinearLayout.LayoutParams(-1,0,1.2f));body.addView(panel,LinearLayout.LayoutParams(-1,0,1f))
        }
        mini=box(false).apply{
            visibility=View.GONE
            song=action(""){open(if(Airwaves.station?.local==true)Campfire::class.java else Music::class.java)}.apply{maxLines=1;ellipsize=TextUtils.TruncateAt.END}
            flex(song)
            addView(action("Stop"){Airwaves.command(this@Home,"stop")})
        }
        root.addView(mini)
        pages=box(false).apply{setPadding(dp(4),dp(6),dp(4),dp(6))}
        root.addView(pages)
        for(s in listOf("Explore","Saved","Trails","Radio","Music","Live")){
            pages.flex(action(s){if(s=="Music")open(Music::class.java) else show(s)}.apply{textSize=11f;minHeight=dp(54);compoundDrawablePadding=dp(4);setPadding(0,dp(4),0,dp(4))})
        }
        setContentView(root)
        if(b==null && terrainPrefs.getBoolean("enabled",true))layer.performClick()
        if(b!=null){
            b.getDoubleArray("plan")?.let{for(i in it.indices step 2)draft.add(Mark(it[i],it[i+1]))}
            planning=b.getBoolean("planning")
            if(b.getBoolean("terrain"))layer.performClick()
            if(b.containsKey("anchorLat"))anchor=Mark(b.getDouble("anchorLat"),b.getDouble("anchorLon"))
            viewport.center=Mark(b.getDouble("lat"),b.getDouble("lon"));viewport.zoom=b.getDouble("zoom")
            manual=b.getBoolean("manual");follow=b.getBoolean("follow")
            section=b.getString("tab")?:"Explore";filter=b.getString("filter")?:""
            selected=b.getString("place")?.let{Place.read(it)}
            query.setText(b.getString("q"))
            b.getString("trail")?.let{loadTrail(File(filesDir,"routes/$it"),false)}
        }
        query.setOnFocusChangeListener{_,focused->if(focused)predict() else hints.reset()}
        query.setOnClickListener{predict()}
        query.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(e:Editable?){
                if(ignore)return
                if(section=="Live")section="Explore"
                if(planning){planning=false;map.route=null;map.pins=emptyList()}
                selected=null;filter="";anchor=null
                predict()
                val id=++ticket
                query.postDelayed({if(id==ticket)render()},175)
            }
        })
        root.isFocusableInTouchMode=true;root.requestFocus()
        render()
        intent.getStringExtra("findWV")?.let{query.setText(it.take(120))}
    }
    @Deprecated("Legacy Android back dispatch")
    override fun onBackPressed(){
        when{
            selected!=null->{selected=null;render()}
            planning->{planning=false;map.route=null;map.pins=emptyList();render()}
            query.length()>0 || filter.isNotBlank()->show(section)
            section!="Explore"->show("Explore")
            else->super.onBackPressed()
        }
    }
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent)
        show("Explore")
        intent.getStringExtra("findWV")?.let{query.setText(it.take(120))}
    }
    private fun show(s:String){
        hide();section=s;filter="";selected=null;anchor=null
        ignore=true;query.setText("");ignore=false;render()
    }
    private fun namePin(p:Place){
        val input=EditText(this).apply{
            setSingleLine();filters=arrayOf(InputFilter.LengthFilter(64))
            setText(p.name);selectAll()
        }
        val dialog=AlertDialog.Builder(this).setTitle("Name and save pin").setView(input)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",null).show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val name=input.text.toString().trim()
            if(name.isEmpty()){input.error="Enter a name";return@setOnClickListener}
            val renamed=p.copy(name=name)
            val key=renamed.save()
            pins.edit().remove(p.save()).putString(key,key).apply()
            dialog.dismiss();focus(renamed)
        }
    }
    private fun focus(p:Place){
        hide();selected=p;follow=false;manual=true;viewport.center=p.p
        viewport.zoom=.22
        if(p.detail.startsWith("Lake • map only")){
            FieldData.sites{assets.open(it)}.firstOrNull{it.group=="Lake"&&it.title==p.name&&it.p==p.p}?.bounds?.let{b->
                map.fit(listOf(Mark(b[1],b[0]),Mark(b[3],b[2])))
            }
        }
        val old=recent()
        hist.edit().putString("items",JSONArray((listOf(p)+old).distinctBy{it.p}.take(20).map{it.save()}).toString()).apply()
        render()
    }
    private fun recent()=runCatching{
        val a=JSONArray(hist.getString("items","[]"));List(a.length()){Place.read(a.getString(it))}
    }.getOrDefault(emptyList())
    private fun live()=last?.rescueFix()?.takeIf{it.fresh(SystemClock.elapsedRealtime())&&it.accuracy<=25}
    private var awaitingSearchFix=false
    private fun reference()=anchor?:live()?.p?:viewport.center
    private fun updateStatus(){
        val source=if(anchor!=null)"SEARCH AREA" else if(live()==null)"MAP CENTER" else "GPS POSITION"
        status.text=when{
            selected!=null->"PIN   /   "+selected!!.p.coords()
            section=="Explore"||section=="Saved"->"$source\n"+reference().coords()
            section=="Radio"->"OFFLINE   /   Radio reference"
            section=="Trails"->"ON DEVICE   /   Saved trails"
            else->"INSTRUMENTS   /   Phone sensors"
        }
    }
    private fun render(){
        val id=++ticket
        if(isDestroyed)return
        awaitingSearchFix=false
        if(section!="Live")cachedPanel=null
        meter=null;sheet.removeAllViews();scroll.scrollTo(0,0)
        val isLive=section=="Live" && selected==null
        liveTitle.visibility=if(isLive)View.VISIBLE else View.GONE
        liveMap.visibility=if(isLive && !landscape)View.VISIBLE else View.GONE
        liveMap.text=if(splitLive)"Hide map" else "Map"
        mapFrame.visibility=if(isLive && !landscape && !splitLive)View.GONE else View.VISIBLE
        query.visibility=if(isLive)View.GONE else View.VISIBLE
        (telemetry.parent as View).visibility=if(isLive)View.GONE else View.VISIBLE
        (status.parent as View).visibility=if(isLive)View.GONE else View.VISIBLE
        val term=query.text.toString().trim()
        val compact=section=="Explore" && term.isEmpty() && filter.isEmpty() && selected==null
        clearSearch.visibility=if(term.isNotEmpty() || filter.isNotEmpty() || selected!=null)View.VISIBLE else View.GONE
        if(!landscape){
            val lp=lower.layoutParams as LinearLayout.LayoutParams
            lp.weight=if(compact)0f else 1f
            lp.height=if(compact)dp(if(resources.configuration.fontScale>1.2f)162 else 126) else 0
            lower.layoutParams=lp
        }
        query.hint=when(section){"Radio"->"Town, MHz or call sign";"Trails"->"Find a trail";"Saved"->"Search saved places";else->"Search places"}
        for(i in 0 until pages.childCount){
            val tab=pages.getChildAt(i) as TextView
            val on=tab.text.toString()==section
            val tint=if(on)mint else soft
            tab.background=null;tab.setTextColor(tint);tab.isSelected=on
            tab.setCompoundDrawablesWithIntrinsicBounds(null,MapIcon(tab.text.toString(),dp(21),tint),null,null)
        }
        updateStatus();map.invalidate()
        if(section!="Trails" && planning){planning=false;map.route=null;map.pins=emptyList()}
        val p=selected
        if(p!=null){
            map.pins=listOf(p)
            sheet.addView(label(p.name,21).apply{typeface=Typeface.DEFAULT_BOLD})
            sheet.addView(label(if(p.detail==p.p.coords())p.position() else p.detail+"  ·  "+p.position(),14,soft).apply{setTextIsSelectable(true)})
            val infoButton=action("Place details"){
                Directory.worker.execute{
                    val details=runCatching{Directory.info(applicationContext,p)}.getOrDefault("")
                    runOnUiThread{
                        if(!isDestroyed&&!isFinishing&&selected==p){
                            val message=p.detail+"\n"+p.p.coords()+"\n\n"+details.ifEmpty{"No additional listing details."}+"\n\nOffline snapshot • check hours and access."
                            val content=label(message,16).apply{setTextIsSelectable(true);setPadding(dp(20),dp(12),dp(20),dp(16))}
                            AlertDialog.Builder(this@Home).setTitle(p.name).setView(ScrollView(this@Home).apply{addView(content)}).setPositiveButton("Close",null).show()
                        }
                    }
                }
            }
            row().flex(action("Weather here"){weather()})
            if(!p.detail.startsWith("Lake • map only")&&p.detail!=p.p.coords())sheet.addView(infoButton)
            if(p.detail.startsWith("Hiking trail •"))row().flex(action("View hiking map",true){
                val line=Hiking.lines(this@Home).find{Hiking.place(it)==p}
                startActivity(Intent(this@Home,Regional::class.java).putExtra("hike",line?.flags.orEmpty()))
            })
            if(p.mapOnly()&&!p.detail.startsWith("Lake • map only"))sheet.addView(label("Map reference • choose a road access point for driving.",14,mint))
            if(p.detail.startsWith("Lake • map only")){
                sheet.addView(label("Lake reference point • choose a shore access point for driving.",14,mint))
                row().flex(action("Find access points",true){selected=null;query.setText(p.name);render()})
                val nearby=FieldSearch.search(this,p.name).filter{it.detail.startsWith("Boat ramp")||it.detail.startsWith("Fishing access")||it.detail.startsWith("State park")}
                for(site in nearby)card(site.name,site.detail){focus(site)}
            }
            row().apply{
                if(!p.mapOnly())flex(action("Drive",true){startActivity(Intent(this@Home,Drive::class.java).putExtra("dest",p.save()))})
                val key=p.save()
                flex(action(if(pins.contains(key))"Unsave" else "Save"){
                    if(pins.contains(key))pins.edit().remove(key).apply() else pins.edit().putString(key,key).apply()
                    render()
                })
                flex(action("Share"){sharePin(p)})
            }
            row().apply{
                flex(action("Copy"){copyPin(p)})
                flex(action("Show QR"){pinQR(p)})
                flex(action("Name pin"){namePin(p)})
            }
            row().apply{
                if(!p.mapOnly())flex(action("Plan trip"){startActivity(Intent(this@Home,Regional::class.java).putExtra("plan",true).putExtra("to",p.save()))})
                flex(action(if(section=="Explore" && term.isEmpty() && filter.isEmpty())"Close pin" else "Results"){selected=null;render()})
            }
            row().apply{
                flex(action("Field guide"){fieldGuide()})
                flex(action("My spots"){fieldGuide("Log")})
            }
            sheet.addView(label("Around this pin",14,mint))
            chips(listOf("Fuel","Food","Hospital","Pharmacy","Camping","Charging")){near(it,p.p)}
            val city=if(p.detail in listOf("Town","City","Village"))p.name else p.detail.substringBefore(",").removePrefix("Near ").trim()
            if(city.length>2&&frequencies.any{it[4].startsWith("WV") && it[3].contains(city,true)}){
                card("Radio listings mentioning $city","Search local references • availability varies"){
                    show("Radio");query.setText(city)
                }
            }
            return
        }

        map.pins=emptyList()
        if(section=="Radio"){radioPanel(term);return}
        if(section=="Trails"){trails(term);return}
        if(section=="Live"){
            meter=(cachedPanel?:LivePanel(this)).also{cachedPanel=it}.also{sheet.addView(it,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(8)})}
            recorder()
            row().apply{
                setPadding(0,dp(8),0,dp(8))
                flex(action("Dashboard · HUD"){open(MainActivity::class.java)})
                flex(action("Diagnostics"){startActivity(Intent(this@Home,MainActivity::class.java).putExtra("diag",true))})
            }

            if(Session.active)sheet.addView(Horizon(this),-1,dp(175))
            else row().apply{
                flex(action("Instruments"){open(Instruments::class.java)})
                flex(action("Locate me"){locate()})
            }
            readout();return
        }
        map.pins=emptyList()
        if(section=="Saved"){
            chips(listOf("Favorites","Recent","Clear recent"),filter.ifBlank{"Favorites"}){s->
                if(s=="Clear recent")AlertDialog.Builder(this).setMessage("Clear recent destinations?").setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->hist.edit().clear().apply();render()}.show()
                else{filter=s;render()}
            }
            val ref=reference()
            val items=if(filter=="Recent")recent() else pins.all.values.mapNotNull{runCatching{Place.read(it.toString())}.getOrNull()}.sortedBy{ref.distance(it.p)}
            results(items.filter{(it.name+" "+it.detail).contains(term,true)},ref,false);return
        }
        if(term.length>=3&&filter.isEmpty()&&Offroad.areas.any{it.matches(term)})
            card("WV off-road","View matching systems and access rules"){fieldGuide("OHV",term)}
        if(compact){
            row().apply{
                for(name in listOf("Drive","Nearby","Drop pin")){
                    flex(action(name){
                        when(name){
                            "Drive"->open(Drive::class.java)
                            "Nearby"->nearbyMenu()
                            else->{val pos=viewport.center;focus(Place("Map pin",pos.coords(),pos))}
                        }
                    }.apply{
                        minHeight=dp(52);textSize=13f;setPadding(dp(6),0,dp(6),0)
                        background=shape(0xff202c35.toInt())
                        setCompoundDrawablesWithIntrinsicBounds(MapIcon(name,dp(18),mint),null,null,null)
                    })
                }
            }
            return
        }
        if(filter.isNotEmpty())row().flex(action("Change category"){nearbyMenu()})
        if(filter.isEmpty()&&term.length==1){
            sheet.addView(label("Keep typing for places and streets",14,soft))
            map.invalidate();return
        }
        val snapshot=live()
        val gpsPoint=snapshot?.p
        val ref=anchor?:gpsPoint?:viewport.center
        val fromGps=anchor==null&&gpsPoint!=null
        awaitingSearchFix=anchor==null&&gpsPoint==null
        val originLabel=when{
            fromGps->"Phone GPS snapshot · fix ${snapshot?.radius()}"
            anchor!=null->"selected map point"
            else->"map center (GPS unavailable)"
        }
        val category=filter.ifBlank{Directory.category(term).orEmpty()}
        val caption=label(if(category.isBlank())"Searching offline…" else "$category • calculating direct distances…",13,soft)
        sheet.addView(caption)
        if(locationQuery(term)==null)row().apply{
            flex(action(if(fromGps)"Refresh GPS" else "Use my GPS"){
                anchor=null
                if(live()==null){locate();notice("Waiting for precise GPS")}
                render()
            })
            flex(action("Search this area"){anchor=viewport.center;render()})
        }
        Directory.worker.execute{
            if(id!=ticket)return@execute
            val res=runCatching{
                if(category.isNotEmpty())Directory.nearby(applicationContext,category,ref)
                else locationQuery(term)?.let{listOf(Place("Coordinates",it.coords(),it))}?:Directory.search(applicationContext,term,ref)
            }
            runOnUiThread{
                if(id!=ticket||isDestroyed)return@runOnUiThread
                val items=res.getOrDefault(emptyList())
                caption.text=if(res.isFailure)"Offline index unavailable" else "${items.size} results • direct from ${originLabel} · ${ref.coords()}"
                results(items,ref,category.isNotEmpty(),if(fromGps)snapshot?.accuracy else null)
            }
        }
    }
    private fun nearbyMenu(){
        val categories=Directory.categories
        val source=if(live()!=null)"GPS position" else "map center"
        AlertDialog.Builder(this).setTitle("Near $source")
            .setItems(categories.toTypedArray()){_,i->near(categories[i],null)}
            .setNegativeButton("Cancel",null).show()
    }
    private fun near(s:String,ref:Mark?){
        show("Explore");filter=s;anchor=ref;render()
    }
    private fun results(items:List<Place>,ref:Mark,fit:Boolean,accuracy:Float?=null){
        map.pins=items.take(100)
        if(fit&&items.isNotEmpty()){
            follow=false;manual=true;map.fit(items.map{it.p}+ref);updateStatus()
        }
        map.invalidate()
        if(items.isEmpty())sheet.addView(label("Nothing found. Try a different name or area.",14,soft))
        fun appendPage(offset:Int){
        items.drop(offset).take(12).forEachIndexed{index,p->
            val i=offset+index
            val mi=ref.directLabel(p.p,accuracy)
            card("${i+1}   "+p.name,listOf(mi,p.detail).filter{it.isNotBlank()}.joinToString("  ·  ")){focus(p)}
        }
        if(items.size>offset+12){
            val more=action("Show more results"){}
            more.setOnClickListener{sheet.removeView(more);appendPage(offset+12)}
            sheet.addView(more)
        }
        }
        appendPage(0)
    }
    private fun radioPanel(term:String){
        chips(listOf("WV","Starred","GMRS","Inputs","FRS","CB","HAM","Aviation","NOAA","MURS","All"),filter.ifBlank{if(term.isBlank())"WV" else "All"}){filter=it;render()}
        row().flex(action("Full guide  ·  Notes & sources"){open(Radio::class.java)})
        val words=term.lowercase().split(Regex("\\s+"))
        val hits=pairs.group(frequencies.filter{r->
            val name=r.take(3).joinToString("|")
            val txt=(r.take(5).joinToString(" ")+" "+radio.getString("note:"+name,"")).lowercase()
            val match=when(filter.ifBlank{if(term.isBlank())"WV" else "All"}){
                "All"->true
                "WV"->r[4].startsWith("WV")
                "Inputs"->pairs.isInput(r)
                "Starred"->radio.getBoolean(name,false)
                else->r[0]==filter
            }
            match && words.all{it in txt}
        },filter,term)
        sheet.addView(label("${hits.size} entries   ·   Tap to star   ·   Reference only",12,soft))
        fun more(start:Int){
            for(r in hits.drop(start).take(18)){
                val k=r.take(3).joinToString("|")
                val star=radio.getBoolean(k,false)
                card((if(star)"★ " else "")+r[2]+" MHz   ·   "+pairs.title(r),r[0]+"  /  "+r[4]+"\n"+pairs.summary(r)){
                    radio.edit().putBoolean(k,!star).apply();render()
                }
            }
            if(hits.size>start+18)sheet.addView(action("Show more"){sheet.removeViewAt(sheet.childCount-1);more(start+18)})
        }
        more(0)
    }
    private fun loadTrail(file:File,fit:Boolean){
        val r=runCatching{Route.read(file.inputStream())}.getOrNull()?:return
        map.route=r;trailFile=file
        if(fit){follow=false;manual=true;map.fit(r.points)}
        map.invalidate()
    }
    private fun record(ask:Boolean=true){
        if(Session.active){
            stopService(Intent(this,TrailService::class.java));return
        }
        val needed=mutableListOf<String>()
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            needed.addAll(listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION))
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            needed.add(android.Manifest.permission.POST_NOTIFICATIONS)
        fun message(t:String)=Toast.makeText(this,t,Toast.LENGTH_LONG).show()
        when{
            needed.isNotEmpty()->if(ask)requestPermissions(needed.toTypedArray(),19) else message("Allow precise GPS and notifications to record.")
            !getSystemService(NotificationManager::class.java).areNotificationsEnabled()->message("Enable recording notifications in Settings.")
            !gps.isProviderEnabled(LocationManager.GPS_PROVIDER)->message("Enable phone location to record.")
            else->runCatching{startForegroundService(Intent(this,TrailService::class.java))}.onFailure{message("Recording unavailable")}
        }
    }
    private fun recorder(){
        row().flex(action(if(Session.active)"Stop & save recording" else "Record trail",section=="Live"){record()})
        if(!Session.active && latestRide(filesDir)!=null){
            row().apply{
                flex(action("Export latest",true){quickExport()})
                flex(action("Choose ride"){pickRide()})
            }
            row().flex(action("Review recording"){pickRide{reviewRide(it)}})
            sheet.addView(label("Diagnostics ZIP • includes precise GPS coordinates",12,soft))
        }
    }
    private fun reviewRide(choice:RideChoice){
        val progress=AlertDialog.Builder(this).setMessage("Checking GPS continuity…").setNegativeButton("Cancel",null).show()
        Thread{
            val result=runCatching{
                val fixes=choice.file.useLines{rows->rows.mapNotNull(::parseFix).toList()}
                val stats=fixes.summary()
                val gaps=fixes.interruptions()
                val route=if(fixes.size in 2..100000)Route("Recording",Style.amber,fixes.mapIndexed{i,f->
                    Mark(f.lat,f.lon,i>0&&f.t-fixes[i-1].t>15000)
                }) else null
                val clock=java.text.SimpleDateFormat("HH:mm:ss",Locale.US)
                val text=buildString{
                    appendLine(choice.description)
                    if(fixes.size>=2){
                        appendLine()
                        appendLine("Moving ${stats.moving/1000}s  •  Stopped ${stats.stopped/1000}s")
                        appendLine("Unknown ${stats.unknown/1000}s")
                        appendLine("GPS gaps over 15 seconds break the map line. Coverage before the first fix and after the last is unknown.")
                        if(gaps.isNotEmpty())appendLine("\nLongest gaps • local time")
                        for((a,b) in gaps.sortedByDescending{it.second-it.first}.take(8)){
                            appendLine("${clock.format(java.util.Date(a))}   ·   ${(b-a)/1000}s")
                        }
                        if(route==null)appendLine("Map preview limited to 100,000 fixes.")
                    }
                }
                text to route
            }
            runOnUiThread{
                if(isDestroyed||isFinishing||!progress.isShowing)return@runOnUiThread
                progress.dismiss()
                val (text,route)=result.getOrNull()?:return@runOnUiThread notice("Could not read recording")
                val box=AlertDialog.Builder(this).setTitle("Recording quality").setMessage(text)
                    .setNegativeButton("Close",null).setPositiveButton("Export ZIP"){_,_->quickExport(choice.file)}
                if(route!=null)box.setNeutralButton("Map"){_,_->
                    follow=false;manual=true;trailFile=null;map.route=route;map.fit(route.points);show("Trails")
                }
                box.show()
            }
        }.start()
    }
    private fun terrainArea(file:File){
        val dem=map.relief?:return
        val point=viewport.center
        val old=dem.detail
        if(old!=null){
            val center=Mark((old.north+old.south)/2,(old.west+old.east)/2)
            AlertDialog.Builder(this).setTitle("Offline terrain")
                .setMessage("Included WV terrain   •   ~90 m grid\n\nSaved area   •   ~30 m grid\nCenter   "+center.coords()+
                    "\n"+(if(old.feet(point)!=null)"Crosshair inside saved area" else "Crosshair outside saved area")+
                    "\nApp storage   •   %.2f MiB".format(Locale.US,file.length()/1048576.0)+
                    "\nUpdated   "+java.text.DateFormat.getDateInstance().format(java.util.Date(file.lastModified()))+
                    "\n\nApproximate terrain only. USGS via Mapzen / AWS.")
                .setPositiveButton("Show area"){_,_->
                    follow=false;manual=true;map.fit(listOf(Mark(old.north,old.west),Mark(old.south,old.east)));map.showExtent=true;map.invalidate();updateStatus()
                }.setNegativeButton("Delete…"){_,_->
                    AlertDialog.Builder(this).setTitle("Delete saved detail area?")
                        .setMessage("The included WV map, recordings, pins and trail plans will remain.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
                            if(downloading.get())notice("Wait for the download to finish")
                            else{
                                android.util.AtomicFile(file).delete()
                                if(file.exists())notice("Could not remove saved area")
                                else{dem.detail=null;map.showExtent=false;map.invalidate();notice("Detail removed • statewide map retained")}
                            }
                        }.show()
                }.setNeutralButton("Replace…"){_,_->downloadArea(file,dem,point)}.show()
            return
        }
        downloadArea(file,dem,point)
    }
    private fun downloadArea(file:File,dem:Relief,point:Mark){
        val old=dem.detail
        val dialog=AlertDialog.Builder(this).setTitle("Offline terrain")
            .setMessage((if(old!=null)"One area saved • "+(if(old.feet(point)!=null)"inside" else "outside")+" crosshair coverage" else "Included WV terrain • ~90 m grid")+
                "\n\nSave a ~30 m grid covering roughly 14 × 14 miles around the crosshair. Zoom in to see finer contours. The request sends tile locations to AWS. A successful download replaces the previous detail area.\n\nApproximate terrain only. No road access or clearance information. USGS via Mapzen / AWS.")
            .setNegativeButton("Close",null)
        if(old!=null)dialog.setNeutralButton("Show saved"){_,_->
            follow=false;manual=true;viewport.center=Mark((old.north+old.south)/2,(old.west+old.east)/2)
            viewport.zoom=.28;map.invalidate();updateStatus()
        }
        dialog.setPositiveButton(if(old==null)"Download" else "Replace"){_,_->
            if(dem.base.feet(point)==null){notice("Center the map inside the WV grid");return@setPositiveButton}
            if(!downloading.compareAndSet(false,true)){notice("Download already running");return@setPositiveButton}
            notice("Downloading nine elevation tiles…")
            Thread{
                val result=try{runCatching{Detail.download(point,file)}.getOrNull()}finally{downloading.set(false)}
                runOnUiThread{if(!isDestroyed){
                    if(result==null)notice("Download failed • existing terrain retained")
                    else{dem.detail=result;map.invalidate();notice("Area saved • zoom in for detail")}
                }}
            }.start()
        }.show()
    }
    private fun notice(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private val draft=mutableListOf<Mark>()
    private var planning=false
    private fun planner(){
        val line=if(draft.size>=2)Route("Draft",Style.amber,draft.toList()) else null
        map.route=line;map.pins=draft.mapIndexed{i,p->Place("Point ${i+1}","Planned waypoint",p)}
        map.invalidate()
        sheet.addView(label("Straight lines   •   ${draft.size} points   •   %.2f mi".format(Locale.US,(line?.length?:0.0)/1609.344),15,mint))
        sheet.addView(label("Pan to a point and add it. Check roads and access separately.",13,soft))
        row().apply{
            flex(action("Add here",true){
                val p=viewport.center
                if(draft.size>=100)notice("100 point limit")
                else if(draft.lastOrNull()?.distance(p)?.let{it<2}==true)notice("Move the crosshair first")
                else{draft.add(p);render()}
            })
            flex(action("Undo"){if(draft.isNotEmpty()){draft.removeAt(draft.lastIndex);render()}})
            flex(action("Exit"){planning=false;map.route=null;map.pins=emptyList();render()})
        }
        if(line!=null)row().apply{
            flex(action("Fit"){map.fit(line.points);updateStatus()})
            flex(action("Profile"){map.relief?.profile(this@Home,line)?:notice("Enable Terrain first")})
            flex(action("Save plan",true){
                val name=EditText(this@Home).apply{hint="Route name";filters=arrayOf(InputFilter.LengthFilter(52))}
                AlertDialog.Builder(this@Home).setTitle("Save straight-line plan").setView(name)
                    .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                        val dir=File(filesDir,"routes").apply{mkdirs()}
                        val file=File(dir,"${java.util.UUID.randomUUID()}.xjr")
                        val tmp=File(dir,file.name+".tmp")
                        runCatching{
                            line.copy(name="Plan • "+name.text.toString().trim().ifBlank{"Untitled"}).write(tmp.outputStream())
                            check(tmp.renameTo(file))
                        }.onSuccess{
                            draft.clear();planning=false;map.pins=emptyList();loadTrail(file,true);render()
                        }.onFailure{tmp.delete();notice("Could not save plan")}
                    }.show()
            })
        }
    }
    private fun trails(term:String){
        if(planning){planner();return}
        row().flex(action(if(draft.isEmpty())"Plan route" else "Resume plan"){
            follow=false;manual=true;planning=true;trailFile=null;render()
        })
        recorder()
        row().apply{
            flex(action("Manage trails",true){open(TrailLibrary::class.java)})
            flex(action("Hide overlay"){map.route=null;map.invalidate();trailFile=null;render()})
        }
        map.route?.let{r->row().flex(action("Elevation profile"){
            val dem=map.relief
            if(dem==null)Toast.makeText(this,"Tap Terrain on the map first",Toast.LENGTH_SHORT).show()
            else dem.profile(this,r)
        })}
        val files=File(filesDir,"routes").listFiles()?.filter{it.extension=="xjr"}?.sortedByDescending{it.lastModified()}.orEmpty()
        if(files.isEmpty())sheet.addView(label("Import a GPX in Manage trails, or start a recording here.",14,soft))
        var matches=0
        for(file in files){
            val name=runCatching{java.io.DataInputStream(file.inputStream()).use{it.readUTF()}}.getOrNull()?:continue
            if(name.contains(term,true)){matches++;card(name,if(file==trailFile)"Visible on map" else "Preview on this map"){loadTrail(file,true);render()}}
        }
        if(matches==0&&term.isNotBlank())sheet.addView(label("No matching trails",14,soft))
    }
    private fun readout(){
        if(wasActive!=Session.active){
            wasActive=Session.active
            if(section=="Trails" || section=="Live")render()
        }
        val f=live()
        if(map.position!=f){map.position=f;map.invalidate()}
        val l=last
        val mph=if(f!=null&&l!=null&&l.hasSpeed())"${(l.speed*2.23694).roundToInt()} mph" else "— mph"
        val quality=if(f!=null)"GPS ${f.radius()}" else if(follow)"Waiting for GPS" else "GPS unavailable"
        telemetry.text=listOfNotNull(if(Session.active)"● "+Session.health() else "WV OFFLINE",if(Session.active)null else quality,mph.takeIf{l?.hasSpeed()==true && f!=null}).joinToString("   ·   ")
        updateStatus()
        meter?.let { panel ->
            val current=l?.takeIf{f!=null}
            val speed=current?.takeIf{it.hasSpeed() && it.speed.isFinite() && it.speed>=0}?.speed
            val course=current?.takeIf{it.hasBearing() && it.bearing.isFinite() && (speed?:0f)>1.5f &&
                (!it.hasBearingAccuracy() || it.bearingAccuracyDegrees in 0f..25f)}?.bearing?.roundToInt()
            val altitude=current?.takeIf{it.hasAltitude() && it.altitude.isFinite()}?.altitude
            val speedMph=speed?.let{(it*2.23694).roundToInt()}
            panel.sample(SystemClock.elapsedRealtime(),f?.elapsed,speedMph)
            panel.update(speedMph,course,altitude?.let{(it*3.28084).roundToInt()},
                f?.radius(),f?.coord(),if(Session.active)"${Session.health()}   ·   ${Session.points.size} fixes\n${Session.movement.display(SystemClock.elapsedRealtimeNanos())}" else null)
        }
    }
    private val timer=object:Runnable{override fun run(){readout();telemetry.postDelayed(this,1000)}}
    private fun listen(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)
            runCatching{gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)}
    }
    override fun onLocationChanged(l:Location){
        val f=l.rescueFix()?:return
        if(!f.fresh(SystemClock.elapsedRealtime())||f.elapsed<=(last?.elapsedRealtimeNanos?.div(1000000)?:-1L))return
        last=l
        if(awaitingSearchFix && live()!=null && section=="Explore" && selected==null && anchor==null)render()
        if(live()!=null && follow){
            viewport.center=f.p;if(viewport.zoom<.002)viewport.zoom=.32
        }
        readout()
    }
    override fun onProviderDisabled(s:String){last=null;readout()}
    override fun onProviderEnabled(s:String){}
    override fun onStatusChanged(s:String?,code:Int,b:Bundle?){}
    override fun onRequestPermissionsResult(code:Int,p:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,p,results)
        if(code==19){record(false);listen();return}
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate()
        else Toast.makeText(this,"Map browsing stays available without precise GPS.",Toast.LENGTH_LONG).show()
    }
    override fun onStart(){super.onStart();Airwaves.listen(playerChanged);listen();timer.run()}
    override fun onResume(){super.onResume();if(section!="Explore"||selected!=null)render()}
    override fun onStop(){cachedPanel=null;Airwaves.forget(playerChanged);telemetry.removeCallbacks(timer);runCatching{gps.removeUpdates(this)};last=null;super.onStop()}
    override fun onDestroy(){ticket++;map.close();super.onDestroy()}
    private var pendingZip:String?=null
    fun chooseZip(ride:File){
        pendingZip=ride.name
        runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT)
            .setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_TITLE,ride.archiveName()),107)}
            .onFailure{pendingZip=null;notice("No document picker available")}
    }
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(request==308&&result==RESULT_OK){
            follow=false;manual=true
            if(data!=null&&data.hasExtra("y")){
                viewport.center=Mark(data.getDoubleExtra("y",38.65),data.getDoubleExtra("x",-80.55))
                viewport.zoom=when(getSharedPreferences("outdoorLayers",0).getString("field","")){
                    "Basin","US forest"->.009
                    "Hunt","Park","Review","State forest"->.045
                    else->.17
                }
            }
            show("Explore")
            data?.getDoubleArrayExtra("fitLand")?.let{b->
                map.post{map.fit(listOf(Mark(b[1],b[0]),Mark(b[3],b[2])));updateStatus()}
            }
            return
        }
        if(request!=107)return
        val ride=File(filesDir,pendingZip?:return)
        pendingZip=null
        if(result!=RESULT_OK)return
        val uri=data?.data?:return
        val app=applicationContext
        Thread{
            val ok=runCatching{requireNotNull(app.contentResolver.openOutputStream(uri)).use{app.exportRide(ride,it)}}.isSuccess
            runOnUiThread{notice(if(ok)"Diagnostics ZIP saved" else "Export failed • recordings retained")}
        }.start()
    }
    override fun onSaveInstanceState(b:Bundle){
        b.putString("pendingZip",pendingZip)
        b.putBoolean("terrain",map.terrain);b.putBoolean("planning",planning)
        b.putDoubleArray("plan",draft.flatMap{listOf(it.lat,it.lon)}.toDoubleArray())
        anchor?.let{b.putDouble("anchorLat",it.lat);b.putDouble("anchorLon",it.lon)}
        b.putString("tab",section);b.putString("q",query.text.toString());b.putString("filter",filter)
        b.putString("place",selected?.save());b.putString("trail",trailFile?.name)
        b.putDouble("lat",viewport.center.lat);b.putDouble("lon",viewport.center.lon);b.putDouble("zoom",viewport.zoom)
        b.putBoolean("manual",manual);b.putBoolean("follow",follow);super.onSaveInstanceState(b)
    }
}
