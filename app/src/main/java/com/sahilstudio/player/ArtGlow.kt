package com.sahilstudio.player

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Glow texture of one song plus the colours used for the thin rim around its cover. */
class GlowData(val img: ImageBitmap, val rim: List<Color>)

/** Small cache of the glow data (one tiny bitmap per song). */
object ArtGlowCache {
    private val map = LinkedHashMap<String, GlowData>()
    @Synchronized fun get(k: String): GlowData? = map[k]
    @Synchronized fun put(k: String, v: GlowData) {
        map[k] = v
        while (map.size > 24) { val f = map.keys.iterator().next(); map.remove(f) }
    }
}

/** How far the glow reaches beyond the cover, as a fraction of the cover size. */
fun glowRange(): Float = 0.36f * Tm.glowSize

private fun boost(c: Int, hsv: FloatArray): Int {
    android.graphics.Color.colorToHSV(c, hsv)
    hsv[1] = minOf(1f, hsv[1] * 1.35f)
    hsv[2] = minOf(1f, hsv[2] * 1.6f + 0.1f)
    return android.graphics.Color.HSVToColor(hsv)
}

/**
 * Builds a tiny texture (28x28) whose colours come from the edges of the cover art and whose alpha fades to zero outwards.
 * Stretching it with bilinear filtering gives a wide, soft glow in the colours of the song's own picture, on every Android version.
 */
private fun buildGlow(art: ImageBitmap, rc: Float): GlowData? = try {
    val src = art.asAndroidBitmap()
    val mid = Bitmap.createScaledBitmap(src, 48, 48, true)
    val small = Bitmap.createScaledBitmap(mid, 12, 12, true)
    val n = 28
    val px = IntArray(n * n)
    val hsv = FloatArray(3)
    for (y in 0 until n) for (x in 0 until n) {
        val ux = (x + 0.5f) / n * 2f - 1f
        val uy = (y + 0.5f) / n * 2f - 1f
        val d = sqrt(sqrt(ux * ux * ux * ux + uy * uy * uy * uy))
        val ax = (ux / rc).coerceIn(-1f, 1f)
        val ay = (uy / rc).coerceIn(-1f, 1f)
        val sx = ((ax + 1f) / 2f * 11.99f).toInt().coerceIn(0, 11)
        val sy = ((ay + 1f) / 2f * 11.99f).toInt().coerceIn(0, 11)
        val c2 = boost(small.getPixel(sx, sy), hsv)
        val t = (1f - (d - rc) / (1f - rc)).coerceIn(0f, 1f)
        val a = if (d <= rc) 1f else t * sqrt(t)
        px[y * n + x] = ((a * 255f).toInt() shl 24) or (c2 and 0x00FFFFFF)
    }
    // rim colours: eight points around the picture, starting at the top-left corner
    val pts = listOf(1 to 1, 6 to 0, 10 to 1, 11 to 6, 10 to 10, 6 to 11, 1 to 10, 0 to 6)
    val rim = pts.map { (sx, sy) -> Color(boost(small.getPixel(sx, sy), hsv)) }
    GlowData(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap(), rim)
} catch (_: Exception) { null }

private suspend fun glowFor(ctx: Context, song: Song, k: Float): GlowData? {
    val key = song.id.toString() + ":" + (k * 100f).roundToInt()
    ArtGlowCache.get(key)?.let { return it }
    return withContext(Dispatchers.IO) {
        val art = Art.peek(song.id) ?: Art.load(ctx, song)
        if (art == null) null else buildGlow(art, 1f / (1f + 2f * k))?.also { ArtGlowCache.put(key, it) }
    }
}

/** Colours for the thin gradient rim around the cover (same artwork colours as the glow). */
@Composable
fun rememberArtRim(song: Song?): List<Color>? {
    val ctx = LocalContext.current
    val k = glowRange()
    val d by produceState<GlowData?>(null, song?.id, k) { value = if (song == null) null else glowFor(ctx, song, k) }
    return d?.rim
}

/** Wide colour glow behind the cover, taken from the song's own artwork. [alpha] is read while drawing so swipes cross-fade smoothly. */
@Composable
fun ArtGlow(song: Song?, cs: Dp, alpha: () -> Float) {
    val ctx = LocalContext.current
    val k = glowRange()
    val data by produceState<GlowData?>(null, song?.id, k) { value = if (song == null) null else glowFor(ctx, song, k) }
    val g = data?.img ?: return
    Canvas(Modifier.fillMaxSize()) {
        val a = alpha()
        if (a > 0.01f) {
            val w = (cs.toPx() * (1f + 2f * k)).roundToInt()
            val x = (size.width / 2f - w / 2f).roundToInt()
            val y = (size.height / 2f - w / 2f).roundToInt()
            drawImage(g, IntOffset.Zero, IntSize(g.width, g.height), IntOffset(x, y), IntSize(w, w), alpha = a, filterQuality = FilterQuality.Low)
        }
    }
}

/** The three colours along the bottom edge of the artwork (left, middle, right), used to tint the spectrum bars. */
fun spectrumColors(rim: List<Color>?): List<Color>? = rim?.takeIf { it.size >= 7 }?.let { listOf(it[6], it[5], it[4]) }

/**
 * Soft spectrum bars rising upwards from the horizontal line at [baseY] (they sit behind the controls).
 * [spec] holds 32 levels from 0 to 1, [level] fades everything in and out with play and pause, [alpha] is the user's transparency.
 */
fun DrawScope.drawSpectrum(spec: FloatArray, level: Float, cols: List<Color>?, fallback: Color, baseY: Float, alpha: Float) {
    if (level < 0.02f || baseY < 8f) return
    val n = spec.size
    val bw = size.width / n
    val maxH = baseY * 0.62f
    for (i in 0 until n) {
        val v = (spec[i] * level).coerceIn(0f, 1f)
        val h = maxOf(4.dp.toPx() * level, v * maxH)
        val c = if (cols == null || cols.size < 2) fallback else {
            val pos = i / (n - 1f) * (cols.size - 1)
            val k = minOf(pos.toInt(), cols.size - 2)
            lerp(cols[k], cols[k + 1], pos - k)
        }
        drawRoundRect(
            Brush.verticalGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)), startY = baseY, endY = baseY - h),
            Offset(i * bw + bw * 0.12f, baseY - h), Size(bw * 0.76f, h), CornerRadius(bw * 0.3f)
        )
    }
}
