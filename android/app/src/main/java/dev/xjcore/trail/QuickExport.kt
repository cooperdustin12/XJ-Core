package dev.xjcore.trail

import android.content.*
import android.os.*
import android.provider.MediaStore
import android.widget.Toast
import java.io.*
import java.util.concurrent.atomic.AtomicBoolean

private val writing=AtomicBoolean()
fun Context.exportRide(ride:File,output:OutputStream){
    val inventory=runCatching{hardwareInventory()}.getOrElse{"Inventory unavailable"}
    val snapshot=runCatching{
        val pm=getSystemService(PowerManager::class.java)
        val charge=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val temp=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)
        buildString{
            appendLine("Device at export time")
            appendLine("Battery percent: "+charge.takeIf{it in 0..100})
            appendLine("Battery Celsius: "+temp?.takeUnless{it==Int.MIN_VALUE}?.div(10.0))
            appendLine("Power saver: "+pm.isPowerSaveMode)
            if(Build.VERSION.SDK_INT>=29)appendLine("Android thermal status: "+pm.currentThermalStatus)
            appendLine("Free storage bytes: "+filesDir.usableSpace)
        }
    }.getOrElse{"System snapshot unavailable"}
    diagnosticArchive(output,ride,inventory,snapshot)
}

fun Home.quickExport(chosen:File?=null){
    val app=applicationContext
    val handler=Handler(Looper.getMainLooper())
    fun toast(s:String){handler.post{Toast.makeText(app,s,Toast.LENGTH_LONG).show()}}
    if(Session.active)return toast("Stop and save your trail first")
    val ride=chosen?:latestRide(filesDir)?:return toast("No recorded trail yet")
    if(Build.VERSION.SDK_INT<29){
        chooseZip(ride)
        return
    }
    if(!writing.compareAndSet(false,true))return toast("Export in progress")
    toast("Preparing trail • includes GPS coordinates")
    Thread{
        val resolver=app.contentResolver
        val name=ride.archiveName()
        try{
            val uri=requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,ContentValues().apply{
                put(MediaStore.MediaColumns.DISPLAY_NAME,name)
                put(MediaStore.MediaColumns.MIME_TYPE,"application/zip")
                put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/XJ Drive/")
                put(MediaStore.MediaColumns.IS_PENDING,1)
            }))
            try{
                requireNotNull(resolver.openOutputStream(uri)).use{app.exportRide(ride,it)}
                check(resolver.update(uri,ContentValues().apply{put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)==1)
            }catch(e:Exception){runCatching{resolver.delete(uri,null,null)};throw e}
            toast("Saved diagnostics ZIP in Downloads → XJ Drive")
        }catch(e:Exception){toast("Export failed • recordings retained. Try Diagnostics → Export complete session ZIP.")}
        finally{writing.set(false)}
    }.start()
}

fun Home.pickRide(review:((RideChoice)->Unit)?=null){
    if(Session.active){Toast.makeText(this,"Stop and save first",Toast.LENGTH_SHORT).show();return}
    val dialog=android.app.AlertDialog.Builder(this).setTitle("Choose ride")
        .setMessage("Reading saved recordings…").setNegativeButton("Cancel",null).show()
    Thread{
        val choices=filesDir.listFiles().orEmpty().filter{it.isFile && (it.name=="track.csv" ||
            it.name.startsWith("ride-") && it.extension=="csv") && (it.length()>0 || it.motion().length()>0)}
            .mapNotNull{runCatching{describeRide(it)}.getOrNull()}.sortedByDescending{it.time}
        runOnUiThread{
            if(isDestroyed || isFinishing || !dialog.isShowing)return@runOnUiThread
            dialog.dismiss()
            if(choices.isEmpty()){Toast.makeText(this,"No saved recordings",Toast.LENGTH_LONG).show();return@runOnUiThread}
            val list=android.widget.ListView(this)
            val picker=android.app.AlertDialog.Builder(this).setTitle(if(review==null)"Export ride • ${Build.MODEL}" else "Review recording")
                .setView(list).setNegativeButton("Cancel",null).create()
            list.adapter=object:android.widget.BaseAdapter(){
                override fun getCount()=choices.size
                override fun getItem(i:Int)=choices[i]
                override fun getItemId(i:Int)=i.toLong()
                override fun getView(i:Int,old:android.view.View?,parent:android.view.ViewGroup):android.view.View{
                    val px=(16*parent.resources.displayMetrics.density).toInt()
                    return (old as? android.widget.TextView ?: android.widget.TextView(parent.context)).apply{
                        setPadding(px,px,px,px);textSize=15f;setTextColor(android.graphics.Color.WHITE)
                        setBackgroundColor(Style.surface);text=(if(i==0)"NEWEST  •  " else "")+choices[i].description
                    }
                }
            }
            list.setOnItemClickListener{_,_,i,_->picker.dismiss();if(review==null)quickExport(choices[i].file) else review(choices[i])}
            picker.show()
        }
    }.start()
}
