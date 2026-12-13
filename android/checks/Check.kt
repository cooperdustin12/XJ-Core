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
 println("PASS storage parsing, validation, distance, GPX structure and UTC")
}
