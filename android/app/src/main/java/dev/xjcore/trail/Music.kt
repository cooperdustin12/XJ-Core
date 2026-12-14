package dev.xjcore.trail

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.*
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import java.util.Locale

class Music:Activity(){
    private val ink=0xff0a111b.toInt()
    private val slate=0xff192635.toInt()
    private val mint=0xff9bf2ce.toInt()
    private val soft=0xffb8cbd9.toInt()
    private val prefs by lazy{getSharedPreferences("tuner",0)}
    private val favorites by lazy{getSharedPreferences("musicFavorites",0)}
    private var code=""
    private var genre=""
    private var mode="World"
    private var low=false
    private var offset=0
    private var ticket=0
    private var countries=listOf<Pair<String,Int>>()
    private var items=listOf<Station>()
    private lateinit var list:ListView
    private lateinit var field:EditText
    private lateinit var country:TextView
    private lateinit var style:TextView
    private lateinit var budget:TextView
    private lateinit var message:TextView
    private lateinit var playing:TextView
    private lateinit var subtitle:TextView
    private lateinit var toggle:TextView
    private lateinit var back:TextView
    private lateinit var more:TextView
    private lateinit var tabs:LinearLayout
    private val changed:()->Unit={refreshPlayer()}
    private fun dp(x:Int)=(x*resources.displayMetrics.density).toInt()
    private fun round(c:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(15).toFloat()}
    private fun line()=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
    private fun column()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun label(s:String,size:Int=14,col:Int=Color.WHITE)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(col);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(6),dp(3),dp(6),dp(3));maxLines=1;ellipsize=TextUtils.TruncateAt.END
    }
    private fun button(s:String,fn:()->Unit)=label(s,14,mint).apply{
        gravity=Gravity.CENTER;minHeight=dp(46);minWidth=dp(44);typeface=Typeface.DEFAULT_BOLD
        isFocusable=true;setOnClickListener{fn()}
    }
    private fun LinearLayout.flex(v:View,weight:Float=1f)=addView(v,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    private fun hide(){field.clearFocus();getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(field.windowToken,0)}
    private fun saved(s:Station)=favorites.contains(s.url)
    private fun star(s:Station){
        if(saved(s))favorites.edit().remove(s.url).apply()
        else favorites.edit().putLong(s.url,System.currentTimeMillis()).apply()
        if(mode=="Stars")search() else adapter.notifyDataSetChanged()
    }
    private fun play(i:Int){
        hide()
        if(i !in items.indices)return
        Airwaves.pausedAt=0;Airwaves.queue=items;Airwaves.index=i
        Airwaves.command(this,"play")
    }
    private fun refreshPlayer(){
        val s=Airwaves.station
        playing.text=s?.name?:"World radio"
        subtitle.text=if(s==null)"Choose a stream  •  Internet required" else Airwaves.state+"  ·  "+s.origin()+"  ·  "+s.quality()
        toggle.text=if(Airwaves.active)"Stop" else "Play"
        adapter.notifyDataSetChanged()
    }
    private class Cell(val badge:TextView,val name:TextView,val detail:TextView,val star:TextView)
    private val adapter=object:BaseAdapter(){
        override fun getCount()=items.size
        override fun getItem(i:Int)=items[i]
        override fun getItemId(i:Int)=i.toLong()
        override fun getView(i:Int,old:View?,parent:ViewGroup):View{
            val root=old?:line().apply{
                setPadding(dp(6),dp(7),dp(3),dp(7))
                val countryTag=label("",13,mint).apply{gravity=Gravity.CENTER;typeface=Typeface.DEFAULT_BOLD;background=round(0xff253b43.toInt())}
                addView(countryTag,dp(44),dp(44))
                val title=label("",16).apply{typeface=Typeface.DEFAULT_BOLD}
                val desc=label("",12,soft).apply{maxLines=2}
                flex(column().apply{addView(title);addView(desc)})
                val star=button(""){}.apply{textSize=24f;isFocusable=false}
                addView(star)
                tag=Cell(countryTag,title,desc,star)
            }
            val s=getItem(i)
            val v=root.tag as Cell
            val active=Airwaves.active && Airwaves.station?.url==s.url
            root.background=round(if(active)0xff164039.toInt() else slate)
            v.badge.text=if(active)"♫" else s.country
            v.name.text=s.name
            v.detail.text=listOf(s.origin(),s.quality(),s.tags.split(",").take(3).joinToString(" · ")).filter{it.isNotBlank()}.joinToString("  ·  ")
            v.star.text=if(saved(s))"★" else "☆"
            v.star.setTextColor(if(saved(s))0xffffda81.toInt() else soft)
            v.star.contentDescription=(if(saved(s))"Remove favorite " else "Favorite ")+s.name
            v.star.setOnClickListener{star(s)}
            root.setOnClickListener{play(i)}
            root.setOnLongClickListener{
                AlertDialog.Builder(this@Music).setTitle(s.name).setMessage(listOf(s.origin(),s.region,s.language,s.tags,s.quality(),android.net.Uri.parse(s.url).host.orEmpty()).filter{it.isNotBlank()}.joinToString("\n"))
                    .setPositiveButton("Play"){_,_->Airwaves.pausedAt=0;Airwaves.queue=listOf(s);Airwaves.index=0;Airwaves.command(this@Music,"play")}
                    .setNegativeButton("Close",null).show()
                true
            }
            return root
        }
    }
    private fun chooseCountry(){
        val options=listOf("" to countries.sumOf{it.second})+countries
        val labels=options.map{(cc,num)->(if(cc=="")"All countries" else Locale("",cc).getDisplayCountry(Locale.ENGLISH))+"   ·   "+num}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Countries & regions").setItems(labels){_,i->code=options[i].first;search()}.setNegativeButton("Close",null).show()
    }
    private fun chooseGenre(){
        val genres=arrayOf("All genres","Rock","Classic rock","Metal","Alternative","Indie","Punk","Country","Bluegrass","Folk","Americana","Blues","Jazz","Soul","Funk","Gospel","Classical","Piano","Soundtrack","Ambient","Chill","Lounge","Electronic","Dance","House","Techno","Trance","Drum and bass","Hip hop","Rap","R&B","Pop","K-pop","J-pop","Latin","Reggaeton","Salsa","Reggae","Afro","Bollywood","Oldies","60s","70s","80s","90s","2000s","Disco","World","Instrumental")
        AlertDialog.Builder(this).setTitle("Genre tags").setItems(genres){_,i->genre=if(i==0)"" else genres[i];search()}.setNegativeButton("Close",null).show()
    }
    private fun info(){
        AlertDialog.Builder(this).setTitle("Internet music").setMessage(
            "Free public stream links from Radio Browser. Listings include music and other formats. Some have ads or regional limits. Stations can change or go offline.\n\nBrowsing uses the bundled index. Play connects to the broadcaster or its delivery provider, which receives your IP address. No account or GPS required. Stop ends streaming.\n\nLow data filters reported rates up to 64 kbps, about 29 MB/hour at 64 kbps plus overhead. Actual data and delay vary. Previous and Next use the page you played. Hold a station for details.\n\nRadio Browser • radio-browser.info")
            .setPositiveButton("Done",null).setNeutralButton("Clear recent"){_,_->prefs.edit().remove("recent").apply();search()}.show()
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        code=b?.getString("code")?:"";genre=b?.getString("genre")?:"";mode=b?.getString("mode")?:"World"
        low=prefs.getBoolean("low",false)
        val root=column().apply{
            setBackgroundColor(ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(10)+i.systemWindowInsetLeft,i.systemWindowInsetTop,dp(10)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        val wide=resources.configuration.screenWidthDp>resources.configuration.screenHeightDp
        val left=column()
        val right=column()
        if(wide)root.addView(line().apply{
            addView(left,LinearLayout.LayoutParams(0,-1,1f));addView(right,LinearLayout.LayoutParams(0,-1,1.3f))
        },-1,-1)
        else{root.addView(left,-1,-2);root.addView(right,LinearLayout.LayoutParams(-1,0,1f))}
        left.addView(line().apply{
            addView(button("‹ Map"){finish()})
            flex(label("Music",23).apply{typeface=Typeface.DEFAULT_BOLD})
            addView(button("Offline"){startActivity(Intent(this@Music,Campfire::class.java))}.apply{setTextColor(0xffffbe80.toInt());contentDescription="Offline music"})
            addView(button("Radio"){startActivity(Intent(this@Music,Radio::class.java))})
            addView(button("Info"){info()})
        })
        val player=column().apply{
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xff20454a.toInt(),0xff18233f.toInt())).apply{cornerRadius=dp(20).toFloat()}
            setPadding(dp(8),dp(8),dp(8),dp(7))
        }
        playing=label("",20).apply{typeface=Typeface.DEFAULT_BOLD}
        subtitle=label("",13,mint).apply{maxLines=2}
        player.addView(playing);player.addView(subtitle)
        player.addView(line().apply{
            flex(button("Prev"){Airwaves.command(this@Music,"prev")})
            toggle=button("Play"){
                if(Airwaves.station==null)play(0) else Airwaves.command(this@Music,if(Airwaves.active)"stop" else "play")
            }.apply{background=round(mint);setTextColor(ink)}
            flex(toggle,1.3f)
            flex(button("Next"){Airwaves.command(this@Music,"next")})
            flex(button("Mix"){if(items.isNotEmpty())play(items.indices.random())})
        })
        left.addView(player)
        field=EditText(this).apply{
            hint="Station, country, language, genre";setSingleLine();textSize=15f;setTextColor(Color.WHITE)
            setHintTextColor(soft);setText(b?.getString("term")?:"")
            setOnEditorActionListener{_,_,_->hide();true}
        }
        right.addView(line().apply{
            flex(field)
            addView(button("Reset"){code="";genre="";mode="World";low=false;field.setText("");search()})
        })
        tabs=line()
        for(s in listOf("World","Stars","Recent"))tabs.flex(button(s){mode=s;hide();search()})
        left.addView(tabs)
        right.addView(line().apply{
            country=button("Country"){chooseCountry()};style=button("Genre"){chooseGenre()}
            budget=button("Low data"){low=!low;search()}
            flex(country);flex(style);flex(budget)
        })
        right.addView(line().apply{
            back=button("‹"){search(maxOf(0,offset-80))}
            more=button("›"){search(offset+80)}
            back.contentDescription="Previous page";more.contentDescription="Next page"
            addView(back)
            message=label("",12,soft).apply{gravity=Gravity.CENTER;maxLines=2}
            flex(message);addView(more)
        })
        list=ListView(this).apply{adapter=this@Music.adapter;divider=null;dividerHeight=dp(6)}
        right.addView(list,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        field.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(s:Editable?){val id=++ticket;field.postDelayed({if(id==ticket)search()},240)}
        })
        search(b?.getInt("offset")?:0)
    }
    private fun search(start:Int=0){
        val id=++ticket
        offset=start
        country.text=code.ifEmpty{"Country"}
        style.text=genre.ifEmpty{"Genre"}
        budget.text=if(low)"≤64 kbps" else "Low data"
        prefs.edit().putBoolean("low",low).apply()
        for(i in 0 until tabs.childCount){
            val v=tabs.getChildAt(i) as TextView
            v.background=round(if(v.text.toString()==mode)slate else ink)
            v.setTextColor(if(v.text.toString()==mode)mint else soft)
        }
        for(v in listOf(country,style,budget)){
            val on=when(v){country->code!="";style->genre!="";else->low}
            v.background=round(if(on)mint else slate);v.setTextColor(if(on)ink else mint)
        }
        val q=field.text.toString();val cc=code;val g=genre;val lite=low
        val urls=when(mode){
            "Stars"->favorites.all.entries.sortedByDescending{it.value as Long}.map{it.key}
            "Recent"->Airwaves.history(this)
            else->null
        }
        more.isEnabled=false;back.isEnabled=start>0;message.text="Searching…"
        val need=countries.isEmpty()
        Stations.worker.execute{
            val res=runCatching{
                val choices=if(need)Stations.countries(applicationContext) else null
                choices to Stations.find(applicationContext,q,cc,g,lite,urls,start)
            }
            runOnUiThread{
                if(id!=ticket||isDestroyed)return@runOnUiThread
                res.getOrNull()?.first?.let{countries=it}
                val rows=res.getOrNull()?.second.orEmpty()
                items=rows.take(80);adapter.notifyDataSetChanged();list.setSelection(0)
                more.isEnabled=rows.size>80
                back.alpha=if(back.isEnabled)1f else .35f;more.alpha=if(more.isEnabled)1f else .35f
                message.text=when{
                    res.isFailure->"Catalog unavailable • check storage"
                    items.isEmpty()->"No matches • try Reset"
                    q.isBlank()&&cc==""&&g==""&&!lite&&mode=="World"&&start==0->"${countries.sumOf{it.second}} streams • ${countries.size} regions"
                    else->"${start+1} – ${start+items.size}   ·   "+if(lite)"Low data" else "Tap to play"
                }
            }
        }
    }
    override fun onStart(){super.onStart();Airwaves.listen(changed)}
    override fun onStop(){Airwaves.forget(changed);super.onStop()}
    override fun onDestroy(){ticket++;super.onDestroy()}
    override fun onSaveInstanceState(b:Bundle){
        b.putString("code",code);b.putString("genre",genre);b.putString("mode",mode);b.putString("term",field.text.toString());b.putInt("offset",offset)
        super.onSaveInstanceState(b)
    }
}
