package dev.xjcore.trail
import java.io.File
fun main(){
    check(cells(Mark(38.35,-81.65),350.0,350.0)==listOf("d_383_-817"))
    check(cells(Mark(38.0,-81.0),350.0,350.0).size==4)
    check(cells(Mark(38.35,-81.65),42000.0,30000.0).all{it.startsWith("m_")})
    check(cells(Mark(38.35,-81.65),420000.0,300000.0)==listOf("state"))
    val dir=File("app/src/main/assets/wv")
    val entries=File(dir,"index.txt").readLines().map{it.substringBefore(" ")}.toSet()
    check("state" in entries)
    var count=0
    for(key in entries){
        val a=Atlas.read(File(dir,"$key.xjmap").inputStream())
        check(a.items.isNotEmpty())
        count+=a.items.size
    }
    println("PASS ${entries.size} cells decoded • $count records including cross-cell copies")
}
