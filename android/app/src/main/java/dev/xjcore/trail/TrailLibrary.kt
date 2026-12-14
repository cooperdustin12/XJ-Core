package dev.xjcore.trail

import android.app.*
import android.os.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.location.*
import android.view.*
import android.widget.*
import java.io.*
import java.util.Locale
import java.util.UUID
import kotlin.math.*
import org.xmlpull.v1.XmlPullParser

private fun parseGpx(input:InputStream):List<Mark>{
    val x=android.util.Xml.newPullParser()
    x.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false)
    x.setInput(input,null)
    var gap=false
    val list=ArrayList<Mark>()
    while(x.next()!=XmlPullParser.END_DOCUMENT){
        if(x.eventType!=XmlPullParser.START_TAG)continue
        when(x.name){
            "trkseg","trk","rte"->gap=list.isNotEmpty()
            "trkpt","rtept"->{
                require(list.size<100000)
                val p=Mark(x.getAttributeValue(null,"lat").toDouble(),x.getAttributeValue(null,"lon").toDouble(),gap)
                list.add(p);gap=false
            }
        }
    }
    require(list.size>=2)
    return list
}
private fun miles(m:Double)=String.format(Locale.US,"%.2f mi",m/1609.344)
private fun range(m:Double)=if(m>400)miles(m) else "${(m*3.28084).roundToInt()} ft"
private val colors=intArrayOf(0xffcafa68.toInt(),0xff60edd8.toInt(),0xffffa354.toInt(),0xffae9aff.toInt(),0xffff80ad.toInt(),0xff83befc.toInt())

