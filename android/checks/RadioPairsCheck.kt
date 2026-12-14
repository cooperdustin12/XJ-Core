package dev.xjcore.trail

import java.io.File

fun main() {
    val rows = File("app/src/main/assets/radio.psv").readLines().map { it.split('|') }
    val pairs = RadioPairs(rows)
    val gmrs = rows.filter { it[0]=="GMRS" }
    val channels = pairs.group(gmrs,"GMRS","")
    check(channels.size==22)
    check(pairs.group(rows,"All","").size==347)
    check(rows.filterNot { it[0]=="GMRS" }.all { it in pairs.group(rows,"All","") })
    for (n in 15..22) {
        val main = channels.single { it[1]=="CH $n" }
        val input = gmrs.single { it[1]=="Input $n" }
        check(pairs.input(main)==input)
        check(pairs.summary(main).split(input[2]).size==2)
        val both=listOf(main,input)
        for (section in listOf("Notes","Saved","Starred")) check(pairs.group(both,section,"")==both)
        check(pairs.group(both,"WV","")==listOf(main))
        check(pairs.group(both,"All",input[2])==listOf(input))
        check(pairs.group(both,"GMRS","input")==listOf(input))
        check(pairs.group(listOf(input),"GMRS","")==listOf(input))
        check(pairs.group(both,"All",main[2])==listOf(main))
    }
    println("PASS all 8 pairs, 22 GMRS channels, saved records and notes, 325 non-GMRS records")
}
