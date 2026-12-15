package dev.xjcore.trail

import android.app.*
import android.content.*
import android.graphics.*
import android.widget.*
import com.google.zxing.*
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

internal fun Place.position()=String.format(Locale.US,"%.6f, %.6f",p.lat,p.lon)
internal fun Place.pinLink()="https://www.google.com/maps/search/?api=1&query="+position().replace(", ","%2C")
internal fun Place.message()="XJ Drive • Map pin\n"+name.replace(Regex("[\\r\\n]+")," ").take(100)+"\n"+position()+"\n"+pinLink()
private fun Activity.pinAction(pin:Place,action:()->Unit){
    if(pin.p.lat !in -90.0..90.0 || pin.p.lon !in -180.0..180.0){
        Toast.makeText(this,"Invalid pin coordinates",Toast.LENGTH_LONG).show()
        return
    }
    try{action()}catch(e:RuntimeException){
        Toast.makeText(this,"Action unavailable. Coordinates: "+pin.position(),Toast.LENGTH_LONG).show()
    }
}
internal fun Activity.sharePin(pin:Place)=pinAction(pin){
    val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,pin.message())
    startActivity(Intent.createChooser(send,"Share map pin"))
}
internal fun Activity.copyPin(pin:Place)=pinAction(pin){
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Pin coordinates",pin.position()))
    if(android.os.Build.VERSION.SDK_INT<33)Toast.makeText(this,"Coordinates copied",Toast.LENGTH_SHORT).show()
}
internal fun Activity.pinQR(pin:Place)=pinAction(pin){
    val matrix=QRCodeWriter().encode(pin.pinLink(),BarcodeFormat.QR_CODE,512,512,mapOf(EncodeHintType.MARGIN to 4))
    val pixels=IntArray(512*512){if(matrix[it%512,it/512])Color.BLACK else Color.WHITE}
    val image=ImageView(this).apply{
        setImageBitmap(Bitmap.createBitmap(pixels,512,512,Bitmap.Config.ARGB_8888))
        adjustViewBounds=true
        contentDescription="Map link for "+pin.position()
    }
    AlertDialog.Builder(this).setTitle(pin.position()).setView(image)
        .setPositiveButton("Done",null).setNeutralButton("Copy"){_,_->copyPin(pin)}.show()
}
internal fun Activity.pinOptions(pin:Place){
    AlertDialog.Builder(this).setTitle(pin.position()).setItems(arrayOf("Share pin","Copy coordinates","Show QR")){_,i->
        when(i){0->sharePin(pin);1->copyPin(pin);2->pinQR(pin)}
    }.setNegativeButton("Cancel",null).show()
}
