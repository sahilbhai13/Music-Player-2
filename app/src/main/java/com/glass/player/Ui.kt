package com.glass.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Themed liquid glass: tinted gradient fill + rim light. Opacity and corner roundness follow the customization settings.
fun Modifier.glass(r: Dp = 24.dp, strong: Boolean = false): Modifier {
    val t = Tm.cur
    val s = RoundedCornerShape(r * Tm.radiusMul)
    val k = (if (strong) 1.4f else 1f) * Tm.glassMul
    val fill = Brush.verticalGradient(t.tint.map { it.copy(alpha = (it.alpha * k).coerceIn(0f, 1f)) })
    val rc = if (t.studio && strong) Color(0xFF8E8E93) else if (t.luxe && strong) t.accent.copy(0.55f) else t.rim
    val rim = if (t.flat) Brush.verticalGradient(listOf(rc, rc))
    else Brush.verticalGradient(listOf(t.rim.copy(0.75f), t.rim.copy(0.12f), t.rim.copy(0.35f)))
    return this.clip(s).background(fill, s).border(if (t.studio) 1.5.dp else 1.dp, rim, s)
}

fun Modifier.pinch(onZoom: (Float) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var total = 1f
        do {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            if (ev.changes.size >= 2) total *= ev.calculateZoom()
        } while (ev.changes.any { it.pressed })
        if (total != 1f) onZoom(total)
    }
}

fun Modifier.swipeTabs(key: Any, next: () -> Unit, prev: () -> Unit): Modifier = pointerInput(key) {
    var dx = 0f
    detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (dx < -90f) next() else if (dx > 90f) prev() }) { _, d -> dx += d }
}

@Composable
fun T(s: String, size: TextUnit = 15.sp, a: Float = 1f, mod: Modifier = Modifier, lines: Int = Int.MAX_VALUE, w: FontWeight? = null,
      serif: Boolean = false, col: Color? = null, spacing: TextUnit = TextUnit.Unspecified) =
    Text(s, modifier = mod, color = (col ?: Tm.text).copy(alpha = a), fontSize = size, maxLines = lines, overflow = TextOverflow.Ellipsis, fontWeight = w,
        letterSpacing = spacing, fontFamily = if (serif) FontFamily.Serif else if (Tm.cur.studio) StudioFont else null)

private fun tri(w: Float, a: Float, b: Float, c: Float, d: Float, e: Float, f: Float): Path = Path().apply {
    moveTo(w * a, w * b); lineTo(w * c, w * d); lineTo(w * e, w * f); close()
}

private fun thumbPath(w: Float): Path {
    val s = w / 24f
    return Path().apply {
        addRoundRect(RoundRect(2f * s, 10f * s, 6f * s, 21f * s, 1.2f * s, 1.2f * s))
        moveTo(8f * s, 10f * s)
        lineTo(12f * s, 3.5f * s)
        quadraticBezierTo(14.8f * s, 3f * s, 14.2f * s, 6.2f * s)
        lineTo(13.4f * s, 10f * s)
        lineTo(18.8f * s, 10f * s)
        quadraticBezierTo(21f * s, 10f * s, 20.6f * s, 12.4f * s)
        lineTo(19.4f * s, 19f * s)
        quadraticBezierTo(19f * s, 21f * s, 17f * s, 21f * s)
        lineTo(8f * s, 21f * s)
        close()
    }
}

