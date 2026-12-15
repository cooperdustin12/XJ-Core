package dev.xjcore.trail
import java.io.File
import java.time.LocalDate
fun main(){
    fun asset(path:String)=File("app/src/main/assets",path).inputStream()
    val all=FieldData.sites(::asset)
    check(all.all{it.group in FieldData.groups})
    val counties=all.filter{it.group=="County"}
    check(counties.map{it.title}.distinct().size==55)
    check(all.count{it.group=="NPS"}==6)
    check(all.single{it.title=="Panther State Forest"}.group=="State forest")
    check(all.count{it.title=="Camp Creek State Park"}==1)
    check(all.filter{it.group in FieldData.landColors}.all{it.counties.isNotEmpty()})
    val lake=all.single{it.group=="Hunt" && it.title.startsWith("Summersville Lake")}
    check(all.none{it.group=="Hunt" && ("Warden Lake" in it.title||"State Park" in it.title||"National Park" in it.title)})
    check(all.filter{it.group=="Hunt"}.all{"Listed game" in it.notes})
    check(all.count{it.group=="Ramp" && "Summersville" in it.title}==4)
    check(all.single{it.group=="Gauge"&&it.url=="USGS-03189600"}.title.contains("SUMMERSVILLE"))
    for(i in 0..2){
        val areas=FieldData.shapes(i,::asset)
        check(all.indices.filter{all[it].group in FieldData.landColors||all[it].group=="County"}.all{i->areas.any{it.index==i}})
        if(i==2)for(c in counties)check(areas.any{all[it.index]==c&&it.contains(c.p)})
        check(areas.any{all[it.index]==lake})
        check(areas.filter{all[it.index].group=="US forest"}.isNotEmpty())
        check(areas.any{all[it.index].group=="Basin" && it.contains(lake.p)})
        check(areas.none{it.contains(Mark(0.0,0.0))})
        if(i==2)check(areas.any{all[it.index]==lake&&it.contains(lake.p)})
        println("Level $i • ${areas.size} shapes")
    }
    val summer=sky(lake.p,LocalDate.of(2026,6,21))
    val winter=sky(lake.p,LocalDate.of(2026,12,21))
    println(summer);println(winter)
    check("Sunset 8:" in summer && "Sunset 5:" in winter)
    println(all.groupingBy{it.group}.eachCount())
}
