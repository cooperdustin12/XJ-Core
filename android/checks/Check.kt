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
 println("PASS storage parsing, validation, distance, GPX structure and UTC")
}
