@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.glass.player

import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.*

class Snap(val g: FloatArray, val bass: Float, val treble: Float, val pre: Float, val surround: Float, val expand: Float,
           val amt: Float, val air: Float, val vbass: Float, val warm: Float, val balance: Float, val level: Float,
           val rvOn: Boolean, val rv: FloatArray, val orig: Boolean, val mode: Int, val dither: Boolean, val mono: Boolean)

object Dsp {
    val bands = mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    val freqs = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
    val bass = mutableFloatStateOf(0f)       // dB
    val treble = mutableFloatStateOf(0f)     // dB
    val preamp = mutableFloatStateOf(0f)     // dB
    val surround = mutableFloatStateOf(0f)
    val expand = mutableFloatStateOf(0f)
    val amt = mutableFloatStateOf(0.5f)
    val air = mutableFloatStateOf(0f)
    val vbass = mutableFloatStateOf(0f)
    val vcut = mutableFloatStateOf(100f)     // virtual bass cutoff Hz (60..150)
    val warm = mutableFloatStateOf(0f)
    val balance = mutableFloatStateOf(0f)    // -1..1
    val leveler = mutableFloatStateOf(0.6f)
    val rv = mutableStateListOf(0.5f, 0.9f, 0.3f, 0.1f, 0.2f, 0.4f, 0.22f)
    var rvOn by mutableStateOf(false)
    var rvPreset by mutableStateOf("Studio")
    var orig by mutableStateOf(false)
    var dither by mutableStateOf(true)
    var mono by mutableStateOf(false)
    var onSurround by mutableStateOf(true)
    var onExpand by mutableStateOf(true)
    var onAir by mutableStateOf(true)
    var onVBass by mutableStateOf(true)
    var onWarm by mutableStateOf(true)
    var onLevel by mutableStateOf(false)
    var mode by mutableIntStateOf(0)
    var profile by mutableIntStateOf(0)      // 0 speaker, 1 wired, 2 bluetooth
    val modes = listOf("Off", "Headphone 3D", "Speaker 3D", "Wide stage", "8D")
    var customs by mutableStateOf(listOf<Pair<String, List<Float>>>())
    @Volatile var snap = Snap(FloatArray(10), 0f, 0f, 0f, 0f, 0f, 0.5f, 0f, 0f, 0f, 0f, 0f, false, FloatArray(7), false, 0, true, false)
    private lateinit var sp: SharedPreferences

