package com.sahilstudio.player

import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlayerService : MediaSessionService() {
    private var session: MediaSession? = null
    private val main = Handler(Looper.getMainLooper())
    private var taps = 0

    private val wl = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { WidgetUi.update(this@PlayerService) }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { WidgetUi.update(this@PlayerService) }
    }

    // Wired earphone button: 1 press = play/pause, 2 presses = next, 3 presses = previous
    private val tapRun = Runnable {
        val p = PlayerHolder.player
        when (taps) {
            1 -> if (p.isPlaying) p.pause() else p.play()
            2 -> p.seekToNext()
            else -> p.seekToPrevious()
        }
        taps = 0
    }

    private fun keyEventOf(intent: Intent): KeyEvent? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)

    private val cb = object : MediaSession.Callback {
        override fun onMediaButtonEvent(session: MediaSession, controllerInfo: MediaSession.ControllerInfo, intent: Intent): Boolean {
            val ev = keyEventOf(intent) ?: return false
            if (ev.action != KeyEvent.ACTION_DOWN) return true
            if (ev.repeatCount > 0) return true
            val p = PlayerHolder.player
            when (ev.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY -> p.play()
                KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP -> p.pause()
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> if (p.isPlaying) p.pause() else p.play()
                KeyEvent.KEYCODE_HEADSETHOOK -> {
                    taps++
                    main.removeCallbacks(tapRun)
                    main.postDelayed(tapRun, 350)
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> p.seekToNext()
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> p.seekToPrevious()
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> p.seekTo(p.currentPosition + 10000)
                KeyEvent.KEYCODE_MEDIA_REWIND -> p.seekTo((p.currentPosition - 10000).coerceAtLeast(0))
                else -> return false
            }
            return true
        }
    }

    override fun onCreate() {
        super.onCreate()
        PlayerHolder.init(this)
        PlayerHolder.player.addListener(wl)
        session = MediaSession.Builder(this, PlayerHolder.player).setId("one3_music").setCallback(cb).build()
    }

    override fun onGetSession(info: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        main.removeCallbacks(tapRun)
        PlayerHolder.player.removeListener(wl)
        session?.release(); session = null
        super.onDestroy()
    }
}
