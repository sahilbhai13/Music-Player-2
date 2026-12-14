@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.sahilstudio.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackParameters
import kotlinx.coroutines.delay
import kotlin.math.*

fun hzLabel(f: Double): String {
    if (f < 1000.0) return if (f == floor(f)) f.toInt().toString() else f.toString()
    val k = (f / 10.0).roundToInt() / 100.0
    return k.toString().removeSuffix(".0") + "k"
}

fun hzText(f: Float): String = if (f >= 1000f) "%.2f kHz".format(f / 1000f) else f.roundToInt().toString() + " Hz"

// ---------------------------------------------------------------- response graph + live spectrum

@Composable
fun FxGraph() {
    val ver = Fx.ver
    val resp = remember(ver) { Fx.response(100) }
    val lim = remember(resp) { maxOf(12f, resp.maxOf { abs(it) }) }
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { Fx.specUse(true); onDispose { Fx.specUse(false) } }
    LaunchedEffect(Unit) { while (true) { delay(40); tick++ } }
    val ac = Tm.accent
    val tx = Tm.text
    Column(Modifier.fillMaxWidth().glass(24.dp).padding(12.dp)) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val tk = tick
            val w = size.width; val h = size.height
            for (d in -1..1) {
                val y = h / 2 + d * h / 4
                drawLine(tx.copy(if (d == 0) 0.3f else 0.1f), Offset(0f, y), Offset(w, y), 1.5f)
            }
            for (fq in listOf(100.0, 1000.0, 10000.0)) {
                val x = w * (ln(fq / 20.0) / ln(1000.0)).toFloat()
                drawLine(tx.copy(0.1f), Offset(x, 0f), Offset(x, h), 1.5f)
            }
            val bw = w / 32f
            for (b in 0 until 32) {
                val v = Fx.spec[b]
                drawRect(ac.copy(0.22f), Offset(b * bw + 1f, h - v * h), Size(bw - 2f, v * h))
            }
            val path = Path()
            resp.forEachIndexed { i, d ->
                val x = w * i / (resp.size - 1f)
                val y = (h / 2 - (d / lim) * (h / 2)).coerceIn(0f, h)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, ac, style = Stroke(width = 4f))
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            T("20 Hz", 10.sp, 0.5f); T("100", 10.sp, 0.5f); T("1k", 10.sp, 0.5f); T("10k", 10.sp, 0.5f); T("20 kHz", 10.sp, 0.5f)
        }
        Spacer(Modifier.height(4.dp))
        T("Curve ±" + lim.roundToInt() + " dB   ·   EQ peak " + "%+.1f".format(Fx.peakDb) + " dB   ·   headroom " + "%.1f".format(-Fx.headDb) + " dB", 11.sp, 0.6f)
    }
}

// ---------------------------------------------------------------- equalizer editors

@Composable
fun EqModeBar() {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Chip("Graphic", Fx.eqMode == 0, Modifier.weight(1f), true) { Fx.setMode(0) }
        Chip("Parametric", Fx.eqMode == 1, Modifier.weight(1f), true) { Fx.setMode(1) }
    }
}

@Composable
private fun BandBars(n: Int, bw: androidx.compose.ui.unit.Dp) {
    val fr = Fx.freqsFor(n)
    for (i in fr.indices) {
        val g = Fx.gain(n, i)
        Bar(g, -12f, 12f, hzLabel(fr[i]), db(g), 150.dp, bw) { Fx.setGain(n, i, it) }
    }
}

@Composable
fun GraphicBands() {
    val n = Fx.nb
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        T("Bands", 14.sp, 0.8f, Modifier.padding(start = 4.dp))
        Fx.counts.forEach { c -> Chip(c.toString(), n == c, Modifier.weight(1f), true) { Fx.setCount(c) } }
    }
    Spacer(Modifier.height(10.dp))
    if (n <= 10) {
        Row(Modifier.fillMaxWidth().glass(24.dp).padding(horizontal = 12.dp, vertical = 12.dp), Arrangement.SpaceBetween) { BandBars(n, 22.dp) }
    } else {
        Row(Modifier.fillMaxWidth().glass(24.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 12.dp),
            Arrangement.spacedBy(8.dp)) { BandBars(n, 24.dp) }
        T("Swipe sideways to reach every band", 11.sp, 0.5f, Modifier.padding(start = 4.dp, top = 4.dp))
    }
}

