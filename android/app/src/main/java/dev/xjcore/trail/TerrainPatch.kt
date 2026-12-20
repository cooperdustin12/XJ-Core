package dev.xjcore.trail

import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.*

/** Sample a north-up square from the delta-coded WV grid without loading 57 MiB. */
object TerrainPatch {
    const val SIDE = 81
    private const val HALF = SIDE / 2
    fun read(lat: Double, lon: Double, open: () -> InputStream): IntArray? {
        if (lat !in 36.9..40.8 || lon !in -82.8..-77.5) return null
        val cx = ((lon + 82.8) * 1200).roundToInt()
        val cy = ((40.8 - lat) * 1200).roundToInt()
        val east = cos(Math.toRadians(lat))
        val columns = IntArray(SIDE) { cx + ((it - HALF) / east).roundToInt() }
        if (columns.first() < 0 || columns.last() >= Grid.W ||
            cy < HALF || cy + HALF >= Grid.H) return null
        val out = IntArray(SIDE * SIDE)
        DataInputStream(open().buffered(32768)).use { input ->
            val row = ByteArray(Grid.W * 2)
            var remaining = (cy - HALF) * row.size
            while (remaining > 0) {
                val skipped = input.skipBytes(remaining)
                if (skipped == 0) throw java.io.EOFException()
                remaining -= skipped
            }
            for (y in 0 until SIDE) {
                input.readFully(row)
                var meters = 0
                var x = 0
                for (i in 0..columns.last()) {
                    meters += (row[2*i].toInt() shl 8) or (row[2*i+1].toInt() and 255)
                    if (i == columns[x]) {
                        require(meters in 0..2200)
                        out[y*SIDE + x++] = meters
                    }
                }
            }
        }
        return out
    }
}
