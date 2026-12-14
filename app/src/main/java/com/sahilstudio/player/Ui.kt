package com.sahilstudio.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

/**
 * Luxe Gold & Obsidian Liquid Glass modifier — reacts to active theme, opacity, and corner roundness.
 */
fun Modifier.glass(r: Dp = 20.dp, strong: Boolean = false): Modifier {
    val t = Tm.cur
    val s = RoundedCornerShape(r * Tm.radiusMul)
    val k = (if (strong) 1.35f else 1f) * Tm.glassMul
    val fill = when {
        t.luxe -> {
            val topA = (0.085f * k).coerceIn(0.02f, 0.22f)
            val botA = (0.042f * k).coerceIn(0.01f, 0.14f)
            Brush.verticalGradient(
                listOf(
                    Color(0xFFFFF0D2).copy(alpha = topA),
                    Color(0xFFFFF0D2).copy(alpha = botA)
                )
            )
        }
        t.obsidian -> {
            val topA = (0.16f * k).coerceIn(0.03f, 0.28f)
            val midA = (0.06f * k).coerceIn(0.01f, 0.14f)
            val botA = (0.03f * k).coerceIn(0.005f, 0.08f)
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topA),
                    Color.White.copy(alpha = midA),
                    Color.White.copy(alpha = botA)
                )
            )
        }
        else -> Brush.verticalGradient(t.tint.map { it.copy(alpha = (it.alpha * k).coerceIn(0f, 1f)) })
    }
    val rc = if (t.studio && strong) Color(0xFF8E8E93) else t.rim
    val rim = when {
        t.flat -> Brush.verticalGradient(listOf(rc, rc))
        t.luxe -> {
            val accentRim = Tm.accent
            Brush.verticalGradient(
                listOf(
                    accentRim.copy(alpha = (0.32f * k).coerceIn(0.12f, 0.55f)),
                    accentRim.copy(alpha = (0.18f * k).coerceIn(0.06f, 0.35f))
                )
            )
        }
        t.obsidian -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.38f * k).coerceIn(0.12f, 0.56f)),
                Color.White.copy(alpha = (0.12f * k).coerceIn(0.04f, 0.22f)),
                Color.White.copy(alpha = (0.08f * k).coerceIn(0.03f, 0.16f))
            )
        )
        else -> Brush.verticalGradient(listOf(t.rim.copy(0.68f), t.rim.copy(0.12f), t.rim.copy(0.32f)))
    }
    return this.clip(s).background(fill, s).border(if (t.studio) 1.5.dp else 1.dp, rim, s)
}

fun Modifier.pinch(onZoom: (Float) -> Unit): Modifier = composed {
    // always call the latest lambda: the old one kept the tab it was created with, so pinching inside a folder changed the wrong view
    val cb by rememberUpdatedState(onZoom)
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var total = 1f
            do {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                if (ev.changes.size >= 2) total *= ev.calculateZoom()
            } while (ev.changes.any { it.pressed })
            if (total != 1f) cb(total)
        }
    }
}

