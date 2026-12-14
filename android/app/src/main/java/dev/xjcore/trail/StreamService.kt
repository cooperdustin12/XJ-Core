package dev.xjcore.trail

import android.app.*
import android.content.*
import android.media.*
import android.media.session.*
import android.os.*
import org.json.JSONArray

// Player state and all callbacks run on the main looper. No automatic playback on launch.
object Airwaves {
    var queue=listOf<Station>()
    var index=0
    var state="Stopped"
    var active=false
    var loop=false
    var pausedAt=0
    var elapsed:(()->Int)?=null
    var seek:((Int)->Unit)?=null
    private val listeners=mutableSetOf<()->Unit>()
    val station get()=queue.getOrNull(index)
    fun listen(fn:()->Unit){listeners+=fn;fn()}
    fun forget(fn:()->Unit){listeners-=fn}
    fun update(msg:String,playing:Boolean){
        state=msg;active=playing;listeners.toList().forEach{it()}
    }
    fun command(ctx:Context,action:String){
        if(action=="stop" || action=="pause"){
            pausedAt=if(action=="pause" && station?.local==true)elapsed?.invoke()?:0 else 0
            ctx.stopService(Intent(ctx,StreamService::class.java))
            update(if(action=="pause")"Paused" else "Stopped",false)
            return
        }
        if(queue.isEmpty())return
        runCatching{ctx.startForegroundService(Intent(ctx,StreamService::class.java).setAction(action))}
            .onFailure{update("Could not start audio",false)}
    }
    fun history(ctx:Context):List<String> = runCatching{
        val a=JSONArray(ctx.getSharedPreferences("tuner",0).getString("recent","[]"))
        List(a.length()){a.getString(it)}
    }.getOrDefault(emptyList())
}

