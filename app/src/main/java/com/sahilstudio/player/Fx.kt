package com.sahilstudio.player

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import kotlin.math.*

/** One parametric EQ band. type: 0 peak, 1 low shelf, 2 high shelf, 3 low-pass, 4 high-pass, 5 notch. */
data class Peq(val type: Int, val f: Float, val g: Float, val q: Float, val on: Boolean = true)

/** Everything the audio thread needs besides [Snap]. Immutable, swapped as a whole. */
data class Snap2(
    val eqMode: Int, val nb: Int, val gg: FloatArray, val peq: List<Peq>,
    val limOn: Boolean, val ceilDb: Float, val rel: Float,
    val compOn: Boolean, val thr: Float, val ratio: Float, val att: Float, val crel: Float, val mk: Float,
    val xfOn: Boolean, val xf: Float, val gainDb: Float, val head: Float
)

object Fx {
    val F5 = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
    val F15 = doubleArrayOf(25.0, 40.0, 63.0, 100.0, 160.0, 250.0, 400.0, 630.0, 1000.0, 1600.0, 2500.0, 4000.0, 6300.0, 10000.0, 16000.0)
    val F31 = doubleArrayOf(20.0, 25.0, 31.5, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0, 250.0, 315.0, 400.0, 500.0, 630.0,
        800.0, 1000.0, 1250.0, 1600.0, 2000.0, 2500.0, 3150.0, 4000.0, 5000.0, 6300.0, 8000.0, 10000.0, 12500.0, 16000.0, 20000.0)
    val peqTypes = listOf("Peak", "Low shelf", "High shelf", "Low-pass", "High-pass", "Notch")
    val counts = listOf(5, 10, 15, 31)

    // equalizer layout
    var eqMode by mutableIntStateOf(0)          // 0 graphic, 1 parametric
    var nb by mutableIntStateOf(10)             // graphic band count: 5, 10, 15 or 31
    val g5 = mutableStateListOf(0f, 0f, 0f, 0f, 0f)
    val g15 = mutableStateListOf<Float>().apply { for (i in 0 until 15) add(0f) }
    val g31 = mutableStateListOf<Float>().apply { for (i in 0 until 31) add(0f) }
    val peq = mutableStateListOf<Peq>()

    // dynamics
    var limOn by mutableStateOf(true)
    var ceilDb by mutableFloatStateOf(-0.3f)
    var limRel by mutableFloatStateOf(50f)
    var compOn by mutableStateOf(false)
    var thr by mutableFloatStateOf(-24f)
    var ratio by mutableFloatStateOf(3f)
    var att by mutableFloatStateOf(10f)
    var crel by mutableFloatStateOf(150f)
    var mk by mutableFloatStateOf(0f)
    var autoHead by mutableStateOf(true)

    // crossfeed
    var xfOn by mutableStateOf(false)
    var xf by mutableFloatStateOf(0.5f)

    // ReplayGain (0 off, 1 track, 2 album)
    var rgMode by mutableIntStateOf(0)
    var rgPre by mutableFloatStateOf(0f)
    var rgNo by mutableFloatStateOf(0f)
    var rgDb by mutableStateOf<Float?>(null)

    // per-song EQ
    var perSong by mutableStateOf(false)
    var songEqVer by mutableIntStateOf(0)

    // read-only values for the UI
    var headDb by mutableFloatStateOf(0f)
    var peakDb by mutableFloatStateOf(0f)
    var ver by mutableIntStateOf(0)

    @Volatile var snap = Snap2(0, 10, FloatArray(10), emptyList(), true, -0.3f, 50f, false, -24f, 3f, 10f, 150f, 0f, false, 0.5f, 0f, 0f)
    @Volatile var gr = 0f
    @Volatile var cgr = 0f
    @Volatile var specUsers = 0
    val specWanted: Boolean get() = specUsers > 0
    /** Screens that draw the spectrum call this with true when they appear and false when they leave. */
    fun specUse(on: Boolean) { specUsers = max(0, specUsers + (if (on) 1 else -1)) }
    val spec = FloatArray(32)

    private lateinit var sp: SharedPreferences
    private var prof = 0
    private val tmpF = Array(40) { Biquad() }
    private val tmpOn = BooleanArray(40)
    private var baseEq: List<Float>? = null

    fun freqsFor(n: Int): DoubleArray = when (n) { 5 -> F5; 15 -> F15; 31 -> F31; else -> Dsp.freqs }
    fun qFor(n: Int): Double = when (n) { 5 -> 0.67; 15 -> 2.14; 31 -> 4.32; else -> 1.41 }
    fun gain(n: Int, i: Int): Float = when (n) { 5 -> g5[i]; 15 -> g15[i]; 31 -> g31[i]; else -> Dsp.bands[i] }
    fun setGain(n: Int, i: Int, v: Float) {
        val x = v.coerceIn(-12f, 12f)
        when (n) { 5 -> g5[i] = x; 15 -> g15[i] = x; 31 -> g31[i] = x; else -> Dsp.bands[i] = x }
        Dsp.changed()
    }

