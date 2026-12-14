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
            override fun onPageFinished(view:WebView,url:String){
                ready=true
                lastCount=-1
                tick()
            }
        }
        loadDataWithBaseURL("https://hud.invalid/",ctx.assets.open("hud.html").bufferedReader().use{it.readText()},"text/html","UTF-8",null)
    }
    fun tick(){
        if(!ready || !isShown)return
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
            if(fresh && f!=null){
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