class StreamService:Service(){
    private val handler=Handler(Looper.getMainLooper())
    private val manager by lazy{getSystemService(AudioManager::class.java)}
    private val alerts by lazy{getSystemService(NotificationManager::class.java)}
    private lateinit var session:MediaSession
    private var player:MediaPlayer?=null
    private val fileCallbacks=Handler(Looper.getMainLooper())
    private val files=java.util.concurrent.Executors.newSingleThreadExecutor()
    private var ending=false
    private var attempts=0
    private val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs)
        .setOnAudioFocusChangeListener{change->
            if(change==AudioManager.AUDIOFOCUS_LOSS || change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)pauseAudio()
        }.build()
    private val disconnect=object:BroadcastReceiver(){
        override fun onReceive(ctx:Context,i:Intent){end("Audio disconnected")}
    }
    override fun onCreate(){
        super.onCreate()
        alerts.createNotificationChannel(NotificationChannel("music","Music",NotificationManager.IMPORTANCE_LOW))
        session=MediaSession(this,"XJ Music").apply{
            setCallback(object:MediaSession.Callback(){
                override fun onStop(){end("Stopped")}
                override fun onPause(){pauseAudio()}
                override fun onSkipToNext(){change(1)}
                override fun onSkipToPrevious(){change(-1)}
            })
            isActive=true
        }
        val filter=IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if(Build.VERSION.SDK_INT>=33)registerReceiver(disconnect,filter,Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(disconnect,filter)
    }
    private fun pauseAudio(){
        if(Airwaves.station?.local==true){
            Airwaves.pausedAt=Airwaves.elapsed?.invoke()?:0
            end("Paused")
        }else end("Paused • tap play to rejoin")
    }
    private fun show(msg:String){
        val station=Airwaves.station?:return
        fun control(id:Int,s:String)=PendingIntent.getService(this,id,Intent(this,StreamService::class.java).setAction(s),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open=PendingIntent.getActivity(this,40,Intent(this,if(station.local)Campfire::class.java else Music::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),PendingIntent.FLAG_IMMUTABLE)
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,station.name)
            .putString(MediaMetadata.METADATA_KEY_ARTIST,station.origin()+" • "+msg).build())
        session.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if(msg=="Live" || msg=="Playing")PlaybackState.STATE_PLAYING else PlaybackState.STATE_BUFFERING,PlaybackState.PLAYBACK_POSITION_UNKNOWN,1f).build())
        val n=Notification.Builder(this,"music").setContentTitle(station.name).setContentText(msg+" • "+station.origin())
            .setContentIntent(open).setSmallIcon(android.R.drawable.ic_media_play).setOnlyAlertOnce(true).setOngoing(true)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous,"Previous",control(41,"prev")).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause,"Stop",control(42,"stop")).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next,"Next",control(43,"next")).build())
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0,1,2)).build()
        startForeground(38,n)
        Airwaves.update(msg,true)
    }
    override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{
        if(i?.action=="stop" || Airwaves.queue.isEmpty()){end("Stopped");return START_NOT_STICKY}
        change(when(i?.action){"next"->1;"prev"->-1;else->0})
        return START_NOT_STICKY
    }
    private fun change(delta:Int){
        if(Airwaves.queue.isEmpty())return
        ending=false
        if(delta!=0)Airwaves.pausedAt=0
        attempts=0
        Airwaves.index=Math.floorMod(Airwaves.index+delta,Airwaves.queue.size)
        show(if(Airwaves.station?.local==true)"Opening" else "Connecting")
        if(manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){end("Audio in use");return}
        connect()
    }
    private fun clearPlayer(){
        handler.removeCallbacksAndMessages(null)
        Airwaves.elapsed=null;Airwaves.seek=null
        val old=player;player=null
        old?.release()
    }
    private fun fail(){
        clearPlayer()
        if(Airwaves.station?.local==true){end("Track unavailable");return}
        if(attempts++==0){
            show("Reconnecting")
            handler.postDelayed({if(!ending)connect()},1800)
        }else end("Unavailable • try another station")
    }
    private fun connect(){
        clearPlayer()
        val station=Airwaves.station?:return end("Stopped")
        runCatching{
            val p=MediaPlayer()
            player=p
            p.setAudioAttributes(attrs)
            p.setOnErrorListener{mp,_,_->if(mp===player)fail();true}
            p.setOnCompletionListener{mp->
                if(mp===player){
                    if(!station.local)fail()
                    else{
                        Airwaves.pausedAt=0
                        if(Airwaves.index<Airwaves.queue.lastIndex || Airwaves.loop)change(1)
                        else end("Album complete")
                    }
                }
            }
            p.setOnPreparedListener{mp->
                if(mp===player){
                    handler.removeCallbacksAndMessages(null)
                    runCatching{mp.start()}.onSuccess{
                        if(station.local){
                            Airwaves.elapsed={runCatching{mp.currentPosition}.getOrDefault(0)}
                            Airwaves.seek={ms->if(mp===player)mp.seekTo(ms)}
                            if(Airwaves.pausedAt>0)mp.seekTo(Airwaves.pausedAt)
                            Airwaves.pausedAt=0
                            show("Playing")
                            return@onSuccess
                        }
                        show("Live")
                        val recent=(listOf(station.url)+Airwaves.history(this)).distinct().take(40)
                        getSharedPreferences("tuner",0).edit().putString("recent",JSONArray(recent).toString()).apply()
                    }.onFailure{fail()}
                }
            }
            p.setOnInfoListener{mp,what,_->
                if(mp===player && !station.local)when(what){
                    MediaPlayer.MEDIA_INFO_BUFFERING_START->{
                        show("Buffering")
                        handler.postDelayed({if(mp===player)fail()},20000)
                    }
                    MediaPlayer.MEDIA_INFO_BUFFERING_END->{handler.removeCallbacksAndMessages(null);show("Live")}
                }
                false
            }
            if(station.device){
                // Providers may block. Only the active request can attach its descriptor.
                files.execute{
                    val fd=runCatching{contentResolver.openAssetFileDescriptor(android.net.Uri.parse(station.url),"r")}.getOrNull()
                    fileCallbacks.post{
                        fd.use{
                            if(p===player && !ending)runCatching{
                                p.setDataSource(requireNotNull(it))
                                p.prepareAsync()
                            }.onFailure{fail()}
                        }
                    }
                }
                handler.postDelayed({if(p===player)fail()},18000)
                return
            }else if(station.local){
                assets.openFd(station.url).use{p.setDataSource(it.fileDescriptor,it.startOffset,it.length)}
            }else{
                require(station.url.startsWith("https://"))
                p.setDataSource(station.url)
            }
            p.prepareAsync()
            handler.postDelayed({if(p===player)fail()},18000)
        }.onFailure{fail()}
    }
    private fun end(msg:String){
        if(ending)return
        ending=true;clearPlayer();Airwaves.update(msg,false)
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()
    }
    override fun onDestroy(){
        clearPlayer()
        files.shutdownNow()
        manager.abandonAudioFocusRequest(focus)
        session.release();unregisterReceiver(disconnect)
        if(!ending && Airwaves.active)Airwaves.update("Stopped",false)
        super.onDestroy()
    }
    override fun onBind(i:Intent?)=null
}
