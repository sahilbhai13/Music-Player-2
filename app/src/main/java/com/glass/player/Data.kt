package com.glass.player

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.MediaStore.Audio.Media as M
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class Song(val id: Long, val title: String, val artist: String, val album: String, val folder: String,
                val file: String, val added: Long, val modified: Long, val dur: Long, val size: Long,
                val year: Int, val track: Int, val uri: Uri)

val sortNames = listOf("Title", "Artist", "Album", "Date added", "Date modified", "Duration",
    "File name", "File size", "Year", "Track number")

fun sortSongs(l: List<Song>, key: Int, asc: Boolean): List<Song> {
    val c: Comparator<Song> = when (key) {
        0 -> compareBy<Song> { it.title.lowercase() }
        1 -> compareBy<Song> { it.artist.lowercase() }
        2 -> compareBy<Song> { it.album.lowercase() }
        3 -> compareBy<Song> { it.added }
        4 -> compareBy<Song> { it.modified }
        5 -> compareBy<Song> { it.dur }
        6 -> compareBy<Song> { it.file.lowercase() }
        7 -> compareBy<Song> { it.size }
        8 -> compareBy<Song> { it.year }
        else -> compareBy<Song> { it.track }
    }
    return l.sortedWith(if (asc) c else c.reversed())
}

fun loadSongs(c: Context): List<Song> {
    val out = ArrayList<Song>()
    val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val proj = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.DATE_MODIFIED,
        MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.TRACK)
    c.contentResolver.query(base, proj, MediaStore.Audio.Media.IS_MUSIC + "!=0", null, null)?.use { q ->
        while (q.moveToNext()) {
            val path = q.getString(4) ?: ""
            out.add(Song(q.getLong(0), q.getString(1) ?: "Unknown", q.getString(2) ?: "Unknown artist",
                q.getString(3) ?: "Unknown album",
                path.substringBeforeLast('/', "").substringAfterLast('/').ifEmpty { "Music" },
                path.substringAfterLast('/'), q.getLong(5), q.getLong(6), q.getLong(7), q.getLong(8),
                q.getInt(9), q.getInt(10), ContentUris.withAppendedId(base, q.getLong(0))))
        }
    }
    return out
}

fun loadBmp(c: Context, u: Uri): ImageBitmap? = try {
    c.contentResolver.openInputStream(u)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
    }
} catch (_: Exception) { null }

object Art {
    private val cache = object : LruCache<Long, ImageBitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: ImageBitmap) = value.width * value.height * 4
    }
    private val miss = HashSet<Long>()

    private fun decode(b: ByteArray): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        var s = 1
        while (maxOf(o.outWidth, o.outHeight) / s > 700) s *= 2
        return BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s })
    }

    fun peek(id: Long): ImageBitmap? = cache.get(id)

    fun load(c: Context, s: Song): ImageBitmap? {
        cache.get(s.id)?.let { return it }
        if (synchronized(miss) { miss.contains(s.id) }) return null
        var bm: Bitmap? = null
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(c, s.uri)
                r.embeddedPicture?.let { b -> bm = decode(b) }
            } finally { r.release() }
        } catch (_: Exception) {}
        if (bm == null && Build.VERSION.SDK_INT >= 29) {
            try { bm = c.contentResolver.loadThumbnail(s.uri, Size(512, 512), null) } catch (_: Exception) {}
        }
        val out = bm?.asImageBitmap()
        if (out != null) cache.put(s.id, out) else synchronized(miss) { miss.add(s.id) }
        return out
    }
}