    fun resample(src: FloatArray, from: DoubleArray, to: DoubleArray): FloatArray = FloatArray(to.size) { i ->
        val x = ln(to[i])
        if (x <= ln(from[0])) src[0]
        else if (x >= ln(from[from.size - 1])) src[src.size - 1]
        else {
            var j = 0
            while (j < from.size - 2 && ln(from[j + 1]) < x) j++
            val x0 = ln(from[j]); val x1 = ln(from[j + 1])
            src[j] + (src[j + 1] - src[j]) * ((x - x0) / (x1 - x0)).toFloat()
        }
    }

    /** Copies the 10-band curve into the 5/15/31-band layouts (used when a preset is applied). */
    fun sync10() {
        val src = FloatArray(10) { Dsp.bands[it] }
        resample(src, Dsp.freqs, F5).forEachIndexed { i, v -> g5[i] = v }
        resample(src, Dsp.freqs, F15).forEachIndexed { i, v -> g15[i] = v }
        resample(src, Dsp.freqs, F31).forEachIndexed { i, v -> g31[i] = v }
    }

    fun seedPeq() {
        peq.clear()
        peq.add(Peq(1, 80f, 0f, 0.7f)); peq.add(Peq(0, 250f, 0f, 1f)); peq.add(Peq(0, 1000f, 0f, 1f))
        peq.add(Peq(0, 3500f, 0f, 1f)); peq.add(Peq(0, 8000f, 0f, 1f)); peq.add(Peq(2, 12000f, 0f, 0.7f))
    }

    fun setMode(m: Int) {
        eqMode = m
        if (m == 1 && peq.isEmpty()) seedPeq()
        Dsp.changed()
    }

    fun setCount(n: Int) { nb = n; Dsp.changed() }

    fun setPeq(i: Int, b: Peq) { if (i in 0 until peq.size) { peq[i] = b; Dsp.changed() } }
    fun addPeq() { if (peq.size < 16) { peq.add(Peq(0, 1000f, 0f, 1f)); Dsp.changed() } }
    fun removePeq(i: Int) { if (peq.size > 1 && i in 0 until peq.size) { peq.removeAt(i); Dsp.changed() } }

    fun resetEq() {
        for (i in 0 until 10) Dsp.bands[i] = 0f
        sync10()
        seedPeq()
        Dsp.changed()
    }

    /** Builds every filter of the chain. Indexes 0..31 hold the EQ, 32..37 hold bass, treble, air and warmth. */
    fun buildFilters(fs: Double, s: Snap, s2: Snap2, f: Array<Biquad>, on: BooleanArray) {
        java.util.Arrays.fill(on, false)
        val nyq = fs * 0.45
        if (s2.eqMode == 0) {
            val fr = freqsFor(s2.nb); val q = qFor(s2.nb)
            val n = min(fr.size, s2.gg.size)
            for (i in 0 until n) {
                val g = s2.gg[i]
                f[i].peak(fs, min(fr[i], nyq), q, g.toDouble())
                on[i] = abs(g) > 0.05f
            }
        } else {
            val n = min(s2.peq.size, 32)
            for (j in 0 until n) {
                val b = s2.peq[j]
                val fq = min(b.f.toDouble(), nyq); val q = b.q.toDouble().coerceIn(0.1, 20.0); val g = b.g.toDouble()
                when (b.type) {
                    0 -> f[j].peak(fs, fq, q, g)
                    1 -> f[j].lowShelf(fs, fq, g)
                    2 -> f[j].highShelf(fs, fq, g)
                    3 -> f[j].lowPass(fs, fq, q)
                    4 -> f[j].highPass(fs, fq, q)
                    else -> f[j].notch(fs, fq, q)
                }
                on[j] = b.on && (b.type >= 3 || abs(g) > 0.05)
            }
        }
        val bd = s.bass.toDouble(); val td = s.treble.toDouble()
        f[32].lowShelf(fs, 100.0, bd * 1.25); f[33].peak(fs, 55.0, 1.0, bd * 0.5)
        on[32] = abs(bd) > 0.05; on[33] = on[32]
        f[34].highShelf(fs, 6000.0, td * 1.2); f[35].peak(fs, 12000.0, 0.8, td * 0.4)
        on[34] = abs(td) > 0.05; on[35] = on[34]
        f[36].highShelf(fs, 10000.0, s.air * 9.0); on[36] = s.air > 0.02f
        f[37].highShelf(fs, 8000.0, -4.0 * s.warm); on[37] = s.warm > 0.02f
    }