/** Round tick box used while selecting songs. */
@Composable
fun SelCheck(on: Boolean, modifier: Modifier = Modifier) {
    val ac = Tm.accent
    Box(modifier.size(22.dp).clip(CircleShape).background(if (on) ac else Color.Black.copy(0.35f)).border(1.5.dp, if (on) ac else Tm.text.copy(0.7f), CircleShape), Alignment.Center) {
        if (on) Canvas(Modifier.size(12.dp)) {
            val p = Path().apply { moveTo(size.width * 0.12f, size.height * 0.55f); lineTo(size.width * 0.4f, size.height * 0.82f); lineTo(size.width * 0.9f, size.height * 0.2f) }
            drawPath(p, Tm.onAccent, style = Stroke(2.2f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

fun Modifier.swipeTabs(key: Any, next: () -> Unit, prev: () -> Unit): Modifier = pointerInput(key) {
    var dx = 0f
    detectHorizontalDragGestures(
        onDragStart = { dx = 0f },
        onDragEnd = { if (dx < -90f) next() else if (dx > 90f) prev() }
    ) { _, d -> dx += d }
}

@Composable
fun T(
    s: String,
    size: TextUnit = 15.sp,
    a: Float = 1f,
    mod: Modifier = Modifier,
    lines: Int = Int.MAX_VALUE,
    w: FontWeight? = null,
    serif: Boolean = false
) = Text(
    s,
    modifier = mod,
    color = if (a < 0.72f && Tm.cur.luxe && Tm.bgMode == 0) Tm.mutedText.copy(alpha = (a / 0.72f).coerceIn(0.35f, 1f)) else Tm.text.copy(alpha = a),
    fontSize = size,
    maxLines = lines,
    overflow = TextOverflow.Ellipsis,
    fontWeight = w,
    fontFamily = if (serif) Tm.voiceFont else if (Tm.cur.studio) StudioFont else null
)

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
            else -> for (i in 0..2) drawCircle(tint, w * 0.07f, Offset(w * 0.5f, w * (0.22f + 0.28f * i)))
        }
    }
}

@Composable
fun GBtn(ico: String, d: Dp = 42.dp, hi: Boolean = false, filled: Boolean = false, onClick: () -> Unit) {
    val tint = if (hi && ico != "play" && ico != "pause") Tm.accent else Tm.text
    Box(Modifier.size(d).bounce(onClick).glass(d / 2, hi), Alignment.Center) {
        Ico(ico, d * 0.48f, tint, filled)
    }
}

@Composable
fun Cover(s: Song?, r: Dp, modifier: Modifier, glow: Boolean = false) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, s?.id) {
        value = if (s == null) null else Art.peek(s.id)
        if (s != null && value == null) value = withContext(Dispatchers.IO) { Art.load(ctx, s) }
    }
    val sh = RoundedCornerShape(r * Tm.radiusMul)
    val g = Tm.grad
    val rim: Brush = when {
        glow -> Brush.sweepGradient(g + g.first())
        Tm.cur.luxe -> Brush.verticalGradient(listOf(Color(0x59FFE6B4), Color(0x28E8C480)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(0.42f), Color.White.copy(0.08f)))
    }
    Box(
        modifier
            .clip(sh)
            .background(
                if (Tm.cur.luxe) Brush.linearGradient(listOf(Color(0xFF2B1B24), Color(0xFF140E0C)))
                else Brush.linearGradient(listOf(Color(0xFF1A1A20), Color(0xFF0A0A0D)))
            ),
        Alignment.Center
    ) {
        val b = bmp
        val fa by animateFloatAsState(if (b != null) 1f else 0f, tween(300), label = "cv")
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize().alpha(fa), contentScale = ContentScale.Crop)
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Tm.accent.copy(alpha = 0.45f),
                modifier = Modifier.size(34.dp)
            )
        }
        Box(Modifier.fillMaxSize().border(if (glow) 2.dp else 1.dp, rim, sh))
    }
}

/**
 * Bottom Glass Navigation Icons matching Luxe Gold design:
 * 1 = Library | 2 = Equalizer | 3 = Themes (Palette) | 4 = Settings
 * Includes the glowing active gold dot indicator below the active icon.
 */
@Composable
fun NavIcon(k: Int, sel: Boolean) {
    val col = if (sel) Tm.accent else Tm.text.copy(alpha = 0.72f)
    val vec = when (k) {
        1 -> Icons.Rounded.LibraryMusic
        2 -> Icons.Rounded.Tune
        3 -> Icons.Rounded.Search
        else -> Icons.Rounded.Settings
    }
    val lbl = when (k) {
        1 -> "Library"
        2 -> "Equalizer"
        3 -> "Search"
        else -> "Settings"
    }
    val dotAlpha by animateFloatAsState(if (sel) 1f else 0f, tween(220), label = "navdot")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = vec, contentDescription = lbl, tint = col, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(4.5.dp)
                .alpha(dotAlpha)
                .clip(CircleShape)
                .background(Tm.accent)
        )
    }
}

