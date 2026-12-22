package dev.xjcore.trail

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import dev.xjcore.trail.telemetry.TelemetryDomain
import java.time.Instant
import kotlin.math.*

/** Phone readings only. The replay has its own clock, domain and output view. */
class LivePanel(context: Context) : LinearLayout(context) {
    private val density = resources.displayMetrics.density
    private fun dp(v: Int) = (density * v).roundToInt()
    private val green = 0xff79e1bd.toInt()
    private fun line() = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
    private fun text(s: String, size: Int, color: Int = Style.muted) = TextView(context).apply {
        text = s
        textSize = size.toFloat()
        setTextColor(color)
        includeFontPadding = false
        gravity = Gravity.CENTER_VERTICAL
    }
    private fun caption(s: String) = text(s,11).apply {
        letterSpacing = .11f
        typeface = Typeface.DEFAULT_BOLD
    }
    private fun box(vararg colors: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR,colors).apply {
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1),0x324f7788)
    }
    private val trace = SpeedTrace(context)
    private val peak = text("No samples",12)
    private val dial = SpeedDial(context)
    private val fix = text("",13)
    private val course = text("",23,Color.WHITE)
    private val altitude = text("",22,Color.WHITE)
    private val accuracy = text("",19,Color.WHITE)
    private val position = text("",13)
    private val recording = text("",14)
    private val replayState = text("Test signal",14,Style.amber)
    private val simulation = object : TelemetryDomain.Clock {
        var now = 0L
        override fun elapsedMs() = now
        override fun utcMs() = Instant.parse("2026-01-01T12:00:00Z").toEpochMilli()+now
    }
    private val domain = TelemetryDomain(simulation)
    private var step = 0

    init {
        orientation = VERTICAL
        val card = LinearLayout(context).apply {
            orientation = VERTICAL
            background = box(0xff203443.toInt(),0xff101e28.toInt())
            setPadding(dp(14),dp(14),dp(14),dp(14))
        }
        addView(card,-1,-2)
        val header = line()
        header.addView(caption("PHONE GPS"),LayoutParams(0,-2,1f))
        header.addView(fix)
        card.addView(header)
        val big = resources.configuration.fontScale > 1.25f
        val readings = line().apply { if (big) orientation = VERTICAL }
        readings.addView(dial,if (big) LayoutParams(-1,dp(176)) else LayoutParams(0,dp(196),1.35f))
        val info = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(10),0,0,0)
        }
        fun metric(name: String, value: TextView) {
            info.addView(caption(name).apply { setPadding(0,dp(9),0,dp(2)) })
            info.addView(value.apply { typeface = Typeface.create("sans-serif-medium",0) })
        }
        metric("COURSE",course)
        metric("GPS ALT",altitude)
        metric("ACCURACY",accuracy)
        readings.addView(info,if (big) LayoutParams(-1,-2) else LayoutParams(0,-2,1f))
        card.addView(readings)
        card.addView(View(context).apply { setBackgroundColor(0x325f8196) },-1,dp(1))
        position.setPadding(0,dp(11),0,0)
        position.typeface = Typeface.MONOSPACE
        card.addView(position)
        val history = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(14),dp(11),dp(14),dp(10))
            background = box(0xff17242e.toInt(),0xff14202a.toInt())
            val legend = line()
            legend.addView(caption("SPEED   /   60 SEC"),LayoutParams(0,-2,1f))
            legend.addView(peak)
            addView(legend)
            addView(trace,-1,dp(75))
        }
        addView(history,LayoutParams(-1,-2).apply { topMargin=dp(10) })
        val check = line().apply {
            setPadding(dp(14),dp(11),dp(14),dp(11))
            background = Style.panel(density, Style.surface)
            minimumHeight = dp(64)
            isFocusable = true
        }
        val copy = LinearLayout(context).apply { orientation = VERTICAL }
        val title = caption("XJ1   /   SIGNAL TEST")
        val detail = text("Local simulation only",13).apply { setPadding(0,dp(3),0,0) }
        copy.addView(title)
        copy.addView(detail)
        check.addView(copy,LayoutParams(0,-2,1f))
        replayState.typeface = Typeface.DEFAULT_BOLD
        check.addView(replayState)
        addView(check,LayoutParams(-1,-2).apply { topMargin=dp(10) })
        check.setOnClickListener {
            step = (step + 1) % 4
            when(step) {
                1 -> {
                    simulation.now = 0
                    domain.connect(TelemetryDomain.Source.SIMULATION) { receiver ->
                        receiver.bytes("XJ1,gps,1,0,valid,0,2026-01-01T12:00:00Z,0,0\n".toByteArray())
                    }
                }
                2 -> simulation.now = 3000
                else -> domain.disconnect()
            }
            title.text = if(step==0) "XJ1   /   SIGNAL TEST" else "XJ1   /   SIMULATION"
            detail.text = if(step==0) "Local simulation only" else when(domain.snapshot(false).state) {
                "valid" -> "Fresh fix · 0 s"
                "stale" -> "Expired fix · 3 s"
                "disconnected" -> "Disconnected"
                else -> "No sample"
            }
            replayState.text = listOf("Test signal","Simulate delay","Disconnect","Reset")[step]
        }
        detail.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        recording.setPadding(dp(4),dp(13),dp(4),dp(9))
        addView(recording)
    }

    fun sample(nowMs: Long, observedMs: Long?, mph: Int?) {
        val high = trace.sample(nowMs,observedMs,mph)
        peak.text = if(high==null) "No samples" else "Peak  $high mph"
    }

    fun update(speed: Int?, bearing: Int?, feet: Int?, radius: String?, coords: String?,
               record: String?) {
        dial.setSpeed(speed)
        fix.text = if (coords == null) "○  Waiting for fix" else "●  GPS fix"
        fix.setTextColor(if (coords == null) Style.muted else green)
        course.text = bearing?.let {
            val deg = ((it % 360) + 360) % 360
            val dir = listOf("N","NE","E","SE","S","SW","W","NW")[((deg+22)/45)%8]
            "$deg° $dir"
        } ?: "—"
        altitude.text = feet?.let { "$it ft" } ?: "—"
        accuracy.text = radius ?: "—"
        position.text = coords ?: "No fresh coordinates"
        recording.text = record ?: "Recorder idle"
        recording.setTextColor(if (record==null) Style.muted else green)
    }
}

