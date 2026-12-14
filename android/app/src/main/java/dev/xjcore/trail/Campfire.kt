package dev.xjcore.trail

import android.app.Activity
import android.content.Intent
import android.app.AlertDialog
import android.net.Uri
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*

class Campfire:Activity(){
    private val catalog by lazy { assets.open("songs.psv").bufferedReader().useLines{lines->lines.map{it.split('|')}.toList()} }
    private val album by lazy { catalog.mapIndexed{i,row->Station(row[1],"","","","Folk / Rock",0,"MP3","campfire/fire$i.mp3","Josh Woodward",row[2].toInt())} }
    private var files=listOf<Station>()
    private var device=false
    private val songs get()=if(device)files else album
    private lateinit var section:TextView
    private lateinit var details:TextView
    private lateinit var albumTab:TextView
    private lateinit var deviceTab:TextView
    private lateinit var add:TextView
    private lateinit var library:LinearLayout
    private lateinit var search:EditText
    private lateinit var scroll:ScrollView
    private lateinit var shuffle:TextView
    private lateinit var previous:TextView
    private lateinit var next:TextView
    private var limit=30
    private var queryId=0
    private fun choose(){
        val pick=Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("audio/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        runCatching{startActivityForResult(pick,97)}.onFailure{toast("No compatible file picker")}
    }
    private fun toast(msg:String)=Toast.makeText(this,msg,Toast.LENGTH_LONG).show()
    @Deprecated("Platform picker result")
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code!=97 || result!=RESULT_OK || data==null)return
        val uris=mutableListOf<Uri>()
        data.data?.let{uris.add(it)}
        data.clipData?.let{clip->for(i in 0 until clip.itemCount)clip.getItemAt(i).uri?.let{uris.add(it)}}
        add.text="Reading…";add.isEnabled=false
        val app=applicationContext
        DeviceAudio.worker.execute{
            val msg=runCatching{DeviceAudio.add(app,uris)}.getOrDefault("Unable to open selection")
            runOnUiThread{if(!isDestroyed){add.text="+ Add files";add.isEnabled=true;toast(msg);search.setText("");reload()}}
        }
    }
    private fun remove(s:Station){
        AlertDialog.Builder(this).setTitle("Remove from My music?").setMessage(s.name+"\nThe file stays on your device.")
            .setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->
                val active=Airwaves.station
                if(active?.url==s.url){
                    Airwaves.command(this,"stop");Airwaves.queue=emptyList();Airwaves.index=0
                }else if(active?.device==true){
                    Airwaves.queue=Airwaves.queue.filterNot{it.url==s.url}
                    Airwaves.index=Airwaves.queue.indexOf(active).coerceAtLeast(0)
                }
                DeviceAudio.worker.execute{DeviceAudio.remove(applicationContext,s);runOnUiThread{if(!isDestroyed)reload()}}
            }.show()
    }
    private val changed=android.content.SharedPreferences.OnSharedPreferenceChangeListener{_,_->reload()}
    private fun reload(){
        files=DeviceAudio.read(this)
        limit=30;drawRows();refresh()
    }
    private fun select(personal:Boolean){
        device=personal;search.setText("");limit=30;drawRows();refresh()
    }
    private fun drawRows(){
        library.removeAllViews();rows.clear()
        search.visibility=if(device && files.isNotEmpty())View.VISIBLE else View.GONE
        add.visibility=if(device)View.VISIBLE else View.GONE
        for((v,on) in listOf(albumTab to !device,deviceTab to device)){
            v.isSelected=on;v.setTextColor(if(on)ink else Style.muted)
            v.background=Style.panel(resources.displayMetrics.density,if(on)gold else Style.surface)
        }
        section.text=if(device)"My music" else "Campfire Sessions"
        val tracks=songs
        val term=search.text.toString().trim()
        val filtered=tracks.indices.filter{(tracks[it].name+" "+tracks[it].origin()).contains(term,true)}
        if(filtered.isEmpty())library.addView(label(if(tracks.isEmpty())"Choose audio stored on this device. XJ keeps links to the originals. Moving a file may require adding it again." else "No matches",15,Style.muted))
        for(i in filtered.take(limit)){
            val track=tracks[i]
            val entry=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            val desc=label(track.name+"\n"+track.origin()+"   ·   "+stamp(track.durationMs),15,Color.WHITE).apply{
                minHeight=dp(62);isFocusable=true;maxLines=3;ellipsize=android.text.TextUtils.TruncateAt.END
                setOnClickListener{begin(tracks,i);scroll.smoothScrollTo(0,0)}
                background=Style.panel(resources.displayMetrics.density,ink)
            }
            rows.add(track to desc)
            entry.addView(desc,LinearLayout.LayoutParams(0,-2,1f))
            if(device)entry.addView(key("×"){remove(track)}.apply{contentDescription="Remove "+track.name;minWidth=dp(48);textSize=21f})
            library.addView(entry);library.addView(View(this).apply{setBackgroundColor(Style.surface)},-1,dp(1))
        }
        if(filtered.size>limit)library.addView(key("Show more"){limit+=30;drawRows();refresh()})
    }
    private lateinit var art:View
    private fun credits(){
        val info=label("Music written and performed by Josh Woodward\nhttps://www.joshwoodward.com\n\nCreative Commons Attribution 3.0 Unported\nhttps://creativecommons.org/licenses/by/3.0/\n\nOriginal audio from Jamendo. Embedded pictures omitted and source tags added.\n\n"+
            catalog.joinToString("\n\n"){it[1]+"\nhttps://archive.org/details/jamendo-"+it[0]},15,Color.WHITE)
        info.setLinkTextColor(mint)
        android.text.util.Linkify.addLinks(info,android.text.util.Linkify.WEB_URLS)
        android.app.AlertDialog.Builder(this).setTitle("Campfire credits").setView(ScrollView(this).apply{setBackgroundColor(ink);addView(info)}).setPositiveButton("Close",null).show()
    }
    private val local get()=Airwaves.station?.local==true && Airwaves.station?.device==device
    private val current get()=if(local)Airwaves.index%10 else 0
    private val gold=Style.amber
    private val mint=Style.amber
    private val ink=Style.ink
    private lateinit var song:TextView
    private lateinit var clock:TextView
    private lateinit var play:TextView
    private lateinit var repeatAll:TextView
    private lateinit var bar:SeekBar
    private val rows=mutableListOf<Pair<Station,TextView>>()
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun label(s:String,size:Int,color:Int)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(color);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(10),dp(6),dp(10),dp(6))
    }
    private fun key(s:String,fn:()->Unit)=label(s,16,mint).apply{
        isFocusable=true;minHeight=dp(50);gravity=Gravity.CENTER;setOnClickListener{fn()}
        setBackgroundResource(android.R.drawable.list_selector_background)
    }
    private fun line(vararg items:View)=LinearLayout(this).apply{
        items.forEach{addView(it,LinearLayout.LayoutParams(0,-2,1f))}
    }
    private fun begin(order:List<Station>,i:Int){
        if(i !in order.indices){if(device)choose();return}
        Airwaves.queue=order;Airwaves.index=i;Airwaves.pausedAt=0
        Airwaves.command(this,"play")
    }
    private fun skip(d:Int){
        if(songs.isEmpty())return
        if(local)Airwaves.command(this,if(d>0)"next" else "prev")
        else begin(songs,if(d>0)0 else songs.lastIndex)
    }
    private fun stamp(ms:Int)="%d:%02d".format(ms/60000,ms/1000%60)
    private fun tick(){
        if(bar.isPressed)return
        bar.max=if(local)Airwaves.station?.durationMs?:0 else songs.firstOrNull()?.durationMs?:0
        bar.progress=if(local) Airwaves.elapsed?.invoke()?:Airwaves.pausedAt else 0
        clock.text=(if(local)Airwaves.state else "Ready")+"    ·    "+stamp(bar.progress)+"  /  "+stamp(bar.max)
    }
    private val timer=object:Runnable{
        override fun run(){tick();bar.postDelayed(this,500)}
    }
    private val refresh:()->Unit={
        art.invalidate();bar.isEnabled=local
        val track=if(local)Airwaves.station else songs.firstOrNull()
        song.text=track?.name?:"Your offline library"
        details.text=if(device)"On device   /   ${files.size} tracks" else "Josh Woodward   /   10 songs · 42 min"
        play.text=if(local && Airwaves.active)"Pause" else "Play"
        repeatAll.text=if(Airwaves.loop)"Repeat all  •" else "Repeat off"
        rows.forEach{(s,v)->v.setTextColor(if(local && s.url==track?.url)gold else Color.WHITE)}
        if(songs.isEmpty())play.text="Add files"
        for(v in listOf(previous,next,shuffle,repeatAll)){
            v.isEnabled=songs.isNotEmpty()
            v.alpha=if(v.isEnabled)1f else .4f
        }
        tick()
    }
    private val prefs by lazy{getSharedPreferences("deviceAudio",0)}
    override fun onStart(){super.onStart();prefs.registerOnSharedPreferenceChangeListener(changed);reload();Airwaves.listen(refresh);timer.run()}
    override fun onSaveInstanceState(out:Bundle){out.putBoolean("device",device);super.onSaveInstanceState(out)}
    override fun onStop(){prefs.unregisterOnSharedPreferenceChangeListener(changed);bar.removeCallbacks(timer);Airwaves.forget(refresh);super.onStop()}
    override fun onCreate(saved:Bundle?){
        super.onCreate(saved)
        val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(16),dp(14),dp(28))}
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(ink)}
        root.addView(pageHeader("Offline music","Credits"){credits()})
        scroll=ScrollView(this).apply{addView(panel)}
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root.apply{

            setOnApplyWindowInsetsListener{v,w->v.setPadding(w.systemWindowInsetLeft,w.systemWindowInsetTop,w.systemWindowInsetRight,w.systemWindowInsetBottom);w}
        })
        albumTab=key("Campfire"){select(false)}
        deviceTab=key("My music"){select(true)}
        panel.addView(line(albumTab,deviceTab))
        add=key("+ Add files"){choose()}
        panel.addView(add)
        val cover=FrameLayout(this)
        art=object:View(this){
            override fun onDraw(c:Canvas){
                val w=width.toFloat();val h=height.toFloat()
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                p.shader=LinearGradient(0f,0f,0f,h,Color.HSVToColor(floatArrayOf((210f+current*17)%360,.55f,.36f)),Color.HSVToColor(floatArrayOf((28f+current*34)%360,.59f,.98f)),Shader.TileMode.CLAMP)
                c.drawRect(0f,0f,w,h,p);p.shader=null;p.color=gold
                c.drawCircle((.75f-current*.055f)*w,.30f*h,.23f*h,p)
                for(k in 0..2){
                    p.color=listOf(0xff89504b.toInt(),0xff493b40.toInt(),ink)[k]
                    val ridge=Path();ridge.moveTo(0f,h)
                    for(j in 0..60){
                        val y=h*(.36f+k*.17f+.11f*kotlin.math.sin(j*.15f+k*3+current*.7f)+.025f*kotlin.math.cos(j*.61f))
                        ridge.lineTo(w*j/60,y)
                    }
                    ridge.lineTo(w,h);ridge.close();c.drawPath(ridge,p)
                }
            }
        }
        cover.addView(art)
        section=label("",24,Color.WHITE).apply{setTypeface(null,Typeface.BOLD)}
        cover.addView(section,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        panel.addView(cover,-1,dp(105))
        details=label("",13,gold);panel.addView(details)
        song=label("",22,Color.WHITE).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END};panel.addView(song)
        clock=label("",14,mint);panel.addView(clock)
        bar=SeekBar(this).apply{
            progressTintList=android.content.res.ColorStateList.valueOf(gold);thumbTintList=progressTintList
            contentDescription="Track position"
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(b:SeekBar){}
                override fun onStopTrackingTouch(b:SeekBar){}
                override fun onProgressChanged(b:SeekBar,ms:Int,user:Boolean){
                    if(user && local)Airwaves.seek?.invoke(ms)?:run{Airwaves.pausedAt=ms}
                }
            })
        }
        panel.addView(bar,-1,dp(44))
        play=key("Play"){
            if(!local || Airwaves.state=="Album complete")begin(songs,0)
            else Airwaves.command(this,if(Airwaves.active)"pause" else "play")
        }.apply{setTextColor(ink);background=GradientDrawable().apply{setColor(gold);cornerRadius=dp(25).toFloat()}}
        previous=key("Previous"){skip(-1)};next=key("Next"){skip(1)}
        panel.addView(line(previous,play,next))
        repeatAll=key(""){Airwaves.loop=!Airwaves.loop;refresh()}
        shuffle=key("Shuffle play"){begin(songs.shuffled(),0)}
        panel.addView(line(shuffle,repeatAll))
        search=EditText(this).apply{hint="Find title or artist";setSingleLine();setTextColor(Color.WHITE);setHintTextColor(Style.muted)}
        panel.addView(search)
        library=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        panel.addView(library)
        device=saved?.getBoolean("device")?: (Airwaves.station?.device==true)
        search.addTextChangedListener(object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(s:android.text.Editable?){
                val id=++queryId
                search.postDelayed({if(id==queryId && !isDestroyed){limit=30;drawRows();refresh()}},180)
            }
        })
    }
}