    // order: damp, filter, fade, pre-delay, pre-delay mix, size, mix
    val rvPresets = linkedMapOf(
        "Auditorium" to floatArrayOf(0.4f, 0.8f, 0.5f, 0.3f, 0.3f, 0.7f, 0.3f),
        "Bathroom" to floatArrayOf(0.7f, 0.95f, 0.35f, 0.02f, 0.1f, 0.15f, 0.3f),
        "Cathedral" to floatArrayOf(0.3f, 0.7f, 0.9f, 0.5f, 0.2f, 1f, 0.4f),
        "Concert hall" to floatArrayOf(0.4f, 0.8f, 0.75f, 0.35f, 0.25f, 0.85f, 0.35f),
        "Echo" to floatArrayOf(0.3f, 0.9f, 0.3f, 0.6f, 0.6f, 0.5f, 0.35f),
        "Great Hall" to floatArrayOf(0.5f, 0.8f, 0.7f, 0.4f, 0.3f, 0.9f, 0.35f),
        "Light Reverb" to floatArrayOf(0.5f, 0.9f, 0.2f, 0.1f, 0.2f, 0.3f, 0.2f),
        "Plate" to floatArrayOf(0.2f, 0.95f, 0.5f, 0.05f, 0.1f, 0.35f, 0.3f),
        "Scene" to floatArrayOf(0.4f, 0.85f, 0.4f, 0.2f, 0.3f, 0.55f, 0.28f),
        "Small Room" to floatArrayOf(0.6f, 0.9f, 0.15f, 0.05f, 0.2f, 0.2f, 0.25f),
        "Stadium" to floatArrayOf(0.35f, 0.75f, 0.8f, 0.55f, 0.4f, 1f, 0.4f),
        "Studio" to floatArrayOf(0.5f, 0.9f, 0.3f, 0.1f, 0.2f, 0.4f, 0.22f)
    )
    val presets = linkedMapOf(
        "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass Booster" to floatArrayOf(8f, 7f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f),
        "Treble Booster" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 1f, 3f, 5f, 7f, 8f),
        "Bass+Treble" to floatArrayOf(7f, 6f, 3f, 0f, -2f, -2f, 0f, 3f, 6f, 7f),
        "Loudness" to floatArrayOf(6f, 4f, 0f, 0f, -1f, 0f, -1f, 0f, 4f, 5f),
        "Rock" to floatArrayOf(4f, 3f, 2f, -1f, -2f, -1f, 2f, 3f, 4f, 4f),
        "Pop" to floatArrayOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, -1f, 1f, 2f),
        "Vocal" to floatArrayOf(-2f, -2f, -1f, 1f, 3f, 4f, 3f, 1f, 0f, -1f),
        "Electronic" to floatArrayOf(5f, 4f, 1f, 0f, -2f, 2f, 1f, 3f, 4f, 5f),
        "Classical" to floatArrayOf(4f, 3f, 2f, 1f, -1f, -1f, 0f, 2f, 3f, 4f),
        "Acoustic" to floatArrayOf(4f, 4f, 3f, 1f, 1f, 1f, 3f, 3f, 3f, 2f),
        "Dance" to floatArrayOf(6f, 5f, 2f, 0f, 0f, -2f, -3f, -2f, 3f, 4f),
        "Hip-Hop" to floatArrayOf(5f, 5f, 2f, 3f, -1f, -1f, 2f, -1f, 2f, 3f),
        "Jazz" to floatArrayOf(3f, 2f, 1f, 2f, -2f, -2f, 0f, 1f, 2f, 3f),
        "Metal" to floatArrayOf(4f, 3f, 0f, 0f, -1f, 0f, 3f, 5f, 4f, 3f),
        "Latin" to floatArrayOf(3f, 1f, 0f, 0f, -1f, -1f, -1f, 0f, 2f, 4f),
        "R&B" to floatArrayOf(3f, 7f, 6f, 1f, -2f, -1f, 2f, 2f, 3f, 3f),
        "Lounge" to floatArrayOf(-3f, -1f, 1f, 3f, 4f, 3f, 0f, -2f, 2f, 1f),
        "Podcast" to floatArrayOf(-4f, -3f, 0f, 3f, 5f, 5f, 4f, 2f, 0f, -2f),
        "Small speakers" to floatArrayOf(0f, 0f, 3f, 4f, 2f, 0f, 0f, 1f, 2f, 2f),
        "Earbuds" to floatArrayOf(3f, 3f, 1f, 0f, -1f, 0f, 1f, 2f, 2f, 1f),
        "Party" to floatArrayOf(6f, 5f, 3f, 1f, 0f, 0f, 1f, 3f, 5f, 5f),
        "Live" to floatArrayOf(-2f, 0f, 2f, 3f, 3f, 3f, 3f, 2f, 1f, 1f)
    )

    private fun csv(): String {
        val f = listOf(bass.floatValue, treble.floatValue, preamp.floatValue, surround.floatValue, expand.floatValue, amt.floatValue,
            air.floatValue, vbass.floatValue, warm.floatValue, balance.floatValue, leveler.floatValue)
        val b = listOf(rvOn, orig, dither, mono, onSurround, onExpand, onAir, onVBass, onWarm, onLevel).map { if (it) 1f else 0f } + mode.toFloat()
        return (bands + f + rv + b).joinToString(",")
    }

    private fun applyCsv(v: List<Float>) {
        for (i in 0 until 10) bands[i] = v[i]
        bass.floatValue = v[10]; treble.floatValue = v[11]; preamp.floatValue = v[12]; surround.floatValue = v[13]; expand.floatValue = v[14]
        amt.floatValue = v[15]; air.floatValue = v[16]; vbass.floatValue = v[17]; warm.floatValue = v[18]
        balance.floatValue = v[19]; leveler.floatValue = v[20]
        for (i in 0 until 7) rv[i] = v[21 + i]
        rvOn = v[28] > 0.5f; orig = v[29] > 0.5f; dither = v[30] > 0.5f; mono = v[31] > 0.5f
        onSurround = v[32] > 0.5f; onExpand = v[33] > 0.5f; onAir = v[34] > 0.5f; onVBass = v[35] > 0.5f
        onWarm = v[36] > 0.5f; onLevel = v[37] > 0.5f; mode = v[38].toInt()
    }

    fun changed() {
        snap = Snap(bands.toFloatArray(), bass.floatValue, treble.floatValue, preamp.floatValue,
            if (onSurround) surround.floatValue else 0f, if (onExpand) expand.floatValue else 0f, amt.floatValue,
            if (onAir) air.floatValue else 0f, if (onVBass) vbass.floatValue else 0f, if (onWarm) warm.floatValue else 0f,
            balance.floatValue, if (onLevel) leveler.floatValue else 0f, rvOn, rv.toFloatArray(), orig, mode, dither, mono)
        Fx.changed()
        if (::sp.isInitialized) sp.edit().putString("dsp3_$profile", csv()).putString("rvp", rvPreset).putFloat("vcut", vcut.floatValue).apply()
    }

    fun load(p: SharedPreferences, prof: Int) {
        sp = p
        profile = prof
        p.getString("dsp3_$prof", null)?.split(",")?.map { it.toFloatOrNull() ?: 0f }?.let { if (it.size >= 39) applyCsv(it) }
        rvPreset = p.getString("rvp", "Studio") ?: "Studio"
        vcut.floatValue = p.getFloat("vcut", 100f)
        Fx.load(p, prof)
        customs = (p.getString("cpre", "") ?: "").lines().filter { it.contains("|") }.map { ln ->
            ln.substringBefore("|") to ln.substringAfter("|").split(",").map { it.toFloatOrNull() ?: 0f }
        }.filter { it.second.size == 10 }
        changed()
    }

    fun switchProfile(i: Int) {
        if (i == profile) return
        changed()
        profile = i
        sp.getString("dsp3_$i", null)?.split(",")?.map { it.toFloatOrNull() ?: 0f }?.let { if (it.size >= 39) applyCsv(it) }
        Fx.load(sp, i)
        changed()
    }

    fun preset(n: String) { presets[n]?.forEachIndexed { i, v -> bands[i] = v }; Fx.sync10(); changed() }
    fun applyCustom(v: List<Float>) { v.forEachIndexed { i, x -> bands[i] = x }; Fx.sync10(); changed() }
    private fun saveCustoms() {
        sp.edit().putString("cpre", customs.joinToString("\n") { it.first + "|" + it.second.joinToString(",") }).apply()
    }
    fun saveCustom(name: String) {
        val k = name.trim().replace("|", "").replace("\n", "")
        if (k.isEmpty()) return
        customs = customs.filter { it.first != k } + (k to bands.toList())
        saveCustoms()
    }
    fun deleteCustom(name: String) { customs = customs.filter { it.first != name }; saveCustoms() }

    fun rvPick(n: String) {
        rvPreset = n
        val saved = sp.getString("rv_$n", null)?.split(",")?.map { it.toFloatOrNull() ?: 0f }
        val v = if (saved != null && saved.size == 7) saved else rvPresets[n]!!.toList()
        v.forEachIndexed { i, x -> rv[i] = x }
        rvOn = true; changed()
    }
    fun rvSave() { sp.edit().putString("rv_$rvPreset", rv.joinToString(",")).apply() }
    fun rvReset() {
        sp.edit().remove("rv_$rvPreset").apply()
        rvPresets[rvPreset]?.forEachIndexed { i, x -> rv[i] = x }; changed()
    }
}