@Composable
fun PeqEditor() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Fx.peq.forEachIndexed { i, b ->
            Column(Modifier.fillMaxWidth().glass(20.dp).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("Band " + (i + 1), 15.sp, w = FontWeight.Medium, mod = Modifier.weight(1f))
                    Chip(Fx.peqTypes[b.type.coerceIn(0, 5)], false, Modifier, true) { Fx.setPeq(i, b.copy(type = (b.type + 1) % 6)) }
                    Spacer(Modifier.width(8.dp))
                    Toggle(b.on) { Fx.setPeq(i, b.copy(on = it)) }
                    T("×", 24.sp, 0.8f, Modifier.clickable { Fx.removePeq(i) }.padding(horizontal = 10.dp))
                }
                SliderRow("Frequency", hzText(b.f), ln(b.f), ln(20f), ln(20000f)) { Fx.setPeq(i, b.copy(f = exp(it).coerceIn(20f, 20000f))) }
                if (b.type < 3) SliderRow("Gain", "%+.1f dB".format(b.g), b.g, -18f, 18f) { Fx.setPeq(i, b.copy(g = it)) }
                if (b.type == 0 || b.type >= 3) SliderRow("Q", "%.2f".format(b.q), b.q, 0.2f, 10f) { Fx.setPeq(i, b.copy(q = it)) }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Chip("+ Add band", false, Modifier.weight(1f), true) { Fx.addPeq() }
            Chip("Reset bands", false, Modifier.weight(1f), true) { Fx.seedPeq(); Dsp.changed() }
        }
    }
}

// ---------------------------------------------------------------- dynamics, headroom, crossfeed

@Composable
fun DynamicsTiles() {
    var gr by remember { mutableFloatStateOf(0f) }
    var cg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { gr = Fx.gr; cg = Fx.cgr; delay(80) } }
    Tile("Limiter", Fx.limOn, { Fx.limOn = it; Fx.changed() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(if (gr > 0.3f) Color(0xFFFF5A4F) else Tm.text.copy(0.25f)))
            Spacer(Modifier.width(8.dp))
            T(if (gr > 0.3f) "Limiting  -%.1f dB".format(gr) else "Idle, no clipping", 13.sp, 0.8f)
        }
        SliderRow("Ceiling", "%.1f dB".format(Fx.ceilDb), Fx.ceilDb, -6f, 0f) { Fx.ceilDb = it; Fx.changed() }
        SliderRow("Release", Fx.limRel.roundToInt().toString() + " ms", Fx.limRel, 20f, 300f) { Fx.limRel = it; Fx.changed() }
        T("Catches peaks smoothly so loud songs and EQ boosts never crackle. Turn it off only if you want raw output.", 12.sp, 0.55f)
    }
    Tile("Compressor", Fx.compOn, { Fx.compOn = it; Fx.changed() }) {
        T(if (cg > 0.3f) "Reducing  -%.1f dB".format(cg) else "Idle", 13.sp, 0.8f)
        SliderRow("Threshold", "%.0f dB".format(Fx.thr), Fx.thr, -60f, 0f) { Fx.thr = it; Fx.changed() }
        SliderRow("Ratio", "%.1f : 1".format(Fx.ratio), Fx.ratio, 1f, 20f) { Fx.ratio = it; Fx.changed() }
        SliderRow("Attack", Fx.att.roundToInt().toString() + " ms", Fx.att, 1f, 100f) { Fx.att = it; Fx.changed() }
        SliderRow("Release", Fx.crel.roundToInt().toString() + " ms", Fx.crel, 20f, 1000f) { Fx.crel = it; Fx.changed() }
        SliderRow("Makeup gain", "+%.1f dB".format(Fx.mk), Fx.mk, 0f, 24f) { Fx.mk = it; Fx.changed() }
        T("Makes quiet parts louder relative to loud parts. Raise makeup gain to bring the overall volume back up.", 12.sp, 0.55f)
    }
    Tile("Auto headroom", Fx.autoHead, { Fx.autoHead = it; Fx.changed() }) {
        T("EQ boosts peak at %+.1f dB, so the level is lowered by %.1f dB before the EQ. Use the preamp (up to +24 dB) to get the volume back; the limiter keeps it clean.".format(Fx.peakDb, Fx.headDb), 12.sp, 0.65f)
    }
}

