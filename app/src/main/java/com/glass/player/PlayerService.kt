package com.glass.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlayerService : MediaSessionService() {
    private var session: MediaSession? = null
    private val wl = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { WidgetUi.update(this@PlayerService) }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { WidgetUi.update(this@PlayerService) }
    }
    override fun onCreate() {
        super.onCreate()
        PlayerHolder.init(this)
        PlayerHolder.player.addListener(wl)
        session = MediaSession.Builder(this, PlayerHolder.player).build()
    }
    override fun onGetSession(info: MediaSession.ControllerInfo) = session
    override fun onDestroy() {
        PlayerHolder.player.removeListener(wl)
        session?.release(); super.onDestroy()
    }
}
