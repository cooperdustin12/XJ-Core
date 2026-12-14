package dev.xjcore.trail

/** Only fold verified GMRS pairs. Preference keys always use the original rows. */
internal class RadioPairs(rows: List<List<String>>) {
    private val inputs = rows.filter { it[0]=="GMRS" && it[1].startsWith("Input ") }
        .associateBy { it[1].substringAfter(" ") }
    fun input(r: List<String>): List<String>? {
        if (r[0]!="GMRS" || !r[1].startsWith("CH ")) return null
        val mate = inputs[r[1].substringAfter(" ")] ?: return null
        return mate.takeIf { (it[2].toBigDecimal() - r[2].toBigDecimal()).compareTo(5.toBigDecimal()) == 0 }
    }
    fun isInput(r: List<String>) = r[0]=="GMRS" && r[1].startsWith("Input ")
    fun title(r: List<String>) = if (isInput(r)) "Repeater input "+r[1].substringAfter(" ") else r[1]
    fun summary(r: List<String>): String {
        val mate = input(r) ?: return r[3]
        return "Repeater input   ·   "+mate[2]+" MHz\n"+r[3].replace(" Paired input "+mate[2]+" MHz.", "")
    }
    fun group(hits: List<List<String>>, section: String, query: String): List<List<String>> {
        if (section in listOf("Saved","Starred","Notes","Inputs")) return hits
        val paired = hits.mapNotNull { input(it) }.toSet()
        if (paired.isEmpty()) return hits
        val terms = query.lowercase().split(Regex("\\s+"))
        val explicit = paired.filter { mate ->
            terms.any { it=="input" || (it.contains('.') && mate[2].startsWith(it)) }
        }.toSet()
        return hits.filter { if (isInput(it)) it !in paired || it in explicit else input(it) !in explicit }
    }
}
