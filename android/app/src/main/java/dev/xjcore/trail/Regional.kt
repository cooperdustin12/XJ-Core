package dev.xjcore.trail

import android.app.*
import android.content.*
import android.graphics.*
import android.location.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.io.*
import java.util.zip.GZIPInputStream
import kotlin.math.*

class RegionalLine(val kind:String,val states:String,val title:String,val details:String,val turns:String,val flags:String,val lines:List<Shape>){
    val start get()=lines.first().xy.let{Mark(it[0]/1e6,it[1]/1e6)}
    val end get()=lines.last().xy.let{Mark(it[it.size-2]/1e6,it.last()/1e6)}
    val bounds get()=listOf(Mark(lines.minOf{it.minY}/1e6,lines.minOf{it.minX}/1e6),Mark(lines.maxOf{it.maxY}/1e6,lines.maxOf{it.maxX}/1e6))
    companion object{
        fun read(input:InputStream)=DataInputStream(GZIPInputStream(input,65536).buffered(65536)).use{d->
            fun str():String{val b=ByteArray(d.readInt());d.readFully(b);return String(b,Charsets.UTF_8)}
            List(d.readInt()){
                RegionalLine(str(),str(),str(),str(),str(),str(),List(d.readInt()){Shape(0,"",IntArray(2*d.readInt()){d.readInt()})})
            }.also{check(d.read()==-1)}
        }
    }
}

object Hiking{
    @Volatile private var cached:List<RegionalLine>?=null
    @Synchronized fun lines(ctx:Context):List<RegionalLine> = cached ?:
        RegionalLine.read(ctx.assets.open("hiking.gz")).also{cached=it}
    fun place(a:RegionalLine)=Place(a.title,"Hiking trail • "+a.details.substringBefore("\n")+" • Map reference only",a.start)
}

