package com.sahilstudio.player

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.nio.ByteOrder
import kotlin.math.abs

/** Real waveform: decodes the song once and keeps one loudness (RMS) value per bar. */
object Wave {
    private val cache = HashMap<Long, FloatArray>()
    fun peek(id: Long): FloatArray? = synchronized(cache) { cache[id] }

    fun load(c: Context, s: Song, bars: Int = 48): FloatArray? {
        peek(s.id)?.let { return it }
        if (s.dur > 25 * 60_000L) return null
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
            // Loudness (RMS) of every bar. Peaks are useless here: loud songs hit full scale everywhere, which made every bar the same height.
            val sumSq = DoubleArray(bars)
            val cnt = IntArray(bars)
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            var isFloat = false
            var guard = 0
            while (!outDone && guard++ < 600000) {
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
                if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val of = cd.outputFormat
                    isFloat = of.containsKey(MediaFormat.KEY_PCM_ENCODING) && of.getInteger(MediaFormat.KEY_PCM_ENCODING) == 4
                } else if (oi >= 0) {
                    val ob = cd.getOutputBuffer(oi)
                    if (ob != null && info.size > 0) {
                        val b = (info.presentationTimeUs * bars / durUs).toInt().coerceIn(0, bars - 1)
                        ob.position(info.offset); ob.limit(info.offset + info.size)
                        ob.order(ByteOrder.nativeOrder())
                        if (isFloat) {
                            val fb = ob.asFloatBuffer()
                            val len = fb.remaining()
                            val step = maxOf(1, len / 400)
                            var i = 0
                            while (i < len) { val v = fb.get(i).toDouble(); sumSq[b] += v * v; cnt[b]++; i += step }
                        } else {
                            val sb = ob.asShortBuffer()
                            val len = sb.remaining()
                            val step = maxOf(1, len / 400)
                            var i = 0
                            while (i < len) { val v = sb.get(i) / 32768.0; sumSq[b] += v * v; cnt[b]++; i += step }
                        }
                    }
                    cd.releaseOutputBuffer(oi, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                }
            }
            val rms = FloatArray(bars) { if (cnt[it] > 0) Math.sqrt(sumSq[it] / cnt[it]).toFloat() else 0f }
            if ((rms.maxOrNull() ?: 0f) <= 0f) return null
            // bars with no data take their neighbour's value
            for (i in 1 until bars) if (cnt[i] == 0) rms[i] = rms[i - 1]
            for (i in bars - 2 downTo 0) if (cnt[i] == 0) rms[i] = rms[i + 1]
            // stretch the loudness range so quiet and loud parts look different, even in a heavily mastered song
            val sorted = rms.sortedArray()
            val lo = sorted[(bars * 0.22f).toInt().coerceIn(0, bars - 1)] * 0.8f
            val hi = sorted[(bars * 0.96f).toInt().coerceIn(0, bars - 1)].coerceAtLeast(lo + 1e-4f)
            val res = FloatArray(bars) {
                val v = ((rms[it] - lo) / (hi - lo)).coerceIn(0f, 1f)
                0.14f + 0.86f * Math.pow(v.toDouble(), 1.15).toFloat()
            }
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