class Biquad {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0; private var a1 = 0.0; private var a2 = 0.0
    private val z1 = DoubleArray(2); private val z2 = DoubleArray(2)
    private fun set(nb0: Double, nb1: Double, nb2: Double, a0: Double, na1: Double, na2: Double) {
        b0 = nb0 / a0; b1 = nb1 / a0; b2 = nb2 / a0; a1 = na1 / a0; a2 = na2 / a0
    }
    fun run(c: Int, x: Double): Double {
        val y = b0 * x + z1[c]
        z1[c] = b1 * x - a1 * y + z2[c]
        z2[c] = b2 * x - a2 * y
        return y
    }
    fun peak(fs: Double, f: Double, q: Double, db: Double) {
        val a = 10.0.pow(db / 40); val w = 2 * PI * f / fs; val cs = cos(w); val al = sin(w) / (2 * q)
        set(1 + al * a, -2 * cs, 1 - al * a, 1 + al / a, -2 * cs, 1 - al / a)
    }
    fun lowPass(fs: Double, f: Double, q: Double) {
        val w = 2 * PI * f / fs; val cs = cos(w); val al = sin(w) / (2 * q)
        set((1 - cs) / 2, 1 - cs, (1 - cs) / 2, 1 + al, -2 * cs, 1 - al)
    }
    fun highPass(fs: Double, f: Double, q: Double) {
        val w = 2 * PI * f / fs; val cs = cos(w); val al = sin(w) / (2 * q)
        set((1 + cs) / 2, -(1 + cs), (1 + cs) / 2, 1 + al, -2 * cs, 1 - al)
    }
    fun notch(fs: Double, f: Double, q: Double) {
        val w = 2 * PI * f / fs; val cs = cos(w); val al = sin(w) / (2 * q)
        set(1.0, -2 * cs, 1.0, 1 + al, -2 * cs, 1 - al)
    }
    // magnitude of the filter at frequency f (used for the response graph and automatic headroom)
    fun mag(fs: Double, f: Double): Double {
        val w = 2 * PI * f / fs
        val c1 = cos(w); val s1 = sin(w); val c2 = cos(2 * w); val s2 = sin(2 * w)
        val nr = b0 + b1 * c1 + b2 * c2; val ni = -(b1 * s1 + b2 * s2)
        val dr = 1 + a1 * c1 + a2 * c2; val di = -(a1 * s1 + a2 * s2)
        return sqrt((nr * nr + ni * ni) / (dr * dr + di * di))
    }
    fun lowShelf(fs: Double, f: Double, db: Double) {
        val a = 10.0.pow(db / 40); val w = 2 * PI * f / fs; val cs = cos(w)
        val t = 2 * sqrt(a) * (sin(w) / 2 * sqrt(2.0))
        set(a * ((a + 1) - (a - 1) * cs + t), 2 * a * ((a - 1) - (a + 1) * cs), a * ((a + 1) - (a - 1) * cs - t),
            (a + 1) + (a - 1) * cs + t, -2 * ((a - 1) + (a + 1) * cs), (a + 1) + (a - 1) * cs - t)
    }
    fun highShelf(fs: Double, f: Double, db: Double) {
        val a = 10.0.pow(db / 40); val w = 2 * PI * f / fs; val cs = cos(w)
        val t = 2 * sqrt(a) * (sin(w) / 2 * sqrt(2.0))
        set(a * ((a + 1) + (a - 1) * cs + t), -2 * a * ((a - 1) + (a + 1) * cs), a * ((a + 1) + (a - 1) * cs - t),
            (a + 1) - (a - 1) * cs + t, 2 * ((a - 1) - (a + 1) * cs), (a + 1) - (a - 1) * cs - t)
    }
}