    /** Combined EQ response in dB from 20 Hz to 20 kHz (log spaced), for the graph. */
    fun response(n: Int): FloatArray {
        buildFilters(48000.0, Dsp.snap, snap, tmpF, tmpOn)
        return FloatArray(n) { k ->
            val fq = 20.0 * 1000.0.pow(k / (n - 1.0))
            var m = 1.0
            for (i in 0 until 40) if (tmpOn[i]) m *= tmpF[i].mag(48000.0, fq)
            (20.0 * log10(m + 1e-12)).toFloat()
        }
    }

    private fun rgTotal(): Float = if (rgMode == 0) 0f else (rgPre + (rgDb ?: rgNo)).coerceIn(-20f, 15f)

    /** Call after any change to the state above. Builds the snapshot for the audio thread and saves it. */
    fun changed() {
        val fr = freqsFor(nb)
        val gg = FloatArray(fr.size) { gain(nb, it) }
        val base = Snap2(eqMode, nb, gg, peq.toList(), limOn, ceilDb, limRel, compOn, thr, ratio, att, crel, mk, xfOn, xf, rgTotal(), 0f)
        buildFilters(48000.0, Dsp.snap, base, tmpF, tmpOn)
        var pkd = 0.0
        for (k in 0 until 64) {
            val fq = 20.0 * 1000.0.pow(k / 63.0)
            var m = 1.0
            for (i in 0 until 40) if (tmpOn[i]) m *= tmpF[i].mag(48000.0, fq)
            val d = 20.0 * log10(m + 1e-12)
            if (d > pkd) pkd = d
        }
        val pk = pkd.toFloat()
        val h = if (autoHead) pk * 0.5f else 0f
        peakDb = pk; headDb = h
        snap = base.copy(head = h)
        ver++
        save()
    }

    private fun fmt(v: Float): String = v.toString()

    private fun save() {
        if (!::sp.isInitialized) return
        val e = sp.edit()
        e.putString("fx1_$prof", listOf(eqMode.toString(), nb.toString(), if (limOn) "1" else "0", fmt(ceilDb), fmt(limRel), if (compOn) "1" else "0",
            fmt(thr), fmt(ratio), fmt(att), fmt(crel), fmt(mk), if (xfOn) "1" else "0", fmt(xf), if (autoHead) "1" else "0").joinToString(","))
        e.putString("fxg5_$prof", g5.joinToString(","))
        e.putString("fxg15_$prof", g15.joinToString(","))
        e.putString("fxg31_$prof", g31.joinToString(","))
        e.putString("fxpeq_$prof", peq.joinToString(";") { it.type.toString() + "," + it.f + "," + it.g + "," + it.q + "," + (if (it.on) "1" else "0") })
        e.putInt("rgm", rgMode); e.putFloat("rgp", rgPre); e.putFloat("rgn", rgNo); e.putBoolean("psong", perSong)
        e.apply()
    }

    private fun loadList(s: String?, dst: MutableList<Float>, n: Int) {
        val v = s?.split(",")?.mapNotNull { it.toFloatOrNull() }
        for (i in 0 until n) dst[i] = if (v != null && v.size == n) v[i] else 0f
    }

    fun load(p: SharedPreferences, pr: Int) {
        sp = p; prof = pr
        rgMode = p.getInt("rgm", 0); rgPre = p.getFloat("rgp", 0f); rgNo = p.getFloat("rgn", 0f); perSong = p.getBoolean("psong", false)
        eqMode = 0; nb = 10; limOn = true; ceilDb = -0.3f; limRel = 50f; compOn = false; thr = -24f; ratio = 3f; att = 10f; crel = 150f
        mk = 0f; xfOn = false; xf = 0.5f; autoHead = true
        val v = p.getString("fx1_$pr", null)?.split(",")?.map { it.toFloatOrNull() ?: 0f }
        if (v != null && v.size >= 14) {
            eqMode = v[0].toInt()
            nb = v[1].toInt().let { if (it == 5 || it == 15 || it == 31) it else 10 }
            limOn = v[2] > 0.5f; ceilDb = v[3]; limRel = v[4]; compOn = v[5] > 0.5f; thr = v[6]; ratio = v[7]; att = v[8]; crel = v[9]; mk = v[10]
            xfOn = v[11] > 0.5f; xf = v[12]; autoHead = v[13] > 0.5f
        }
        if (p.getString("fxg5_$pr", null) == null) sync10() else {
            loadList(p.getString("fxg5_$pr", null), g5, 5)
            loadList(p.getString("fxg15_$pr", null), g15, 15)
            loadList(p.getString("fxg31_$pr", null), g31, 31)
        }
        peq.clear()
        val pl = p.getString("fxpeq_$pr", null)
        if (!pl.isNullOrEmpty()) {
            pl.split(";").forEach { ln ->
                val a = ln.split(",")
                if (a.size == 5) {
                    val t = a[0].toIntOrNull(); val ff = a[1].toFloatOrNull(); val gg = a[2].toFloatOrNull(); val qq = a[3].toFloatOrNull()
                    if (t != null && ff != null && gg != null && qq != null) peq.add(Peq(t, ff, gg, qq, a[4] == "1"))
                }
            }
        }
        if (eqMode == 1 && peq.isEmpty()) seedPeq()
    }

