package dev.xjcore.trail
import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import android.graphics.*
import java.io.File
import java.util.*
import java.net.URL
import org.json.JSONObject
import kotlin.math.*

class FieldGuide:Activity(){
    private val layers by lazy{getSharedPreferences("outdoorLayers",0)}
    private val log by lazy{getSharedPreferences("privateCatches",0)}
    private val origin by lazy{Mark(intent.getDoubleExtra("y",38.65),intent.getDoubleExtra("x",-80.55))}
    private lateinit var results:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var query:EditText
    private lateinit var bar:LinearLayout
    private var sites=listOf<FieldSite>()
    private var dates=listOf<String>()
    private var category="Hunt"
    private var local=setOf<FieldSite>()
    private var limit=25
    private var imageKey:String?=null
    private fun px(i:Int)=(resources.displayMetrics.density*i).roundToInt()
    private fun box()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun text(t:String,sz:Int=14,color:Int=Style.muted)=TextView(this).apply{
        text=t;textSize=sz.toFloat();setTextColor(color);setPadding(px(10),px(7),px(10),px(7))
    }
    private fun key(t:String,on:Boolean=false,fn:()->Unit)=text(t,14,if(on)Style.ink else Style.amber).apply{
        gravity=Gravity.CENTER;minHeight=px(48);isFocusable=true
        background=Style.panel(resources.displayMetrics.density,if(on)Style.amber else Style.surface)
        setOnClickListener{fn()}
    }
    private fun LinearLayout.add(t:String,fn:()->Unit){
        addView(key(t,false,fn),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=px(4)})
    }
    private fun note(t:String)=Toast.makeText(this,t,Toast.LENGTH_LONG).show()
    private fun link(url:String){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{note("Browser unavailable")}}
    private fun map(point:Mark?,layer:String,bounds:List<Double>?=null){
        layers.edit().putString("field",layer).apply()
        val result=Intent()
        bounds?.let{result.putExtra("fitLand",it.toDoubleArray())}
        point?.let{result.putExtra("y",it.lat).putExtra("x",it.lon)}
        setResult(RESULT_OK,result);finish()
    }
    private val tabs=linkedMapOf("Hunt" to "Hunting","OHV" to "Off-road","Land" to "Lands","Sync" to "Updates","Ramp" to "Ramps","Access" to "Access","Lake" to "Fish","Trout" to "Trout","Dates" to "Stocking","Gauge" to "Gauges","Basin" to "Watersheds","Log" to "My spots")
    private fun choose(t:String){
        if(category!=t&&query.text.isNotEmpty() && (t=="Log"||category=="Log"))query.setText("")
        query.hint=if(t=="OHV")"Trail, town or vehicle" else "Water, county, species or site"
        category=t;limit=25;query.visibility=if(t=="Sync")View.GONE else View.VISIBLE
        for(i in 0 until bar.childCount){
            val b=bar.getChildAt(i) as TextView
            val on=b.text==tabs[t]
            b.setTextColor(if(on)Style.ink else Style.amber)
            b.background=Style.panel(resources.displayMetrics.density,if(on)Style.amber else Style.surface)
        }
        render()
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        county=b?.getString("county").orEmpty();designation=b?.getString("type")?:"Land"
        imageKey=b?.getString("photo")
        val root=box().apply{setBackgroundColor(Style.ink);setPadding(px(8),0,px(8),0)}
        root.setOnApplyWindowInsetsListener{v,i->v.setPadding(px(8)+i.systemWindowInsetLeft,i.systemWindowInsetTop,px(8)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        root.addView(pageHeader("Field guide","Rules"){rules()})
        val top=LinearLayout(this)
        for(t in listOf("Local","My spots","Layer off")){
            top.addView(key(t){when(t){"Local"->conditions();"My spots"->choose("Log");else->map(null,"")}},LinearLayout.LayoutParams(0,-2,1f))
        }
        root.addView(top)
        bar=LinearLayout(this)
        for((id,label) in tabs)bar.addView(key(label){choose(id)},LinearLayout.LayoutParams(-2,-2).apply{marginEnd=px(4)})
        root.addView(HorizontalScrollView(this).apply{addView(bar)})
        query=EditText(this).apply{hint="Water, county, species or site";setSingleLine();textSize=16f}
        root.addView(query)
        results=box();scroll=ScrollView(this).apply{addView(results)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        query.addTextChangedListener(object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,c:Int,d:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,c:Int,d:Int){}
            override fun afterTextChanged(s:android.text.Editable?){limit=25;render()}
        })
        choose(b?.getString("tab")?:intent.getStringExtra("tab")?:"Hunt")
        query.setText(b?.getString("term")?:intent.getStringExtra("lookup").orEmpty())
        Thread{
            runCatching{
                val all=FieldData.sites{assets.open(it)}
                val inside=FieldData.shapes(2){assets.open(it)}.filter{all[it.index].group!="Trout"&&it.contains(origin)}.map{all[it.index]}.toSet()
                val sorted=all.sortedBy{if(it in inside)0.0 else origin.distance(it.p)}
                val history=assets.open("wv/stock.psv").bufferedReader().use{it.readLines()}
                runOnUiThread{if(!isDestroyed){sites=sorted;local=inside;dates=history;mergeHistory();render()}}
            }.onFailure{runOnUiThread{if(!isDestroyed)note("Field index unavailable")}}
        }.start()
    }
    override fun onSaveInstanceState(b:Bundle){
        b.putString("type",designation);b.putString("county",county);b.putString("tab",category);b.putString("term",query.text.toString());b.putString("photo",imageKey);super.onSaveInstanceState(b)
    }
    private val sync by lazy{FieldSync.prefs(this)}
    private val changed=SharedPreferences.OnSharedPreferenceChangeListener{_,key->
        if(key=="attempt"&&!isDestroyed){
            mergeHistory()
            if(category=="Dates"||category=="Sync")render()
        }
    }
    override fun onStart(){
        super.onStart()
        sync.registerOnSharedPreferenceChangeListener(changed)
        mergeHistory()
        if(category=="Dates"||category=="Sync")render()
    }
    override fun onStop(){
        sync.unregisterOnSharedPreferenceChangeListener(changed)
        super.onStop()
    }
    private fun mergeHistory(){
        dates=(dates+sync.getString("dates","").orEmpty().lines()).filter{it.isNotEmpty()}.distinct().sortedDescending()
    }
    private fun updates(){
        val auto=sync.getBoolean("auto",true)
        results.addView(text("WV • Last successful checks in local time. Observation dates may be older.",15,Color.WHITE))
        results.add(if(FieldSync.busy.get())"Updating…" else "Refresh now"){
            if(!FieldSync.busy.get()){
                val app=applicationContext
                Thread{
                    val msg=runCatching{FieldSync.update(app,true)}.getOrDefault("Refresh unavailable")
                    runOnUiThread{if(!isDestroyed){note(msg);mergeHistory();if(category=="Sync")render()}}
                }.start()
                scroll.postDelayed({if(!isDestroyed&&category=="Sync")render()},100)
            }
        }
        results.add("Daily updates   ·   "+if(auto)"On" else "Off"){
            sync.edit().putBoolean("auto",!auto).apply()
            if(!FieldSync.schedule(this@FieldGuide))note("Scheduling unavailable • use Refresh now")
            render()
        }
        results.addView(text("Uses Wi-Fi or cellular when available. Android may defer checks. Requests cover WV and exclude your GPS and journal."))
        for((key,title) in FieldSync.feeds){
            val failed=sync.getBoolean("fail$key",false)
            results.addView(text(title+"   ·   "+FieldSync.stamp(sync.getLong(key,0))+(if(failed)"\nLast attempt failed" else ""),14,if(failed)Style.amber else Color.WHITE))
        }
        results.addView(text("WVDNR news • Tap to read online. Rules, maps, posted closures and beach advisories are outside this feed.",15,Style.amber))
        val articles=org.json.JSONArray(sync.getString("items","[]"))
        for(i in 0 until articles.length()){
            val a=articles.getJSONObject(i)
            results.add(a.getString("title")+"\n"+a.optString("pubDate").substringBefore(" 00:").take(16)){link(a.getString("link"))}
        }
        results.add("Rules and official sources"){rules()}
    }
    private var county=""
    private var designation="Land"
    private fun landControls(){
        val counties=sites.filter{it.group=="County"}.sortedBy{it.title}
        val names=listOf("All 55 counties")+counties.map{it.title}
        val selected=counties.find{it.title==county}
        val kinds=listOf("Land")+FieldData.landColors.keys
        val buttons=LinearLayout(this)
        fun button(t:String,fn:()->Unit){buttons.addView(key(t,false,fn),LinearLayout.LayoutParams(0,-2,1f))}
        button(selected?.title?:names.first()){
            AlertDialog.Builder(this).setTitle("Choose county").setItems(names.toTypedArray()){_,i->
                county=if(i==0)"" else names[i];limit=25;query.setText("");render()
            }.show()
        }
        button(if(designation=="Land")"All types" else FieldData.groups.getValue(designation)){
            val labels=kinds.map{if(it=="Land")"All types" else FieldData.groups.getValue(it)}
            AlertDialog.Builder(this).setTitle("Land type").setItems(labels.toTypedArray()){_,i->designation=kinds[i];limit=25;render()}.show()
        }
        results.addView(buttons)
        results.add(if(selected==null)"Map statewide" else "Map "+selected.title){
            val id=if(selected!=null&&designation=="Land")"Land|"+selected.title else designation
            map(null,id,selected?.bounds?:listOf(-82.7,37.1,-77.7,40.65))
        }
        results.add("Map key & sources"){
            sheet("WV lands"){
                for((k,color) in FieldData.landColors)addView(text("●  "+FieldData.groups[k],16,color))
                addView(text("White lines show county boundaries in All types. The county picker filters the list and frames the map. Adjacent lands remain visible. Search filters the list only. Overlapping designations blend."))
                addView(text("Census TIGERweb counties • NPS Land Resources • USFS Basic Ownership and Wilderness • USFWS realty • WVDNR. Simplified boundaries can differ near edges. No shading does not establish private ownership."))
                add("NPS • West Virginia"){link("https://www.nps.gov/state/wv/index.htm")}
                add("Rules and official sources"){rules()}
            }
        }
    }
    private fun render(){
        results.removeAllViews();scroll.scrollTo(0,0)
        val words=FieldSearch.tokens(query.text.toString())
        fun match(s:String)=words.all{s.contains(it,true)}
        if(category=="Sync"){updates();return}
        if(category=="Log"){journal();return}
        if(category=="OHV"){
            val matches=Offroad.areas.filter{it.matches(query.text.toString())}
            results.addView(text("WV   /   ${matches.size} listings   •   Dec 2026",16,Style.amber))
            results.addView(text("Includes paid parks and tours. Check opening dates, permits and vehicle limits. No live closure feed."))
            val strip=LinearLayout(this)
            for(t in listOf("All","ATV","UTV","4x4","Dirt bike","E-bike"))strip.addView(key(t){query.setText(if(t=="All")"" else t)})
            results.addView(HorizontalScrollView(this).apply{addView(strip)})
            results.add("WV forest roads • vehicle classes"){startActivity(Intent(this,Regional::class.java).putExtra("wvRoads",true))}
            for(a in matches){
                val card=box()
                card.background=Style.panel(resources.displayMetrics.density)
                card.addView(text(a.name,18,Color.WHITE))
                card.addView(text(a.location+"\n"+a.types,14,Style.amber))
                card.addView(text(a.note))
                val actions=LinearLayout(this)
                if(a.hmt)actions.addView(key("Access map"){startActivity(Intent(this,Regional::class.java).putExtra("accessName",a.name))},LinearLayout.LayoutParams(0,-2,1f))
                actions.addView(key("Operator ↗"){link(a.url)},LinearLayout.LayoutParams(0,-2,1f))
                card.addView(actions)
                results.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=px(9)})
            }
            return
        }
        if(sites.isEmpty()){results.addView(text("Loading offline data…"));return}
        if(category=="Dates"){
            results.addView(text("WVDNR reports • Latest listed date ${dates.firstOrNull()?.substringBefore('|') ?: "—"}\nHistorical dates only. Search by water or YYYY-MM-DD."))
            results.add("Latest reports online"){link("https://wvdnr.gov/fishing/fish-stocking/")}
            val hits=dates.filter{match(it)}
            for(row in hits.take(limit))results.addView(text(row.replace("|","   ·   "),15,Color.WHITE))
            more(hits.size);return
        }
        if(category=="Land")landControls()
        val groups=if(category=="Land"&&designation=="Land")FieldData.landColors.keys.toList() else listOf(if(category=="Land")designation else category)
        val hits=sites.filter{it.group in groups&&(category!="Land"||county.isEmpty()||county.removeSuffix(" County") in it.counties)&&match(it.title+" "+it.notes+" "+it.counties.joinToString(" ")+" "+FieldData.groups[it.group])}
        results.addView(text(when(category){
            "Hunt"->"Listed game opportunities only. Boundaries include exclusions and leases. Verify current rules, posted closures and access before hunting."
            "Land"->"Planning boundaries only • verify public access and closures."
            "Gauge"->"Stage is height above a station datum, not water depth. Tap for flow and temperature where reported. Check Updates to refresh."
            "Trout"->"Includes regulated waters. Check Stocking for dated reports. A mapped reach does not confirm stocking or public entry."
            else->"Map references only. Check conditions, signs and current regulations."
        },14,Style.amber))
        if(category!="Land")results.add("Show all • "+FieldData.groups[category]){map(null,category)}
        results.addView(text("${hits.size} results   ·   direct from map point   ·   Dec 2026"))
        for(a in hits.take(limit)){
            val row=box()
            val range=if(a in local)"Boundary overlaps point" else String.format(Locale.US,"%.1f mi to reference",origin.distance(a.p)/1609.344)
            row.background=Style.panel(resources.displayMetrics.density)
            row.addView(text(a.title,17,Color.WHITE));row.addView(text("${FieldData.groups[a.group]}   /   $range",13,Style.amber))
            if(category=="Land")row.addView(text(a.counties.joinToString(", "),13,FieldData.landColors.getValue(a.group)))
            row.addView(text(a.notes));row.setOnClickListener{detail(a)};row.isFocusable=true
            results.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=px(6)})
        }
        more(hits.size)
    }
    private fun more(n:Int){
        if(n==0){
            results.addView(text("No matches in this category."))
            val q=query.text.toString()
            if(q.isNotBlank())results.add("Search all WV places"){
                startActivity(Intent(this,Home::class.java).putExtra("findWV",q).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
        }
        if(n>limit)results.add("Show more"){val y=scroll.scrollY;limit+=25;render();scroll.post{scroll.scrollTo(0,y)}}
    }
    private fun sheet(title:String,fill:LinearLayout.()->Unit){
        val b=box().apply{setPadding(px(14),px(8),px(14),px(8));fill()}
        AlertDialog.Builder(this).setTitle(title).setView(ScrollView(this).apply{addView(b)}).setNegativeButton("Close",null).show()
    }
    private fun detail(a:FieldSite)=sheet(a.title){
        addView(text(a.notes+"\n"+a.p.coords()))
        addView(text("Approximate reference only. Check current access and restrictions.",14,Style.amber))
        add("Show on map"){if(a.group in FieldData.landColors||a.group=="County")map(null,if(a.group=="County")"Land|"+a.title else a.group,a.bounds) else map(a.p,a.group)}
        if(a.group=="NPS")add("Official NPS page"){link(a.url)}
        if(a.group=="Gauge"){
            addView(text(FieldSync.gauge(this@FieldGuide,a.url),15,Color.WHITE))
            addView(text("Snapshots only. Stage is not depth. These readings cannot establish swimming safety. Check local advisories, closures and conditions.",14,Style.amber))
            add("CDC • Swimming guidance"){link("https://www.cdc.gov/healthy-swimming/safety/how-to-safely-visit-oceans-lakes-and-rivers.html")}
            val status=text(layers.getString(a.url,"").orEmpty());if(status.text.isNotEmpty())status.text="Separate station check\n"+status.text
            addView(status)
            add("Refresh USGS stage"){refreshGauge(a,status)}
            add("USGS station"){link("https://waterdata.usgs.gov/monitoring-location/${a.url.removePrefix("USGS-")}/")}
        }else if(a.url.startsWith("https://drive.google.com/"))add("Agency map online"){link(a.url)}
        if(a.group=="Hunt"||a.group=="Review"){
            val district=a.notes.substringAfter("District ","").take(1).toIntOrNull()
            if(district!=null)add("District $district • official site details"){
                link("https://wvdnr.gov/lands-waters/wildlife-management-areas/district-$district-wildlife-management-areas/")
            }
        }
        if(a.group=="Hunt"&&"Summersville" in a.title)addView(text("The WMA is distinct from Summersville Lake State Park and developed recreation areas. Verify specific tracts with WVDNR and USACE."))
        add("Rules and official sources"){rules()}
    }
    private fun conditions()=sheet("At the map point"){
        addView(text(origin.coords()+"\n"+intent.getStringExtra("alt").orEmpty()+"\n"+sky(origin),16,Color.WHITE))
        addView(text("Approximate sun and moon times. Terrain affects visible daylight. Never use for legal hunting times."))
        addView(text("Mapped overlaps • approximate",15,Style.amber))
        if(local.isEmpty())addView(text(if(sites.isEmpty())"Index still loading" else "No indexed overlaps. Access unknown."))
        for(a in local)add(a.title){detail(a)}
        add("Check official restrictions"){rules()}
    }
    private fun rules()=sheet("Before you go"){
        addView(text("West Virginia Division of Natural Resources is the authority for state rules. This independent guide uses simplified data for planning. No shading establishes legal access. Check current dates, county, species, permits, boundaries and posted closures.",15,Style.amber))
        addView(text("New River Gorge • Hunting is permitted in eligible National Preserve areas subject to closures. National Park sections including Grandview, Camp Brookside, Sandstone Falls and Lower Gorge are closed. The NPS layer combines both designations. Check the NPS maps and safety zones."))
        add("NPS • hunting maps"){link("https://www.nps.gov/neri/planyourvisit/hunting-area-maps.htm")}
        add("New River Gorge • current rules"){link("https://www.nps.gov/neri/planyourvisit/hunting.htm")}
        addView(text("Gauley and Bluestone • Federal lands only, subject to state rules and closures. Pipestem Resort and Bluestone State Parks are excluded."))
        add("Gauley River"){link("https://www.nps.gov/gari/learn/management/lawsandpolicies.htm")}
        add("Bluestone"){link("https://www.nps.gov/blue/planyourvisit/basicinfo.htm")}
        add("WVDNR • hunting seasons"){link("https://wvdnr.gov/hunting/hunting-regulations/")}
        add("WVDNR • fishing rules"){link("https://wvdnr.gov/fishing/fishing-regulations/")}
        add("WMA district listings"){link("https://wvdnr.gov/lands-waters/wildlife-management-areas/")}
        add("Summersville • USACE"){link("https://www.lrd.usace.army.mil/Missions/Recreation/Display/Article/3632905/summersville-lake/")}
        addView(text("Derived data • December 2026. West Virginia Division of Natural Resources, Wildlife Resources Section GIS Unit, Parks and Recreation Section, West Virginia Division of Forestry, USDA Forest Service Basic Ownership, USGS WBD and Water Data. No agency endorsement."))
        add("WVDNR • source data"){link("https://sites.google.com/wv.gov/dnrgis/gis-data")}
    }
    private fun refreshGauge(a:FieldSite,status:TextView){
        status.text="Checking USGS…"
        Thread{
            val reading=runCatching{
                val conn=URL("https://api.waterdata.usgs.gov/ogcapi/v0/collections/latest-continuous/items?monitoring_location_id=${a.url}&parameter_code=00065&limit=20&f=json").openConnection()
                conn.connectTimeout=8000;conn.readTimeout=10000
                val rows=JSONObject(conn.getInputStream().bufferedReader().use{it.readText()}).getJSONArray("features")
                val r=(0 until rows.length()).map{rows.getJSONObject(it).getJSONObject("properties")}.filter{
                    it.optString("monitoring_location_id")==a.url&&it.optString("parameter_code")=="00065"&&it.optString("unit_of_measure")=="ft"&&it.optDouble("value").isFinite()
                }.maxBy{it.getString("time")}
                val time=java.time.Instant.parse(r.getString("time"))
                "Stage ${r.getDouble("value")} ft • ${r.optString("approval_status")}\nObserved $time\nSnapshot only. Check timestamp."
            }.getOrNull()
            if(reading!=null)layers.edit().putString(a.url,reading).apply()
            runOnUiThread{if(!isDestroyed)status.text=reading?:"Refresh failed. "+layers.getString(a.url,"No saved reading")}
        }.start()
    }
    private fun photo(id:String)=File(noBackupFilesDir,"catch-$id.jpg")
    private fun journal(){
        results.addView(text("Local to this installation. Photos are resized copies. No cloud sync or automatic sharing. Deleting app data removes this journal."))
        results.add("Save map point   ·   "+origin.coords()){
            val name=EditText(this).apply{hint="Spot or catch name";setSingleLine()}
            val notes=EditText(this).apply{hint="Species, length, conditions, notes";minLines=2}
            AlertDialog.Builder(this).setTitle("Private fishing log").setView(box().apply{addView(name);addView(notes)})
                .setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                    val entry=JSONObject().put("name",name.text.toString().trim().ifEmpty{"Fishing spot"}).put("notes",notes.text.toString()).put("time",System.currentTimeMillis()).put("y",origin.lat).put("x",origin.lon)
                    log.edit().putString(UUID.randomUUID().toString(),entry.toString()).apply()
                    query.setText("");render()
                }.show()
        }
        val entries=log.all.mapNotNull{(id,v)->runCatching{id to JSONObject(v.toString())}.getOrNull()}.sortedByDescending{it.second.optLong("time")}
        for((id,e) in entries){
            val name=e.getString("name");val body=e.getString("notes");val pt=Mark(e.getDouble("y"),e.getDouble("x"))
            if(!(name+" "+body).contains(query.text.toString(),true))continue
            val stamp=java.text.DateFormat.getDateTimeInstance().format(Date(e.getLong("time")))
            results.add("$name   •   $stamp"){
                sheet(name){
                    addView(text(stamp+"\n"+pt.coords()+"\n"+body))
                    if(photo(id).exists())addView(ImageView(this@FieldGuide).apply{adjustViewBounds=true;setImageBitmap(BitmapFactory.decodeFile(photo(id).path))})
                    add("Center map"){map(pt,"")}
                    add("Add or replace photo"){
                        imageKey=id
                        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),301)}
                            .onFailure{note("Photo picker unavailable")}
                    }
                    add("Delete entry"){
                        AlertDialog.Builder(this@FieldGuide).setTitle("Delete this entry and its local photo?").setNegativeButton("Cancel",null)
                            .setPositiveButton("Delete"){_,_->log.edit().remove(id).apply();photo(id).delete();recreate()}.show()
                    }
                }
            }
        }
    }
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(request!=301||result!=RESULT_OK)return
        val uri=data?.data?:return
        val id=imageKey?:return
        imageKey=null
        Thread{
            val tmp=File(noBackupFilesDir,UUID.randomUUID().toString()+".tmp")
            val ok=runCatching{
                val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}
                require(opt.outWidth>0&&opt.outHeight>0)
                opt.inJustDecodeBounds=false
                while(max(opt.outWidth,opt.outHeight)/opt.inSampleSize.coerceAtLeast(1)>1500)opt.inSampleSize=opt.inSampleSize.coerceAtLeast(1)*2
                val bmp=requireNotNull(contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)})
                tmp.outputStream().use{check(bmp.compress(Bitmap.CompressFormat.JPEG,88,it))}
                bmp.recycle()
                check(log.contains(id)&&tmp.renameTo(photo(id)))
            }.isSuccess
            tmp.delete()
            runOnUiThread{if(!isDestroyed){note(if(ok)"Photo saved. Reopen the entry to view." else "Photo unavailable")}}
        }.start()
    }
}