private class SpeedDial(context: Context) : View(context) {
    private var speed: Int? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bold = Typeface.create("sans-serif-medium",0)
    fun setSpeed(value: Int?) {
        contentDescription = value?.let { "Speed $it miles per hour" } ?: "Speed unavailable"
        if (value != speed) { speed = value; invalidate() }
    }
    override fun onDraw(c: Canvas) {
        val scale = min(width,height)/200f
        if (scale <= 0) return
        c.save()
        c.translate(width/2f,height/2f)
        c.scale(scale,scale)
        val value = speed
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 6f
        p.color = 0xff3d5563.toInt()
        c.drawArc(-90f,-90f,90f,90f,135f,270f,false,p)
        if (value != null) {
            p.color = Style.amber
            c.drawArc(-90f,-90f,90f,90f,135f,270f*value.coerceIn(0,100)/100f,false,p)
        }
        for (i in 0..50) {
            val angle = Math.toRadians(135.0+5.4*i)
            val x = cos(angle).toFloat()
            val y = sin(angle).toFloat()
            val major = i%5 == 0
            p.strokeWidth = if(major) 2f else 1f
            p.color = if(value!=null && i*2<=value) Style.amber else if(major) Style.muted else 0xff536d7d.toInt()
            val r = if(major) 70f else 76f
            c.drawLine(x*r,y*r,x*81,y*81,p)
        }
        p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER
        p.typeface = bold
        p.textSize = if((value ?: 0)>99) 55f else 74f
        p.color = if(value!=null) Color.WHITE else Style.muted
        c.drawText(value?.toString() ?: "—",0f,19f,p)
        p.color = Style.amber
        p.textSize = 14f
        c.drawText("M P H",0f,44f,p)
        p.textSize = 12f
        p.color = Style.muted
        c.drawText("0",-58f,82f,p)
        c.drawText("100",58f,82f,p)
        c.restore()
    }
}

/** One phone observation per second. Missing seconds break the trace. */
private class SpeedTrace(context: Context) : View(context) {
    private val values = IntArray(60) { -1 }
    private val seconds = LongArray(60) { -1 }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private var now = 0L
    private var peak = -1

    fun sample(nowMs: Long, observedMs: Long?, mph: Int?): Int? {
        now = nowMs / 1000
        if (observedMs != null && observedMs in 0..nowMs && mph != null && nowMs-observedMs<60000) {
            val sec = observedMs / 1000
            val index = (sec%60).toInt()
            if (sec >= seconds[index]) {
                seconds[index] = sec
                values[index] = mph
            }
        }
        peak = -1
        for (i in seconds.indices) if (seconds[i]>=0 && now-seconds[i] in 0..59)
            peak = max(peak,values[i])
        invalidate()
        return peak.takeIf { it>=0 }
    }

    override fun onDraw(canvas: Canvas) {
        val bottom = height - 6*density
        val range = max(10, ((peak+9)/10)*10)
        paint.strokeWidth = density
        paint.color = 0xff30424f.toInt()
        for (step in 0..2) {
            val y = bottom - step*(bottom-12*density)/2
            canvas.drawLine(0f,y,width.toFloat(),y,paint)
        }
        if (peak<0) {
            paint.color = Style.muted
            paint.textSize = 12*density
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("Waiting for speed data",width/2f,height*.61f,paint)
            return
        }
        var previous = false
        var oldY = 0f
        val dx = (width-8*density)/59f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 2*density
        paint.color = 0xff79e1bd.toInt()
        for (i in 0..59) {
            val sec = now-59+i
            if (sec < 0) continue
            val slot = (sec%60).toInt()
            if (seconds[slot]!=sec) { previous=false;continue }
            val x = 4*density+dx*i
            val y = bottom-(bottom-12*density)*values[slot]/range
            if (previous) canvas.drawLine(x-dx,oldY,x,y,paint)
            canvas.drawCircle(x,y,if (i==59) 3.5f*density else 1.5f*density,paint)
            oldY=y
            previous=true
        }
    }
}
