package dev.xjcore.trail
import java.io.File
fun main(){
    val g=Grid.load{File("app/src/main/assets/relief.bin").inputStream()}
    check(g.size==6361*4681)
    check(Grid.load{error("Unexpected reload")}===g)
    val topo=Topo(-82.8,40.8,1.0/1200,1.0/1200,Grid.W,Grid.H){g[it].toDouble()}
    val peak=topo.feet(Mark(38.6997,-79.532))!!
    check(peak in 4600..4950)
    check(topo.feet(Mark(37.0,-82.7))!=null)
    check(topo.feet(Mark(41.0,-80.0))==null)
    for(z in listOf(.045,.08,.2,1.0)){
        var lines=0
        topo.lines(Mark(38.6997,-79.532),z,360f,400f,when{z<.08->500;z<.2->200;else->100}){
            a,b,c,d->check(a.isFinite()&&b.isFinite()&&c.isFinite()&&d.isFinite());lines++
        }
        println("zoom $z segments $lines")
    }
    println("PASS ${g.size} decoded elevation points, Spruce Knob vicinity $peak ft")
}
