package dev.xjcore.trail
import java.io.*
import java.util.zip.*
fun main(args:Array<String>){
    val dir=java.nio.file.Files.createTempDirectory("bundle").toFile()
    try{
        val ride=File(dir,"ride-1.csv")
        val motion=ride.motion()
        val gps=Fix(100000L,1.0,2.0,5f,0f).line()+"\n"
        val csv="version,event,elapsed_ns,x,y,z,utc_ms\n0.10.1,start,100,,,,100000\n0.10.1,pressure_hPa,200,980,,,\n"
        fun archive():Map<String,ByteArray>{
            val output=ByteArrayOutputStream()
            diagnosticArchive(output,ride,"Hardware test","System test")
            val entries=mutableMapOf<String,ByteArray>()
            ZipInputStream(output.toByteArray().inputStream()).use{z->
                while(true){val entry=z.nextEntry?:break;entries[entry.name]=z.readBytes()}
            }
            check(entries.getValue("hardware.txt").decodeToString()=="Hardware test")
            check(entries.getValue("system.txt").decodeToString()=="System test")
            check(entries.containsKey("summary.txt"))
            return entries
        }
        check(latestRide(dir)==null)
        ride.writeText(gps)
        check(latestRide(dir)==ride)
        check("motion.csv" !in archive())
        motion.writeText(csv)
        val full=archive()
        check(full.size==6 && full.getValue("summary.txt").decodeToString().contains("pressure_hPa 1"))
        check(full.getValue("gps-raw.csv").decodeToString()==gps)
        check(full.getValue("track.gpx").decodeToString().contains("<trkpt"))
        ride.writeText("")
        check("track.gpx" !in archive())
        for(path in args){
            File(path).copyTo(motion,true)
            check(archive().getValue("motion.csv").contentEquals(File(path).readBytes()))
        }
        motion.delete()
        check(runCatching{archive()}.isFailure)
        println("PASS combined, GPS-only, motion-only, empty and ${args.size} byte-exact real motion logs")
    }finally{dir.deleteRecursively()}
}