class Regional:Activity(),LocationListener{
    private val density get()=resources.displayMetrics.density
    private fun dp(i:Int)=(density*i).roundToInt()
    private val kinds=listOf("Routes","Roads","Trails","Hiking","Access","Reference")
    private val states=listOf("All","WV","OH","KY","VA","MD","PA")
    private var state="All"
    private var kind="Routes"
    private var vehicle="Any class"
    private var term=""
    private var limit=35
    private var all=listOf<RegionalLine>()
    private var selected:RegionalLine?=null
    private lateinit var rows:LinearLayout
    private lateinit var scroller:ScrollView
    private val viewport=Viewport()
    private var board:View?=null
    private var fix:RescueFix?=null
    private val gps by lazy{getSystemService(LocationManager::class.java)}
    private fun box(vertical:Boolean=true)=LinearLayout(this).apply{orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL}
    private fun label(value:String,color:Int=Style.muted,size:Int=14)=TextView(this).apply{
        text=value;setTextColor(color);textSize=size.toFloat();setPadding(dp(9),dp(7),dp(9),dp(7))
    }
    private fun key(value:String,on:Boolean=false,action:()->Unit)=label(value,if(on)Style.ink else Style.amber).apply{
        gravity=Gravity.CENTER;minHeight=dp(48);minWidth=dp(48);isFocusable=true
        background=Style.panel(density,if(on)Style.amber else Style.surface)
        setOnClickListener{action()}
    }
    private fun LinearLayout.flex(v:View)=addView(v,LinearLayout.LayoutParams(0,-2,1f))
    private fun root(title:String)=box().apply{
        setBackgroundColor(Style.ink)
        setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        addView(pageHeader(title,"Info"){sources()}.also{header->header.getChildAt(0).setOnClickListener{back()}})
    }
    private fun back(){if(selected!=null)list() else finish()}
    override fun onBackPressed(){back()}
    private var towns=emptyList<Place>()
    private var draft=mutableListOf<Place?>(null,null)
    private var savedFile:File?=null
    private var planning=false
    private var waitingGPS:Int?=null
    private fun saved(){
        val files=TripPlan.files(this)
        if(files.isEmpty()){toast("No saved custom trips yet");return}
        val view=box()
        val dialog=AlertDialog.Builder(this).setTitle("Offline trips").setView(ScrollView(this).apply{addView(view)}).setNegativeButton("Close",null).show()
        for(file in files){
            val row=box(false)
            val title=getSharedPreferences("tripNames",0).getString(file.name,null)?:file.name
            row.flex(key(title){
                dialog.dismiss()
                Thread{
                    val obj=runCatching{TripPlan.read(file)}
                    val line=runCatching{TripPlan.line(obj.getOrThrow())}.getOrNull()
                    runOnUiThread{if(!isDestroyed&&!isFinishing){
                        if(line==null)toast("Saved route unavailable") else{
                            savedFile=file;draft.clear();draft.addAll(TripPlan.stops(obj.getOrThrow()));show(line)
                        }
                    }}
                }.start()
            })
            row.addView(key("Delete"){
                AlertDialog.Builder(this).setTitle("Delete saved trip?").setMessage(title).setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
                    if(file.delete()){
                        getSharedPreferences("tripNames",0).edit().remove(file.name).apply()
                        view.removeView(row);if(view.childCount==0)dialog.dismiss()
                    }else toast("Unable to delete trip")
                }.show()
            })
            view.addView(row)
        }
    }
    private fun chooseStop(index:Int){
        val body=box()
        val input=EditText(this).apply{hint="Town, WV lake, ramp or coordinates";setSingleLine()}
        body.addView(input)
        val options=box(false);body.addView(options)
        val hits=ListView(this);body.addView(hits,-1,dp(228))
        val dialog=AlertDialog.Builder(this).setTitle("Choose point").setView(body).setNegativeButton("Back"){_,_->planner()}.show()
        fun accept(p:Place){dialog.dismiss();draft[index]=p;planner()}
        options.flex(key("GPS"){
            dialog.dismiss();waitingGPS=index
            if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0)requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION),99)
            else waitForFix()
        })
        options.flex(key("WV / saved"){
            dialog.dismiss()
            pickPlace({fix?.takeIf{it.fresh(SystemClock.elapsedRealtime())}?.p},"WV search or saved"){accept(it)}
        })
        if(selected!=null)options.flex(key("Map center"){accept(Place(viewport.center.coords(),"Regional map",viewport.center))})
        var generation=0
        input.addTextChangedListener(object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
            override fun afterTextChanged(s:android.text.Editable?){
                val term=s.toString().trim()
                val id=++generation
                fun display(found:List<Place>){
                    hits.adapter=ArrayAdapter(this@Regional,android.R.layout.simple_list_item_1,found.map{it.name+"\n"+it.detail})
                    hits.setOnItemClickListener{_,_,i,_->accept(found[i])}
                }
                val local=TripPlan.search(towns,term)
                display(local)
                if(term.length>=2&&locationQuery(term)==null)input.postDelayed({
                    if(id==generation&&dialog.isShowing)Directory.worker.execute{
                        val places=runCatching{Directory.search(applicationContext,term,null)}.getOrDefault(emptyList())
                        runOnUiThread{if(id==generation&&dialog.isShowing){
                            display((local.take(15)+places.filterNot{it.mapOnly()}+local).distinct())
                        }}
                    }
                },180)
            }
        })
    }
    private fun waitForFix(){
        val index=waitingGPS?:return
        val ready=fix?.takeIf{it.fresh(SystemClock.elapsedRealtime())&&it.accuracy<=30}
        if(ready!=null){waitingGPS=null;draft[index]=Place("GPS "+ready.p.coords(),ready.p.coords(),ready.p);planner();return}
        toast("Waiting up to 15 seconds for GPS");listen()
        window.decorView.postDelayed({
            if(waitingGPS==index&&!isDestroyed&&!isFinishing){
                waitingGPS=null;if(selected==null)stopGPS()
                toast("No precise fix. Choose a place or coordinates.");planner()
            }
        },15000)
    }
    private fun planner(){
        if(waitingGPS!=null){waitingGPS=null;if(selected==null)stopGPS()}
        if(planning){toast("Planning in progress");return}
        val body=box()
        val dialog=AlertDialog.Builder(this).setTitle("Custom road trip").setView(ScrollView(this).apply{addView(body)}).setNegativeButton("Close",null).show()
        draft.forEachIndexed{i,stop->
            val name=when(i){0->"From";draft.lastIndex->"To";else->"Via $i"}
            val row=box(false)
            row.flex(key("$name  ·  "+(stop?.name?:"Choose point")){dialog.dismiss();chooseStop(i)})
            if(i in 1 until draft.lastIndex)row.addView(key("Remove"){draft.removeAt(i);dialog.dismiss();planner()})
            body.addView(row)
        }
        val controls=box(false);body.addView(controls)
        if(draft.size<5)controls.flex(key("Add stop"){draft.add(draft.lastIndex,null);dialog.dismiss();planner()})
        controls.flex(key("Reverse"){draft.reverse();dialog.dismiss();planner()})
        controls.flex(key("Clear"){draft=mutableListOf(null,null);dialog.dismiss();planner()})
        if(draft.all{it!=null})body.addView(label(draft.filterNotNull().mapIndexed{i,p->"${i+1}  "+p.p.coords()}.joinToString("\n"),Style.amber))
        body.addView(label("Town points are Census references. Verify the destination. Planning sends these coordinates to router.project-osrm.org. Names stay on this device. Internet required once per calculation. Saved previews have no live rerouting.",Color.WHITE))
        body.addView(key("Send points & save route",true){
            val stops=draft.filterNotNull()
            if(stops.size!=draft.size||stops.zipWithNext().any{it.first.p.distance(it.second.p)<10}){
                toast("Choose distinct points for every stop");return@key
            }
            planning=true;dialog.dismiss();toast("Calculating road route…")
            Thread{
                val result=runCatching{
                    val obj=TripPlan.request(stops)
                    val line=TripPlan.line(obj)
                    val file=TripPlan.save(applicationContext,obj)
                    getSharedPreferences("tripNames",0).edit().putString(file.name,line.title+"\n"+line.details.substringBefore('\n')).apply()
                    file to line
                }
                runOnUiThread{
                    planning=false
                    if(!isDestroyed&&!isFinishing)result.onSuccess{(file,line)->savedFile=file;show(line)}
                        .onFailure{toast(if(it.message?.startsWith("A stop is over")==true)it.message!! else "Route unavailable. Check service and points. Saved trips are unchanged.")}
                }
            }.start()
        })
    }
    private fun sources(){
        val links=linkedMapOf("USFS • maps" to "https://www.fs.usda.gov/visit/maps","Monongahela • maps and guides" to "https://www.fs.usda.gov/r09/monongahela/maps-guides","WV • Hatfield-McCoy" to "https://trailsheaven.com/","MD • Wolf Den Run maps" to "https://dnr.maryland.gov/publiclands/Pages/western/WolfDenRun/Map.aspx","MD • park rules" to "https://dnr.maryland.gov/publiclands/Pages/western/WolfDenRun/ORV-and-Trail-Use.aspx","OpenStreetMap credits" to "https://www.openstreetmap.org/copyright")
        val b=box()
        b.addView(label("December 2026 snapshot • selected corridors, not full regional street coverage. OSRM driving routes © OpenStreetMap contributors, ODbL. Census primary roads and counties provide context.\n\nUSFS MVUM segments retain vehicle classes and dates where supplied. Check the current official map, permits, gates and closures. High clearance does not imply OHV access.\n\nAccess points from Hatfield-McCoy. Historical reference lines from Region II and Maryland ORV inventories do not establish access.",Color.WHITE))
        for((name,url) in links)b.addView(key(name){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{toast("Browser unavailable")}})
        AlertDialog.Builder(this).setTitle("Regional coverage").setView(ScrollView(this).apply{addView(b)}).setNegativeButton("Close",null).show()
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val prior=b?.getStringArrayList("draft")
        if(prior!=null)draft=prior.map{if(it.isBlank())null else Place.read(it)}.toMutableList()
        else{
            draft[0]=intent.getStringExtra("from")?.let{Place.read(it)}
            draft[1]=intent.getStringExtra("to")?.let{Place.read(it)}
        }
        state=b?.getString("state")?:"All";kind=b?.getString("kind")?:if(intent.hasExtra("hike"))"Hiking" else "Routes";term=b?.getString("term").orEmpty();vehicle=b?.getString("class")?:"Any class"
        if(b==null&&intent.hasExtra("accessName"))kind="Access"
        if(b==null&&intent.getBooleanExtra("wvRoads",false)){kind="Roads";state="WV"}
        setContentView(root("Regional").apply{addView(label("Opening offline maps…"))})
        Thread{
            runCatching{
                towns=TripPlan.towns(this)
                val saved=b?.getString("saved")?.let{name->TripPlan.files(this).find{it.name==name}}
                val custom=runCatching{saved?.let{TripPlan.line(TripPlan.read(it))}}.getOrNull()
                val data=RegionalLine.read(assets.open("ridge.gz"))+Hiking.lines(this)
                runOnUiThread{if(!isDestroyed&&!isFinishing){
                    all=data
                    savedFile=saved
                    val item=if(b==null&&kind=="Access")data.find{it.kind=="Access"&&it.title==intent.getStringExtra("accessName")} else if(b==null&&kind=="Hiking")data.find{it.kind=="Hiking"&&it.flags==intent.getStringExtra("hike")} else custom?:all.getOrNull(b?.getInt("index",-1)?:-1)
                    if(item==null){
                        list()
                        if(b==null&&intent.getBooleanExtra("plan",false))planner()
                    }else show(item)
                }}
            }.onFailure{runOnUiThread{if(!isDestroyed)toast("Regional data unavailable")}}
        }.start()
    }
    override fun onSaveInstanceState(b:Bundle){
        b.putStringArrayList("draft",ArrayList(draft.map{it?.save().orEmpty()}))
        b.putString("saved",savedFile?.name);b.putString("state",state);b.putString("kind",kind);b.putString("term",term);b.putString("class",vehicle);b.putInt("index",selected?.let{all.indexOf(it)}?:-1)
        super.onSaveInstanceState(b)
    }
    private fun list(){
        val old=if(selected!=null&&::scroller.isInitialized)scroller.scrollY else 0
        selected=null;savedFile=null;board=null;stopGPS()
        val root=root("Regional")
        fun tabs(values:List<String>,active:String,change:(String)->Unit){
            val bar=box(false)
            for(t in values)bar.addView(key(t,t==active){change(t);term="";limit=35;list()})
            root.addView(HorizontalScrollView(this).apply{addView(bar);post{smoothScrollTo((bar.getChildAt(values.indexOf(active)).left-width/3).coerceAtLeast(0),0)}})
        }
        tabs(kinds,kind){kind=it;vehicle="Any class";state="All"}
        if(kind!="Hiking")tabs(when(kind){"Access"->listOf("All","WV");"Reference"->listOf("All","WV","MD");"Trails"->listOf("All","OH","KY","VA","PA");"Roads"->states-"MD";else->states-"WV"},state){state=it}
        if(kind=="Routes"){
            val tools=box(false)
            tools.flex(key("Plan trip",true){planner()})
            tools.flex(key("Saved trips"){saved()})
            root.addView(tools)
        }
        val controls=box(false)
        controls.flex(EditText(this).apply{
            setSingleLine();hint=if(kind=="Routes")"City, highway or WV place" else "Name, county or ID";textSize=15f;setText(term)
            addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
                override fun afterTextChanged(s:android.text.Editable?){term=s.toString();limit=35;render()}
            })
        })
        if(kind=="Roads"||kind=="Trails")controls.addView(key(vehicle){
            val options=arrayOf("Any class","Passenger","High clearance","4WD >50 in","ATV","Motorcycle")
            AlertDialog.Builder(this).setTitle("USFS listed class").setItems(options){_,i->vehicle=options[i];limit=35;list()}.show()
        })
        root.addView(controls)
        rows=box();scroller=ScrollView(this).apply{addView(rows)}
        root.addView(scroller,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);render();scroller.post{scroller.scrollTo(0,old)}
    }
    private fun render(){
        rows.removeAllViews();scroller.scrollTo(0,0)
        val terms=if(kind=="Hiking")FieldSearch.tokens(term) else term.trim().split(" ").filter{it.isNotEmpty()}
        val hits=all.filter{a->a.kind==kind&&(state=="All"||state in a.states)&&(vehicle=="Any class"||vehicle in a.flags.split('|'))&&terms.all{
            (kind=="Hiking"&&"hiking trail".contains(it,true))||a.title.contains(it,true)||a.details.contains(it,true)||a.turns.contains(it,true)
        }}
        val help=when(kind){
            "Routes"->"Fixed WV trips • both directions • offline previews"
            "Hiking"->"WV • USFS hiking records in 11 counties • check closures"
            "Roads"->"USFS road segments • check seasonal limits"
            "Trails"->"USFS motorized trails • check width. For WV see Roads, Access and Reference. For MD see Reference."
            "Access"->"WV operator markers • verify entrance and permits"
            else->"Historical lines only • verify current trail maps and vehicle restrictions before travel"
        }
        if(kind=="Routes"&&term.trim().length>=2){
            val q=term.trim()
            val first=FieldSearch.search(this,q).firstOrNull()
            rows.addView(key(first?.let{it.name+" • "+it.detail+"\nShow WV search results"}?:"Search WV map for “$q”"){
                startActivity(Intent(this,Home::class.java).putExtra("findWV",q).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            })
        }
        rows.addView(label("${hits.size}   /   $help",Style.amber))
        for(a in hits.take(limit)){
            val card=box()
            card.background=Style.panel(density);card.isFocusable=true
            card.addView(label(a.states+"    "+a.title,Color.WHITE,16))
            card.addView(label(a.details.lines().take(2).joinToString(" • ")))
            card.setOnClickListener{show(a)}
            rows.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(5)})
        }
        if(hits.size>limit)rows.addView(key("Show more"){val y=scroller.scrollY;limit+=35;render();scroller.post{scroller.scrollTo(0,y)}})
    }
    private fun show(a:RegionalLine){
        selected=a
        val root=root(a.states+" • "+a.kind)
        root.addView(label(a.title,Color.WHITE,17))
        val canvas=RegionalMap(this,viewport,all,a){fix}
        board=canvas
        root.addView(canvas,LinearLayout.LayoutParams(-1,0,1f))
        val bar=box(false)
        bar.flex(key("Fit"){canvas.fit()})
        bar.flex(key("GPS"){
            val f=fix
            if(f!=null&&f.fresh(SystemClock.elapsedRealtime())){viewport.center=f.p;viewport.zoom=.12;canvas.invalidate()}
            else if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0)requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION),99)
            else{listen();toast("Waiting for a fresh GPS fix")}
        })
        if(a.kind!="Hiking")bar.flex(key("Plan"){planner()})
        if(a.kind!="Hiking")bar.flex(key("Pin"){
            val p=if(a.kind=="Access")a.start else viewport.center
            pinOptions(Place(if(a.kind=="Access")a.title else "Map center • "+a.title,p.coords(),p))
        })
        if(a.kind=="Routes")bar.flex(key("Steps"){
            val items=a.turns.lines().map{it.split('|',limit=3)}
            AlertDialog.Builder(this).setTitle("Route preview").setItems(items.map{it[2]}.toTypedArray()){_,i->
                viewport.center=Mark(items[i][0].toDouble(),items[i][1].toDouble());viewport.zoom=.55;canvas.invalidate()
            }.show()
        })
        if(a.kind=="Access")bar.flex(key("Drive"){
            val p=Place(a.title,"Operator marker • confirm road access",a.start)
            startActivity(Intent(this,Drive::class.java).putExtra("dest",p.save()))
        })
        root.addView(bar)
        root.addView(ScrollView(this).apply{addView(label(a.details+"\n"+when(a.kind){
            "Routes"->"Orange start • green end. Preview only, no automatic rerouting."
            "Hiking"->"Amber shows this trail. Gray shows nearby hikes. Endpoints may be clipped at the state line. No trailhead or driving access implied."
            "Access"->"Drive plans on the WV road network only."
            else->"Check access, vehicle limits and closures. Lines are not directions."
        },Style.amber))},-1,dp(96))
        setContentView(root);canvas.post{canvas.fit()};listen()
    }
    private fun listen(){if((selected!=null||waitingGPS!=null)&&checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0)runCatching{gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000,0f,this)}}
    private fun stopGPS(){runCatching{gps.removeUpdates(this)};fix=null}
    override fun onStart(){super.onStart();listen()}
    override fun onStop(){stopGPS();super.onStop()}
    override fun onRequestPermissionsResult(r:Int,p:Array<out String>,g:IntArray){super.onRequestPermissionsResult(r,p,g);if(r==99){if(waitingGPS!=null)waitForFix() else listen()}}
    override fun onLocationChanged(l:Location){fix=l.rescueFix();board?.invalidate();board?.postInvalidateDelayed(10001)
        if(waitingGPS!=null&&fix?.let{it.fresh(SystemClock.elapsedRealtime())&&it.accuracy<=30}==true){
            waitForFix();if(selected==null)stopGPS()
        }}
    override fun onProviderDisabled(s:String){fix=null;board?.invalidate()}
    override fun onProviderEnabled(s:String){}
    override fun onStatusChanged(s:String?,code:Int,b:Bundle?){}
}

