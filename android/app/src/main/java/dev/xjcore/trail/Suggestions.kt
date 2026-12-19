package dev.xjcore.trail

import android.content.Context
import android.view.View
import android.widget.*
import java.util.concurrent.Executors

private val possessiveMarks=Regex("['’‘ʼ]")
fun String.compactName()=lowercase().replace(possessiveMarks,"")

// Only public labels are indexed. Personal matches are supplied per request.
data class Hint(val title:String,val action:String=title,val place:Place?=null)
object Suggestions{
    private data class Word(val name:String,val weight:Int,val key:String=name.compactName())
    private class Index(val words:List<Word>,val popular:List<Word>)
    @Volatile private var loaded:Index?=null
    val worker=Executors.newSingleThreadExecutor()
    private fun index(ctx:Context):Index{
        loaded?.let{return it}
        val names=ArrayList<Word>()
        runCatching{
            ctx.assets.open("wv/completions.txt").bufferedReader().forEachLine{
                names.add(Word(it.substringAfter('\t'),it.substringBefore('\t').toInt()))
            }
        }
        names.sortBy{it.key}
        return Index(names,names.filter{it.weight>=6}).also{loaded=it}
    }
    private val aliases=linkedMapOf("gas station" to "Fuel","restaurant" to "Food","grocery" to "Groceries",
        "bathroom" to "Restrooms","coffee shop" to "Coffee","campground" to "Camping","hotel" to "Lodging",
        "hospital" to "Hospital","pharmacy" to "Pharmacy","ev charging" to "Charging","drinking water" to "Drinking Water")
    // One insertion, deletion, substitution or adjacent transposition.
    private fun close(a:String,b:String):Boolean{
        if(kotlin.math.abs(a.length-b.length)>1)return false
        val i=a.indices.firstOrNull{it>=b.length||a[it]!=b[it]}?:return b.length>a.length
        if(a.length>b.length)return a.removeRange(i,i+1)==b
        if(a.length<b.length)return b.removeRange(i,i+1)==a
        return a.regionMatches(i+1,b,i+1,a.length-i-1) ||
            (i+1<a.length&&a[i]==b[i+1]&&a[i+1]==b[i]&&a.regionMatches(i+2,b,i+2,a.length-i-2))
    }
    fun find(ctx:Context,text:String,saved:List<Place>,recent:List<Place>):List<Hint>{
        val q=FieldSearch.clean(text).compactName()
        if(q.isBlank()&&text.isNotBlank()||q.length>65||q.none{it.isLetter()}&&q.isNotEmpty())return emptyList()
        val out=mutableListOf<Hint>()
        fun personal(list:List<Place>,prefix:String){
            for(p in list)if(p.name.compactName().startsWith(q)&&out.none{it.place?.p==p.p}){
                out.add(Hint("$prefix  "+p.name,p.name,p))
                if(out.size>=3)break
            }
        }
        personal(saved,"★")
        if(out.size<3)personal(recent,"↺")
        if(q.isEmpty())return out
        val categories=Directory.categories.associateBy{it.lowercase()}+aliases
        for((key,value) in categories)if(key.startsWith(q)&&out.none{it.action==value}){
            out.add(Hint("$value nearby",value))
            if(out.count{it.place==null}>=2)break
        }
        if(q.length<2)return out
        val idx=index(ctx)
        val list=idx.words
        val townPrefix=if(' ' in q)q.substringBeforeLast(' ') else ""
        val suffix=q.substringAfterLast(' ')
        val best=mutableListOf<Word>()
        val start=list.binarySearchBy(q){it.key}.let{if(it<0)-it-1 else it}
        for(i in start until list.size){
            val w=list[i]
            if(!w.key.startsWith(q))break
            if(w.key!=q)best.add(w)
        }
        val order=compareByDescending<Word>{it.weight}.thenBy{it.name.length}.thenBy{it.key}
        for(w in best.sortedWith(order).take(5))out.add(Hint(w.name))
        if(townPrefix.isNotEmpty()&&suffix.length>=2){
            for(w in idx.popular.filter{it.weight in listOf(88,120)&&it.key.startsWith(suffix)&&it.key!=suffix}.sortedWith(order).take(2)){
                out.add(Hint(text.trim().substringBeforeLast(' ')+" "+w.name))
            }
        }
        if(best.isEmpty()&&q.length>=5&&list.getOrNull(start)?.key!=q&&Directory.category(q)==null){
            val corrections=(idx.popular+categories.keys.map{Word(it,90)}).filter{close(q,it.key)}.sortedWith(order)
            for(w in corrections.take(2))out.add(Hint("Did you mean "+w.name+"?",categories[w.key]?:w.name))
        }
        return out.distinctBy{it.action.lowercase() to it.place?.p}.take(9)
    }
}

class HintStrip(ctx:Context):HorizontalScrollView(ctx){
    private val line=LinearLayout(ctx)
    private val density=resources.displayMetrics.density
    @Volatile private var serial=0
    init{addView(line);visibility=View.GONE;isHorizontalScrollBarEnabled=false}
    fun reset(){serial++;visibility=View.GONE;line.removeAllViews()}
    override fun onDetachedFromWindow(){reset();super.onDetachedFromWindow()}
    fun suggest(text:String,recent:List<Place>,choose:(Hint)->Unit){
        reset()
        val id=serial
        val app=context.applicationContext
        postDelayed({
            if(id!=serial||!isAttachedToWindow)return@postDelayed
            Suggestions.worker.execute{
                if(id!=serial)return@execute
                val saved=app.getSharedPreferences("roadPins",0).all.values.mapNotNull{runCatching{Place.read(it.toString())}.getOrNull()}
                val hints=runCatching{Suggestions.find(app,text,saved,recent)}.getOrDefault(emptyList())
                post{
                    if(id!=serial||!isAttachedToWindow||hints.isEmpty())return@post
                    for(h in hints)line.addView(TextView(context).apply{
                        this.text=h.title;setTextColor(Style.amber);textSize=14f
                        background=Style.panel(density);gravity=android.view.Gravity.CENTER
                        setPadding((12*density).toInt(),0,(12*density).toInt(),0)
                        minHeight=(48*density).toInt();isFocusable=true
                        setOnClickListener{if(id==serial){reset();choose(h)}}
                    },LinearLayout.LayoutParams(-2,-2).apply{marginEnd=(6*density).toInt()})
                    visibility=View.VISIBLE;scrollTo(0,0)
                }
            }
        },75)
    }
}