class Comb(val buf: FloatArray) {
    var len = buf.size; private var idx = 0; private var store = 0f
    fun run(x: Float, fb: Float, damp: Float): Float {
        if (idx >= len) idx = 0
        val o = buf[idx]
        store = o * (1 - damp) + store * damp
        buf[idx] = x + store * fb
        idx++
        return o
    }
}
class AllP(private val buf: FloatArray) {
    private var idx = 0
    fun run(x: Float): Float {
        val b = buf[idx]
        val o = -x + b
        buf[idx] = x + b * 0.5f
        if (++idx >= buf.size) idx = 0
        return o
    }
}

class Reverb(private val fs: Int) {
    private val scale = fs / 44100.0
    private val ct = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
    private val at = intArrayOf(556, 441, 341, 225)
    private val cl = Array(8) { Comb(FloatArray((ct[it] * scale * 1.5).toInt() + 40)) }
    private val cr = Array(8) { Comb(FloatArray(((ct[it] + 23) * scale * 1.5).toInt() + 40)) }
    private val al = Array(4) { AllP(FloatArray((at[it] * scale).toInt() + 1)) }
    private val ar = Array(4) { AllP(FloatArray((at[it] * scale).toInt() + 24)) }
    private val pl = FloatArray((0.1 * fs).toInt() + 2)
    private val pr = FloatArray((0.1 * fs).toInt() + 2)
    private var pw = 0; private var pdLen = 1
    private var fb = 0.8f; private var dmp = 0.3f; private var wet = 0f; private var tap = 0f; private var lpA = 0.5f
    private var lpL = 0f; private var lpR = 0f
    var oL = 0f; var oR = 0f

    // v: damp, filter, fade, pre-delay, pre-delay mix, size, mix
    fun set(v: FloatArray) {
        val sc = 0.4 + v[5] * 1.1
        for (i in 0 until 8) {
            cl[i].len = (ct[i] * scale * sc).toInt().coerceIn(8, cl[i].buf.size)
            cr[i].len = ((ct[i] + 23) * scale * sc).toInt().coerceIn(8, cr[i].buf.size)
        }
        fb = (0.68f + 0.27f * v[2]).coerceAtMost(0.95f)
        dmp = v[0] * 0.85f
        lpA = exp(-2 * PI * (800.0 * 20.0.pow(v[1].toDouble())) / fs).toFloat()
        pdLen = (v[3] * 0.08 * fs).toInt().coerceIn(1, pl.size - 1)
        tap = v[4] * 0.6f
        wet = v[6] * 3f
    }