@Composable
fun Ico(kind: String, dp: Dp, tint: Color, filled: Boolean = false) {
    Canvas(Modifier.size(dp)) {
        val w = this.size.width
        val sw = w * 0.1f
        when (kind) {
            "play" -> drawPath(tri(w, 0.3f, 0.2f, 0.8f, 0.5f, 0.3f, 0.8f), tint)
            "pause" -> {
                drawRoundRect(tint, Offset(w * 0.25f, w * 0.2f), Size(w * 0.18f, w * 0.6f), CornerRadius(w * 0.04f))
                drawRoundRect(tint, Offset(w * 0.57f, w * 0.2f), Size(w * 0.18f, w * 0.6f), CornerRadius(w * 0.04f))
            }
            "next" -> {
                drawPath(tri(w, 0.2f, 0.2f, 0.7f, 0.5f, 0.2f, 0.8f), tint)
                drawRoundRect(tint, Offset(w * 0.72f, w * 0.2f), Size(w * 0.1f, w * 0.6f), CornerRadius(w * 0.03f))
            }
            "prev" -> {
                drawPath(tri(w, 0.8f, 0.2f, 0.3f, 0.5f, 0.8f, 0.8f), tint)
                drawRoundRect(tint, Offset(w * 0.18f, w * 0.2f), Size(w * 0.1f, w * 0.6f), CornerRadius(w * 0.03f))
            }
            "ff" -> {
                drawPath(tri(w, 0.1f, 0.25f, 0.5f, 0.5f, 0.1f, 0.75f), tint)
                drawPath(tri(w, 0.5f, 0.25f, 0.9f, 0.5f, 0.5f, 0.75f), tint)
            }
            "rew" -> {
                drawPath(tri(w, 0.9f, 0.25f, 0.5f, 0.5f, 0.9f, 0.75f), tint)
                drawPath(tri(w, 0.5f, 0.25f, 0.1f, 0.5f, 0.5f, 0.75f), tint)
            }
            "shuffle" -> {
                drawLine(tint, Offset(w * 0.12f, w * 0.3f), Offset(w * 0.75f, w * 0.7f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, w * 0.7f), Offset(w * 0.75f, w * 0.3f), sw, StrokeCap.Round)
                drawPath(tri(w, 0.72f, 0.18f, 0.94f, 0.3f, 0.72f, 0.42f), tint)
                drawPath(tri(w, 0.72f, 0.58f, 0.94f, 0.7f, 0.72f, 0.82f), tint)
            }
            "repeat", "repeat1" -> {
                drawRoundRect(tint, Offset(w * 0.15f, w * 0.28f), Size(w * 0.7f, w * 0.44f), CornerRadius(w * 0.14f), style = Stroke(sw))
                drawPath(tri(w, 0.62f, 0.12f, 0.84f, 0.28f, 0.62f, 0.44f), tint)
                drawPath(tri(w, 0.38f, 0.56f, 0.16f, 0.72f, 0.38f, 0.88f), tint)
                if (kind == "repeat1") drawLine(tint, Offset(w * 0.5f, w * 0.4f), Offset(w * 0.5f, w * 0.6f), sw * 0.8f, StrokeCap.Round)
            }
            "star" -> {
                val p = Path()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) w * 0.42f else w * 0.18f
                    val a = -Math.PI / 2 + Math.PI / 5 * i
                    val x = w / 2 + (rad * cos(a)).toFloat()
                    val y = w * 0.54f + (rad * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, tint, style = if (filled) Fill else Stroke(sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "chev" -> {
                drawLine(tint, Offset(w * 0.2f, w * 0.38f), Offset(w * 0.5f, w * 0.66f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, w * 0.66f), Offset(w * 0.8f, w * 0.38f), sw, StrokeCap.Round)
            }
            "queue" -> {
                drawPath(tri(w, 0.08f, 0.22f, 0.28f, 0.34f, 0.08f, 0.46f), tint)
                for (i in 0..2) drawLine(tint, Offset(w * 0.4f, w * (0.3f + 0.2f * i)), Offset(w * 0.92f, w * (0.3f + 0.2f * i)), sw * 0.8f, StrokeCap.Round)
            }
            "up" -> drawPath(thumbPath(w), tint, style = if (filled) Fill else Stroke(sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            "down" -> scale(1f, -1f, Offset(w / 2, w / 2)) {
                drawPath(thumbPath(w), tint, style = if (filled) Fill else Stroke(sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "heart" -> {
                val u = w / 24f
                val hp = Path().apply {
                    moveTo(12f * u, 20.5f * u)
                    cubicTo(12f * u, 20.5f * u, 3f * u, 14.5f * u, 3f * u, 8.5f * u)
                    cubicTo(3f * u, 5.5f * u, 5.4f * u, 3.5f * u, 8f * u, 3.5f * u)
                    cubicTo(9.8f * u, 3.5f * u, 11.3f * u, 4.5f * u, 12f * u, 6f * u)
                    cubicTo(12.7f * u, 4.5f * u, 14.2f * u, 3.5f * u, 16f * u, 3.5f * u)
                    cubicTo(18.6f * u, 3.5f * u, 21f * u, 5.5f * u, 21f * u, 8.5f * u)
                    cubicTo(21f * u, 14.5f * u, 12f * u, 20.5f * u, 12f * u, 20.5f * u)
                    close()
                }
                drawPath(hp, tint, style = if (filled) Fill else Stroke(sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "dots" -> for (i in 0..2) drawCircle(tint, w * 0.07f, Offset(w * (0.22f + 0.28f * i), w * 0.5f))
            else -> for (i in 0..2) drawCircle(tint, w * 0.07f, Offset(w * 0.5f, w * (0.22f + 0.28f * i)))
        }
    }
}

@Composable
fun GBtn(ico: String, d: Dp = 44.dp, hi: Boolean = false, filled: Boolean = false, onClick: () -> Unit) {
    val tint = if (hi && ico != "play" && ico != "pause") Tm.accent else Tm.text
    Box(Modifier.size(d).bounce(onClick).glass(d / 2, hi), Alignment.Center) { Ico(ico, d * 0.5f, tint, filled) }
}

@Composable
fun Cover(s: Song?, r: Dp, modifier: Modifier, glow: Boolean = false, rimColors: List<Color>? = null) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, s?.id) {
        value = if (s == null) null else Art.peek(s.id)
        if (s != null && value == null) value = withContext(Dispatchers.IO) { Art.load(ctx, s) }
    }
    val sh = RoundedCornerShape(r * Tm.radiusMul)
    val g = Tm.grad
    val rim: Brush = if (rimColors != null && rimColors.size >= 2) Brush.sweepGradient(rimColors + rimColors.first())
    else if (glow) Brush.sweepGradient(g + g.first())
    else if (Tm.cur.luxe) SolidColor(Color(0x5CFFE6B4))
    else Brush.verticalGradient(listOf(Color.White.copy(0.6f), Color.White.copy(0.08f)))
    Box(modifier.clip(sh).background(Color(0xFF141414)), Alignment.Center) {
        val b = bmp
        val fa by animateFloatAsState(if (b != null) 1f else 0f, tween(300), label = "cv")
        if (b != null) Image(b, null, Modifier.fillMaxSize().alpha(fa), contentScale = ContentScale.Crop)
        else T("♪", 32.sp, 0.5f)
        Box(Modifier.fillMaxSize().border(if (glow || rimColors != null) 2.dp else 1.dp, rim, sh))
    }
}

@Composable
fun NavIcon(k: Int, sel: Boolean) {
    val lx = Tm.cur.luxe
    val col = if (sel && lx) Tm.accent else Tm.text.copy(alpha = if (sel) 1f else if (lx) 0.88f else 0.6f)
    Canvas(Modifier.size(28.dp)) {
        val w = size.width
        val sw = w * 0.085f
        when (k) {
            1 -> {
                drawRoundRect(col, Offset(w * 0.1f, w * 0.2f), Size(w * 0.2f, w * 0.65f), CornerRadius(w * 0.04f), style = Stroke(sw))
                drawRoundRect(col, Offset(w * 0.36f, w * 0.28f), Size(w * 0.2f, w * 0.57f), CornerRadius(w * 0.04f), style = Stroke(sw))
                rotate(14f, Offset(w * 0.78f, w * 0.85f)) {
                    drawRoundRect(col, Offset(w * 0.66f, w * 0.2f), Size(w * 0.2f, w * 0.65f), CornerRadius(w * 0.04f), style = Stroke(sw))
                }
                drawLine(col, Offset(w * 0.05f, w * 0.93f), Offset(w * 0.95f, w * 0.93f), sw, StrokeCap.Round)
            }
            2 -> {
                for (i in 0..2) {
                    val x = w * (0.2f + 0.3f * i)
                    drawLine(col, Offset(x, w * 0.1f), Offset(x, w * 0.9f), sw, StrokeCap.Round)
                    drawCircle(Color.Black, w * 0.12f, Offset(x, w * (0.65f - 0.2f * i)))
                    drawCircle(col, w * 0.12f, Offset(x, w * (0.65f - 0.2f * i)), style = Stroke(sw))
                }
            }
            3 -> {
                drawCircle(col, w * 0.28f, Offset(w * 0.42f, w * 0.42f), style = Stroke(sw * 1.15f))
                drawArc(col.copy(alpha = 0.55f), 200f, 70f, false, Offset(w * 0.22f, w * 0.22f), Size(w * 0.4f, w * 0.4f), style = Stroke(sw * 0.7f, cap = StrokeCap.Round))
                drawLine(col, Offset(w * 0.64f, w * 0.64f), Offset(w * 0.9f, w * 0.9f), sw * 1.3f, StrokeCap.Round)
            }
            5 -> {
                drawArc(col, 40f, 300f, false, Offset(w * 0.1f, w * 0.1f), Size(w * 0.8f, w * 0.8f), style = Stroke(sw, cap = StrokeCap.Round))
                for ((dx, dy) in listOf(0.32f to 0.40f, 0.5f to 0.28f, 0.68f to 0.40f, 0.30f to 0.58f)) drawCircle(col, w * 0.06f, Offset(w * dx, w * dy))
            }
            else -> {
                for (i in 0 until 8) {
                    rotate(45f * i, center) {
                        drawRoundRect(col, Offset(w * 0.43f, w * 0.04f), Size(w * 0.14f, w * 0.2f), CornerRadius(w * 0.04f))
                    }
                }
                drawCircle(col, w * 0.3f, center, style = Stroke(sw * 1.1f))
                drawCircle(col, w * 0.11f, center, style = Stroke(sw))
            }
        }
    }
}

@Composable
fun Waveform(seed: Long, frac: Float, onSeek: (Float) -> Unit, modifier: Modifier, peaks: FloatArray? = null, onDone: () -> Unit = {}) {
    val bars = remember(seed, peaks) { peaks ?: java.util.Random(seed).let { r -> FloatArray(56) { 0.25f + 0.75f * r.nextFloat() } } }
    val cb by rememberUpdatedState(onSeek)
    val done by rememberUpdatedState(onDone)
    val ac = Tm.accent
    val tx = Tm.text
    Canvas(modifier
        .pointerInput(Unit) { detectTapGestures { cb((it.x / size.width).coerceIn(0f, 1f)); done() } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, _ ->
                c.consume(); cb((c.position.x / size.width).coerceIn(0f, 1f))
            }
        }) {
        val n = bars.size
        val gap = size.width / n
        for (i in 0 until n) {
            val h = size.height * bars[i]
            val x = gap * i + gap / 2
            drawLine(if (i.toFloat() / n < frac) ac else tx.copy(0.28f),
                Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), gap * 0.5f, StrokeCap.Round)
        }
    }
}

@Composable
fun SeekBar(frac: Float, onSeek: (Float) -> Unit, modifier: Modifier, onDone: () -> Unit = {}) {
    val cb by rememberUpdatedState(onSeek)
    val done by rememberUpdatedState(onDone)
    val g = Tm.grad
    val tx = Tm.text
    Canvas(modifier.height(28.dp)
        .pointerInput(Unit) { detectTapGestures { cb((it.x / size.width).coerceIn(0f, 1f)); done() } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, _ ->
                c.consume(); cb((c.position.x / size.width).coerceIn(0f, 1f))
            }
        }) {
        val cy = size.height / 2
        val x = size.width * frac
        drawRoundRect(tx.copy(0.2f), Offset(0f, cy - 3f), Size(size.width, 6f), CornerRadius(3f))
        drawRoundRect(Brush.horizontalGradient(g, 0f, size.width), Offset(0f, cy - 3f), Size(x.coerceAtLeast(1f), 6f), CornerRadius(3f))
        drawCircle(Color.White, 9f, Offset(x, cy))
    }
}

@Composable
fun RingPlay(playing: Boolean, onClick: () -> Unit) {
    val g = Tm.grad
    Box(Modifier.size(84.dp).clickable { onClick() }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(Brush.sweepGradient(g + g.first()), r - 4f, style = Stroke(6f))
            drawCircle(Color.White.copy(0.1f), r - 10f)
        }
        Ico(if (playing) "pause" else "play", 38.dp, Tm.text)
    }
}

// Vertical glass bar: equalizer bands and reverb parameters
@Composable
fun Bar(v: Float, lo: Float, hi: Float, label: String, valText: String, h: Dp = 170.dp, w: Dp = 24.dp, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    val ac = Tm.accent
    val tx = Tm.text
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        T(valText, 10.sp, 0.7f)
        Spacer(Modifier.height(3.dp))
        Box(Modifier.width(w).height(h).glass(w / 2)
            .pointerInput(Unit) { detectVerticalDragGestures { c, _ -> c.consume(); cb(lo + (hi - lo) * (1f - (c.position.y / size.height).coerceIn(0f, 1f))) } }
            .pointerInput(Unit) { detectTapGestures { cb(lo + (hi - lo) * (1f - (it.y / size.height).coerceIn(0f, 1f))) } }) {
            Canvas(Modifier.fillMaxSize()) {
                val base = if (lo < 0f) size.height * hi / (hi - lo) else size.height
                val y = size.height * (hi - v) / (hi - lo)
                if (lo < 0f) drawLine(tx.copy(0.3f), Offset(0f, base), Offset(size.width, base), 2f)
                drawRoundRect(ac.copy(0.9f), Offset(size.width * 0.15f, minOf(y, base)),
                    Size(size.width * 0.7f, abs(y - base).coerceAtLeast(3f)), CornerRadius(size.width * 0.35f))
            }
        }
        Spacer(Modifier.height(3.dp))
        T(label, 10.sp, 0.85f)
    }
}

// Horizontal glass slider
@Composable
fun HSlider(v: Float, lo: Float, hi: Float, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    val ac = Tm.accent
    val tx = Tm.text
    Canvas(Modifier.fillMaxWidth().height(34.dp)
        .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> c.consume(); cb(lo + (hi - lo) * ((c.position.x - 14f) / (size.width - 28f)).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) { detectTapGestures { cb(lo + (hi - lo) * ((it.x - 14f) / (size.width - 28f)).coerceIn(0f, 1f)) } }) {
        val cy = size.height / 2
        val pad = 14f
        val span = size.width - 2 * pad
        val fx = pad + span * (v - lo) / (hi - lo)
        val base = if (lo < 0f) pad + span * (-lo) / (hi - lo) else pad
        drawRoundRect(tx.copy(0.18f), Offset(pad, cy - 5f), Size(span, 10f), CornerRadius(5f))
        drawRoundRect(ac, Offset(minOf(fx, base), cy - 5f), Size(abs(fx - base).coerceAtLeast(1f), 10f), CornerRadius(5f))
        drawCircle(Color.White, 13f, Offset(fx, cy))
        drawCircle(ac, 13f, Offset(fx, cy), style = Stroke(3f))
    }
}

@Composable
fun SliderRow(label: String, valText: String, v: Float, lo: Float, hi: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { T(label, 14.sp, 0.9f); T(valText, 13.sp, 0.7f) }
        HSlider(v, lo, hi, onChange)
    }
}

// Animated ON/OFF switch
@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val ac = Tm.accent
    val x by animateDpAsState(if (on) 22.dp else 2.dp, label = "tg")
    val bg by animateColorAsState(if (on) ac.copy(0.9f) else Tm.text.copy(0.18f), label = "tgc")
    Box(Modifier.width(48.dp).height(28.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable { onChange(!on) }) {
        Box(Modifier.offset(x, 2.dp).size(24.dp).clip(CircleShape).background(if (on) Color.White else Tm.text.copy(0.6f)))
    }
}

// Tile with a title, optional ON/OFF switch (dims content when OFF)
@Composable
fun Tile(title: String, on: Boolean?, onToggle: (Boolean) -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T(title, 16.sp, mod = Modifier.weight(1f), w = FontWeight.Medium)
            if (on != null) Toggle(on, onToggle)
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.alpha(if (on == false) 0.4f else 1f), content = content)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
fun Pill(t: String, hi: Boolean = false, mod: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val ac = Tm.accent
    val shape = RoundedCornerShape(22.dp * Tm.radiusMul)
    val a by animateFloatAsState(if (hi) 1f else 0f, tween(220), label = "pill")
    Box(mod.bounce(onClick).glass(22.dp, false).background(ac.copy(0.28f * a)).border(1.5.dp, ac.copy(a), shape)
        .padding(horizontal = if (compact) 8.dp else 18.dp, vertical = if (compact) 10.dp else 12.dp), Alignment.Center) {
        T(if (hi && !compact) "✓ " + t else t, if (compact) 13.sp else 15.sp, lines = 1, w = if (hi) FontWeight.Medium else null)
    }
}

/** Soft press animation for buttons. */
fun Modifier.bounce(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "bounce")
    this.graphicsLayer { scaleX = sc; scaleY = sc }.clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun NowBars(playing: Boolean) {
    val tr = rememberInfiniteTransition(label = "nb")
    val a by tr.animateFloat(0.3f, 1f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by tr.animateFloat(1f, 0.35f, infiniteRepeatable(tween(430, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by tr.animateFloat(0.5f, 1f, infiniteRepeatable(tween(610, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    val col = Tm.text
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val hs = if (playing) listOf(a, b, c) else listOf(0.5f, 0.8f, 0.4f)
        hs.forEachIndexed { i, f -> drawRoundRect(col, Offset(w * (0.08f + 0.32f * i), h * (1f - f)), Size(w * 0.22f, h * f), CornerRadius(w * 0.08f)) }
    }
}

// Tall equalizer-style bar: outlined pill, centre line and a thumb that grows with the value
@Composable
fun BandBar(v: Float, lo: Float, hi: Float, label: String, valText: String, w: Dp, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf(false) }
    val av by animateFloatAsState(v, spring(stiffness = 380f), label = "bb")
    val shown = if (dragging) v else av
    val ac = Tm.accent
    val tx = Tm.text
    Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        T(valText, 11.sp, 0.8f)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.weight(1f).width(w).clip(RoundedCornerShape(w / 2)).border(1.dp, tx.copy(0.45f), RoundedCornerShape(w / 2))
            .pointerInput(Unit) {
                detectVerticalDragGestures(onDragStart = { dragging = true }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { c, _ ->
                    c.consume(); cb(lo + (hi - lo) * (1f - (c.position.y / size.height).coerceIn(0f, 1f)))
                }
            }
            .pointerInput(Unit) { detectTapGestures { cb(lo + (hi - lo) * (1f - (it.y / size.height).coerceIn(0f, 1f))) } }) {
            Canvas(Modifier.fillMaxSize()) {
                val h = size.height
                val y = h * (hi - shown) / (hi - lo)
                if (lo < 0f) { val mid = h * hi / (hi - lo); drawLine(tx.copy(0.45f), Offset(0f, mid), Offset(size.width, mid), 2f) }
                val mag = if (lo < 0f) abs(shown) / hi else shown.coerceIn(0f, 1f)
                val th = 4.dp.toPx() + mag * 26.dp.toPx()
                val top = (y - th / 2f).coerceIn(2f, maxOf(2f, h - th - 2f))
                drawRoundRect(ac, Offset(5.dp.toPx(), top), Size(size.width - 10.dp.toPx(), th), CornerRadius(th / 2f))
            }
        }
        Spacer(Modifier.height(4.dp))
        T(label, 11.sp, 0.85f)
    }
}

class Item(val art: Song?, val title: String, val sub: String, val isSong: Boolean = false, val click: () -> Unit)

@Composable
fun ItemsView(list: List<Item>, grid: Boolean) {
    if (grid) {
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list) { x ->
                Column(Modifier.bounce { x.click() }) {
                    Cover(x.art, 20.dp, Modifier.fillMaxWidth().aspectRatio(1f))
                    T(x.title, 14.sp, mod = Modifier.padding(top = 6.dp, start = 4.dp), lines = 1)
                    T(x.sub, 12.sp, 0.6f, Modifier.padding(start = 4.dp), 1)
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(list) { x ->
                val art = x.art
                val playingNow = x.isSong && art != null && S.curId == art.id.toString()
                val shape = RoundedCornerShape(26.dp * Tm.radiusMul)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).bounce { x.click() }.glass(26.dp)
                    .then(if (playingNow) Modifier.border(1.5.dp, Tm.accent, shape) else Modifier).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Cover(art, 16.dp, Modifier.size(54.dp))
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        T(x.title, 16.sp, lines = 1)
                        T(x.sub, 13.sp, 0.6f, lines = 1)
                    }
                    if (playingNow) { Spacer(Modifier.width(8.dp)); NowBars(S.playing) }
                }
            }
        }
    }
}


@Composable
fun SectionLabel(t: String) = T(t, 12.sp, 0.55f, Modifier.padding(start = 4.dp, bottom = 6.dp), w = FontWeight.Medium)

@Composable
fun ScreenTitle(title: String, sub: String = "", right: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(title, 26.sp, w = FontWeight.Medium, lines = 1)
            if (sub.isNotEmpty()) T(sub, 13.sp, 0.6f, lines = 1)
        }
        right()
    }
}

// Outlined chip: presets, mode switches, small actions
@Composable
fun Chip(text: String, sel: Boolean, mod: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val ac = Tm.accent
    val shape = RoundedCornerShape(20.dp * Tm.radiusMul)
    Box(mod.clip(shape).background(if (sel) ac.copy(0.2f) else Color.Transparent, shape)
        .border(1.dp, if (sel) ac.copy(0.9f) else Tm.text.copy(0.25f), shape)
        .bounce(onClick).padding(horizontal = if (compact) 8.dp else 16.dp, vertical = 8.dp), Alignment.Center) {
        T(text, if (compact) 13.sp else 14.sp, if (sel) 1f else 0.7f, lines = 1, w = if (sel) FontWeight.Medium else null)
    }
}
