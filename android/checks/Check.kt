package dev.xjcore.trail
import javax.xml.parsers.DocumentBuilderFactory
fun main(){
 val a=Fix(1000,0.0,0.0,8f)
 val b=a.copy(t=2000,lon=1.0)
 check(parseFix(a.line())==a)
 check(parseFix("truncated")==null)
 check(!a.copy(lat=91.0).valid()&&!a.copy(accuracy=36f).valid())
 check(a.distance(b) in 111190.0..111200.0)
 val xml=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(listOf(a,b).gpx().byteInputStream())
 check(xml.getElementsByTagName("trkpt").length==2)
 check(xml.getElementsByTagName("time").item(0).textContent=="1970-01-01T00:00:01Z")
 val gap=listOf(a.copy(speed=1.25f),b.copy(t=18000)).gpx()
 check(gap.contains("<xj:speed_mps>1.25</xj:speed_mps>"))
 check(gap.contains("<xj:accuracy_m>8.0</xj:accuracy_m>"))
 check(gap.contains("</trkseg><trkseg>"))
 check(parseFix("1000,0.0,0.0,8.0")==a)
 check(parseFix(a.copy(speed=0f).line())?.speed==0f)
 val still=a.copy(speed=0f)
 val jitter=still.copy(t=3000,lon=0.00001)
 val stationary=listOf(still,jitter).summary()
 check(stationary.raw>1 && stationary.adjusted==0.0 && stationary.stopped==2000L)
 check(listOf(still,jitter.copy(speed=0.1f)).summary().adjusted>1)
 check(listOf(a,b).summary().unknown==1000L)
 check(listOf(a,b.copy(t=18000)).summary().raw==0.0)
 val dir=java.nio.file.Files.createTempDirectory("archive").toFile()
 try {
    val file=java.io.File(dir,"track.csv")
    for(value in listOf("first","second")){
        file.writeText(value);archiveCurrent(file);check(!file.exists())
    }
    check(dir.listFiles()!!.map{it.readText()}.sorted()==listOf("first","second"))
 } finally {dir.deleteRecursively()}
 println("PASS storage parsing, validation, distance, GPX structure and UTC")
}
