package dev.xjcore.trail
import com.google.zxing.*
import com.google.zxing.qrcode.*
import com.google.zxing.common.HybridBinarizer

fun main(){
    val f=RescueFix(Mark(12.5,-2.25),1700000000000,5.1f,1000)
    check(f.fresh(11000)&& !f.fresh(11001)&& !f.fresh(999))
    check(f.copy(accuracy=26f).state(1000).contains("LOW"))
    check(f.readback()=="12° 30′ 00.0″ N\n2° 15′ 00.0″ W")
    check(f.coord()=="12.500000, -2.250000" && f.radius()=="±6 m")
    val restored=RescueFix.decode(f.encode())!!
    check(restored.p==f.p && restored.state(1000).contains("NOT LIVE"))
    for(s in listOf(null,"broken","91,0,1,2","0,0,1,NaN"))check(RescueFix.decode(s)==null)
    val fixes=listOf(1L,15002L,30002L).mapIndexed{i,t->Fix(t,i.toDouble(),0.0,3f)}
    check(firstLegBack(fixes).map{it.lat}==listOf(2.0,1.0))
    check(firstLegBack(fixes.reversed()).size==1 && firstLegBack(emptyList()).isEmpty())
    for(x in listOf(f,restored,f.copy(accuracy=40f))){
        val text=x.payload(1001).replace("•","-").replace("±","+/-")
        val m=QRCodeWriter().encode(text,BarcodeFormat.QR_CODE,640,640)
        val src=RGBLuminanceSource(640,640,IntArray(640*640){if(m[it%640,it/640])0xff000000.toInt() else -1})
        check(QRCodeReader().decode(BinaryBitmap(HybridBinarizer(src))).text==text)
    }
    println("Position, restoration, segment boundaries and QR round trips passed")
}