    fun process(l: Float, r: Float) {
        pl[pw] = l; pr[pw] = r
        var rp = pw - pdLen; if (rp < 0) rp += pl.size
        val dl = pl[rp]; val dr = pr[rp]
        if (++pw >= pl.size) pw = 0
        val x = (dl + dr) * 0.015f
        var a = 0f; var b = 0f
        for (i in 0 until 8) { a += cl[i].run(x, fb, dmp); b += cr[i].run(x, fb, dmp) }
        for (i in 0 until 4) { a = al[i].run(a); b = ar[i].run(b) }
        lpL = lpL * lpA + a * (1 - lpA); lpR = lpR * lpA + b * (1 - lpA)
        oL = lpL * wet + dl * tap
        oR = lpR * wet + dr * tap
    }
}

/** Software DSP: EQ, preamp, bass, treble, harmonic + virtual bass, tube warmth, air, balance, mono, stereo expand,
 *  surround, 3D modes, reverb, volume leveler, limiter and dither. Works on every phone. */
class DspProcessor : BaseAudioProcessor() {
    private var fs = 44100.0
    private var ch = 2
    private var fl = false
    private var last: Snap? = null
    private var last2: Snap2? = null
    private val f = Array(40) { Biquad() }
    private val on = BooleanArray(40)
    private val act = IntArray(40)
    private var nAct = 0
    private var pre = 1.0; private var width = 1.0; private var k = 0.0; private var hb = 0.0
    private var sp = false; private var rvOn = false; private var bypass = false; private var monoOn = false
    private var mode = 0; private var amt = 0.0; private var airX = 0.0; private var dither = true
    private var vb = 0.0; private var warm = 0.0; private var lv = 0.0; private var bal = 0.0
    private var lp1 = 0.0; private var lpa = 0.0
    private var vA = 0.0; private var vA2 = 0.0; private var vlp = 0.0; private var vlp2 = 0.0
    private var dcL = 0.0; private var dcR = 0.0; private var vdc = 0.0
    private var lvE = 0.0; private var lvG = 1.0; private var lvN = 0
    private var airA = 0.0; private val airLp = DoubleArray(2)
    private var cfA = 0.0; private var cfG = 0.0; private val cf = DoubleArray(2)
    private var phase = 0.0; private var phInc = 0.0
    private var rs = 123456789
    private val dl = FloatArray(128); private val dr = FloatArray(128)
    private var wp = 0; private var dly = 18
    private var rv: Reverb? = null
    private var xl = 0.0; private var xr = 0.0; private var yl = 0.0; private var yr = 0.0

    // look-ahead limiter: delayed audio, sliding minimum of the required gain, then a smoothed gain (instant attack ramp, slow release)
    private var limOn = true; private var ceilLin = 0.966; private var limRc = 0.0
    private var lN = 66
    private val dlyL = DoubleArray(512); private val dlyR = DoubleArray(512)
    private val gRing = DoubleArray(512)
    private val dqI = LongArray(512); private val dqV = DoubleArray(512)
    private var dqH = 0; private var dqLen = 0; private var tick = 0L
    private var ai = 0; private var gi = 0; private var gSum = 66.0; private var gEnv = 1.0
    private var grMax = 1.0

    // compressor
    private var compOn = false; private var cThr = -24.0; private var cRatio = 3.0; private var cMk = 0.0
    private var cAtt = 0.0; private var cRel = 0.0; private var cEnv = 0.0

    // crossfeed
    private var xfOn = false; private var xfAmt = 0.0; private var xfA = 0.0; private var xfN = 13
    private val xdl = DoubleArray(128); private val xdr = DoubleArray(128)
    private var xw = 0; private var xlp0 = 0.0; private var xlp1 = 0.0

