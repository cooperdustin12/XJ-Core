package dev.xjcore.trail
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.location.*
import android.os.*
import android.view.*
import android.widget.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

private fun distanceLabel(d:Double)=if(d<160) "${(d*3.28084).roundToInt()} ft" else String.format(Locale.US,"%.1f mi",d/1609.344)
private val lime=Style.amber
private val mint=Style.amber

class Drive:Activity(),LocationListener{
    private val d get()=resources.displayMetrics.density
    private val gps by lazy{getSystemService(LocationManager::class.java)}
    private val prefs by lazy{getSharedPreferences("roadPins",0)}
    private val wv by lazy{WestVirginia(assets)}
    private val worker=Executors.newSingleThreadExecutor()
    private var graph:Roads?=null
    private var origin:Place?=null
    private var dest:Place?=null
    private var trip:RoadTrip?=null
    private var fix:Location?=null
    private var center=Mark(38.65,-80.55)
    private var scale=.0008
    private var tracking=false
    private var guiding=false
    private var progress=0.0
    private var misses=0
    private var pending=false
    private var rerouteAt=0L
    private var token=0
    private lateinit var board:View
    private lateinit var summary:TextView
    private lateinit var note:TextView
    private lateinit var from:Button
    private lateinit var share:Button
    private lateinit var save:Button
    private lateinit var route:Button
    private lateinit var go:Button
    private lateinit var steps:Button
    private val now get()=SystemClock.elapsedRealtime()
    private var autoScale=true
    private fun live()=driveFix(fix,now)
    private fun pauseGuidance(){
        misses=0
        if(guiding && !pending){
            summary.text="GPS unavailable • guidance paused"
            note.text="Waiting for a fresh fix within 25 m"
        }
    }
    private fun notifyUser(msg:String){Toast.makeText(this,msg,Toast.LENGTH_LONG).show()}
    private fun LinearLayout.bar()=LinearLayout(this@Drive).also{addView(it,-1,(48*d).toInt())}
    private fun LinearLayout.button(s:String,weight:Float=1f,action:()->Unit)=Button(this@Drive).also{
        it.text=s;it.isAllCaps=false;it.textSize=13f;it.setTextColor(mint);it.background=Style.panel(d)
        it.setPadding(0,0,0,0);it.setOnClickListener{action()}
        addView(it,LinearLayout.LayoutParams(0,-1,weight).apply{setMargins(2,2,2,2)})
    }
    private fun LinearLayout.label(size:Int,color:Int)=TextView(this@Drive).also{
        it.textSize=size.toFloat();it.setTextColor(color);it.setPadding(16,6,16,6);it.maxLines=2
        addView(it)
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setBackgroundColor(Style.ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        root.addView(pageHeader("Drive","Regional"){startActivity(Intent(this,Regional::class.java).putExtra("plan",true).putExtra("to",dest?.save()).putExtra("from",origin?.save()))})
        root.bar().apply{
            button("SOS"){rescue()}.setTextColor(0xffff8c82.toInt())
            button("Search",1.4f){pickPlace({live()},"Destination",origin){select(it)}}
            button("GPS"){tracking=true;autoScale=true;scale=.65;live()?.let{center=it}?:requestGPS();board.invalidate()}
            share=button("Share"){dest?.let{pinOptions(it)}}
            save=button("Save"){dest?.let{p->
                val key=p.save()
                if(prefs.contains(key))prefs.edit().remove(key).apply() else prefs.edit().putString(key,key).apply()
                refresh()
            }}
        }
        summary=root.label(17,lime)
        note=root.label(13,Color.WHITE)
        val pinch=ScaleGestureDetector(this,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
            override fun onScale(s:ScaleGestureDetector):Boolean{
                autoScale=false
                scale=(scale*s.scaleFactor).coerceIn(.0004,5.0);board.invalidate();return true
            }
        })
        val gestures=GestureDetector(this,object:GestureDetector.SimpleOnGestureListener(){
            override fun onDown(e:MotionEvent)=true
            override fun onScroll(a:MotionEvent?,b:MotionEvent,dx:Float,dy:Float):Boolean{
                if(!pinch.isInProgress){
                    tracking=false
                    center=at(board.width/2f+dx,board.height/2f+dy)
                    board.invalidate()
                }
                return true
            }
            override fun onLongPress(e:MotionEvent){
                val p=at(e.x,e.y)
                val field=EditText(this@Drive).apply{hint="Name this pin";setSingleLine()}
                AlertDialog.Builder(this@Drive).setTitle("Dropped pin").setView(field).setPositiveButton("Destination"){_,_->select(Place(field.text.toString().ifBlank{"Dropped pin"},"Custom pin",p))}
                    .setNeutralButton("Share"){_,_->pinOptions(Place(field.text.toString().ifBlank{"Dropped pin"},"Custom pin",p))}
                    .setNegativeButton("Set start"){_,_->setStart(Place("Pinned start","Custom pin",p))}.show()
            }
        })
        board=object:View(this){
            override fun onTouchEvent(e:MotionEvent):Boolean{pinch.onTouchEvent(e);gestures.onTouchEvent(e);return true}
            override fun onDraw(c:Canvas){drawMap(c,width/d,height/d)}
        }
        root.addView(board,LinearLayout.LayoutParams(-1,0,1f))
        root.bar().apply{
            from=button("Start"){AlertDialog.Builder(this@Drive).setTitle("Start from").setItems(arrayOf("My GPS position","Search or saved place")){_,i->
                if(i==0){setStart(null);requestGPS()}else pickPlace({live()},"Choose start"){setStart(it)}
            }.show()}
            route=button("Plan"){if(trip!=null)fit() else plan(false)}
            steps=button("Steps"){directions()}
            go=button("Guide"){if(guiding)cancel() else {
                AlertDialog.Builder(this@Drive).setTitle("Experimental road guidance").setMessage("Starts from GPS. Verify access, signs and turns independently. No live closures or emergency dispatch. Keep this screen open.").setPositiveButton("Start"){_,_->origin=null;plan(true)}.setNegativeButton("Cancel",null).show()
            }}
            go.setTextColor(0xff142126.toInt());go.background=Style.panel(d,lime)
        }
        setContentView(root)
        summary.text="WV   /   Offline roads"
        note.text="Search or hold the map to drop a pin. Experimental routes • verify roads."
        state?.getString("start")?.let{origin=Place.read(it)}
        (state?.getString("dest")?:intent.getStringExtra("dest"))?.let{select(Place.read(it))}
        refresh()
    }
    private fun at(x:Float,y:Float)=Mark((center.lat-(y-board.height/2f)/d/scale/111195).coerceIn(36.5,41.2),
        (center.lon+(x-board.width/2f)/d/scale/111195/cos(Math.toRadians(center.lat))).coerceIn(-83.5,-77.0))
    private fun cancel(){
        token++;pending=false;guiding=false;tracking=false;trip=null;progress=0.0;misses=0
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        summary.text=dest?.name?:"WV   /   Offline roads"
        note.text=dest?.detail?:"Search for a destination"
        refresh()
    }
    private fun select(p:Place){dest=p;cancel();center=p.p;scale=.48;refresh()}
    private fun setStart(p:Place?){origin=p;cancel();note.text="From ${p?.name?:"GPS"} • select Plan"}
    private fun refresh(){
        from.text=if(origin==null)"From GPS" else "From pin"
        share.isEnabled=dest!=null
        save.isEnabled=dest!=null;save.text=if(dest?.let{prefs.contains(it.save())}==true)"Unsave" else "Save"
        route.text=if(pending)"Working…" else if(trip==null)"Plan" else "Overview"
        route.isEnabled=dest!=null&&!pending
        steps.isEnabled=trip!=null;go.isEnabled=dest!=null&&(!pending||guiding)
        go.text=if(guiding)"End" else "Guide"
        for(v in listOf(save,route,go,steps))v.alpha=if(v.isEnabled)1f else .5f
        board.invalidate()
    }
    private fun plan(nav:Boolean){
        val target=dest?:return
        val start=if(nav)live() else origin?.p?:live()
        if(start==null){requestGPS();note.text="Waiting for GPS • retry or choose a start";return}
        val id=++token
        trip=null;guiding=nav;pending=true;misses=0;progress=0.0
        note.text="Calculating offline • ${target.name}";refresh()
        worker.execute{
            val result=runCatching{
                val engine=graph?:Roads(assets.open("wv/car.gz")).also{graph=it}
                engine.plan(start,target.p)
            }
            runOnUiThread{
                if(id==token && !isDestroyed){
                    pending=false
                    result.onSuccess{t->
                        trip=t
                        val gap=t.path.last().distance(target.p)
                        note.text="${distanceLabel(t.meters.last())} • road ends ${distanceLabel(gap)} from pin • verify access"
                        if(nav){
                            tracking=true;autoScale=true;scale=.85;center=live()?:start;rerouteAt=now+15000
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            if(live()==null)pauseGuidance() else summary.text=t.steps.first().label
                        }else fit()
                    }.onFailure{ex->cancel();note.text=ex.message?:"Unable to plan"}
                    refresh()
                }
            }
        }
    }
    private fun fit(){
        val t=trip?:return
        val p=t.path
        val lo=Mark(p.minOf{it.lat},p.minOf{it.lon});val hi=Mark(p.maxOf{it.lat},p.maxOf{it.lon})
        tracking=false;center=lo.mix(hi,.5)
        scale=min((board.width/d-55)/max(50.0,lo.east(hi)),(board.height/d-55)/max(50.0,lo.north(hi))).coerceIn(.00018,3.0)
        refresh()
    }
    private fun directions(){
        val t=trip?:return
        val labels=t.steps.map{distanceLabel(t.meters[it.index])+"   "+it.label}.toTypedArray()
        AlertDialog.Builder(this).setTitle("From start • ${distanceLabel(t.meters.last())}").setItems(labels){_,i->
            center=t.path[t.steps[i].index];tracking=false;scale=.8;refresh()
        }.setNegativeButton("Close",null).show()
    }
    private fun requestGPS(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION),32)
        }else listen()
    }
    private fun listen(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)
            runCatching{
                if(!gps.isProviderEnabled(LocationManager.GPS_PROVIDER))notifyUser("Enable location for GPS")
                gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)
            }.onFailure{notifyUser("GPS unavailable")}
    }
    override fun onRequestPermissionsResult(code:Int,p:Array<out String>,result:IntArray){
        super.onRequestPermissionsResult(code,p,result);listen()
    }
    override fun onLocationChanged(l:Location){
        val previous=fix
        if(previous!=null && l.elapsedRealtimeNanos<=previous.elapsedRealtimeNanos)return
        if(l.elapsedRealtimeNanos/1000000>now)return
        if(live()==null)misses=0
        fix=Location(l)
        val p=live()?:run{pauseGuidance();board.invalidate();return}
        RescueCache.offer(this,l)
        if(tracking)center=p
        board.invalidate()
        if(!guiding)return
        val t=trip?:return
        val (away,at)=t.match(p,progress)
        if(away>45){
            summary.text="Off route • check map";note.text="";misses++
            if(misses>=3 && now>rerouteAt)plan(true)
            return
        }
        misses=0;progress=at
        val next=t.steps.firstOrNull{t.meters[it.index]>at+4}?:t.steps.last()
        if(tracking && autoScale){
            val target=followScale(if(l.hasSpeed())l.speed else 0f,t.meters[next.index]-at)
            scale+=(target-scale).coerceIn(-.12,.12)
        }
        val left=t.meters.last()-at
        if(left<16 && p.distance(t.path.last())<25){
            guiding=false
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            summary.text="Mapped route ends here"
            note.text="${distanceLabel(p.distance(t.destination))} direct to pin • verify entrance"
            refresh()
        }else{
            summary.text=distanceLabel(max(0.0,t.meters[next.index]-at))+"  "+next.label
            val i=next.index
            val lanes=if(i>0 && i<t.path.lastIndex && away<15 && l.hasAccuracy() && l.accuracy<=15 &&
                t.meters[i]-at in 5.0..150.0 && getSharedPreferences("outdoorLayers",0).getBoolean("lanes",true))
                wv.laneLabel(t.path[i-1],t.path[i]) else null
            note.text=if(lanes==null)"${distanceLabel(left)} left • ${dest?.name} • experimental"
                else "Mapped lanes  $lanes  ·  check signs"
        }
    }
    override fun onProviderDisabled(s:String){fix=null;pauseGuidance();board.invalidate()}
    override fun onProviderEnabled(s:String){}
    override fun onStatusChanged(s:String?,code:Int,b:Bundle?){}
    private val tick=object:Runnable{
        override fun run(){
            if(live()==null)pauseGuidance()
            board.invalidate();board.postDelayed(this,1000)
        }
    }
    override fun onStart(){super.onStart();listen();tick.run()}
    override fun onStop(){board.removeCallbacks(tick);runCatching{gps.removeUpdates(this)};fix=null;super.onStop()}
    override fun onDestroy(){token++;wv.close();worker.shutdownNow();super.onDestroy()}
    override fun onSaveInstanceState(b:Bundle){b.putString("dest",dest?.save());b.putString("start",origin?.save());super.onSaveInstanceState(b)}
    private fun drawMap(c:Canvas,w:Float,h:Float){
        c.scale(d,d);c.drawColor(0xff101c24.toInt())
        val info=wv.draw(board,c,center,scale,w/2,h/2,w,h)
        fun x(p:Mark)=(w/2+center.east(p)*scale).toFloat()
        fun y(p:Mark)=(h/2-center.north(p)*scale).toFloat()
        val pen=Paint(1)
        trip?.let{t->
            val path=Path()
            t.path.forEachIndexed{i,p->if(i==0)path.moveTo(x(p),y(p)) else path.lineTo(x(p),y(p))}
            pen.style=Paint.Style.STROKE;pen.strokeJoin=Paint.Join.ROUND
            pen.strokeWidth=9f;pen.color=0xff112231.toInt();c.drawPath(path,pen)
            pen.strokeWidth=5f;pen.color=mint;c.drawPath(path,pen)
        }
        pen.style=Paint.Style.FILL
        fun dot(p:Mark,color:Int){
            pen.color=Color.WHITE;c.drawCircle(x(p),y(p),9f,pen)
            pen.color=color;c.drawCircle(x(p),y(p),7f,pen)
        }
        origin?.let{dot(it.p,lime)}
        dest?.let{dot(it.p,0xfffc8547.toInt())}
        val current=live()
        if(current!=null && tracking && scale>=.2)drawRoadCaption(c,w,h-31,wv.near(current))
        if(!tracking && scale>=.2)drawRoadCaption(c,w,h-31,wv.near(center))
        current?.let{p->
            val radius=((fix?.accuracy?:0f)*scale).toFloat()
            pen.color=0x40208ffc
            c.drawCircle(x(p),y(p),radius,pen)
            if(radius>9f){
                pen.style=Paint.Style.STROKE
                pen.strokeWidth=1f
                pen.color=0xff86caff.toInt()
                c.drawCircle(x(p),y(p),radius,pen)
                pen.style=Paint.Style.FILL
            }
            dot(p,0xff2089fc.toInt())
            fix?.takeIf{it.hasBearing()&&it.speed>=1.5f}?.let{
                c.save();c.translate(x(p),y(p));c.rotate(it.bearing)
                pen.color=Color.WHITE;c.drawPath(Path().apply{moveTo(0f,-22f);lineTo(6f,-11f);lineTo(-6f,-11f);close()},pen);c.restore()
            }
        }
        trip?.takeIf{guiding && it.meters.last()>0}?.let{
            pen.color=0xff2e454e.toInt()
            c.drawRect(0f,h-27,w,h-23,pen)
            pen.color=if(current==null || misses>0)0xff91a1a8.toInt() else 0xff6de9ce.toInt()
            c.drawRect(0f,h-27,w*(progress/it.meters.last()).coerceIn(0.0,1.0).toFloat(),h-23,pen)
        }
        pen.color=0xdd102027.toInt();c.drawRect(0f,h-23,w,h,pen)
        pen.color=Color.WHITE;pen.textSize=11f
        c.drawText("© OpenStreetMap contributors • ODbL",8f,h-8,pen)
        val status=if(current!=null)"GPS ±${ceil(fix!!.accuracy).toInt()} m" else "NO FIX"
        pen.textAlign=Paint.Align.RIGHT
        c.drawText(status,w-8,h-8,pen)
        pen.textAlign=Paint.Align.LEFT
        pen.textSize=14f;c.drawText("↑ N   $info",12f,22f,pen)
    }
}