    // ---------- ReplayGain ----------

    private val rgTrack = Regex("REPLAYGAIN_TRACK_GAIN[\\s\\S]{0,24}?([+-]?\\d{1,2}(?:\\.\\d{1,3})?)\\s*(?:dB)?", RegexOption.IGNORE_CASE)
    private val rgAlbum = Regex("REPLAYGAIN_ALBUM_GAIN[\\s\\S]{0,24}?([+-]?\\d{1,2}(?:\\.\\d{1,3})?)\\s*(?:dB)?", RegexOption.IGNORE_CASE)

    /** Reads REPLAYGAIN_* tags (ID3, Vorbis comments, APE, MP4) straight from the file header. Returns null when the file has no tag. */
    private fun readRg(c: Context, u: Uri, album: Boolean): Float? {
        try {
            c.contentResolver.openInputStream(u)?.use { ins ->
                val buf = ByteArray(2 * 1024 * 1024)
                var n = 0
                while (n < buf.size) { val r = ins.read(buf, n, buf.size - n); if (r <= 0) break; n += r }
                val sb = StringBuilder(n)
                for (i in 0 until n) { val b = buf[i].toInt() and 0xff; if (b != 0) sb.append(b.toChar()) }   // drops the zero bytes of UTF-16 tags
                val txt = sb.toString()
                val t = rgTrack.find(txt)?.groupValues?.get(1)?.toFloatOrNull()
                val a = rgAlbum.find(txt)?.groupValues?.get(1)?.toFloatOrNull()
                return if (album) (a ?: t) else t
            }
        } catch (_: Exception) {}
        return null
    }

    // ---------- per-song EQ ----------

    private fun cur13(): List<Float> = Dsp.bands.toList() + listOf(Dsp.bass.floatValue, Dsp.treble.floatValue, Dsp.preamp.floatValue)

    private fun apply13(v: List<Float>) {
        for (i in 0 until 10) Dsp.bands[i] = v[i]
        Dsp.bass.floatValue = v[10]; Dsp.treble.floatValue = v[11]; Dsp.preamp.floatValue = v[12]
        sync10(); Dsp.changed()
    }

    private fun songEq(id: Long): List<Float>? {
        if (!::sp.isInitialized) return null
        return sp.getString("pse_$id", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 13 }
    }

    fun hasSongEq(id: Long): Boolean = songEq(id) != null

    fun saveSongEq(id: Long) {
        if (id < 0 || !::sp.isInitialized) return
        sp.edit().putString("pse_$id", cur13().joinToString(",")).apply()
        songEqVer++
    }

    fun clearSongEq(id: Long) {
        if (!::sp.isInitialized) return
        sp.edit().remove("pse_$id").apply()
        val b = baseEq
        if (b != null) { apply13(b); baseEq = null }
        songEqVer++
    }

    private fun applyPerSong(id: Long) {
        if (!perSong || !::sp.isInitialized) return
        val e = songEq(id)
        if (e != null) {
            if (baseEq == null) baseEq = cur13()
            apply13(e)
        } else {
            val b = baseEq
            if (b != null) { apply13(b); baseEq = null }
        }
        songEqVer++
    }

    /** Called whenever the playing song changes. */
    fun onTrack(c: Context, s: Song?) {
        if (s == null) return
        applyPerSong(s.id)
        if (rgMode == 0) {
            if (rgDb != null) { rgDb = null; changed() }
            return
        }
        val album = rgMode == 2
        Thread {
            val g = readRg(c, s.uri, album)
            Handler(Looper.getMainLooper()).post {
                if (S.curId == s.id.toString()) { rgDb = g; changed() }
            }
        }.start()
    }

    /** Re-reads the tag for the current song after the ReplayGain mode changes. */
    fun refreshRg(c: Context) {
        val s = S.songs.firstOrNull { it.id.toString() == S.curId }
        if (rgMode == 0) { rgDb = null; changed(); return }
        if (s == null) { changed(); return }
        val album = rgMode == 2
        Thread {
            val g = readRg(c, s.uri, album)
            Handler(Looper.getMainLooper()).post { rgDb = g; changed() }
        }.start()
    }
}
