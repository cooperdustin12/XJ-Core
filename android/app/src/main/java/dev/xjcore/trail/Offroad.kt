package dev.xjcore.trail

data class RidingArea(val name:String,val location:String,val types:String,val note:String,val url:String,val hmt:Boolean=false){
    fun matches(q:String):Boolean{
        val terms=FieldSearch.tokens(q).filterNot{it in listOf("trail","trails","offroad","off","road","park")}
        val context=if(hmt)"Hatfield McCoy HMT" else ""
        val index="$context $name $location $types $note".lowercase()
        return terms.all{when(it){
            "sxs","utv","side","utvs"->"UTV" in types
            "jeep","jeeps","4x4","orv"->"4x4" in types
            "atv","atvs"->"ATV" in types
            "motorcycle","moto"->"Dirt bike" in types
            "by"->true
            else->it in index
        }}
    }
}
object Offroad{
    private const val standard="ATV · UTV · Dirt bike"
    val areas=listOf("Bearwallow|Logan","Big Coal River|Peytona · Boone","Braveheart|Man · Logan","Buffalo Mountain|Williamson · Mingo","Cabwaylingo|Wayne","Devil Anse|Matewan · Mingo","Indian Ridge|Ashland · near Northfork · McDowell","Ivy Branch|Julian · Boone","Pinnacle Creek|Pineville · Wyoming","Pocahontas|Bramwell · Mercer","Rockhouse|Man · Gilbert","Tornado|Kanawha","Warrior|War · McDowell").map{
        val (name,where)=it.split('|')
        val types=when(name){
            "Bearwallow","Big Coal River","Cabwaylingo","Ivy Branch"->"$standard · 4x4"
            "Tornado"->"Dirt bike · E-bike"
            else->standard
        }
        RidingArea(name,where,types,"Hatfield-McCoy permit required. Follow posted vehicle symbols on individual trails."+
            if(name=="Indian Ridge")" Unstaffed trailhead. Check Ashland Resort for permits." else "",
            "https://trailsheaven.com/plan-your-trip/choose-a-trail/",true)
    }+listOf(
        RidingArea("Appalachian Outlaw Trails","1786 Colonel Pauley Dr, Belle · Kanawha","$standard · Confirm full-size access","AOT pass per person. Confirm your vehicle and route at check-in. Use the operator map. Other informal outlaw routes are outside this listing.","https://aotwv.com/faq/"),
        RidingArea("The Good Evening Ranch","Canvas · Nicholas","4x4 · Buggy","Private park. Check riding dates, reservations and entry requirements.","https://thegoodeveningranch.com/"),
        RidingArea("Mountwood ATV Adventures","Waverly · Wood","ATV","Season ended Nov 1, 2026. Check reopening and membership before travel.","https://mountwoodpark.org/atv-park/"),
        RidingArea("New River ATV","New River Gorge","Guided · $standard · 4x4","Booked tours. No independent trail access implied.","https://www.newriveratv.com/"),
        RidingArea("Burning Rock","Sophia · Raleigh","Paused","Operations paused Nov 1, 2026. Check for reopening.","https://burningrockwv.com/")
    )
}
