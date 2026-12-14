package dev.xjcore.trail

import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*

class Campfire:Activity(){
    private val songs=listOf("Copper Ridge","Rain on the Tin","County Line","Cinders in June","Porch Light")
        .mapIndexed{i,name->Station(name,"","","","Instrumental",112,"AAC","campfire/fire$i.m4a")}
    private val lengths=listOf(115700,108400,92900,130400,94000)
    private val local get()=Airwaves.station?.local==true
    private val current get()=songs.indexOf(Airwaves.station).coerceAtLeast(0)
    private val gold=0xffffbf80.toInt()
    private val mint=0xff97e6c9.toInt()
    private val ink=0xff10191b.toInt()
    private lateinit var song:TextView
    private lateinit var clock:TextView
    private lateinit var play:TextView
    private lateinit var repeatAll:TextView
    private lateinit var bar:SeekBar
    private val rows=mutableListOf<TextView>()
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun label(s:String,size:Int,color:Int)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(color);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(10),dp(6),dp(10),dp(6))
    }
    private fun key(s:String,fn:()->Unit)=label(s,16,mint).apply{
        minHeight=dp(50);gravity=Gravity.CENTER;setOnClickListener{fn()}
        setBackgroundResource(android.R.drawable.list_selector_background)
    }
    private fun line(vararg items:View)=LinearLayout(this).apply{
        items.forEach{addView(it,LinearLayout.LayoutParams(0,-2,1f))}
    }
    private fun begin(order:List<Station>,i:Int){
        Airwaves.queue=order;Airwaves.index=i;Airwaves.pausedAt=0
        Airwaves.command(this,"play")
    }
    private fun skip(d:Int){
        if(local)Airwaves.command(this,if(d>0)"next" else "prev")
        else begin(songs,if(d>0)0 else songs.lastIndex)
    }
    private fun stamp(ms:Int)="%d:%02d".format(ms/60000,ms/1000%60)
    private fun tick(){
        if(bar.isPressed)return
        bar.max=lengths[current]
        bar.progress=if(local) Airwaves.elapsed?.invoke()?:Airwaves.pausedAt else 0
        clock.text=(if(local)Airwaves.state else "Ready")+"    ·    "+stamp(bar.progress)+"  /  "+stamp(bar.max)
    }
    private val timer=object:Runnable{
        override fun run(){tick();bar.postDelayed(this,500)}
    }
    private val refresh:()->Unit={
        song.text=songs[current].name
        play.text=if(local && Airwaves.active)"Pause" else "Play"
        repeatAll.text=if(Airwaves.loop)"Repeat all  •" else "Repeat off"
        rows.forEachIndexed{i,v->v.setTextColor(if(local && i==current)gold else Color.WHITE)}
        tick()
    }
    override fun onStart(){super.onStart();Airwaves.listen(refresh);timer.run()}
    override fun onStop(){bar.removeCallbacks(timer);Airwaves.forget(refresh);super.onStop()}
    override fun onCreate(saved:Bundle?){
        super.onCreate(saved)
        val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(16),dp(14),dp(28))}
        setContentView(ScrollView(this).apply{
            setBackgroundColor(ink);addView(panel)
            setOnApplyWindowInsetsListener{v,w->v.setPadding(w.systemWindowInsetLeft,w.systemWindowInsetTop,w.systemWindowInsetRight,w.systemWindowInsetBottom);w}
        })
        panel.addView(line(key("‹  Back"){finish()},label("Offline music",17,mint)))
        val cover=FrameLayout(this)
        cover.addView(object:View(this){
            override fun onDraw(c:Canvas){
                val w=width.toFloat();val h=height.toFloat()
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                p.shader=LinearGradient(0f,0f,0f,h,0xff553d50.toInt(),0xffff9855.toInt(),Shader.TileMode.CLAMP)
                c.drawRect(0f,0f,w,h,p);p.shader=null;p.color=gold
                c.drawCircle(.77f*w,.39f*h,.23f*h,p)
                for(k in 0..2){
                    p.color=listOf(0xff89504b.toInt(),0xff493b40.toInt(),ink)[k]
                    val ridge=Path();ridge.moveTo(0f,h)
                    for(j in 0..60){
                        val y=h*(.36f+k*.17f+.11f*kotlin.math.sin(j*.15f+k*3)+.025f*kotlin.math.cos(j*.61f))
                        ridge.lineTo(w*j/60,y)
                    }
                    ridge.lineTo(w,h);ridge.close();c.drawPath(ridge,p)
                }
            }
        })
        cover.addView(label("After the Last Bar",26,Color.WHITE).apply{setTypeface(null,Typeface.BOLD)},FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        panel.addView(cover,-1,dp(130))
        panel.addView(label("CAMPFIRE   /   5 instrumentals   ·   9 min",13,gold))
        song=label("",23,Color.WHITE);panel.addView(song)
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
        panel.addView(line(key("Previous"){skip(-1)},play,key("Next"){skip(1)}))
        repeatAll=key(""){Airwaves.loop=!Airwaves.loop;refresh()}
        panel.addView(line(key("Shuffle play"){begin(songs.shuffled(),0)},repeatAll))
        songs.forEachIndexed{i,s->
            val row=key("0${i+1}     ${s.name}     ·     ${stamp(lengths[i])}"){begin(songs,i)}
            row.gravity=Gravity.CENTER_VERTICAL;rows.add(row);panel.addView(row)
        }
    }
}
