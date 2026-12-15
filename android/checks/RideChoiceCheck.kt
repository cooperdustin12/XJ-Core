package dev.xjcore.trail
import java.io.*
import java.util.zip.*
fun main(args:Array<String>){
    require(args.size>=2)
    val dir=java.nio.file.Files.createTempDirectory("rides").toFile()
    try {
        val expected=args.mapIndexed{i,path->
            val ride=File(dir,"ride-$i.csv")
            ZipFile(path).use{zip->
                mapOf("gps-raw.csv" to ride,"motion.csv" to ride.motion()).mapValues{(name,file)->
                    zip.getInputStream(zip.getEntry(name)).readBytes().also{file.writeBytes(it)}
                }.let{ride to it}
            }
        }.toMap()
        val choices=expected.keys.map(::describeRide).sortedByDescending{it.time}
        check(choices.map{it.description}.distinct().size==args.size)
        for(choice in choices){
            println(choice.description)
            val remaining=expected.getValue(choice.file).toMutableMap()
            val out=ByteArrayOutputStream()
            diagnosticArchive(out,choice.file,"test","test")
            ZipInputStream(out.toByteArray().inputStream()).use{zip->
                while(true){
                    val name=zip.nextEntry?.name?:break
                    remaining.remove(name)?.let{check(it.contentEquals(zip.readBytes()))}
                }
            }
            check(remaining.isEmpty())
        }
    } finally {dir.deleteRecursively()}
}