@Composable
fun CrossfeedTile() {
    Tile("Crossfeed", Fx.xfOn, { Fx.xfOn = it; Fx.changed() }) {
        SliderRow("Amount", pc(Fx.xf), Fx.xf, 0f, 1f) { Fx.xf = it; Fx.changed() }
        T("Blends a little of each channel into the other, like speakers. More natural on headphones.", 12.sp, 0.55f)
    }
}

// ---------------------------------------------------------------- ReplayGain, per-song EQ, tempo and pitch

@Composable
fun ReplayGainTile() {
    val ctx = LocalContext.current
    Tile("ReplayGain", null) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            listOf("Off", "Track", "Album").forEachIndexed { i, n ->
                Chip(n, Fx.rgMode == i, Modifier.weight(1f), true) { Fx.rgMode = i; Fx.refreshRg(ctx) }
            }
        }
        if (Fx.rgMode != 0) {
            Spacer(Modifier.height(8.dp))
            SliderRow("Pre-gain", "%+.1f dB".format(Fx.rgPre), Fx.rgPre, -12f, 12f) { Fx.rgPre = it; Fx.changed() }
            SliderRow("Songs without a tag", "%+.1f dB".format(Fx.rgNo), Fx.rgNo, -12f, 6f) { Fx.rgNo = it; Fx.changed() }
            val g = Fx.rgDb
            T(if (g == null) "No ReplayGain tag found in this song" else "This song: %+.1f dB".format(g), 12.sp, 0.7f)
        }
        Spacer(Modifier.height(6.dp))
        T("Evens out the volume between songs using the gain stored in their tags.", 12.sp, 0.55f)
    }
}

@Composable
fun PerSongTile() {
    val id = S.curId.toLongOrNull() ?: -1L
    val v = Fx.songEqVer
    val has = remember(id, v) { id >= 0 && Fx.hasSongEq(id) }
    Tile("EQ per song", Fx.perSong, { Fx.perSong = it; Fx.changed() }) {
        T(if (id < 0) "Play a song first" else if (has) "This song has its own EQ" else "This song uses the current EQ", 13.sp, 0.8f)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Pill("Save for this song", false, Modifier.weight(1f), true) { Fx.saveSongEq(id) }
            Pill("Clear", false, Modifier.weight(1f), true) { Fx.clearSongEq(id) }
        }
        Spacer(Modifier.height(6.dp))
        T("Remembers the 10-band EQ, bass, treble and preamp for each song and restores them when it plays.", 12.sp, 0.55f)
    }
}

@Composable
fun TempoPitchTile() {
    fun push() { PlayerHolder.player.playbackParameters = PlaybackParameters(S.speed, 2f.pow(S.pitch / 12f)) }
    Tile("Tempo and pitch", null) {
        SliderRow("Tempo", "%.2fx".format(S.speed), S.speed, 0.5f, 2f) { S.speed = (it * 20f).roundToInt() / 20f; push() }
        SliderRow("Pitch", (if (S.pitch > 0) "+" else "") + S.pitch + " semitones", S.pitch.toFloat(), -6f, 6f) { S.pitch = it.roundToInt(); push() }
        Spacer(Modifier.height(6.dp))
        Pill("Reset", false, Modifier.fillMaxWidth(), true) { S.speed = 1f; S.pitch = 0; push() }
        Spacer(Modifier.height(6.dp))
        T("Change the speed without changing the pitch, or transpose the pitch on its own.", 12.sp, 0.55f)
    }
}

// ---------------------------------------------------------------- audio info

