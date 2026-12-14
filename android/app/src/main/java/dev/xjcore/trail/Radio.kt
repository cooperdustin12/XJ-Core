package dev.xjcore.trail

import android.app.*
import android.os.Bundle
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import android.content.*
import android.text.*
import kotlin.math.roundToInt

class Radio:Activity(){
    private val prefs by lazy{getSharedPreferences("radio",0)}
    private val mint=Style.amber
    private val pale=Style.muted
    private val ink=Style.ink
    private val sources=mapOf(
        "gm1" to ("RepeaterBook • WV GMRS" to "https://www.repeaterbook.com/gmrs/Display_SS.php?state_id=54"),
        "gm2" to ("USRepeaters • WV GMRS" to "https://usrepeaters.com/gmrs/repeaters/wv/"),
        "net" to ("WV ARRL • VHF/UHF nets" to "https://wvarrl.com/vhf-uhf-nets/"),
        "nts" to ("WV ARRL • Traffic nets" to "https://wvarrl.com/nts/"),
        "rb" to ("RepeaterBook • WV amateur" to "https://www.repeaterbook.com/repeaters/Display_SS.php?state_id=54"),
        "aim" to ("FAA AIM • 4-1-9" to "https://www.faa.gov/air_traffic/publications/atpubs/aim_html/chap4_section_1.html"),
        "nws" to ("NWS • West Virginia" to "https://www.weather.gov/nwr/stations?State=WV"),
        "arrl" to ("ARRL • Band plan" to "https://www.arrl.org/band-plan"),
        "crw" to ("AirNav • KCRW" to "https://www.airnav.com/airport/KCRW"),
        "cb" to ("CB World • customary use" to "https://www.wearecb.com/cb-radio-frequencies-channels.html"),
        "key" to ("Key & Carrier • community guide" to "https://keyandcarrier.com/tools/cb-channels/")
    )
    private fun source(code:String)=when{
        code.startsWith("nasr")->"Ascent • FAA NASR • Oct 29, 2026" to "https://ascentefb.com/airports/"+code.drop(4)
        code.startsWith("nav")->"AirNav • "+code.drop(3) to "https://www.airnav.com/airport/"+code.drop(3)
        else->sources[code]?:("47 CFR §$code" to "https://www.law.cornell.edu/cfr/text/47/$code")
    }
    private val services=linkedMapOf(
        "Aviation" to "Civil aviation listening guide only. Assignments vary by location. Consult current FAA charts and NOTAMs for operations. No authority to transmit.",
        "GMRS" to "Individual license required • eligible family covered. Main channels up to 50 W output for mobile, base and repeater, 15 W fixed. Identify at the end of a transmission or series and every 15 minutes during extended exchanges. See §95.1751 for exceptions. §§95.1705, 1763, 1767.",
        "FRS" to "Family Radio Service • licensed by rule. Use a certified FRS handheld. No repeater operation. §§95.563, 567.",
        "CB" to "Citizens Band • licensed by rule. AM/FM 4 W carrier maximum or SSB 12 W peak envelope. §§95.931, 963, 967.",
        "HAM" to "Amateur license required • US Region 2 overview. Bands include restricted segments. Verify class, mode, location and power before transmitting. §§97.301–307, 313. ARRL conventions are voluntary.",
        "MURS" to "Multi-Use Radio Service • licensed by rule. Use compliant equipment. Channel labels follow ascending frequency. §§95.2763, 2767.",
        "NOAA" to "Weather Radio • receive only on a compatible receiver. This guide cannot receive warnings."
    )
    private fun dp(v:Int)=(resources.displayMetrics.density*v).roundToInt()
    private fun shape(c:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(12).toFloat()}
    private fun label(s:String,size:Int,c:Int)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(c);gravity=Gravity.CENTER_VERTICAL}
    private fun action(s:String,fn:()->Unit)=label(s,15,mint).apply{
        gravity=Gravity.CENTER;minHeight=dp(48);setPadding(dp(12),0,dp(12),0)
        isFocusable=true;setOnClickListener{fn()}
    }
    private fun LinearLayout.fill(v:View)=addView(v,LinearLayout.LayoutParams(0,-2,1f))
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val rows=assets.open("radio.psv").bufferedReader().useLines{lines->lines.map{it.split('|')}.toList()}
        val pairs=RadioPairs(rows)
        var section=b?.getString("tab")?:prefs.getString("tab","All")!!
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setBackgroundColor(ink)
            setOnApplyWindowInsetsListener{v,i->v.setPadding(dp(14)+i.systemWindowInsetLeft,i.systemWindowInsetTop,dp(14)+i.systemWindowInsetRight,i.systemWindowInsetBottom);i}
        }
        setContentView(root)
        fun rules(){
            AlertDialog.Builder(this).setTitle("US radio  /  Field guide").setMessage(
                "Offline reference only. No radio control, scanning or dispatch. Use authorized equipment and check current rules before transmitting. Shared channels offer no privacy. ERP means effective radiated power. Simplex means direct radio to radio.\n\n"+
                services.entries.joinToString("\n\n"){it.key+"\n"+it.value}+
                "\n\nSources • 47 CFR Parts 87, 95 and 97 at ecfr.gov, ARRL Band Plan at arrl.org/band-plan and NOAA at weather.gov/nwr. Compiled Dec 2026.").setPositiveButton("Done",null).show()
        }
        root.addView(pageHeader("Radio guide","Rules"){rules()})
        val query=EditText(this).apply{
            hint="Town, airport, net, channel or MHz";setSingleLine();textSize=16f
            setTextColor(Color.WHITE);setHintTextColor(pale);background=shape(Style.surface)
            setPadding(dp(15),dp(12),dp(8),dp(12));setText(b?.getString("query")?:"")
        }
        root.addView(LinearLayout(this).apply{fill(query);addView(action("Clear"){query.setText("")})})
        val tabs=LinearLayout(this)
        val strip=HorizontalScrollView(this).apply{addView(tabs);isHorizontalScrollBarEnabled=false}
        root.addView(strip)
        val count=label("",13,pale).apply{setPadding(dp(4),dp(5),0,dp(6))}
        root.addView(count)
        val notice=label("Listening reference only • Verify current FAA charts for flight.",13,0xffffca84.toInt())
        root.addView(notice)
        val list=ListView(this).apply{divider=null;dividerHeight=dp(8);isVerticalScrollBarEnabled=true}
        root.addView(list,LinearLayout.LayoutParams(-1,0,1f))
        fun key(r:List<String>)=r.take(3).joinToString("|")
        fun favorite(r:List<String>)=prefs.getBoolean(key(r),false)
        fun note(r:List<String>)=prefs.getString("note:"+key(r),"").orEmpty()
        lateinit var redraw:()->Unit
        fun edit(r:List<String>){
            val input=EditText(this).apply{
                setText(note(r));hint="Club, meetup or local use"
                filters=arrayOf(InputFilter.LengthFilter(200))
            }
            AlertDialog.Builder(this).setTitle("Private note • "+r[2]+" MHz")
                .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
                    prefs.edit().putString("note:"+key(r),input.text.toString().trim()).apply()
                    redraw()
                }.setNeutralButton("Delete"){_,_->prefs.edit().remove("note:"+key(r)).apply();redraw()}.show()
        }
        fun detail(r:List<String>){
            val (service,ch,f,desc)=r
            val local=when{
                r[5].startsWith("net")->"Published schedule. Time zone unspecified. A frequency match does not confirm the host repeater."
                r[5].contains("gm1")->"Both directories listed the same output, county and call sign. Check current availability and permission with the operator."
                service=="CB" || service=="FRS"->"No statewide WV group assignment verified. Local notes are private to this phone."
                else->""
            }
            val refs=r[5].split(" ").map{source(it)}
            val names=refs.map{it.first}.toTypedArray()
            AlertDialog.Builder(this).setTitle("$service   /   $ch").setMessage("$f MHz\n${r[4]}\n\n$desc\n$local\n\n"+services[service]+"\n\n"+names.joinToString(" • "))
                .setNegativeButton("Sources"){_,_->
                    AlertDialog.Builder(this).setTitle("Open online in browser").setItems(names){_,i->
                        runCatching{startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse(refs[i].second)))}
                            .onFailure{Toast.makeText(this,"Browser unavailable",Toast.LENGTH_SHORT).show()}
                    }.setNegativeButton("Close",null).show()
                }
                .setPositiveButton("Done",null).setNeutralButton("Copy MHz"){_,_->
                    getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("MHz",f))
                }.show()
        }
        var visible=rows
        val adapter=object:BaseAdapter(){
            override fun getCount()=visible.size
            override fun getItem(i:Int)=visible[i]
            override fun getItemId(i:Int)=i.toLong()
            override fun getView(i:Int,old:View?,parent:ViewGroup):View{
                val r=getItem(i)
                val (service,ch,f,desc)=r
                val color=when(service){"Aviation"->0xff94d9ff.toInt();"NOAA"->0xff94cbff.toInt();"HAM"->0xffcdb4ff.toInt();"CB"->0xffffca84.toInt();else->mint}
                val card=old as? LinearLayout ?: LinearLayout(this@Radio).apply{
                    background=shape(Style.surface);setPadding(dp(15),dp(12),dp(4),dp(13))
                    fill(LinearLayout(this@Radio).apply{
                        orientation=LinearLayout.VERTICAL
                        addView(label("",13,pale).apply{letterSpacing=.09f})
                        addView(label("",21,Color.WHITE).apply{typeface=Typeface.create("sans-serif-medium",0)})
                        addView(label("",12,pale));addView(label("",14,pale))
                        addView(action(""){}.apply{gravity=Gravity.CENTER_VERTICAL;setPadding(0,0,0,0)})
                        isFocusable=true
                    })
                    addView(action(""){}.apply{textSize=24f;minWidth=dp(48)})
                }
                val info=card.getChildAt(0) as LinearLayout
                fun field(index:Int)=info.getChildAt(index) as TextView
                field(0).apply{text="$service    /    "+pairs.title(r);setTextColor(color)}
                field(1).text="$f MHz"
                field(2).apply{text=r[4];setTextColor(if(r[4].contains("custom"))0xffffca84.toInt() else color)}
                field(3).text=pairs.summary(r)
                field(4).apply{
                    text=note(r).takeIf{it.isNotBlank()}?.let{"My note • $it"}?:"+ Private note"
                    setOnClickListener{edit(r)}
                }
                info.setOnClickListener{detail(r)}
                (card.getChildAt(1) as TextView).apply{
                    text=if(favorite(r))"★" else "☆"
                    setTextColor(if(favorite(r))Style.amber else pale)
                    contentDescription=(if(favorite(r))"Unsave " else "Save ")+"$service $ch $f"
                    setOnClickListener{
                        prefs.edit().putBoolean(key(r),!favorite(r)).apply()
                        if(section=="Saved")visible=visible.filter{favorite(it)}
                        count.text="${visible.size} entries    •    Offline US guide    •    Tap for sources"
                        notifyDataSetChanged()
                    }
                }
                return card
            }
        }
        list.adapter=adapter
        fun render(){
            notice.visibility=if(section=="Aviation")View.VISIBLE else View.GONE
            val channel=Regex("""\b(?:ch|channel)\s*(\d+)\b""").find(query.text.toString().lowercase())?.groupValues?.get(1)
            val terms=query.text.toString().trim().lowercase().replace("channel ","ch ").replace(Regex("""ch(?=\d)"""),"ch ").split(Regex("\\s+"))
            visible=rows.filter{r->
                (channel==null || r[1]=="CH $channel") && (section=="All" || section=="WV" && r[4].startsWith("WV •") || section=="Notes" && note(r).isNotBlank() || section=="Inputs" && pairs.isInput(r) || section==r[0] || section=="Saved" && favorite(r)) &&
                terms.all{t->val v=t.toDoubleOrNull()
                    val bounds=r[2].split("–")
                    (r.take(5).joinToString(" ")+" "+note(r)).lowercase().contains(t) ||
                    v!=null && (r[2].toDoubleOrNull()==v || bounds.size==2 && v in bounds[0].toDouble()..bounds[1].toDouble())
                }
            }
            visible=pairs.group(visible,section,query.text.toString())
            if(section=="WV" || section=="HAM" || section=="Aviation")visible=visible.sortedBy{!it[4].startsWith("WV •")}
            count.text=if(visible.isEmpty())"No entries • clear search or tap All" else "${visible.size} entries    •    Offline US guide    •    Tap for sources"
            for(i in 0 until tabs.childCount){
                val t=tabs.getChildAt(i) as TextView
                val on=t.tag==section
                t.background=shape(if(on)mint else ink);t.setTextColor(if(on)ink else pale)
                if(on)strip.post{strip.scrollTo(t.left-dp(48),0)}
            }
            adapter.notifyDataSetChanged();list.setSelection(0)
        }
        redraw={
            val index=list.firstVisiblePosition
            val top=list.getChildAt(0)?.top?:0
            render()
            if(visible.isNotEmpty())list.setSelectionFromTop(index.coerceAtMost(visible.lastIndex),top)
        }
        for(s in listOf("All","WV","Saved","Notes")+services.keys.flatMap{if(it=="GMRS")listOf(it,"Inputs") else listOf(it)})tabs.addView(action(if(s=="Saved") "Starred" else s){
            section=s;prefs.edit().putString("tab",s).apply();render()
        }.apply{tag=s})
        query.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(s:Editable?){render()}
        })
        render()
        list.setSelection(b?.getInt("index")?:0)
        saveState={out->out.putString("tab",section);out.putString("query",query.text.toString());out.putInt("index",list.firstVisiblePosition)}
    }
    private var saveState:(Bundle)->Unit={}
    override fun onSaveInstanceState(out:Bundle){saveState(out);super.onSaveInstanceState(out)}
}
