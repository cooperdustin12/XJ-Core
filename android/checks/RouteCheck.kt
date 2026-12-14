package dev.xjcore.trail
import java.io.*
fun main(args:Array<String>){
    fun m(e:Int,n:Int,gap:Boolean=false)=Mark(n/111195.0,e/111195.0,gap)
    val start=m(0,0)
    val loop=listOf(start,m(0,50),m(50,50),m(50,0),start)
    val g=Guide(loop)
    check(g.step(m(0,-100)).target==start)
    check(g.step(start).label=="On trace" && !g.done)
    check(g.step(m(0,24)).turn=="Bends right")
    check(g.step(m(-70,25)).target==null)
    loop.drop(1).forEach{g.step(it)}
    check(g.done)
    val rev=Guide(loop.backwards())
    rev.step(start)
    check(rev.step(m(24,0)).turn=="Bends left")
    val split=listOf(start,m(0,50),m(0,100,true),m(0,150))
    for(p in listOf(split,split.backwards())){
        val r=Guide(p)
        r.step(p.first())
        check(r.step(p[1]).target==null && r.blocked)
    }
    val file=ByteArrayOutputStream()
    Route("Saturday",4,split).write(file)
    val loaded=Route.read(file.toByteArray().inputStream())
    check(loaded.name=="Saturday" && loaded.color==4 && loaded.points[2].gap && loaded.length in 99.9..100.1)
    println("PASS loop, approach, bends, reverse, gap, off trace and storage")
    for(arg in args){
        val points=File(arg).readLines().map{val v=it.split(',');Mark(v[0].toDouble(),v[1].toDouble())}
        for(p in listOf(points,points.backwards())){
            val guide=Guide(p)
            var off=0
            for(q in p)if(guide.step(q).label.startsWith("Off"))off++
            println("replay ${p.size} done=${guide.done} off=$off progress=${guide.index}")
        }
    }
}