@Composable
private fun InfoRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        T(k, 13.sp, 0.6f, Modifier.width(100.dp))
        T(v, 13.sp, 1f, Modifier.weight(1f))
    }
}

@Composable
fun AudioInfoDialog(onClose: () -> Unit) {
    val af = PlayerHolder.player.audioFormat
    val s = S.songs.firstOrNull { it.id.toString() == S.curId }
    var gr by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { gr = Fx.gr; delay(100) } }
    val chain = ArrayList<String>()
    if (Dsp.orig) chain.add("Original sound, all processing bypassed") else {
        chain.add(if (Fx.eqMode == 0) "EQ: " + Fx.nb + "-band graphic" else "EQ: parametric, " + Fx.peq.size + " bands")
        if (abs(Dsp.preamp.floatValue) > 0.05f) chain.add("Preamp " + "%+.1f".format(Dsp.preamp.floatValue) + " dB")
        if (Fx.autoHead && Fx.headDb > 0.05f) chain.add("Auto headroom -" + "%.1f".format(Fx.headDb) + " dB")
        if (abs(Dsp.bass.floatValue) > 0.05f || abs(Dsp.treble.floatValue) > 0.05f) chain.add("Bass and treble")
        if (Fx.rgMode != 0) chain.add("ReplayGain " + (if (Fx.rgMode == 2) "album" else "track") + " " + "%+.1f".format((Fx.rgPre + (Fx.rgDb ?: Fx.rgNo))) + " dB")
        if (Dsp.mode != 0) chain.add("3D: " + Dsp.modes[Dsp.mode])
        if (Dsp.onSurround && Dsp.surround.floatValue > 0.01f) chain.add("Surround")
        if (Dsp.onExpand && Dsp.expand.floatValue > 0.01f) chain.add("Stereo width")
        if (Dsp.onAir && Dsp.air.floatValue > 0.01f) chain.add("Air")
        if (Dsp.onVBass && Dsp.vbass.floatValue > 0.01f) chain.add("Virtual bass")
        if (Dsp.onWarm && Dsp.warm.floatValue > 0.01f) chain.add("Tube warmth")
        if (Fx.xfOn) chain.add("Crossfeed")
        if (Dsp.rvOn) chain.add("Reverb: " + Dsp.rvPreset)
        if (Fx.compOn) chain.add("Compressor")
        if (Dsp.onLevel) chain.add("Volume leveler")
        if (Fx.limOn) chain.add("Limiter, ceiling " + "%.1f".format(Fx.ceilDb) + " dB")
        if (Dsp.dither && !S.hires) chain.add("Dither")
    }
    PanelDialog(onClose) {
        T("Audio info", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp))
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            InfoRow("File", s?.file ?: "—")
            InfoRow("Codec", af?.sampleMimeType?.substringAfter('/')?.uppercase() ?: "—")
            InfoRow("Sample rate", if (af == null || af.sampleRate <= 0) "—" else "%.1f kHz".format(af.sampleRate / 1000.0))
            InfoRow("Channels", if (af == null || af.channelCount <= 0) "—" else if (af.channelCount == 1) "Mono" else if (af.channelCount == 2) "Stereo" else af.channelCount.toString())
            val br = if (af == null) 0 else if (af.averageBitrate > 0) af.averageBitrate else af.bitrate
            InfoRow("Bitrate", if (br > 0) (br / 1000).toString() + " kbps" else "—")
            InfoRow("Size", if (s == null) "—" else "%.1f MB".format(s.size / 1048576.0))
            InfoRow("Length", if (s == null) "—" else fmt(s.dur))
            InfoRow("Output", if (S.hires) "32-bit float (hi-res)" else "16-bit")
            InfoRow("Limiter now", if (gr > 0.3f) "-%.1f dB".format(gr) else "Idle")
            Spacer(Modifier.height(10.dp))
            T("Processing chain", 14.sp, 0.7f, w = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            chain.forEach { T("•  " + it, 13.sp, 0.9f, Modifier.padding(vertical = 2.dp)) }
        }
    }
}