class TrailLibrary:Activity(),LocationListener{
    private val dir by lazy{File(filesDir,"routes").apply{mkdirs()}}
    private val gps by lazy{getSystemService(LocationManager::class.java)}
    private val routes=linkedMapOf<File,Route>()
    private var selected:File?=null
    private var guide:Guide?=null
    private var reverse=false
    private var pos:Mark?=null
    private var loc:Location?=null
    private var cue=Cue("Choose a route")
    private val wv by lazy{WestVirginia(assets)}
    private var focusPoint:Mark?=null
    private var place=""
    private var places=listOf<Triple<String,Mark,String>>()
    private fun findPlace(){
        if(places.isEmpty()){toast("Loading place index…");return}
        val field=EditText(this).apply{hint="Town, Fuel, Peak, Camp Site…";setSingleLine()}
        val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(field)}
        val list=ListView(this)
        form.addView(list,-1,dp(270))
        val box=AlertDialog.Builder(this).setTitle("Find offline • WV").setView(form).setNegativeButton("Close",null).show()
        val anchor=pos?:routes[selected]?.points?.firstOrNull()?:wv.extent.center
        var results=emptyList<Triple<String,Mark,String>>()
        fun update(){
            val query=field.text.toString().trim()
            results=if(query.length<2)emptyList() else places.filter{it.first.contains(query,true)}.sortedBy{anchor.distance(it.second)}.take(60)
            val rows=results.map{it.first+"\n"+it.third+(if(pos!=null)"  •  "+range(anchor.distance(it.second)) else "")}
            list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,rows)
        }
        field.addTextChangedListener(object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun afterTextChanged(s:android.text.Editable?){update()}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
        })
        list.setOnItemClickListener{_,_,i,_->
            val item=results[i]
            resetView();near=true;factor=.25;focusPoint=item.second;place=item.first
            box.dismiss();showCue()
        }
    }
    override fun onDestroy(){wv.close();super.onDestroy()}
    private var atlas:Atlas?=null
    private val pack by lazy{File(filesDir,"offline.xjmap")}
    private var loading=false
    private var locating=false
    private var factor=1.0
    private var panX=0.0
    private var panY=0.0
    private var lastScale=1.0
    private lateinit var info:TextView
    private lateinit var locateButton:Button
    private fun resetView(){showAll=false;focusPoint=null;panX=0.0;panY=0.0;factor=1.0}
    private fun loadAtlas(uri:android.net.Uri?){
        if(loading)return
        loading=true
        info.text="Checking offline map…"
        Thread{
            val tmp=File.createTempFile("atlas-", ".tmp",filesDir)
            val result=runCatching{
                if(uri!=null){
                    requireNotNull(contentResolver.openInputStream(uri)).use{input->
                        tmp.outputStream().use{output->
                            val buf=ByteArray(32768)
                            var total=0
                            while(true){
                                val n=input.read(buf);if(n<0)break
                                total+=n;require(total<32000000)
                                output.write(buf,0,n)
                            }
                        }
                    }
                }
                val data=Atlas.read((if(uri==null)pack else tmp).inputStream())
                if(uri!=null)check(tmp.renameTo(pack))
                data
            }
            tmp.delete()
            runOnUiThread{
                loading=false
                if(!isDestroyed){
                    result.onSuccess{atlas=it;resetView()}.onFailure{toast("Unable to read map. Select an XJMAP file.")}
                    showCue()
                }
            }
        }.start()
    }
    private var showAll=false
    private var near=false
    private var overlays=true
    private lateinit var map:View
    private lateinit var title:TextView
    private lateinit var status:TextView
    private lateinit var storage:TextView
    private lateinit var follow:Button
    private lateinit var zoom:Button
    private lateinit var stack:LinearLayout
    private val density get()=resources.displayMetrics.density
    private fun dp(i:Int)=(density*i).roundToInt()
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun LinearLayout.label(s:String,size:Int=14,c:Int=Color.WHITE)=TextView(this@TrailLibrary).also{
        it.text=s;it.textSize=size.toFloat();it.setTextColor(c);it.setPadding(0,dp(6),0,dp(6));addView(it)
    }
    private fun LinearLayout.line()=LinearLayout(this@TrailLibrary).also{addView(it,LinearLayout.LayoutParams(-1,-2))}
    private fun LinearLayout.btn(s:String,run:()->Unit)=Button(this@TrailLibrary).also{
        it.text=s;it.isAllCaps=false;it.textSize=13f;it.setPadding(0,0,0,0);it.setTextColor(colors[1])
        it.setBackgroundColor(0xff1a292e.toInt())
        it.setOnClickListener{run()}
        addView(it,LinearLayout.LayoutParams(0,dp(48),1f).apply{setMargins(2,4,2,4)})
    }
    private val tick=object:Runnable{
        override fun run(){showCue();map.postDelayed(this,1000)}
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(6),dp(12),dp(24))}
        val sc=ScrollView(this).apply{
            setBackgroundColor(0xff0b1216.toInt());addView(root)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        setContentView(sc)
        root.line().apply{
            btn("‹ Back"){finish()}
            btn("Import GPX"){
                runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),8)}.onFailure{toast("No file picker")}
            }
            btn("Save trip"){chooseTrip()}
        }
        title=root.label("TRAILS",20,colors[0])
        status=root.label("",16)
        root.line().apply{
            btn("Load map"){
                if(!loading)runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),12)}.onFailure{toast("No picker")}
            }
            locateButton=btn("Live GPS"){
                if(guide!=null || locating){resetView();near=true;showCue()}
                else{
                    locating=true
                    if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
                        requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION),6)
                    else beginLive()
                }
            }
            btn("−"){factor=max(.125,factor/2);map.invalidate()}
            btn("+"){factor=min(512.0,factor*2);map.invalidate()}
        }
        root.line().apply{
            btn("Find place"){findPlace()}
            btn("All WV"){resetView();near=false;showAll=true;showCue()}
            btn("Map info"){
                val source=assets.open("wv/source.txt").bufferedReader().use{it.readText()}
                AlertDialog.Builder(this@TrailLibrary).setTitle("West Virginia • offline").setMessage(source+"\nGold roads • dashed paths • blue water • green woods. Paths can be private or foot only. No routing or live access information.").setPositiveButton("OK",null).show()
            }
        }
        Thread{
            val data=assets.open("wv/places.tsv").bufferedReader().useLines{lines->lines.map{line->
                val v=line.split('\t')
                val p=Mark(v[1].toDouble()/1e6,v[2].toDouble()/1e6)
                Triple(v[0],p,String.format(Locale.US,"%.4f, %.4f",p.lat,p.lon))
            }.toList()}
            runOnUiThread{places=data}
        }.start()
        map=object:View(this){
            var prevX=0f;var prevY=0f
            override fun onTouchEvent(e:MotionEvent):Boolean{
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{parent.requestDisallowInterceptTouchEvent(true);prevX=e.x;prevY=e.y}
                    MotionEvent.ACTION_MOVE->{
                        panX-=(e.x-prevX)/density/lastScale
                        panY+=(e.y-prevY)/density/lastScale
                        prevX=e.x;prevY=e.y;invalidate()
                    }
                    else->parent.requestDisallowInterceptTouchEvent(false)
                }
                return true
            }
            override fun onDraw(c:Canvas){drawTrace(c,width/density,height/density)}
        }
        root.addView(map,-1,dp(if(resources.configuration.screenWidthDp>=650)205 else 282))
        info=root.label("",12,colors[1])
        info.setOnClickListener{
            if(!loading && pack.exists())AlertDialog.Builder(this).setMessage("Remove the offline basemap? Trails are kept.")
                .setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->if(pack.delete()){atlas=null;showCue()}}.show()
        }
        root.line().apply{
            follow=btn("Follow"){if(guide!=null)stopGuide() else startGuide()}
            btn("Reverse"){if(selected!=null){stopGuide();reverse=!reverse;refresh()}}
            zoom=btn("Close up"){near=!near;resetView();showCue()}
            btn("Layers"){overlays=!overlays;refresh()}
        }
        root.label("North up • arrows show straight bearings only. No road routing or terrain checks. Verify junctions and access. GPS guidance runs with Trails open.",13,0xffffcb83.toInt())
        storage=root.label("",14,colors[1])
        stack=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(stack)
        dir.listFiles()?.filter{it.extension=="xjr"}?.sortedByDescending{it.lastModified()}?.forEach{f->
            runCatching{routes[f]=Route.read(f.inputStream())}.onFailure{toast("Unreadable route • ${f.name}")}
        }
        val pref=getSharedPreferences("trails",0)
        selected=routes.keys.firstOrNull{it.name==pref.getString("selected","")}?:routes.keys.firstOrNull()
        reverse=b?.getBoolean("reverse")?:false
        if(b?.getBoolean("follow")==true)selected?.let{
            guide=Guide(path()).apply{index=b.getInt("index");fraction=b.getDouble("frac");blocked=b.getBoolean("gap");done=b.getBoolean("done")}
            near=b.getBoolean("near")
        }
        locating=b?.getBoolean("locating")?:false
        refresh()
        if(pack.exists())loadAtlas(null)
    }
    override fun onSaveInstanceState(b:Bundle){
        super.onSaveInstanceState(b)
        b.putBoolean("locating",locating)
        b.putBoolean("reverse",reverse);b.putBoolean("near",near)
        guide?.let{b.putBoolean("follow",true);b.putInt("index",it.index);b.putDouble("frac",it.fraction);b.putBoolean("gap",it.blocked);b.putBoolean("done",it.done)}
    }
    private fun path():List<Mark>{
        val p=routes[selected]?.points.orEmpty()
        return if(reverse)p.backwards() else p
    }
    private fun refresh(){
        val current=routes[selected]
        getSharedPreferences("trails",0).edit().putString("selected",selected?.name).apply()
        title.text=if(current==null)"XJ   /   TRAILS" else current.name+if(reverse)"   •   REVERSE" else "   •   FORWARD"
        follow.isEnabled=current!=null
        follow.text=if(guide==null)"Follow" else "End guide"
        val size=android.text.format.Formatter.formatShortFileSize(this,routes.keys.sumOf{it.length()})
        storage.text="SAVED   /   ${routes.size}     •     $size     •     "+if(overlays)"All layers" else "Selected only"
        stack.removeAllViews()
        if(current==null)stack.label("Import a GPX track, or record a trail in the HUD, stop and tap Save trip.")
        for((file,r) in routes){
            val active=file==selected
            stack.label((if(active)"◆  " else "●  ")+r.name+"    "+miles(r.length),16,r.color)
            stack.line().apply{
                btn(if(active)"Selected" else "Select"){if(!active){stopGuide();selected=file;reverse=false;refresh()}}
                btn("Edit"){edit(file,r.points)}
                btn("Delete"){
                    AlertDialog.Builder(this@TrailLibrary).setMessage("Delete ${r.name} from Trails? Original recordings and exports stay on disk.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
                            if(file.delete()){
                                routes.remove(file)
                                if(active){stopGuide();selected=routes.keys.firstOrNull();reverse=false}
                                refresh()
                            }else toast("Delete failed")
                        }.show()
                }
            }
        }
        showCue()
    }
    private fun edit(file:File?,points:List<Mark>){
        val old=routes[file]
        val field=EditText(this).apply{hint="Weekend loop";setSingleLine();setText(old?.name?:"");filters=arrayOf(android.text.InputFilter.LengthFilter(60))}
        val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(field)}
        val picker=Spinner(this)
        picker.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Lime","Mint","Amber","Violet","Rose","Blue"))
        picker.setSelection(if(old==null)routes.size%colors.size else colors.indexOf(old.color).coerceAtLeast(0))
        form.addView(picker)
        val dialog=AlertDialog.Builder(this).setTitle("Name & trail color").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null).show()
        dialog.getButton(-1).setOnClickListener{
            val name=field.text.toString().trim()
            if(name.isEmpty() || routes.any{it.key!=file && it.value.name.equals(name,true)}){field.error="Choose a unique name";return@setOnClickListener}
            val target=file?:File(dir,"${UUID.randomUUID()}.xjr")
            val temp=File(dir,"pending.tmp")
            runCatching{
                val route=Route(name,colors[picker.selectedItemPosition],points)
                route.write(temp.outputStream());check(temp.renameTo(target))
                routes[target]=route
                if(target!=selected){stopGuide();selected=target;reverse=false}
                dialog.dismiss();refresh()
            }.onFailure{temp.delete();toast("Could not save route")}
        }
    }
    private fun chooseTrip(){
        val files=filesDir.listFiles()?.filter{it.name.startsWith("ride-") && it.extension=="csv" && it.length()>0 && !(Session.active && it==Session.selected)}?.sortedByDescending{it.lastModified()}.orEmpty()
        if(files.isEmpty()){toast("Stop a recorded GPS trip first, or import GPX");return}
        AlertDialog.Builder(this).setTitle("Save GPS path from trip").setItems(files.map{android.text.format.DateFormat.format("MMM d yyyy • HH:mm:ss",it.lastModified()).toString()}.toTypedArray()){_,i->
            load{
                var last=0L
                files[i].useLines{lines->lines.mapNotNull(::parseFix).take(100001).map{f->
                    Mark(f.lat,f.lon,last!=0L && f.t-last>15000).also{last=f.t}
                }.toList()}
            }
        }.show()
    }
    private fun load(reader:()->List<Mark>){
        Thread{
            val points=runCatching{reader()}.getOrNull()
            runOnUiThread{
                if(!isDestroyed && !isFinishing){
                    if(points==null || points.size !in 2..100000)toast("Choose a GPX with 2–100,000 track or route points")
                    else edit(null,points)
                }
            }
        }.start()
    }
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        val uri=data?.data?:return
        if(request==12)loadAtlas(uri)
        if(request==8 && result==RESULT_OK)load{requireNotNull(contentResolver.openInputStream(uri)).use{parseGpx(it)}}
    }
    private fun beginLive(){
        if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){locating=false;toast("Enable phone location");return}
        resetView();near=true;listen();showCue()
    }
    private fun startGuide(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION),5);return
        }
        if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){toast("Enable phone location");return}
        resetView();locating=false;pos=null;loc=null;guide=Guide(path());cue=Cue("Waiting for GPS");listen();refresh()
    }
    override fun onRequestPermissionsResult(code:Int,p:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,p,results)
        if(code==6){
            locating=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
            if(locating)beginLive() else toast("Precise location required")
            return
        }
        if(code==5 && selected!=null && checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGuide()
        else toast("Precise location is needed to follow a trail")
    }
    private fun stopGuide(){
        resetView();locating=false;guide=null;pos=null;loc=null;near=false
        runCatching{gps.removeUpdates(this)}
        if(::follow.isInitialized)follow.text="Follow"
    }
    private fun listen(){
        if(guide!=null || locating)runCatching{gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)}.onFailure{stopGuide();toast("GPS unavailable")}
    }
    override fun onStart(){super.onStart();listen();tick.run()}
    override fun onStop(){
        map.removeCallbacks(tick)
        runCatching{gps.removeUpdates(this)}
        loc=null;pos=null
        super.onStop()
    }
    private fun good(l:Location?)=l!=null && l.hasAccuracy() && l.accuracy in 0.01f..15f && SystemClock.elapsedRealtimeNanos()-l.elapsedRealtimeNanos in 0L..6000000000L
    override fun onLocationChanged(l:Location){
        if(guide==null && locating){
            loc=l
            if(good(l))pos=Mark(l.latitude,l.longitude)
            showCue();return
        }
        val g=guide?:return
        loc=l
        if(good(l)){
            val p=Mark(l.latitude,l.longitude);pos=p
            val before=g.index
            cue=g.step(p)
            if(before==0 && g.index>0)near=true
        }
        showCue()
    }
    override fun onProviderDisabled(provider:String){loc=null;showCue()}
    override fun onProviderEnabled(provider:String){}
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    private fun showCue(){
        val target=cue.target
        val p=pos
        zoom.text=if(near)"Overview" else "Close up"
        locateButton.text=if(guide!=null || locating)"Recenter" else "Live GPS"
        val outside=p!=null && good(loc) && !wv.extent.covers(p) && atlas?.covers(p)!=true
        if(!loading)info.text=if(atlas==null)(if(outside)"Outside WV extent • " else "WV offline • ")+"© OpenStreetMap contributors • ODbL" else
            (if(outside)"Outside map • " else "")+"© OpenStreetMap contributors • ODbL • "+android.text.format.Formatter.formatShortFileSize(this,pack.length())+" • Tap to remove"
        status.text=when{
            focusPoint!=null->"Viewing • $place"
            locating->if(good(loc))"Live position • north up" else "Waiting for fresh GPS within 15 m"
            selected==null->"Drag to pan • Live GPS to center"
            selected==null->"Build your offline collection"
            guide==null->"Start  ○     Finish  ■     •     North up"
            !good(loc)||p==null->"Waiting for fresh GPS within 15 m"
            target==null->cue.label
            else->"${cue.label}   ${range(p.distance(target))}   ${p.heading(target).roundToInt()%360}° N   ${cue.turn}"
        }
        map.invalidate()
    }
    private fun drawTrace(c:Canvas,w:Float,h:Float){
        c.scale(density,density);c.drawColor(0xff102126.toInt())
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xff21353a.toInt();strokeWidth=1f}
        for(x in 0..w.toInt() step 28)c.drawLine(x.toFloat(),0f,x.toFloat(),h,pen)
        for(y in 0..h.toInt() step 28)c.drawLine(0f,y.toFloat(),w,y.toFloat(),pen)
        val r=routes[selected]
        val live=pos?.takeIf{good(loc)}
        val start=if(showAll)wv.extent.center else if(r==null)atlas?.center?:wv.extent.center else if(reverse)r.points.last() else r.points.first()
        val end=if(r==null)start else if(reverse)r.points.first() else r.points.last()
        val origin=focusPoint?:if(near)live?:start else start
        var left=0.0;var right=0.0;var top=0.0;var bottom=0.0
        fun include(p:Mark){
            val x=origin.east(p);val y=origin.north(p)
            left=min(left,x);right=max(right,x);bottom=min(bottom,y);top=max(top,y)
        }
        if(!near){
            if(showAll)wv.extent.let{include(it.sw);include(it.ne)} else if(r!=null)r.points.forEach(::include) else (atlas?:wv.extent).let{include(it.sw);include(it.ne)}
            live?.let(::include)
        }
        left+=panX;right+=panX;bottom+=panY;top+=panY
        val s=factor*(if(near)min(w,h)/350.0 else min((w-62)/max(60.0,right-left),(h-60)/max(60.0,top-bottom)))
        lastScale=s
        fun x(p:Mark)=(w/2+(origin.east(p)-(right+left)/2)*s).toFloat()
        fun y(p:Mark)=(h/2-(origin.north(p)-(top+bottom)/2)*s).toFloat()
        val notice=wv.draw(map,c,origin,s,x(origin),y(origin),w,h)
        if(!showAll && focusPoint==null)atlas?.draw(c,origin,s,x(origin),y(origin),w,h)
        if(notice.isNotEmpty() && atlas==null){
            pen.textSize=13f;pen.color=Color.WHITE;c.drawText(notice,42f,21f,pen)
        }
        focusPoint?.let{
            pen.color=0xffffa354.toInt();pen.style=Paint.Style.STROKE;pen.strokeWidth=3f
            c.drawCircle(x(it),y(it),9f,pen)
        }
        fun trace(route:Route,active:Boolean){
            val path=Path()
            route.points.forEachIndexed{i,p->if(i==0||p.gap)path.moveTo(x(p),y(p)) else path.lineTo(x(p),y(p))}
            pen.style=Paint.Style.STROKE;pen.strokeJoin=Paint.Join.ROUND
            if(active){pen.color=0xff081316.toInt();pen.strokeWidth=8f;c.drawPath(path,pen)}
            pen.color=route.color;pen.strokeWidth=if(active)4f else 2f;pen.alpha=if(active)255 else 145
            c.drawPath(path,pen)
        }
        if(overlays)routes.values.filter{it!==r}.forEach{trace(it,false)}
        if(r!=null){
        trace(r,true)
        pen.color=r.color;pen.strokeWidth=2f
        val head=if(reverse)r.points.last() else r.points.first()
        c.drawCircle(x(head),y(head),10f,pen)
        pen.style=Paint.Style.FILL
        c.drawRect(x(end)-5,y(end)-5,x(end)+5,y(end)+5,pen)
        }
        pen.style=Paint.Style.FILL
        pen.color=Color.WHITE;pen.textSize=13f;c.drawText("↑ N",12f,20f,pen)
        val meters=10.0.pow(floor(log10(100/s)))
        c.drawRect(12f,h-12,12+(meters*s).toFloat(),h-10,pen)
        c.drawText(if(meters<1)"<1 m" else "${meters.toInt()} m",12f,h-17,pen)
        live?.let{p->
            c.drawCircle(x(p),y(p),8f,pen)
            pen.color=0xff0986ab.toInt();c.drawCircle(x(p),y(p),5f,pen)
            if(guide!=null)cue.target?.let{q->
                c.save();c.translate(w-35,35f)
                pen.color=0xff061219.toInt();c.drawCircle(0f,0f,28f,pen)
                c.rotate(p.heading(q).toFloat());pen.color=colors[0]
                c.drawPath(Path().apply{moveTo(0f,-21f);lineTo(13f,15f);lineTo(0f,8f);lineTo(-13f,15f);close()},pen)
                c.restore()
            }
        }
    }
}
