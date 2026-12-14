package com.sahilstudio.player

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidBitmap

class PlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) { WidgetUi.update(context) }
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        PlayerHolder.init(c.applicationContext)
        val p = PlayerHolder.player
        when (i.action) {
            "com.sahilstudio.player.PREV" -> p.seekToPrevious()
            "com.sahilstudio.player.NEXT" -> p.seekToNext()
            "com.sahilstudio.player.PLAY" -> if (p.isPlaying) p.pause() else p.play()
        }
        WidgetUi.update(c)
    }
}

object WidgetUi {
    private fun pi(app: Context, name: String): PendingIntent =
        PendingIntent.getBroadcast(app, name.hashCode(),
            Intent(app, WidgetActionReceiver::class.java).setAction("com.sahilstudio.player." + name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** Call on the main thread (the player must be read there). */
    fun update(c: Context) {
        val app = c.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val cn = ComponentName(app, PlayerWidget::class.java)
        if (mgr.getAppWidgetIds(cn).isEmpty()) return
        PlayerHolder.init(app)
        val p = PlayerHolder.player
        val item = p.currentMediaItem
        val title = item?.mediaMetadata?.title?.toString() ?: "One3 Infinite"
        val artist = item?.mediaMetadata?.artist?.toString() ?: "Tap to open"
        val playing = p.isPlaying
        val id = item?.mediaId?.toLongOrNull()

        fun push(bmp: Bitmap?) {
            val v = RemoteViews(app.packageName, R.layout.widget)
            v.setTextViewText(R.id.w_title, title)
            v.setTextViewText(R.id.w_artist, artist)
            v.setImageViewResource(R.id.w_play, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
            if (bmp != null) v.setImageViewBitmap(R.id.w_cover, bmp) else v.setImageViewResource(R.id.w_cover, R.drawable.ic_launcher_fg)
            v.setOnClickPendingIntent(R.id.w_prev, pi(app, "PREV"))
            v.setOnClickPendingIntent(R.id.w_play, pi(app, "PLAY"))
            v.setOnClickPendingIntent(R.id.w_next, pi(app, "NEXT"))
            v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            mgr.updateAppWidget(cn, v)
        }

        push(null)
        if (id != null) {
            Thread {
                val bm = try {
                    Art.load(app, Song(id, "", "", "", "", "", 0L, 0L, 0L, 0L, 0, 0,
                        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)))?.asAndroidBitmap()
                } catch (_: Exception) { null }
                if (bm != null) push(Bitmap.createScaledBitmap(bm, 220, 220, true))
            }.start()
        }
    }
}
