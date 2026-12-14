package dev.xjcore.trail
import java.io.*
import kotlin.math.*
fun main(){
    val grid=Topo(-81.0,39.0,.01,.01,3,3){(it%3)*100.0}
    val p=Mark(38.99,-80.99)
    check(grid.feet(p)==328)
    check(grid.feet(Mark(38.99,-80.995))==164)
    check(grid.feet(Mark(38.99,-79.0))==null)
    var count=0
    grid.lines(p,.1,400f,400f,100){a,b,c,d->
        check(abs(a-c)<.001 && b.isFinite() && d.isFinite())
        count++
    }
    check(count>0)
    val old=count
    grid.lines(p,.1,400f,400f,100,grid){_,_,_,_->count++}
    check(count==old)
    val line=Route("Plan • test",22,listOf(p,Mark(39.1,-80.99)))
    val out=ByteArrayOutputStream();line.write(out)
    check(Route.read(out.toByteArray().inputStream())==line)
    println("PASS grid interpolation, outside coverage, $count contour segments, detail mask and plan storage")
}
