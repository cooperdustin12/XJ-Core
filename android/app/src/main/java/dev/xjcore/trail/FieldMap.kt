package dev.xjcore.trail

import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

class FieldMap(ctx:Context,val view:Viewport):View(ctx){
    private val tiles=WestVirginia(ctx.assets)
    private val d=resources.displayMetrics.density
    var relief:Relief?=null
    var terrain=false
    var showExtent=false
    private val line=Path()
    private var cached:Route?=null
    private var anchor:Mark?=null
    private var scale=0.0
    private var sizeKey=0L
    var pins=listOf<Place>()
    var route:Route?=null
    var position:RescueFix?=null
    var choose:(Place)->Unit={}
    var moved:()->Unit={}
    private fun mx(x:Float)=(x-width/2f).toDouble()/d
    private fun my(y:Float)=(y-height/2f).toDouble()/d
    fun fit(points:List<Mark>){view.fit(points,width.toDouble()/d,height.toDouble()/d);invalidate()}
    private val pinch=ScaleGestureDetector(ctx,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(s:ScaleGestureDetector):Boolean{
            view.scaleAt(mx(s.focusX),my(s.focusY),s.scaleFactor.toDouble());moved();invalidate();return true
        }
    })
    private val drag=GestureDetector(ctx,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onScroll(a:MotionEvent?,b:MotionEvent,dx:Float,dy:Float):Boolean{
            if(!pinch.isInProgress && b.pointerCount==1){
                view.center=view.point(dx.toDouble()/d,dy.toDouble()/d);moved();invalidate()
            }
            return true
        }
        override fun onDoubleTap(e:MotionEvent):Boolean{
            view.scaleAt(mx(e.x),my(e.y),2.5);moved();invalidate();return true
        }
        override fun onLongPress(e:MotionEvent){
            val p=view.point(mx(e.x),my(e.y))
            choose(Place("Dropped pin",p.coords(),p))
        }
        override fun onSingleTapConfirmed(e:MotionEvent):Boolean{
            val p=view.point(mx(e.x),my(e.y))
            pins.minByOrNull{it.p.distance(p)}?.takeIf{it.p.distance(p)*view.zoom<23}?.let{choose(it)}
            return true
        }
    })
    override fun onTouchEvent(e:MotionEvent):Boolean{pinch.onTouchEvent(e);drag.onTouchEvent(e);return true}
    fun close()=tiles.close()
    override fun onDraw(c:Canvas){
        c.scale(d,d)
        val w=width/d;val h=height/d
        if(w<=0 || h<=0)return
        c.drawColor(0xff101c24.toInt())
        if(terrain)relief?.draw(c,view.center,view.zoom,w,h)
        val status=tiles.draw(this,c,view.center,view.zoom,w/2,h/2,w,h)
        fun x(p:Mark)=(w/2+view.center.east(p)*view.zoom).toFloat()
        fun y(p:Mark)=(h/2-view.center.north(p)*view.zoom).toFloat()
        val ink=Paint(1)
        if(terrain && showExtent)relief?.detail?.let{area->
            val nw=Mark(area.north,area.west);val se=Mark(area.south,area.east)
            ink.color=0x304adfa2;c.drawRect(x(nw),y(nw),x(se),y(se),ink)
            ink.style=Paint.Style.STROKE;ink.strokeWidth=2f;ink.color=0xff71efbc.toInt()
            c.drawRect(x(nw),y(nw),x(se),y(se),ink)
        }
        ink.color=0xffffbd6a.toInt();ink.strokeWidth=1.5f
        ink.style=Paint.Style.STROKE;c.drawCircle(w/2,h/2,10f,ink);ink.style=Paint.Style.FILL
        c.drawLine(w/2-6,h/2,w/2+6,h/2,ink);c.drawLine(w/2,h/2-6,w/2,h/2+6,ink)
        route?.let{r->
            val size=width.toLong()*100000+height
            if(cached!==r || anchor!=view.center || scale!=view.zoom || sizeKey!=size){
                line.rewind()
                val factor=111195*view.zoom
                val horizontal=factor*cos(Math.toRadians(view.center.lat))
                var lastX=0f;var lastY=0f
                for(i in r.points.indices){
                    val p=r.points[i]
                    val xx=(w/2+((p.lon-view.center.lon+540)%360-180)*horizontal).toFloat()
                    val yy=(h/2-(p.lat-view.center.lat)*factor).toFloat()
                    if(i==0||p.gap)line.moveTo(xx,yy)
                    else if(i==r.points.lastIndex || r.points[i+1].gap || abs(xx-lastX)>=.5f || abs(yy-lastY)>=.5f)line.lineTo(xx,yy)
                    else continue
                    lastX=xx;lastY=yy
                }
                cached=r;anchor=view.center;scale=view.zoom;sizeKey=size
            }
            ink.color=r.color;ink.strokeWidth=4f;ink.style=Paint.Style.STROKE;c.drawPath(line,ink)
        }
        ink.style=Paint.Style.FILL
        ink.textAlign=Paint.Align.CENTER;ink.textSize=12f;ink.typeface=Typeface.DEFAULT_BOLD
        pins.indices.reversed().forEach{i->
            val p=pins[i].p
            ink.color=0xff071520.toInt();c.drawCircle(x(p),y(p),15f,ink)
            ink.color=0xffffb55a.toInt();c.drawCircle(x(p),y(p),13f,ink)
            ink.color=0xff07221d.toInt();c.drawText((i+1).toString(),x(p),y(p)+4,ink)
        }
        position?.let{f->
            ink.color=0x443691ff;c.drawCircle(x(f.p),y(f.p),(f.accuracy*view.zoom).toFloat(),ink)
            ink.color=Color.WHITE;c.drawCircle(x(f.p),y(f.p),9f,ink)
            ink.color=0xff23cbe1.toInt();c.drawCircle(x(f.p),y(f.p),6f,ink)
        }
        ink.textAlign=Paint.Align.LEFT;ink.textSize=10f;ink.typeface=Typeface.DEFAULT
        ink.color=0xee0d1920.toInt();c.drawRect(0f,h-20,w,h,ink)
        ink.color=0xffa9bac4.toInt();c.drawText("© OpenStreetMap contributors • ODbL",8f,h-6,ink)
        if(terrain){
            val value=relief?.feet(view.center)
            val step=relief?.interval(view.zoom)?:0
            val detail=relief?.detail?.feet(view.center)!=null
            val label=if(step==0)"Zoom in for contours" else "$step ft contours"
            ink.color=Style.ink;c.drawRect(0f,h-53,211f,h-20,ink)
            ink.color=Color.WHITE;c.drawText(label+"  •  "+(if(detail)"Detail elevation" else "WV grid"),8f,h-40,ink)
            ink.color=Style.amber;c.drawText((value?.let{"≈ $it ft"}?:"Outside grid")+"   •   USGS / Mapzen",8f,h-25,ink)
        }
        if(view.zoom>=.2 && status.isEmpty()){
            drawRoadCaption(c,w,if(terrain)h-58 else h-25,tiles.near(view.center))
        }
        if(status.isNotEmpty()){
            val bottom=if(terrain)h-54 else h-21
            ink.color=0xe50d1920.toInt()
            ink.textSize=11f
            c.drawRect(0f,bottom-19,minOf(w,ink.measureText(status)+18),bottom,ink)
            ink.color=Color.WHITE
            c.drawText(status,8f,bottom-5,ink)
        }
        val span=listOf(10,20,50,100,200,500,1000,2000,5000,10000,20000,50000,100000,200000).lastOrNull{it*view.zoom<74}?:10
        ink.textAlign=Paint.Align.RIGHT
        c.drawText(if(span<1000)"$span m" else "${span/1000} km",w-9,h-8,ink)
        ink.strokeWidth=2f;c.drawLine(w-9-(span*view.zoom).toFloat(),h-4,w-9,h-4,ink)
    }
}
fun Mark.coords()=String.format(java.util.Locale.US,"%.5f, %.5f",lat,lon)
