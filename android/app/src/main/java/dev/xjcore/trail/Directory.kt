package dev.xjcore.trail

import android.app.*
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.view.*
import android.widget.*
import java.io.File
import java.util.concurrent.Executors
import org.json.JSONArray
import kotlin.math.*

data class Place(val name:String,val detail:String,val p:Mark){
    fun save()=JSONArray().put(name).put(detail).put(p.lat).put(p.lon).toString()
    companion object{
        fun read(s:String):Place{
            val a=JSONArray(s)
            return Place(a.getString(0),a.getString(1),Mark(a.getDouble(2),a.getDouble(3)))
        }
    }
}

object Directory{
    val worker=Executors.newSingleThreadExecutor()
    private var db:SQLiteDatabase?=null
    @Synchronized private fun open(ctx:Context):SQLiteDatabase{
        db?.let{return it}
        val file=File(ctx.noBackupFilesDir,"directory-0119.db")
        if(!file.exists()){
            val tmp=File(ctx.noBackupFilesDir,"directory.tmp")
            ctx.assets.open("wv/search.db").use{input->tmp.outputStream().use{input.copyTo(it)}}
            check(tmp.renameTo(file))
            File(ctx.noBackupFilesDir,"directory-0116.db").delete()
        }
        return SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).also{db=it}
    }
    val categories=listOf("Fuel","Food","Coffee","Groceries","Parks","Outdoors","Camping","Lodging","Shopping","Auto service","Charging","Attractions","Sports","Medical","Hospital","Pharmacy","Pets","Banking","Public services","Restrooms","Parking","Transit","Police","Fire Station","Drinking Water","Shelter")
    private val synonyms=mapOf("restaurants" to "Food","places to eat" to "Food","gas stations" to "Fuel","gas" to "Fuel","coffee shops" to "Coffee","grocery stores" to "Groceries","hotels" to "Lodging","motels" to "Lodging","campgrounds" to "Camping","auto repair" to "Auto service","pharmacies" to "Pharmacy","hospitals" to "Hospital","bathrooms" to "Restrooms","toilets" to "Restrooms","atm" to "Banking","banks" to "Banking","ev charging" to "Charging")
    fun category(text:String):String?{
        val q=FieldSearch.clean(text).removeSuffix(" near me").trim()
        return synonyms[q]?:categories.find{it.equals(q,true)}
    }
    private val foodTypes=setOf("Fast Food","Ice Cream","Restaurant")
    private val shops=foodTypes+setOf("Cafe","Coffee Shop","Bakery","Hotel","Motel","Supermarket","Department Store","Superstore","Convenience","Convenience Store","Fuel","Pharmacy","Pharmacy And Drug Store","Grocery Store","Bank","Discount Store","Pizza Restaurant","Gas Station","Auto Parts","Car Repair")
    private val dqWord=Regex("\\bdq\\b")
    private val separators=Regex("[^\\p{L}\\p{N}]+")
    private fun words(name:String)=name.compactName().replace(separators," ").trim()
    private val dqNames=setOf("dq","dq grill & chill","dairy queen","dairy queen grill & chill","dairy queen grill and chill")
    private fun equivalent(a:Place,b:Place):Boolean{
        if(a.name.equals(b.name,true))return true
        if(!a.name.startsWith("d",true)||!b.name.startsWith("d",true))return false
        fun dq(p:Place)=p.name.lowercase() in dqNames
        return dq(a)&&dq(b)
    }
    fun nearby(ctx:Context,kind:String,origin:Mark,original:Boolean=false):List<Place>{
        val database=open(ctx)
        val rows=ArrayList<Place>()
        val clause=if(original)" AND b.id<=82193" else ""
        val sql="""SELECT d.title,d.address,d.locality,b.y,b.x,d.kind,r.id,u.id FROM browse b
            JOIN directory d ON d.rowid=b.id LEFT JOIN refs r ON r.id=b.id LEFT JOIN disputed u ON u.id=b.id
            WHERE b.category=? $clause ORDER BY (b.y-?)*(b.y-?)+(b.x-?)*(b.x-?)*? LIMIT 100"""
        val y=(origin.lat*1e6).toLong().toString()
        val x=(origin.lon*1e6).toLong().toString()
        val factor=cos(Math.toRadians(origin.lat)).pow(2).toString()
        database.rawQuery(sql,arrayOf(kind,y,y,x,x,factor)).use{c->
            while(c.moveToNext()){
                val p=Mark(c.getInt(3)/1e6,c.getInt(4)/1e6)
                val detail=listOf(c.getString(2),c.getString(1),c.getString(5),if(c.isNull(6))"" else "Map reference only",if(c.isNull(7))"" else "Verify pin • sources differ").filter{it.isNotBlank()}.joinToString(" • ")
                rows.add(Place(c.getString(0)?:kind,detail,p))
            }
        }
        val result=ArrayList<Place>()
        for(p in rows.sortedBy{origin.distance(it.p)}){
            if(result.none{equivalent(it,p)&&it.p.distance(p.p)<60})result.add(p)
            if(result.size==10)break
        }
        return result
    }
    fun info(ctx:Context,p:Place):String{
        val args=arrayOf((p.p.lat*1e6).roundToInt().toString(),(p.p.lon*1e6).roundToInt().toString(),p.name)
        open(ctx).rawQuery("SELECT i.source,i.phone,i.url,i.hours,i.extra FROM locator l JOIN info i ON i.id=l.id JOIN directory d ON d.rowid=l.id WHERE l.y=CAST(? AS INTEGER) AND l.x=CAST(? AS INTEGER) AND d.title=?",args).use{c->
            if(!c.moveToFirst())return ""
            val values=listOf("Source","Phone","Website","Hours","Details").mapIndexedNotNull{i,name->
                c.getString(i)?.trim()?.takeIf{it.isNotEmpty()&&it!="Map reference only"}?.let{"$name   $it"}
            }
            return values.joinToString("\n")
        }
    }
    fun search(ctx:Context,query:String,origin:Mark?):List<Place>{
        val normalized=FieldSearch.clean(query).replace('’', '\'').replace('‘','\'')
        if(origin!=null)category(normalized)?.let{return nearby(ctx,it,origin)}
        val lookup=normalized.removeSuffix(" near me")
            .replace(Regex("^(.+?) (?:in|near) (?=\\p{L})"),"$1 ")
            .replace(Regex("^gas stations? (?:in |near )?"),"fuel ")
            .replace(Regex("^(restaurant|hotel|park|hospital|bank|museum|cafe|motel|playground)s (?:in |near )?"),"$1 ")
            .replace(Regex("^pharmacies (?:in |near )?"),"pharmacy ")
        val parts=lookup.split(Regex("[^\\p{L}\\p{N}]+")).filter{it.isNotEmpty()}.take(8)
        if(parts.isEmpty())return emptyList()
        val key=parts.joinToString(" "){it.lowercase()+"*"}
        val rows=ArrayList<Pair<Double,Place>>()
        val first=parts.first().lowercase()
        val brand=lookup.substringBefore(" ").compactName()
        val phrase=words(lookup).replace(dqWord,"dairy queen")
        val keys=linkedSetOf(key)
        // Include abbreviated stores even when the source did not supply a brand alias.
        if(phrase=="dairy queen"||phrase.startsWith("dairy queen ")||phrase in listOf("dairy q","dairy qu","dairy que","dairy quee")){
            val suffix=phrase.removePrefix("dairy queen").trim().takeIf{phrase.startsWith("dairy queen")}.orEmpty()
            val tail=if(suffix.isEmpty())"" else " "+suffix.split(" ").joinToString(" "){it+"*"}
            keys.add("dq"+tail)
            keys.add("dairy* queen*"+tail)
        }
        val seen=HashSet<Long>()
        val leading=HashSet<Place>()
        // Apply the candidate cap only after ordering. Bind both query and location.
        val order=if(origin==null)" ORDER BY title=? COLLATE NOCASE DESC" else
            " ORDER BY title=? COLLATE NOCASE DESC,(directory.y-?)*(directory.y-?)+(directory.x-?)*(directory.x-?)*?"
        val args=if(origin==null)emptyArray<String>() else {
            val y=(origin.lat*1e6).roundToInt().toString()
            val x=(origin.lon*1e6).roundToInt().toString()
            arrayOf(y,y,x,x,cos(Math.toRadians(origin.lat)).pow(2).toString())
        }
        for(pattern in keys)open(ctx).rawQuery("SELECT title,kind,address,locality,y,x,r.id,u.id,directory.rowid FROM directory LEFT JOIN refs r ON r.id=directory.rowid LEFT JOIN disputed u ON u.id=directory.rowid WHERE directory MATCH ?$order LIMIT 5000",arrayOf(pattern,lookup,*args)).use{c->
            while(c.moveToNext()){
                if(!seen.add(c.getLong(8)))continue
                val n=c.getString(0)
                val k=c.getString(1)
                val city=c.getString(3)
                val p=Mark(c.getInt(4)/1e6,c.getInt(5)/1e6)
                val text=listOf(city,c.getString(2),k,if(c.isNull(6))"" else "Map reference only",if(c.isNull(7))"" else "Verify pin • sources differ").filter{it.isNotEmpty() && it!=n}.distinct().joinToString("  •  ")
                val store=k in shops
                val title=if(store)words(n).replace(dqWord,"dairy queen") else ""
                val rank=when{
                    first=="walmart" && k in listOf("Supermarket","Department Store","Superstore")->-1
                    first=="walmart" && phrase=="walmart"->3
                    n.equals(normalized,true)->-1
                    store && phrase.isNotBlank() && (title==phrase || title.startsWith("$phrase ") || phrase.startsWith("$title "))->-1
                    k in foodTypes && phrase.startsWith("dairy queen") && title.startsWith("dairy queen ")->-1
                    n.startsWith(normalized,true) && parts.size>1->0
                    n.startsWith(first,true) && k in listOf("City","Town","Village")->1
                    n.startsWith(first,true) || k.startsWith(first,true) || (brand.length>=3&&n.compactName().startsWith(brand))->2
                    else->3
                }
                val item=Place(n,text,p)
                if(rank<0)leading.add(item)
                rows.add((rank*1e6+(origin?.distance(p)?:0.0)) to item)
            }
        }
        val field=runCatching{FieldSearch.search(ctx,query)}.getOrDefault(emptyList())
        val lakes=field.filter{it.detail.startsWith("Lake • map only")}.map{it.name.lowercase()}.toSet()
        val matches=rows.sortedBy{it.first}.map{it.second}.filterNot{candidate->
            if(candidate.name.lowercase() in lakes && candidate.mapOnly())true
            else if(candidate.name.lowercase() !in lakes||!candidate.detail.endsWith("Lake / reservoir"))false
            else runCatching{
                val all=FieldData.sites{ctx.assets.open(it)}
                FieldData.shapes(2){ctx.assets.open(it)}.any{shape->
                    val area=all[shape.index]
                    area.group=="Lake"&&area.title.equals(candidate.name,true)&&shape.contains(candidate.p)
                }
            }.getOrDefault(false)
        }
        val exact=field.filter{FieldSearch.clean(it.name)==normalized}
        val matched=matches.filter{it in leading}
        val top=field.filter{it.name.startsWith(normalized,true)&&normalized.length>=4}
        val result=ArrayList<Place>()
        val priority=if(lakes.contains(normalized))top else emptyList()
        val addresses=try{AddressBook.find(ctx.assets,normalized,origin)}catch(_:java.io.IOException){emptyList()}
        for(p in exact+priority+matched+addresses+top+matches.take(60)+field+matches){
            if(result.size==100)break
            if(result.none{existing->
                if(p.detail.endsWith("Mapped address") || existing.detail.endsWith("Mapped address"))existing==p
                else equivalent(existing,p)&&existing.p.distance(p.p)<30
            })result.add(p)
        }
        return result
    }
}
fun Activity.pickPlace(gps:()->Mark?,title:String,start:Place?=null,choose:(Place)->Unit){
    val prefs=getSharedPreferences("roadPins",0)
    val history=getSharedPreferences("nearbyHistory",0)
    fun recent()=runCatching{
        val a=JSONArray(history.getString("items","[]"))
        List(a.length()){Place.read(a.getString(it))}
    }.getOrDefault(emptyList())
    var mode="Saved"
    var manual=false
    var origin=gps()
    var editing=true
    val q=EditText(this).apply{hint="Search places, streets or ZIP";setSingleLine()}
    val column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(q)}
    val shortcuts=LinearLayout(this)
    val scroll=HorizontalScrollView(this).apply{addView(shortcuts)}
    val hints=HintStrip(this)
    column.addView(hints)
    column.addView(scroll)
    val controls=LinearLayout(this)
    column.addView(controls)
    fun control()=Button(this).apply{
        val scale=resources.displayMetrics.density
        setTextColor(Style.amber);background=Style.panel(scale)
        minHeight=(48*scale).toInt();textSize=14f
        setPadding((12*scale).toInt(),0,(12*scale).toInt(),0)
        layoutParams=LinearLayout.LayoutParams(-2,-2).apply{setMargins(0,4,(5*scale).toInt(),4)}
    }
    val refresh=control().apply{isAllCaps=false;text="Refresh GPS"}
    val clear=control().apply{isAllCaps=false;text="Clear recent"}
    controls.addView(refresh)
    controls.addView(clear)
    val results=ListView(this)
    val msg=TextView(this).apply{setPadding(18,5,5,5)}
    column.addView(msg)
    column.addView(results,-1,(resources.displayMetrics.density*275).toInt())
    val box=AlertDialog.Builder(this).setTitle(title).setView(column).setNegativeButton("Close",null).show()
    var ticket=0
    var shown=emptyList<Place>()
    fun display(items:List<Place>,label:String){
        shown=items
        msg.text=label
        results.adapter=object:ArrayAdapter<Place>(this,android.R.layout.simple_list_item_2,android.R.id.text1,items){
            override fun getView(i:Int,old:View?,parent:ViewGroup):View{
                val row=old?:LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_2,parent,false)
                val item=items[i]
                row.findViewById<TextView>(android.R.id.text1).apply{text=(if(prefs.contains(item.save()))"★ " else "")+item.name;setTextColor(Style.amber);maxLines=2}
                row.findViewById<TextView>(android.R.id.text2).apply{
                    setSingleLine(false);maxLines=5
                    text=item.detail+(origin?.let{String.format(java.util.Locale.US,"  ·  %.1f mi direct",it.distance(item.p)/1609.344)}?:"")
                    setTextColor(Style.muted)
                }
                row.setPadding(24,16,20,16)
                return row
            }
        }
    }
    fun selectPlace(p:Place){
        if(p.mapOnly()){
            mode="";q.setText(p.name);msg.text="Map reference • choose an access point for driving";return
        }
        val items=(listOf(p)+recent()).distinctBy{it.p}.take(20)
        history.edit().putString("items",JSONArray(items.map{it.save()}).toString()).apply()
        box.dismiss();choose(p)
    }
    fun update(){
        for(i in 0 until shortcuts.childCount){
            val tab=shortcuts.getChildAt(i) as Button
            tab.isSelected=tab.text.toString()==mode
            tab.setTextColor(if(tab.isSelected)Style.ink else Style.muted)
            tab.background=Style.panel(resources.displayMetrics.density,if(tab.isSelected)Style.amber else Style.surface)
        }
        val id=++ticket
        origin=if(manual)start?.p else gps()
        val ref=origin
        val source=when{
            manual->"From ${start?.name}"
            ref!=null->"GPS snapshot"
            else->"No precise GPS"
        }
        clear.visibility=if(mode=="Recent")View.VISIBLE else View.GONE
        val s=q.text.toString().trim()
        val category=mode
        if(mode.isEmpty()&&s.isNotEmpty()){
            hints.suggest(s,recent()){hint->
                if(hint.place!=null)selectPlace(hint.place)
                else{
                    val kind=Directory.category(hint.action)
                    if(kind!=null && origin!=null){
                        editing=false;q.setText("");editing=true;mode=kind;update()
                    }else{
                        q.setText(hint.action);q.setSelection(q.length());hints.reset()
                    }
                }
            }
        }else hints.reset()
        if(category=="Recent"){
            display(recent(),"Recent • newest first • $source")
            return
        }
        if(category=="Saved" || (category=="" && s.length<2)){
            val saved=prefs.all.values.mapNotNull{runCatching{Place.read(it.toString())}.getOrNull()}
            val ranked=(if(ref==null)saved.sortedBy{it.name} else saved.sortedBy{ref.distance(it.p)}).filter{it.name.startsWith(s,true)}
            display(ranked,when{
                saved.isEmpty()->"No saved places • hold a result to save"
                ref==null->"$source • Saved A–Z"
                else->"$source • Saved nearest first"
            })
            return
        }
        if(category!="" && ref==null){
            display(emptyList(),"$category • Waiting for GPS. In Drive, select a start pin to browse offline.")
            return
        }
        display(emptyList(),"Searching offline…")
        q.postDelayed({
            if(ticket==id && box.isShowing)Directory.worker.execute{
                val found=runCatching{if(category=="")Directory.search(applicationContext,s,ref) else Directory.nearby(applicationContext,category,requireNotNull(ref))}
                runOnUiThread{
                    if(ticket==id && box.isShowing){
                        val items=found.getOrDefault(emptyList())
                        display(items,when{
                            found.isFailure->"Index unavailable • check free space"
                            items.isEmpty()->"No matches • try fewer words"
                            category!=""->"$category • $source • nearest first • hold to save"
                            items.size==100->"Top 100 • add a town or ZIP"
                            else->"${items.size} results • $source • direct distances"
                        })
                    }
                }
            }
        },200)
    }
    refresh.setOnClickListener{manual=false;update()}
    clear.setOnClickListener{
        AlertDialog.Builder(this).setMessage("Clear recently selected places on this device?")
            .setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->history.edit().clear().apply();update()}.show()
    }
    if(start!=null)controls.addView(control().apply{
        isAllCaps=false;text="From pin";setOnClickListener{manual=true;update()}
    })
    for(s in (listOf("Saved","Fuel","Hospital","Pharmacy","Recent")+Directory.categories).distinct()){
        shortcuts.addView(control().apply{
            isAllCaps=false;text=s
            setOnClickListener{editing=false;q.setText("");editing=true;mode=s;update()}
        })
    }
    q.addTextChangedListener(object:android.text.TextWatcher{
        override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
        override fun afterTextChanged(s:android.text.Editable?){if(editing){mode="";update()}}
        override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
    })
    results.setOnItemLongClickListener{_,_,i,_->
        shown.getOrNull(i)?.let{p->
            val key=p.save()
            val remove=prefs.contains(key)
            AlertDialog.Builder(this).setTitle(p.name).setMessage(p.detail)
                .setNegativeButton("Cancel",null).setPositiveButton(if(remove)"Unsave" else "Save"){_,_->
                    if(remove)prefs.edit().remove(key).apply() else prefs.edit().putString(key,key).apply()
                    update()
                }.show()
        }
        true
    }
    results.setOnItemClickListener{_,_,i,_->shown.getOrNull(i)?.let{selectPlace(it)}}
    val poll=object:Runnable{
        override fun run(){
            if(!box.isShowing)return
            if(!manual && mode!="Recent" && (mode.isNotEmpty()||q.length()>=2)){
                val latest=gps()
                val old=origin
                if((old==null&&latest!=null) || (mode.isNotEmpty()&&old!=null&&latest==null) || (latest!=null && old!=null && old.distance(latest)>=100 && results.firstVisiblePosition==0 && !results.isPressed))update()
            }
            q.postDelayed(this,2000)
        }
    }
    box.setOnDismissListener{hints.reset();q.removeCallbacks(poll)}
    update()
    q.postDelayed(poll,2000)
}
