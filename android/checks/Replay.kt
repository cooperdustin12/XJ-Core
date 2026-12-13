package dev.xjcore.trail
import javax.xml.parsers.DocumentBuilderFactory
import java.time.Instant
import java.io.File

// Offline replay for the app's own single-segment field exports. No coordinates in output.
fun main(args:Array<String>){
    for(path in args){
        val file=File(path)
        require(file.length() in 1L..16000000L)
        val doc=DocumentBuilderFactory.newInstance().apply{
            isNamespaceAware=true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl",true)
        }.newDocumentBuilder().parse(file)
        require(doc.getElementsByTagNameNS("*","trkseg").length==1)
        val pts=doc.getElementsByTagNameNS("*","trkpt")
        val fixes=(0 until pts.length).map{
            val el=pts.item(it) as org.w3c.dom.Element
            fun field(n:String)=el.getElementsByTagNameNS("*",n).item(0)?.textContent
            Fix(Instant.parse(requireNotNull(field("time"))).toEpochMilli(),
                el.getAttribute("lat").toDouble(),el.getAttribute("lon").toDouble(),
                requireNotNull(field("accuracy_m")).toFloat(),field("speed_mps")?.toFloat())
        }
        require(fixes.isNotEmpty() && fixes.all{it.valid()} && fixes.zipWithNext().all{it.first.t<it.second.t})
        println("${fixes.size} fixes • ${fixes.summary()}")
    }
}
