package com.glass.player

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

    fun read(c: Context, s: Song, manual: String?): List<Line>? {
        val u = manual ?: map[s.file.substringBeforeLast('.').lowercase()] ?: map[s.title.lowercase()] ?: return null
        return try {
            c.contentResolver.openInputStream(Uri.parse(u))?.bufferedReader()?.use { parse(it.readText()) }
        } catch (_: Exception) { null }
    }
}