/** 48-bar Luxe Gold glowing waveform seek bar using real MediaCodec peaks. */
@Composable
fun Waveform(
    seed: Long,
    frac: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier,
    peaks: FloatArray? = null,
    onDone: () -> Unit = {}
) {
    val bars = remember(seed, peaks) {
        peaks ?: java.util.Random(seed).let { r -> FloatArray(48) { 0.22f + 0.78f * r.nextFloat() } }
    }
    val cb by rememberUpdatedState(onSeek)
    val done by rememberUpdatedState(onDone)
    val ac = Tm.accent
    val tx = Tm.text
    Canvas(
        modifier
            .pointerInput(Unit) { detectTapGestures { cb((it.x / size.width).coerceIn(0f, 1f)); done() } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, _ ->
                    c.consume(); cb((c.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val n = bars.size
        val gap = size.width / n
        val barW = (gap * 0.50f).coerceAtLeast(3f)
        for (i in 0 until n) {
            val h = (size.height * bars[i]).coerceAtLeast(6f)
            val x = gap * i + (gap - barW) / 2f
            val y = (size.height - h) / 2f
            val played = i.toFloat() / n <= frac
            if (played && Tm.cur.luxe) {
                // Subtle golden bloom behind active waveform bars
                drawRoundRect(
                    color = ac.copy(alpha = 0.26f),
                    topLeft = Offset(x - 1.5f, y - 1.5f),
                    size = Size(barW + 3f, h + 3f),
                    cornerRadius = CornerRadius((barW + 3f) / 2f, (barW + 3f) / 2f)
                )
            }
            drawRoundRect(
                color = if (played) ac else tx.copy(0.20f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun SeekBar(frac: Float, onSeek: (Float) -> Unit, modifier: Modifier, onDone: () -> Unit = {}) {
    val cb by rememberUpdatedState(onSeek)
    val done by rememberUpdatedState(onDone)
    val g = Tm.grad
    val ac = Tm.accent
    val tx = Tm.text
    Canvas(
        modifier
            .height(28.dp)
            .pointerInput(Unit) { detectTapGestures { cb((it.x / size.width).coerceIn(0f, 1f)); done() } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, _ ->
                    c.consume(); cb((c.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2
        val x = size.width * frac
        drawRoundRect(tx.copy(0.18f), Offset(0f, cy - 2.5f), Size(size.width, 5f), CornerRadius(3f))
        drawRoundRect(Brush.horizontalGradient(g, 0f, size.width), Offset(0f, cy - 2.5f), Size(x.coerceAtLeast(1f), 5f), CornerRadius(3f))
        drawCircle(ac.copy(0.32f), 16f, Offset(x, cy))
        drawCircle(ac, 9f, Offset(x, cy))
    }
}

@Composable
fun RingPlay(playing: Boolean, onClick: () -> Unit) {
    val g = Tm.grad
    Box(Modifier.size(74.dp).bounce(onClick), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(Brush.sweepGradient(g + g.first()), r - 4f, style = Stroke(6f))
            drawCircle(Color.White.copy(0.08f), r - 10f)
        }
        Ico(if (playing) "pause" else "play", 34.dp, Tm.text)
    }
}

@Composable
fun Bar(
    v: Float,
    lo: Float,
    hi: Float,
    label: String,
    valText: String,
    h: Dp = 160.dp,
    w: Dp = 22.dp,
    onChange: (Float) -> Unit
) {
    val cb by rememberUpdatedState(onChange)
    val ac = Tm.accent
    val tx = Tm.text
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        T(valText, 10.sp, 0.72f)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .width(w)
                .height(h)
                .glass(w / 2)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { c, _ ->
                        c.consume()
                        cb(lo + (hi - lo) * (1f - (c.position.y / size.height).coerceIn(0f, 1f)))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { cb(lo + (hi - lo) * (1f - (it.y / size.height).coerceIn(0f, 1f))) }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val base = if (lo < 0f) size.height * hi / (hi - lo) else size.height
                val y = size.height * (hi - v) / (hi - lo)
                if (lo < 0f) drawLine(tx.copy(0.28f), Offset(0f, base), Offset(size.width, base), 2f)
                drawRoundRect(
                    ac.copy(0.92f),
                    Offset(size.width * 0.18f, minOf(y, base)),
                    Size(size.width * 0.64f, abs(y - base).coerceAtLeast(3f)),
                    CornerRadius(size.width * 0.32f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        T(label, 10.sp, 0.85f)
    }
}

@Composable
fun HSlider(v: Float, lo: Float, hi: Float, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    val ac = Tm.accent
    val tx = Tm.text
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, _ ->
                    c.consume()
                    cb(lo + (hi - lo) * ((c.position.x - 14f) / (size.width - 28f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    cb(lo + (hi - lo) * ((it.x - 14f) / (size.width - 28f)).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2
        val pad = 14f
        val span = size.width - 2 * pad
        val fx = pad + span * (v - lo) / (hi - lo)
        val base = if (lo < 0f) pad + span * (-lo) / (hi - lo) else pad
        drawRoundRect(tx.copy(0.18f), Offset(pad, cy - 3.5f), Size(span, 7f), CornerRadius(4f))
        drawRoundRect(ac, Offset(minOf(fx, base), cy - 3.5f), Size(abs(fx - base).coerceAtLeast(1f), 7f), CornerRadius(4f))
        drawCircle(ac.copy(0.28f), 15f, Offset(fx, cy))
        drawCircle(ac, 10.5f, Offset(fx, cy))
    }
}

@Composable
fun SliderRow(label: String, valText: String, v: Float, lo: Float, hi: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            T(label, 14.sp, 0.92f)
            T(valText, 13.sp, 0.72f)
        }
        HSlider(v, lo, hi, onChange)
    }
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val ac = Tm.accent
    val x by animateDpAsState(if (on) 22.dp else 2.dp, label = "tg")
    val bg by animateColorAsState(if (on) ac.copy(0.95f) else Tm.text.copy(0.16f), label = "tgc")
    val thumb = if (on) Tm.onAccent else Tm.text.copy(0.75f)
    Box(
        Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable { onChange(!on) }
    ) {
        Box(Modifier.offset(x, 2.dp).size(24.dp).clip(CircleShape).background(thumb))
    }
}

@Composable
fun Tile(title: String, on: Boolean?, onToggle: (Boolean) -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T(title, 16.sp, mod = Modifier.weight(1f), w = FontWeight.SemiBold, serif = true)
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
    val shape = RoundedCornerShape(20.dp * Tm.radiusMul)
    val a by animateFloatAsState(if (hi) 1f else 0f, tween(220), label = "pill")
    Box(
        mod
            .bounce(onClick)
            .glass(20.dp, false)
            .background(ac.copy(0.22f * a))
            .border(1.2.dp, ac.copy(0.85f * a), shape)
            .padding(horizontal = if (compact) 8.dp else 16.dp, vertical = if (compact) 9.dp else 11.dp),
        Alignment.Center
    ) {
        T(
            if (hi && !compact) "✓ " + t else t,
            if (compact) 12.sp else 14.sp,
            lines = 1,
            w = if (hi) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

fun Modifier.bounce(onClick: () -> Unit): Modifier = bounceLong(null, onClick)

/** Same press animation as [bounce], plus an optional long press. */
fun Modifier.bounceLong(onLong: (() -> Unit)?, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    var down by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(
        if (pressed || down) 0.92f else 1f,
        spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "bounce"
    )
    val tap by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLong)
    val m = this.graphicsLayer { scaleX = sc; scaleY = sc }
    if (onLong == null) m.clickable(interactionSource = src, indication = null, onClick = onClick)
    else m.pointerInput(Unit) {
        detectTapGestures(
            onPress = { down = true; tryAwaitRelease(); down = false },
            onTap = { tap() },
            onLongPress = { long?.invoke() }
        )
    }
}

@Composable
fun NowBars(playing: Boolean) {
    val tr = rememberInfiniteTransition(label = "nb")
    val a by tr.animateFloat(0.3f, 1f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by tr.animateFloat(1f, 0.35f, infiniteRepeatable(tween(430, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by tr.animateFloat(0.5f, 1f, infiniteRepeatable(tween(610, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    val col = Tm.accent
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val hs = if (playing) listOf(a, b, c) else listOf(0.5f, 0.8f, 0.4f)
        hs.forEachIndexed { i, f ->
            drawRoundRect(col, Offset(w * (0.08f + 0.32f * i), h * (1f - f)), Size(w * 0.22f, h * f), CornerRadius(w * 0.08f))
        }
    }
}

class Item(val art: Song?, val title: String, val sub: String, val isSong: Boolean = false, val click: () -> Unit)

@Composable
fun ItemsView(
    list: List<Item>, grid: Boolean, cols: Int = 3,
    selected: Set<Long> = emptySet(), selecting: Boolean = false,
    onLong: (Item) -> Unit = {}, onToggle: (Item) -> Unit = {}
) {
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(28.dp), Alignment.Center) {
            T("No audio tracks found here.", 14.sp, 0.6f)
        }
        return
    }
    if (grid) {
        LazyVerticalGrid(
            GridCells.Fixed(cols),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(list) { x ->
                val art = x.art
                val playingNow = x.isSong && art != null && S.curId == art.id.toString()
                val isSel = x.isSong && art != null && art.id in selected
                Column(Modifier.bounceLong(if (x.isSong && art != null) ({ onLong(x) }) else null) { if (selecting && x.isSong) onToggle(x) else x.click() }) {
                    Box {
                        Cover(art, 16.dp, Modifier.fillMaxWidth().aspectRatio(1f), glow = playingNow || isSel)
                        if (selecting && x.isSong) SelCheck(isSel, Modifier.align(Alignment.TopStart).padding(6.dp))
                        if (playingNow) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(0.75f))
                                    .padding(4.dp)
                            ) { NowBars(S.playing) }
                        }
                    }
                    T(x.title, 13.sp, mod = Modifier.padding(top = 6.dp, start = 2.dp), lines = 1, w = if (playingNow) FontWeight.Bold else FontWeight.Medium)
                    T(x.sub, 11.sp, 0.62f, Modifier.padding(start = 2.dp), 1)
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(list) { x ->
                val art = x.art
                val playingNow = x.isSong && art != null && S.curId == art.id.toString()
                val isSel = x.isSong && art != null && art.id in selected
                val shape = RoundedCornerShape(18.dp * Tm.radiusMul)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .bounceLong(if (x.isSong && art != null) ({ onLong(x) }) else null) { if (selecting && x.isSong) onToggle(x) else x.click() }
                        .then(
                            if (playingNow || isSel) Modifier.glass(18.dp, true).border(1.2.dp, Tm.accent.copy(0.8f), shape)
                            else Modifier.glass(18.dp, false)
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selecting && x.isSong) { SelCheck(isSel); Spacer(Modifier.width(10.dp)) }
                    Cover(art, 12.dp, Modifier.size(48.dp))
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(
                            text = x.title,
                            color = if (playingNow) Tm.accent else Tm.text,
                            fontSize = 15.sp,
                            fontWeight = if (playingNow) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        val detail = if (x.isSong && art != null) "${x.sub} · ${art.formatLabel}" else x.sub
                        T(detail, 12.sp, 0.65f, lines = 1)
                    }
                    if (playingNow) {
                        Spacer(Modifier.width(8.dp))
                        NowBars(S.playing)
                    } else if (x.isSong && art != null && art.dur > 0) {
                        Spacer(Modifier.width(8.dp))
                        T(fmt(art.dur), 11.sp, 0.55f)
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLabel(t: String) = Text(
    text = t,
    color = Tm.labelGold,
    fontSize = 10.sp,
    letterSpacing = 1.8.sp,
    fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
)

@Composable
fun ScreenTitle(title: String, sub: String = "", right: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 26.sp, w = FontWeight.Medium, lines = 1, serif = true)
            if (sub.isNotEmpty()) T(sub, 12.sp, 0.65f, lines = 1)
        }
        right()
    }
}

@Composable
fun Chip(text: String, sel: Boolean, mod: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val ac = Tm.accent
    val shape = RoundedCornerShape(50)
    val bg = if (sel) ac else Color.Transparent
    val textColor = if (sel) Tm.onAccent else Tm.text.copy(0.8f)
    Box(
        mod
            .bounce(onClick)
            .then(
                if (sel) Modifier.clip(shape).background(bg, shape)
                else Modifier.glass(20.dp, false)
            )
            .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 8.dp),
        Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = if (compact) 12.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}


/** Thick, round-capped shuffle icon (two crossing arrows). */
@Composable
fun ShuffleIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(2.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(build: Path.() -> Unit) = drawPath(Path().apply(build), tint, style = st)
        line { moveTo(3f * u, 17.5f * u); lineTo(6.5f * u, 17.5f * u); cubicTo(12f * u, 17.5f * u, 12f * u, 6.5f * u, 17.5f * u, 6.5f * u); lineTo(20.5f * u, 6.5f * u) }
        line { moveTo(3f * u, 6.5f * u); lineTo(6.5f * u, 6.5f * u); cubicTo(12f * u, 6.5f * u, 12f * u, 17.5f * u, 17.5f * u, 17.5f * u); lineTo(20.5f * u, 17.5f * u) }
        line { moveTo(17.1f * u, 3.3f * u); lineTo(20.6f * u, 6.5f * u); lineTo(17.1f * u, 9.7f * u) }
        line { moveTo(17.1f * u, 14.3f * u); lineTo(20.6f * u, 17.5f * u); lineTo(17.1f * u, 20.7f * u) }
    }
}
