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
    private fun open(ctx:Context):SQLiteDatabase{
        db?.let{return it}
        val file=File(ctx.noBackupFilesDir,"directory-0107.db")
        if(!file.exists()){
            val tmp=File(ctx.noBackupFilesDir,"directory.tmp")
            ctx.assets.open("wv/search.db").use{input->tmp.outputStream().use{input.copyTo(it)}}
            check(tmp.renameTo(file))
        }
        return SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).also{db=it}
    }
    fun nearby(ctx:Context,kind:String,origin:Mark):List<Place>{
        val kinds=when(kind){
            "Food"->listOf("Restaurant","Fast Food","Cafe","Food Court")
            "Camping"->listOf("Camp Site","Camping","Camp Pitch","Caravan Site")
            "Charging"->listOf("Charging Station")
            else->listOf(kind)
        }
        val placeholders=kinds.joinToString(","){"?"}
        val rows=ArrayList<Place>()
        open(ctx).rawQuery("SELECT title,address,locality,y,x FROM directory WHERE kind IN ($placeholders)",kinds.toTypedArray()).use{c->
            while(c.moveToNext()){
                val p=Mark(c.getInt(3)/1e6,c.getInt(4)/1e6)
                val detail=listOfNotNull(c.getString(2),c.getString(1)).filter{it.isNotBlank()}.joinToString(" • ")
                rows.add(Place(c.getString(0)?:kind,detail,p))
            }
        }
        return rows.sortedBy{origin.distance(it.p)}.take(10)
    }
    fun search(ctx:Context,query:String,origin:Mark?):List<Place>{
        val normalized=FieldSearch.clean(query)
        val parts=normalized.split(Regex("[^\\p{L}\\p{N}]+")).filter{it.isNotEmpty()}.take(8)
        if(parts.isEmpty())return emptyList()
        val key=parts.joinToString(" "){it.lowercase()+"*"}
        val rows=ArrayList<Pair<Double,Place>>()
        val first=parts.first().lowercase()
        open(ctx).rawQuery("SELECT title,kind,address,locality,y,x FROM directory WHERE directory MATCH ?",arrayOf(key)).use{c->
            while(c.moveToNext()){
                val n=c.getString(0)
                val k=c.getString(1)
                val city=c.getString(3)
                val p=Mark(c.getInt(4)/1e6,c.getInt(5)/1e6)
                val text=listOf(city,c.getString(2),k).filter{it.isNotEmpty() && it!=n}.distinct().joinToString("  •  ")
                val rank=when{
                    n.equals(normalized,true)->-1
                    first=="walmart" && k in listOf("Supermarket","Department Store")->0
                    n.startsWith(first,true) && k in listOf("City","Town","Village")->1
                    n.startsWith(first,true) || k.startsWith(first,true)->2
                    else->3
                }
                rows.add((rank*1e6+(origin?.distance(p)?:0.0)) to Place(n,text,p))
            }
        }
        val field=runCatching{FieldSearch.search(ctx,query)}.getOrDefault(emptyList())
        val lakes=field.filter{it.detail.startsWith("Lake • map only")}.map{it.name.lowercase()}.toSet()
        val matches=rows.sortedBy{it.first}.map{it.second}.filterNot{candidate->
            if(candidate.name.lowercase() !in lakes||!candidate.detail.endsWith("Lake / reservoir"))false
            else runCatching{
                val all=FieldData.sites{ctx.assets.open(it)}
                FieldData.shapes(2){ctx.assets.open(it)}.any{shape->
                    val area=all[shape.index]
                    area.group=="Lake"&&area.title.equals(candidate.name,true)&&shape.contains(candidate.p)
                }
            }.getOrDefault(false)
        }
        val exact=field.filter{FieldSearch.clean(it.name)==normalized}
        val matched=matches.filter{it.name.equals(normalized,true)}
        val top=field.filter{it.name.startsWith(normalized,true)&&normalized.length>=4}
        val result=ArrayList<Place>()
        for(p in exact+matched+top+matches.take(60)+field+matches){
            if(result.size==100)break
            if(result.none{it.name.equals(p.name,true)&&it.p.distance(p.p)<30})result.add(p)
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
        if(category=="Recent"){
            display(recent(),"Recent • newest first • $source")
            return
        }
        if(category=="Saved" || (category=="" && s.length<2)){
            val saved=prefs.all.values.mapNotNull{runCatching{Place.read(it.toString())}.getOrNull()}
            val ranked=if(ref==null)saved.sortedBy{it.name} else saved.sortedBy{ref.distance(it.p)}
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
                            else->"${items.size} results • Near and By are estimates"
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
    for(s in listOf("Saved","Fuel","Hospital","Pharmacy","Recent","Food","Camping","Charging","Police","Shelter","Fire Station","Drinking Water")){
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
    results.setOnItemClickListener{_,_,i,_->shown.getOrNull(i)?.let{p->
        if(p.mapOnly()){
            mode="";q.setText(p.name);msg.text="Map reference • choose an access point for driving";return@setOnItemClickListener
        }
        val items=(listOf(p)+recent()).distinctBy{it.p}.take(20)
        history.edit().putString("items",JSONArray(items.map{it.save()}).toString()).apply()
        box.dismiss();choose(p)
    }}
    val poll=object:Runnable{
        override fun run(){
            if(!box.isShowing)return
            if(!manual && mode!="" && mode!="Recent"){
                val latest=gps()
                val old=origin
                if((old==null)!=(latest==null) || (latest!=null && old!=null && old.distance(latest)>=100 && results.firstVisiblePosition==0 && !results.isPressed))update()
            }
            q.postDelayed(this,2000)
        }
    }
    box.setOnDismissListener{q.removeCallbacks(poll)}
    update()
    q.postDelayed(poll,2000)
}