    // spectrum analyzer (post-processing, 1024-point FFT)
    private val fr = DoubleArray(1024); private val fi = DoubleArray(1024)
    private val win = DoubleArray(1024) { 0.5 - 0.5 * cos(2 * PI * it / 1023.0) }
    private val rev = IntArray(1024) { i -> var r = 0; var x = i; for (b in 0 until 10) { r = (r shl 1) or (x and 1); x = x shr 1 }; r }
    private var sw = 0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val e = inputAudioFormat.encoding
        if ((e != C.ENCODING_PCM_16BIT && e != C.ENCODING_PCM_FLOAT) || inputAudioFormat.channelCount !in 1..2) return AudioFormat.NOT_SET
        fl = e == C.ENCODING_PCM_FLOAT
        fs = inputAudioFormat.sampleRate.toDouble(); ch = inputAudioFormat.channelCount
        dly = (fs * 0.0004).toInt().coerceIn(1, 100)
        lpa = exp(-2 * PI * 90.0 / fs); airA = exp(-2 * PI * 5000.0 / fs); cfA = exp(-2 * PI * 700.0 / fs)
        vA = exp(-2 * PI * 120.0 / fs); vA2 = exp(-2 * PI * 180.0 / fs)
        phInc = 2 * PI * 0.12 / fs
        rv = Reverb(inputAudioFormat.sampleRate)
        xfA = exp(-2 * PI * 700.0 / fs); xfN = (fs * 0.0003).toInt().coerceIn(1, 100)
        resetLim()
        last = null; last2 = null
        return inputAudioFormat
    }

    private fun resetLim() {
        lN = (fs * 0.0015).toInt().coerceIn(8, 480)
        java.util.Arrays.fill(dlyL, 0.0); java.util.Arrays.fill(dlyR, 0.0); java.util.Arrays.fill(gRing, 1.0)
        gSum = lN.toDouble(); gEnv = 1.0; dqH = 0; dqLen = 0; tick = 0L; ai = 0; gi = 0; grMax = 1.0
    }

    override fun onFlush() { dl.fill(0f); dr.fill(0f); java.util.Arrays.fill(xdl, 0.0); java.util.Arrays.fill(xdr, 0.0); resetLim(); cEnv = 0.0; last = null; last2 = null }

    private fun rebuild(s: Snap, s2: Snap2) {
        last = s; last2 = s2
        Fx.buildFilters(fs, s, s2, f, on)
        nAct = 0
        for (i in 0 until 40) if (on[i]) act[nAct++] = i
        warm = s.warm.toDouble()
        // user preamp + ReplayGain + automatic headroom measured from the real EQ curve
        pre = 10.0.pow((s.pre + s2.gainDb - s2.head) / 20.0)
        hb = max(s.bass.toDouble(), 0.0) / 12.0 * 0.5
        airX = s.air * 0.12
        vA = exp(-2 * PI * Dsp.vcut.floatValue / fs); vA2 = exp(-2 * PI * Dsp.vcut.floatValue * 1.6 / fs)
        vb = s.vbass.toDouble(); lv = s.level.toDouble(); bal = s.balance.toDouble(); monoOn = s.mono
        mode = s.mode; amt = s.amt.toDouble(); dither = s.dither
        width = (1.0 + 2.0 * s.expand) * (1.0 + 1.0 * s.surround)
        k = 0.6 * s.surround
        when (mode) {
            1 -> width *= 1.0 + 0.3 * amt
            2 -> { k += 0.5 * amt; width *= 1.0 + 1.2 * amt }
            3 -> { k += 0.2 * amt; width *= 1.0 + 2.0 * amt }
        }
        cfG = if (mode == 1) 0.55 * amt else 0.0
        sp = width > 1.001 || k > 0.001
        rvOn = s.rvOn; bypass = s.orig
        rv?.set(s.rv)
        // limiter
        if (s2.limOn && !limOn) resetLim()
        limOn = s2.limOn
        ceilLin = 10.0.pow(s2.ceilDb / 20.0)
        limRc = exp(-1.0 / (s2.rel.coerceAtLeast(5f) * 0.001 * fs))
        // compressor
        compOn = s2.compOn; cThr = s2.thr.toDouble(); cRatio = s2.ratio.toDouble().coerceAtLeast(1.0); cMk = s2.mk.toDouble()
        cAtt = exp(-1.0 / (s2.att.coerceAtLeast(0.5f) * 0.001 * fs)); cRel = exp(-1.0 / (s2.crel.coerceAtLeast(5f) * 0.001 * fs))
        // crossfeed
        xfOn = s2.xfOn; xfAmt = 0.7 * s2.xf
    }

    private fun rnd(): Double {
        rs = rs xor (rs shl 13); rs = rs xor (rs ushr 17); rs = rs xor (rs shl 5)
        return (rs and 0x7fffffff) / 2147483647.0
    }

    private fun frame(st: Boolean) {
        var l = xl * pre
        var r = if (st) xr * pre else l
        for (j in 0 until nAct) { val b = f[act[j]]; l = b.run(0, l); if (st) r = b.run(1, r) }
        if (hb > 0) {
            lp1 = lp1 * lpa + (l + r) * 0.5 * (1 - lpa)
            val h = tanh(3.0 * lp1) * hb
            l += h; r += h
        }
        if (vb > 0) {
            // psychoacoustic bass: harmonics of the low band (odd via tanh, even via rectifier) make bass audible on small drivers
            vlp += ((l + r) * 0.5 - vlp) * (1 - vA)
            val sat = tanh(6.0 * vlp)
            vlp2 += (sat - vlp2) * (1 - vA2)
            val rect = abs(vlp) * 2.0
            vdc += (rect - vdc) * 0.002
            val h = ((sat - vlp2) * 0.8 + (rect - vdc) * 0.6) * vb * 1.2
            l += h; r += h
        }
        if (warm > 0) {
            // gentle even-harmonic warmth (kept low so it never sounds gritty)
            val d1 = l * l; dcL += (d1 - dcL) * 0.001; l += warm * 0.3 * (d1 - dcL)
            if (st) { val d2 = r * r; dcR += (d2 - dcR) * 0.001; r += warm * 0.3 * (d2 - dcR) }
        }
        if (airX > 0) {
            airLp[0] += (l - airLp[0]) * (1 - airA)
            l += tanh(4.0 * (l - airLp[0])) * airX
            if (st) { airLp[1] += (r - airLp[1]) * (1 - airA); r += tanh(4.0 * (r - airLp[1])) * airX }
        }
        if (st && monoOn) { val m = (l + r) / 2; l = m; r = m }
        if (st && xfOn) {
            // crossfeed: a low-passed, slightly delayed copy of the opposite channel (more natural on headphones)
            xdl[xw] = l; xdr[xw] = r
            val ri = (xw - xfN) and 127
            xlp0 += (xdr[ri] - xlp0) * (1 - xfA); xlp1 += (xdl[ri] - xlp1) * (1 - xfA)
            xw = (xw + 1) and 127
            val g = 1.0 / (1.0 + xfAmt * 0.5)
            l = (l + xlp0 * xfAmt) * g; r = (r + xlp1 * xfAmt) * g
        }
        if (st && (sp || mode != 0)) {
            val m = (l + r) / 2; val d = (l - r) / 2 * width
            l = m + d; r = m - d
            dl[wp] = l.toFloat(); dr[wp] = r.toFloat()
            val rp = (wp - dly) and 127
            var ol = l - k * dr[rp]; var orr = r - k * dl[rp]
            if (mode == 1) {
                cf[0] += (dr[rp] - cf[0]) * (1 - cfA); cf[1] += (dl[rp] - cf[1]) * (1 - cfA)
                ol += cf[0] * cfG; orr += cf[1] * cfG
            } else if (mode == 4) {
                phase += phInc; if (phase > 2 * PI) phase -= 2 * PI
                val p = sin(phase) * amt
                val a = (p + 1.0) * PI / 4
                val gl = cos(a) * 1.4142; val gr = sin(a) * 1.4142
                val n = (abs(p) * dly * 1.5).toInt().coerceIn(0, 120)
                val fi2 = (wp - n) and 127
                if (p > 0) { ol = dl[fi2] * gl; orr = r * gr } else { ol = l * gl; orr = dr[fi2] * gr }
            }
            val g = 1.0 / (1.0 + k * 0.5 + cfG * 0.5)
            l = ol * g; r = orr * g
            wp = (wp + 1) and 127
        }
        if (st && rvOn) {
            val rr = rv
            if (rr != null) { rr.process(l.toFloat(), r.toFloat()); l += rr.oL; r += rr.oR }
        }
        if (!st) r = l
        if (compOn) {
            val pk = max(abs(l), abs(r))
            val lvl = 8.685889638065035 * ln(pk + 1e-9)
            val over = lvl - cThr
            val kn = 6.0
            val gr = if (2 * over < -kn) 0.0 else if (2 * abs(over) <= kn) (1 - 1 / cRatio) * (over + kn / 2) * (over + kn / 2) / (2 * kn) else (1 - 1 / cRatio) * over
            val c = if (gr > cEnv) cAtt else cRel
            cEnv = gr + c * (cEnv - gr)
            val g = exp((cMk - cEnv) * 0.11512925464970229)
            l *= g; r *= g
        }
        if (lv > 0) {
            lvE += ((l * l + r * r) * 0.5 - lvE) * 0.0003
            if (++lvN >= 256) {
                lvN = 0
                val rms = sqrt(lvE)
                if (rms > 0.005) lvG += ((0.12 / rms).coerceIn(0.5, 3.0).pow(lv) - lvG) * 0.02
            }
            l *= lvG; r *= lvG
        } else lvG = 1.0
        if (st) { if (bal > 0) l *= 1 - bal else if (bal < 0) r *= 1 + bal }
        if (limOn) {
            val pk = max(abs(l), abs(r))
            val req = if (pk > ceilLin) ceilLin / pk else 1.0
            while (dqLen > 0 && dqV[(dqH + dqLen - 1) and 511] >= req) dqLen--
            val ti = (dqH + dqLen) and 511
            dqI[ti] = tick; dqV[ti] = req; dqLen++
            while (dqI[dqH] <= tick - lN) { dqH = (dqH + 1) and 511; dqLen-- }
            val mn = dqV[dqH]
            gEnv = if (mn < gEnv) mn else gEnv + (mn - gEnv) * (1 - limRc)
            gSum += gEnv - gRing[gi]; gRing[gi] = gEnv
            if (++gi >= lN) gi = 0
            dlyL[ai] = l; dlyR[ai] = r
            if (++ai >= lN) ai = 0
            val g = gSum / lN
            if (g < grMax) grMax = g
            l = dlyL[ai] * g; r = dlyR[ai] * g
            tick++
        }
        yl = l.coerceIn(-1.0, 1.0); yr = r.coerceIn(-1.0, 1.0)
        if (Fx.specWanted) {
            fr[sw] = (yl + yr) * 0.5 * win[sw]
            if (++sw >= 1024) { sw = 0; analyze() }
        }
    }

    private fun fft() {
        for (i in 0 until 1024) { val j = rev[i]; if (j > i) { val t = fr[i]; fr[i] = fr[j]; fr[j] = t } }
        var len = 2
        while (len <= 1024) {
            val ang = -2 * PI / len
            val wr = cos(ang); val wi = sin(ang)
            val half = len / 2
            var i = 0
            while (i < 1024) {
                var cr = 1.0; var ci = 0.0
                for (q in 0 until half) {
                    val ur = fr[i + q]; val ui = fi[i + q]
                    val xr = fr[i + q + half]; val xi = fi[i + q + half]
                    val vr = xr * cr - xi * ci; val vi = xr * ci + xi * cr
                    fr[i + q] = ur + vr; fi[i + q] = ui + vi
                    fr[i + q + half] = ur - vr; fi[i + q + half] = ui - vi
                    val ncr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = ncr
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun analyze() {
        java.util.Arrays.fill(fi, 0.0)
        fft()
        val out = Fx.spec
        val binHz = fs / 1024.0
        for (b in 0 until 32) {
            val f0 = 20.0 * 10.0.pow(3.0 * b / 32.0); val f1 = 20.0 * 10.0.pow(3.0 * (b + 1) / 32.0)
            var k0 = (f0 / binHz).toInt(); var k1 = (f1 / binHz).toInt()
            if (k0 < 1) k0 = 1
            if (k1 > 512) k1 = 512
            if (k1 <= k0) k1 = k0 + 1
            var m = 0.0
            for (j in k0 until k1) { val a = sqrt(fr[j] * fr[j] + fi[j] * fi[j]); if (a > m) m = a }
            val lvl = 20.0 * log10(m / 256.0 + 1e-9)
            val v = ((lvl + 80.0) / 80.0).coerceIn(0.0, 1.0).toFloat()
            out[b] = if (v > out[b]) v else out[b] * 0.82f + v * 0.18f
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val s = Dsp.snap
        val s2 = Fx.snap
        if (s !== last || s2 !== last2) rebuild(s, s2)
        val out = replaceOutputBuffer(inputBuffer.remaining())
        if (bypass) { out.put(inputBuffer); out.flip(); Fx.gr = 0f; Fx.cgr = 0f; return }
        val st = ch == 2
        val bps = if (fl) 4 else 2
        while (inputBuffer.remaining() >= bps * ch) {
            if (fl) { xl = inputBuffer.float.toDouble(); xr = if (st) inputBuffer.float.toDouble() else xl }
            else { xl = inputBuffer.short / 32768.0; xr = if (st) inputBuffer.short / 32768.0 else xl }
            frame(st)
            if (fl) {
                out.putFloat(yl.toFloat()); if (st) out.putFloat(yr.toFloat())
            } else {
                val d1 = if (dither) (rnd() - rnd()) / 32768.0 else 0.0
                out.putShort(((yl + d1).coerceIn(-1.0, 1.0) * 32767).toInt().toShort())
                if (st) {
                    val d2 = if (dither) (rnd() - rnd()) / 32768.0 else 0.0
                    out.putShort(((yr + d2).coerceIn(-1.0, 1.0) * 32767).toInt().toShort())
                }
            }
        }
        out.flip()
        // meters for the UI (limiter and compressor gain reduction in dB, with a short hold)
        val gdb = if (grMax < 0.9999) (-8.685889638065035 * ln(grMax)).toFloat() else 0f
        Fx.gr = if (gdb > Fx.gr) gdb else Fx.gr * 0.9f + gdb * 0.1f
        grMax = 1.0
        Fx.cgr = cEnv.toFloat()
    }
}
