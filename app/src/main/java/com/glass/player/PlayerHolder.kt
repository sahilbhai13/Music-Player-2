@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.glass.player

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

object PlayerHolder {
    lateinit var player: ExoPlayer
    private var ready = false
    val crossfade = mutableIntStateOf(0)
    private val attrs = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()

    fun init(c: Context) {
        if (ready) return
        ready = true
        val pr = c.getSharedPreferences("p", 0)
        val hi = pr.getBoolean("hires", false)
        val rf = object : DefaultRenderersFactory(c) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput || hi)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf<AudioProcessor>(DspProcessor())).build()
        }
        player = ExoPlayer.Builder(c, rf).setAudioAttributes(attrs, pr.getBoolean("focus", true))
            .setHandleAudioBecomingNoisy(true).build()
    }

    fun setFocus(on: Boolean) { player.setAudioAttributes(attrs, on) }
}
