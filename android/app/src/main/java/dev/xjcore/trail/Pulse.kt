package dev.xjcore.trail
import kotlin.math.*

data class PulseSample(val sec:Double,val a:DoubleArray)
data class Spectrum(val rate:Double,val rms:Double,val bins:DoubleArray,val peak:Double,val quality:Double,val usable:Boolean)
object Pulse {
    // Timestamp-aware Hann periodogram, 0.25 Hz spacing. Limit the search
    // to the stationary idle band, well below the effective Nyquist limit.
    fun analyze(samples:List<PulseSample>):Spectrum? {
        if(samples.size<3)return null
        val span=samples.last().sec-samples.first().sec
        if(span<2.8)return null
        val dt=samples.zipWithNext{a,b->b.sec-a.sec}.sorted()
        if(dt.first()<=0)return null
        val rate=min((samples.size-1)/span,1/dt[dt.size/2])
        val mean=DoubleArray(3){k->samples.map{it.a[k]}.average()}
        val values=samples.map{p->DoubleArray(3){p.a[it]-mean[it]}}
        val rms=sqrt(values.sumOf{v->v.sumOf{it*it}}/samples.size)
        val limit=min(65.0,rate*.42)
        val valid=limit>=45 && dt.last()<.035
        val bins=DoubleArray(261)
        if(valid)for(i in samples.indices){
            val t=samples[i].sec-samples.first().sec
            val weight=.5-.5*cos(2*PI*t/span)
            for(k in 0..2)values[i][k]*=weight
        }
        if(valid)for(b in 40..(limit*4).toInt()){
            val re=DoubleArray(3);val im=DoubleArray(3)
            for(i in samples.indices){
                val angle=PI*.5*b*(samples[i].sec-samples.first().sec)
                val c=cos(angle);val s=sin(angle)
                for(k in 0..2){re[k]+=values[i][k]*c;im[k]+=values[i][k]*s}
            }
            for(k in 0..2)bins[b]+=re[k]*re[k]+im[k]*im[k]
        }
        val j=bins.indices.maxBy{bins[it]}
        val q=(j-3..j+3).sumOf{bins.getOrNull(it)?:0.0}/max(1e-12,bins.sum())
        return Spectrum(rate,rms,bins,j*.25,q,valid && j>41 && j<limit*4-2)
    }
    class Gate {
        private var run=0
        fun accept(hit:Boolean):Boolean { run=if(hit)run+1 else 0;return run>=3 }
    }
    fun candidate(s:Spectrum,baseline:Double,spin:Double)=s.usable && s.quality>.28 && s.rms>max(.14,baseline*4) && spin<.08
}
