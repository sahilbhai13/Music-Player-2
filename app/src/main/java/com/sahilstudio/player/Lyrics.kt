package com.sahilstudio.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File

/** Synced lyrics from the user's own .lrc files. */
object Lyrics {
    class Line(val ms: Long, val text: String)

    private var map: Map<String, String> = emptyMap()
    private var dir: File? = null
    private val ts = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")

    fun init(c: Context) {
        dir = c.filesDir
        try {
            val f = File(c.filesDir, "lrcmap.txt")
            if (f.exists()) {
                map = f.readLines().mapNotNull { ln ->
                    val i = ln.indexOf('\t')
                    if (i > 0) ln.substring(0, i) to ln.substring(i + 1) else null
                }.toMap()
            }
        } catch (_: Exception) {}
    }

    fun count(): Int = map.size

    /** Scans a folder the user picked (and its sub-folders) for .lrc files. */
    fun scan(c: Context, tree: Uri): Int {
        try { c.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        val out = HashMap<String, String>()
        fun walk(docId: String, depth: Int) {
            if (depth > 8) return
            val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            c.contentResolver.query(kids, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { q ->
                while (q.moveToNext()) {
                    val id = q.getString(0) ?: continue
                    val name = q.getString(1) ?: ""
                    val mime = q.getString(2) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) walk(id, depth + 1)
                    else if (name.endsWith(".lrc", true))
                        out[name.substringBeforeLast('.').lowercase()] = DocumentsContract.buildDocumentUriUsingTree(tree, id).toString()
                }
            }
        }
        try { walk(DocumentsContract.getTreeDocumentId(tree), 0) } catch (_: Exception) {}
        map = out
        try { File(dir ?: c.filesDir, "lrcmap.txt").writeText(out.entries.joinToString("\n") { it.key + "\t" + it.value }) } catch (_: Exception) {}
        return out.size
    }

    fun parse(text: String): List<Line> {
        val out = ArrayList<Line>()
        var synced = false
        for (raw in text.lines()) {
            val ms = ts.findAll(raw).toList()
            if (ms.isEmpty()) continue
            synced = true
            val t = raw.substring(ms.last().range.last + 1).trim()
            for (m in ms) {
                val mm = m.groupValues[1].toLong()
                val ss = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val f = if (frac.isEmpty()) 0L else frac.padEnd(3, '0').take(3).toLong()
                out.add(Line(mm * 60000 + ss * 1000 + f, t))
            }
        }
        if (!synced) return text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("[") }.map { Line(-1L, it) }
        return out.sortedBy { it.ms }
    }

    private fun u32(b: ByteArray, o: Int) = ((b[o].toInt() and 0xff) shl 24) or ((b[o + 1].toInt() and 0xff) shl 16) or
        ((b[o + 2].toInt() and 0xff) shl 8) or (b[o + 3].toInt() and 0xff)
    private fun syncsafe(b: ByteArray, o: Int) = ((b[o].toInt() and 0x7f) shl 21) or ((b[o + 1].toInt() and 0x7f) shl 14) or
        ((b[o + 2].toInt() and 0x7f) shl 7) or (b[o + 3].toInt() and 0x7f)

    private fun readFully(ins: java.io.InputStream, buf: ByteArray, len: Int): Int {
        var n = 0
        while (n < len) { val r = ins.read(buf, n, len - n); if (r < 0) break; n += r }
        return n
    }

    private fun decode(b: ByteArray, from: Int, to: Int, enc: Int): String {
        if (to <= from) return ""
        val cs = when (enc) { 0 -> Charsets.ISO_8859_1; 1 -> Charsets.UTF_16; 2 -> Charsets.UTF_16BE; else -> Charsets.UTF_8 }
        return String(b, from, to - from, cs)
    }

    /** Index just after the string terminator found at or after `from`. */
    private fun after(b: ByteArray, from: Int, end: Int, enc: Int): Int {
        var i = from
        if (enc == 1 || enc == 2) {
            while (i + 1 < end) { if (b[i].toInt() == 0 && b[i + 1].toInt() == 0) return i + 2; i += 2 }
            return end
        }
        while (i < end) { if (b[i].toInt() == 0) return i + 1; i++ }
        return end
    }

