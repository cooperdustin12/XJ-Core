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
        val file=File(ctx.noBackupFilesDir,"directory-060.db")
        if(!file.exists()){
            val tmp=File(ctx.noBackupFilesDir,"directory.tmp")
            ctx.assets.open("wv/search.db").use{input->tmp.outputStream().use{input.copyTo(it)}}
            check(tmp.renameTo(file))
        }
        return SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).also{db=it}
    }
    fun nearby(ctx:Context,kind:String,origin:Mark):List<Place>{
        val rows=ArrayList<Place>()
        open(ctx).rawQuery("SELECT title,address,locality,y,x FROM directory WHERE kind=?",arrayOf(kind)).use{c->
            while(c.moveToNext()){
                val p=Mark(c.getInt(3)/1e6,c.getInt(4)/1e6)
                val detail=listOfNotNull(c.getString(2),c.getString(1)).filter{it.isNotBlank()}.joinToString(" • ")
                rows.add(Place(c.getString(0)?:kind,detail,p))
            }
        }
        return rows.sortedBy{origin.distance(it.p)}.take(10)
    }
    fun search(ctx:Context,query:String,origin:Mark?):List<Place>{
        val parts=query.trim().split(Regex("[^\\p{L}\\p{N}]+")).filter{it.isNotEmpty()}.take(8)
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
                    first=="walmart" && k in listOf("Supermarket","Department Store")->0
                    n.startsWith(first,true) && k in listOf("City","Town","Village")->1
                    n.startsWith(first,true) || k.startsWith(first,true)->2
                    else->3
                }
                rows.add((rank*1e6+(origin?.distance(p)?:0.0)) to Place(n,text,p))
            }
        }
        return rows.sortedBy{it.first}.take(100).map{it.second}
    }
}
fun Activity.pickPlace(origin:Mark?,title:String,choose:(Place)->Unit){
    val prefs=getSharedPreferences("roadPins",0)
    val q=EditText(this).apply{hint="Walmart Belle, gas, street, ZIP…";setSingleLine()}
    val column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(q)}
    val shortcuts=LinearLayout(this)
    val scroll=HorizontalScrollView(this).apply{addView(shortcuts)}
    column.addView(scroll)
    val results=ListView(this)
    val msg=TextView(this).apply{setPadding(18,5,5,5)}
    column.addView(msg)
    column.addView(results,-1,(resources.displayMetrics.density*340).toInt())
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
                row.findViewById<TextView>(android.R.id.text1).apply{text=item.name;setTextColor(0xffcaf66c.toInt());maxLines=2}
                row.findViewById<TextView>(android.R.id.text2).apply{
                    setSingleLine(false);maxLines=5
                    text=item.detail+(origin?.let{String.format(java.util.Locale.US,"  ·  %.1f mi direct",it.distance(item.p)/1609.344)}?:"")
                    setTextColor(0xffe0ecec.toInt())
                }
                row.setPadding(24,16,20,16)
                return row
            }
        }
    }
    fun update(){
        val id=++ticket
        val s=q.text.toString().trim()
        if(s.length<2){
            val saved=prefs.all.values.mapNotNull{runCatching{Place.read(it.toString())}.getOrNull()}.sortedBy{it.name}
            display(saved,if(saved.isEmpty())"Type at least two characters" else "Saved places")
            return
        }
        display(emptyList(),"Searching offline…")
        q.postDelayed({
            if(ticket==id && box.isShowing)Directory.worker.execute{
                val found=runCatching{Directory.search(applicationContext,s,origin)}
                runOnUiThread{
                    if(ticket==id && box.isShowing){
                        val items=found.getOrDefault(emptyList())
                        display(items,when{
                            found.isFailure->"Index unavailable • check free space"
                            items.isEmpty()->"No matches • try fewer words"
                            items.size==100->"Top 100 • add a town or ZIP"
                            else->"${items.size} results • Near and By are estimates"
                        })
                    }
                }
            }
        },200)
    }
    for(s in listOf("Saved","Fuel","Hospital","Pharmacy","Food","Camping","Charging","Police","Shelter")){
        shortcuts.addView(Button(this).apply{isAllCaps=false;text=s;setOnClickListener{q.setText(if(s=="Saved")"" else s);q.setSelection(q.length())}})
    }
    q.addTextChangedListener(object:android.text.TextWatcher{
        override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
        override fun afterTextChanged(s:android.text.Editable?){update()}
        override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
    })
    results.setOnItemClickListener{_,_,i,_->shown.getOrNull(i)?.let{box.dismiss();choose(it)}}
    update()
}
