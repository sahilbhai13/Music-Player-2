@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.sahilstudio.player

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableIntStateOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

object PlayerHolder {
    lateinit var player: ExoPlayer
    lateinit var helper: ExoPlayer      // plays the tail of the outgoing song during a crossfade
    private var ready = false
    val crossfade = mutableIntStateOf(0)
    private val attrs = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()
    private var fading = false
    private var fadeStart = 0L
    private var fadeLen = 1L
    private var prepFor = ""

    private fun build(c: Context, hi: Boolean, focus: Boolean): ExoPlayer {
        val rf = object : DefaultRenderersFactory(c) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput || hi)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf<AudioProcessor>(DspProcessor())).build()
        }
        return ExoPlayer.Builder(c, rf).setAudioAttributes(attrs, focus).setHandleAudioBecomingNoisy(focus).build()
    }

    fun init(c: Context) {
        if (ready) return
        ready = true
        val pr = c.getSharedPreferences("p", 0)
        val hi = pr.getBoolean("hires", false)
        player = build(c, hi, pr.getBoolean("focus", true))
        helper = build(c, hi, false)
    }

    fun setFocus(on: Boolean) { player.setAudioAttributes(attrs, on) }

    private fun endFade() {
        fading = false
        helper.stop(); helper.clearMediaItems()
        prepFor = ""
        player.volume = 1f
    }

    /**
     * Overlapping crossfade. Near the end of a song the helper player takes over the
     * outgoing song's tail (fading out) while the main player starts the next song (fading in).
     * Call every ~200 ms on the main thread.
     */
    fun tick(baseVol: Float) {
        val p = player
        val h = helper
        val cf = crossfade.intValue * 1000L
        val now = SystemClock.uptimeMillis()
        if (fading) {
            val t = ((now - fadeStart).toFloat() / fadeLen).coerceIn(0f, 1f)
            val e = t * t * (3f - 2f * t)
            p.volume = e * baseVol
            h.volume = (1f - e) * baseVol
            h.playWhenReady = p.playWhenReady
            if (t >= 1f) endFade()
            return
        }
        p.volume = baseVol
        val dur = p.duration
        val ok = cf > 0L && dur != C.TIME_UNSET && dur > cf * 2 && p.isPlaying && p.hasNextMediaItem() &&
            p.repeatMode != Player.REPEAT_MODE_ONE
        if (!ok) {
            if (prepFor.isNotEmpty() && h.mediaItemCount > 0) { h.stop(); h.clearMediaItems(); prepFor = "" }
            return
        }
        val cur = p.currentMediaItem ?: return
        val remain = dur - p.currentPosition
        if (remain <= cf + 5000L && prepFor != cur.mediaId) {
            prepFor = cur.mediaId
            h.volume = 0f
            h.playWhenReady = false
            h.setMediaItem(cur, maxOf(0L, dur - cf))
            h.setPlaybackSpeed(S.speed)
            h.prepare()
        }
        if (remain <= cf && prepFor == cur.mediaId && h.playbackState == Player.STATE_READY) {
            fading = true
            fadeStart = now
            fadeLen = maxOf(600L, remain)
            h.volume = baseVol
            h.playWhenReady = true
            p.volume = 0f
            p.seekToNext()
        }
    }
}