private class RegionalMap(ctx:Context,val v:Viewport,all:List<RegionalLine>,val item:RegionalLine,val location:()->RescueFix?):View(ctx){
    private val d=resources.displayMetrics.density
    private val wv=WestVirginia(ctx.assets)
    override fun onDetachedFromWindow(){wv.close();super.onDetachedFromWindow()}
    private val contextLines=all.filter{it.kind=="County"||it.kind=="Highway"}.sortedBy{it.kind}
    private val nearby=all.filter{it.kind==item.kind&&it!==item&&it.kind!="Routes"}
    fun fit(){
        v.fit(item.bounds,width/d.toDouble(),height/d.toDouble())
        if(item.kind=="Access")v.zoom=.014
        invalidate()
    }
    private val pinch=ScaleGestureDetector(ctx,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(s:ScaleGestureDetector):Boolean{
            v.scaleAt((s.focusX-width/2)/d.toDouble(),(s.focusY-height/2)/d.toDouble(),s.scaleFactor.toDouble());invalidate();return true
        }
    })
    private val gesture=GestureDetector(ctx,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onScroll(a:MotionEvent?,b:MotionEvent,x:Float,y:Float):Boolean{
            if(!pinch.isInProgress){v.center=v.point(x/d.toDouble(),y/d.toDouble());invalidate()};return true
        }
        override fun onDoubleTap(e:MotionEvent):Boolean{v.scaleAt((e.x-width/2)/d.toDouble(),(e.y-height/2)/d.toDouble(),2.0);invalidate();return true}
    })
    override fun onTouchEvent(e:MotionEvent):Boolean{pinch.onTouchEvent(e);gesture.onTouchEvent(e);return true}
    override fun onDraw(c:Canvas){
        c.scale(d,d);c.drawColor(0xff101d26.toInt())
        val w=width/d;val h=height/d;val p=Paint(1);val path=android.graphics.Path()
        if(v.center.lat in 36.8..40.9 && v.center.lon in -83.0..-77.4)wv.draw(this,c,v.center,v.zoom,w/2,h/2,w,h)
        val sy=.111195*v.zoom;val sx=sy*cos(Math.toRadians(v.center.lat))
        fun x(i:Int)=(w/2+(i-v.center.lon*1e6)*sx).toFloat()
        fun y(i:Int)=(h/2-(i-v.center.lat*1e6)*sy).toFloat()
        val occupied=mutableListOf<RectF>()
        fun draw(a:RegionalLine,color:Int,stroke:Float){
            val county=a.kind=="County"
            p.color=color;p.strokeWidth=stroke
            for(l in a.lines){
                val left=x(l.minX);val right=x(l.maxX);val top=y(l.maxY);val bottom=y(l.minY)
                if(left>w||right<0||bottom<0||top>h)continue
                val z=l.xy
                if(z.size==2){p.style=Paint.Style.FILL;c.drawCircle(left,top,stroke,p);continue}
                path.rewind();path.moveTo(x(z[1]),y(z[0]))
                for(i in 2 until z.size step 2)path.lineTo(x(z[i+1]),y(z[i]))
                p.style=Paint.Style.STROKE;p.color=color;c.drawPath(path,p)
                if(county||a.kind=="Highway"){
                    val mid=(z.size/4)*2
                    val tx=if(county)(left+right)/2 else x(z[mid+1])
                    val ty=if(county)(bottom+top)/2 else y(z[mid])
                    val name=if(county)a.states+" • "+a.title else a.title
                    p.textSize=11f
                    val half=p.measureText(name)/2+3
                    val rect=RectF(tx-half,ty-12,tx+half,ty+5)
                    if(tx>half&&tx<w-half&&ty>18&&ty<h-24&&occupied.none{RectF.intersects(it,rect)}){
                        occupied.add(rect);p.style=Paint.Style.FILL;p.color=Style.muted;c.drawText(name,tx-half+3,ty,p)
                    }
                }
            }
        }
        for(a in contextLines)if(a.kind=="County")draw(a,0xff39515e.toInt(),.9f) else draw(a,0xff516b7d.toInt(),1.8f)
        for(a in nearby)draw(a,0xff637d85.toInt(),1.6f)
        draw(item,Style.amber,if(item.kind=="Access")6f else 3.5f)
        fun dot(pt:Mark,color:Int){
            val (dx,dy)=v.project(pt);p.style=Paint.Style.FILL
            p.color=Color.WHITE;c.drawCircle(w/2+dx.toFloat(),h/2+dy.toFloat(),6f,p)
            p.color=color;c.drawCircle(w/2+dx.toFloat(),h/2+dy.toFloat(),4.5f,p)
        }
        if(item.kind=="Routes"){dot(item.start,Style.amber);dot(item.end,0xff42cf87.toInt())}
        val gps=location()?.takeIf{it.fresh(SystemClock.elapsedRealtime())}
        gps?.let{dot(it.p,0xff008cff.toInt())}
        p.style=Paint.Style.STROKE;p.color=Color.WHITE;p.strokeWidth=1.3f;c.drawCircle(w/2,h/2,5f,p)
        p.style=Paint.Style.FILL;p.textSize=11f
        c.drawText("↑ N   "+v.center.coords()+"   "+(gps?.let{"GPS ±${it.accuracy.roundToInt()} m"}?:"No fix"),8f,15f,p)
        c.drawText("© OpenStreetMap contributors • ODbL  /  Census",8f,h-7,p)
    }
}
