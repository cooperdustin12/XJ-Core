package dev.xjcore.trail

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun dialNumber(raw:String):String? {
    val digits=raw.replace(Regex("[ ().-]"),"")
    return digits.takeIf{it.matches(Regex("\\+?[0-9]{7,15}"))}
}

internal fun RescueFix.mapUrl()="https://www.google.com/maps/search/?api=1&query="+coord().replace(", ","%2C")

internal fun RescueFix.locationCard(now:Long):String{
    val time=DateTimeFormatter.ofPattern("MMM d, yyyy h:mm:ss a z",Locale.US)
        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(utc))
    val status=when{
        !fresh(now)->"LAST KNOWN ONLY - I may have moved."
        accuracy>25f->"LOW ACCURACY - pin may be far off."
        else->"GPS snapshot - not live tracking."
    }
    return "$status\nTap to open the map:\n${mapUrl()}\n$time\n${coord()} (estimated +/-${kotlin.math.ceil(accuracy.toDouble()).toInt()} m)"
}
internal enum class SosDraft(val opening:String){
    HELP("I need help. Please call me now."),
    ROADSIDE("I'm having vehicle trouble. Please call me to arrange help."),
    TEST("TEST ONLY - no emergency. Please confirm you can open the map.")
}
