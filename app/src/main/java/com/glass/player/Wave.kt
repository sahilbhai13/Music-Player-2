package com.glass.player

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.nio.ByteOrder
import kotlin.math.abs

/** Real waveform: decodes the song once and keeps 56 loudness peaks. */
object Wave {
    private val cache = HashMap<Long, FloatArray>()
    fun peek(id: Long): FloatArray? = synchronized(cache) { cache[id] }

    fun load(c: Context, s: Song, bars: Int = 56): FloatArray? {
        peek(s.id)?.let { return it }
        if (s.dur > 15 * 60_000L) return null
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(c, s.uri, null)
            var ti = -1
            for (i in 0 until ex.trackCount) {
                if (ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) { ti = i; break }
            }
            if (ti < 0) return null
            ex.selectTrack(ti)
            val fmt = ex.getTrackFormat(ti)
            val durUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else s.dur * 1000
            if (durUs <= 0) return null
            val cd = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec = cd
            cd.configure(fmt, null, null, 0)
            cd.start()
            val peaks = FloatArray(bars)
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            var guard = 0
            while (!outDone && guard++ < 400000) {
                if (!inDone) {
                    val ii = cd.dequeueInputBuffer(5000)
                    if (ii >= 0) {
                        val buf = cd.getInputBuffer(ii)!!
                        val n = ex.readSampleData(buf, 0)
                        if (n < 0) { cd.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { cd.queueInputBuffer(ii, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val oi = cd.dequeueOutputBuffer(info, 5000)
                if (oi >= 0) {
                    val ob = cd.getOutputBuffer(oi)
                    if (ob != null && info.size > 0) {
                        val b = (info.presentationTimeUs * bars / durUs).toInt().coerceIn(0, bars - 1)
                        val sb = ob.order(ByteOrder.nativeOrder()).asShortBuffer()
                        val len = sb.remaining()
                        val step = maxOf(1, len / 240)
                        var m = 0
                        var i = 0
                        while (i < len) { val v = abs(sb.get(i).toInt()); if (v > m) m = v; i += step }
                        val pk = m / 32768f
                        if (pk > peaks[b]) peaks[b] = pk
                    }
                    cd.releaseOutputBuffer(oi, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                }
            }
            val mx = peaks.maxOrNull() ?: 0f
            if (mx <= 0f) return null
            val res = FloatArray(bars) { 0.15f + 0.85f * (peaks[it] / mx) }
            synchronized(cache) { if (cache.size > 120) cache.clear(); cache[s.id] = res }
            return res
        } catch (e: Exception) {
            return null
        } finally {
            try { codec?.stop(); codec?.release() } catch (_: Exception) {}
            try { ex.release() } catch (_: Exception) {}
        }
    }
}
