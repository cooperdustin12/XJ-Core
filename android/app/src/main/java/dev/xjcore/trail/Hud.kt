package dev.xjcore.trail
import android.os.SystemClock
import android.webkit.*
import android.app.Activity
import org.json.JSONObject

class Hud(ctx:Activity):WebView(ctx){
    private var lastCount=-1
    private var since=-1L
    private var ready=false
    private var info=emptyList<Fix>().summary()
    private var requested = false
    private var terrainScript: String? = null
    private val host = ctx
    private val origin = ctx.intent
    private var idleSent = false
    private fun loadTerrain() {
        if (requested) return
        requested = true
        val hasPoint = origin.hasExtra("terrainLat") && origin.hasExtra("terrainLon")
        val label = when {
            !hasPoint -> "Spruce Knob sample"
            origin.getBooleanExtra("terrainPin",false) -> "Map pin"
            else -> "Map center"
        }
        val lat = origin.getDoubleExtra("terrainLat",38.699)
        val lon = origin.getDoubleExtra("terrainLon",-79.532)
        val assets = context.applicationContext.assets
        Thread {
            val payload = runCatching {
                TerrainPatch.read(lat,lon) { assets.open("relief.bin") }
                    ?.joinToString(",", "[", "]")
            }.getOrNull() ?: "null"
            post {
                if (!host.isDestroyed) {
                    terrainScript = "window.terrain && window.terrain($payload,'$label')"
                    if (ready) evaluateJavascript(terrainScript!!, null)
                }
            }
        }.start()
    }
    init{
        setBackgroundColor(0xff0b1012.toInt())
        settings.apply{
            javaScriptEnabled=true
            domStorageEnabled=true
            allowFileAccess=false
            allowContentAccess=false
            blockNetworkLoads=true
        }
        webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
            override fun onPageStarted(view:WebView,url:String,icon:android.graphics.Bitmap?){
                ready=false
            }
            override fun onPageFinished(view:WebView,url:String){
                ready=true
                terrainScript?.let { evaluateJavascript(it,null) }
                idleSent=false
                lastCount=-1
                tick()
            }
        }
        loadDataWithBaseURL("https://hud.invalid/",ctx.assets.open("hud.html").bufferedReader().use{it.readText()},"text/html","UTF-8",null)
    }
    fun tick(){
        if(!ready || !isShown)return
        loadTerrain()
        if (!Session.active && idleSent) return
        idleSent = !Session.active
        val v=JSONObject().put("active",Session.active)
        if(Session.active){
            val now=SystemClock.elapsedRealtimeNanos()
            val p=Session.points
            val f=p.lastOrNull()
            val fresh=f!=null && now-Session.fixTime in 0L..6000000000L
            if(lastCount!=p.size || since!=Session.since){
                info=p.summary()
                lastCount=p.size
                since=Session.since
                v.put("path",org.json.JSONArray(trace(p)))
            }
            val health=Session.tilt.status(now)
            v.put("fresh",fresh).put("fixes",p.size).put("mount",Session.tilt.mounted)
                .put("elapsed",(SystemClock.elapsedRealtime()-Session.since)/1000)
                .put("distance",info.adjusted).put("moving",info.moving/1000).put("health",health)
            if(fresh){
                f.speed?.let{v.put("speed",it.toDouble())}
                v.put("accuracy",f.accuracy.toDouble())
                direction(p,Session.course,true)?.let{v.put("course",it)}
            }
            Session.tilt.edgeAngle(now)?.let{v.put("edge",it)}
            if(health=="Tracking")v.put("pitch",Session.tilt.pitch).put("roll",Session.tilt.roll)
        }else{
            lastCount=-1
            v.put("path",org.json.JSONArray())
        }
        evaluateJavascript("window.live && window.live($v)",null)
    }
}