    private fun uslt(b: ByteArray, s: Int, size: Int): List<Line>? {
        if (size < 5) return null
        val enc = b[s].toInt()
        val end = s + size
        val textStart = after(b, s + 4, end, enc)
        val text = decode(b, textStart, end, enc).replace("\u0000", "").trim()
        if (text.isEmpty()) return null
        return parse(text).ifEmpty { null }
    }

    private fun sylt(b: ByteArray, s: Int, size: Int): List<Line>? {
        if (size < 8) return null
        val enc = b[s].toInt()
        val fmt = b[s + 4].toInt()
        val end = s + size
        var i = after(b, s + 6, end, enc)
        val out = ArrayList<Line>()
        while (i < end) {
            val te = after(b, i, end, enc)
            if (te + 4 > end) break
            val tEnd = if (enc == 1 || enc == 2) te - 2 else te - 1
            val text = decode(b, i, maxOf(i, tEnd), enc).trim()
            val t = u32(b, te).toLong() and 0xffffffffL
            val ms = if (fmt == 2) t else t * 26L
            if (text.isNotEmpty()) out.add(Line(ms, text))
            i = te + 4
        }
        return if (out.isEmpty()) null else out.sortedBy { it.ms }
    }

    private fun id3(b: ByteArray, n: Int, ver: Int, flags: Int): List<Line>? {
        var pos = 0
        if ((flags and 0x40) != 0 && n >= 4) pos = if (ver == 4) syncsafe(b, 0) else u32(b, 0) + 4
        val idLen = if (ver == 2) 3 else 4
        val hdr = if (ver == 2) 6 else 10
        var us: List<Line>? = null
        var sy: List<Line>? = null
        while (pos + hdr <= n) {
            if (b[pos].toInt() == 0) break
            val id = String(b, pos, idLen, Charsets.ISO_8859_1)
            val fs = when (ver) {
                2 -> ((b[pos + 3].toInt() and 0xff) shl 16) or ((b[pos + 4].toInt() and 0xff) shl 8) or (b[pos + 5].toInt() and 0xff)
                4 -> syncsafe(b, pos + 4)
                else -> u32(b, pos + 4)
            }
            val st = pos + hdr
            if (fs <= 0 || st + fs > n) break
            if (id == "USLT" || id == "ULT") us = uslt(b, st, fs) ?: us
            if (id == "SYLT" || id == "SLT") sy = sylt(b, st, fs) ?: sy
            pos = st + fs
        }
        return sy ?: us
    }

    /** Lyrics stored inside the MP3 file itself (ID3 USLT / SYLT frames). */
    fun embedded(c: Context, s: Song): List<Line>? = try {
        c.contentResolver.openInputStream(s.uri)?.use { ins ->
            val h = ByteArray(10)
            if (readFully(ins, h, 10) < 10 || h[0] != 0x49.toByte() || h[1] != 0x44.toByte() || h[2] != 0x33.toByte()) null
            else {
                val size = syncsafe(h, 6)
                if (size <= 0 || size > 16_000_000) null
                else {
                    val buf = ByteArray(size)
                    val n = readFully(ins, buf, size)
                    id3(buf, n, h[3].toInt(), h[5].toInt() and 0xff)
                }
            }
        }
    } catch (_: Exception) { null }

    /** Order: .lrc file you attached, .lrc found in your lyrics folder, then lyrics embedded in the file. */
    fun read(c: Context, s: Song, manual: String?): List<Line>? {
        val u = manual ?: map[s.file.substringBeforeLast('.').lowercase()] ?: map[s.title.lowercase()]
        if (u != null) {
            val l = try { c.contentResolver.openInputStream(Uri.parse(u))?.bufferedReader()?.use { parse(it.readText()) } } catch (_: Exception) { null }
            if (!l.isNullOrEmpty()) return l
        }
        return embedded(c, s)
    }
}
