@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.sahilstudio.player

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.media3.exoplayer.SeekParameters
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.SeekParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

object S {
    var songs by mutableStateOf(listOf<Song>())
    var curId by mutableStateOf("")
    var playing by mutableStateOf(false)
    var pos by mutableLongStateOf(0L)
    var dur by mutableLongStateOf(0L)
    var qi by mutableIntStateOf(0)
    var qn by mutableIntStateOf(0)
    var shuffle by mutableStateOf(false)
    var rep by mutableIntStateOf(0)
    var screen by mutableIntStateOf(0) // 0=NowPlaying, 1=Library, 2=Equalizer, 3=Themes, 4=Settings
    var favs by mutableStateOf(setOf<String>())
    var sleepMin by mutableIntStateOf(0)
    var sleepEnd by mutableStateOf(false)
    var sleepFade by mutableStateOf(false)
    var fadeMul by mutableFloatStateOf(1f)
    var wall by mutableStateOf<ImageBitmap?>(null)
    var dim by mutableFloatStateOf(0.45f)
    var blur by mutableFloatStateOf(10f)
    var sortKey by mutableIntStateOf(3)
    var asc by mutableStateOf(false)
    var grid by mutableStateOf(false)
    var playlists by mutableStateOf(mapOf<String, List<Long>>())
    var focus by mutableStateOf(true)
    var hires by mutableStateOf(false)
    var output by mutableIntStateOf(0)
    var autoOut by mutableStateOf(true)
    var speed by mutableFloatStateOf(1f)
    var abA by mutableLongStateOf(-1L)
    var abB by mutableLongStateOf(-1L)
    var counts by mutableStateOf(mapOf<Long, Int>())
    var recent by mutableStateOf(listOf<Long>())
    var source by mutableStateOf("All songs")
    val allTabs = listOf("folders", "albums", "playlists", "fav", "added", "most", "played")
    var tabOrder by mutableStateOf(allTabs)
    var tabHidden by mutableStateOf(setOf<String>())
    val visibleTabs: List<String> get() = listOf("all") + tabOrder.filter { it !in tabHidden }

    fun tabName(id: String): String = when (id) {
        "all" -> "All Songs"
        "folders" -> "Folders"
        "albums" -> "Albums"
        "playlists" -> "Playlists"
        "fav" -> "Favourites"
        "added" -> "Recently added"
        "most" -> "Most played"
        "played" -> "Recently played"
        else -> id
    }

    fun saveTabs() {
        prefs.edit()
            .putString("tab_order", tabOrder.joinToString(","))
            .putString("tab_hidden", tabHidden.joinToString(","))
            .apply()
    }

    fun loadTabs() {
        val o = (prefs.getString("tab_order", "") ?: "").split(",").filter { it in allTabs }
        tabOrder = o + allTabs.filter { it !in o }
        tabHidden = (prefs.getString("tab_hidden", "") ?: "").split(",").filter { it in allTabs }.toSet()
    }

    fun moveTab(id: String, d: Int) {
        val l = tabOrder.toMutableList()
        val i = l.indexOf(id)
        val j = i + d
        if (i < 0 || j < 0 || j >= l.size) return
        l.removeAt(i)
        l.add(j, id)
        tabOrder = l
        saveTabs()
    }

    fun moveVisible(id: String, d: Int) {
        val vis = tabOrder.filter { it !in tabHidden }
        val vi = vis.indexOf(id)
        val vj = vi + d
        if (vi < 0 || vj < 0 || vj >= vis.size) return
        val l = tabOrder.toMutableList()
        val a = l.indexOf(id)
        val b = l.indexOf(vis[vj])
        l[a] = vis[vj]
        l[b] = id
        tabOrder = l
        saveTabs()
    }

    fun setTabHidden(id: String, h: Boolean) {
        tabHidden = if (h) tabHidden + id else tabHidden - id
        saveTabs()
    }

    var settingsPage by mutableStateOf("")
    // Library position (kept while the app runs) and the place the current queue was started from (kept across restarts)
    var libTab by mutableStateOf("all")
    var libOpen by mutableStateOf<String?>(null)
    var srcTab = "all"
    var srcOpen = ""
    fun setSource(tab: String, name: String) {
        srcTab = tab; srcOpen = name
        prefs.edit().putString("srcTab", tab).putString("srcOpen", name).apply()
    }
    /** Opens the Library exactly where the playing song was started from (folder, album, playlist or tab). */
    fun openSource() {
        libTab = srcTab
        libOpen = if (srcOpen.isEmpty()) null else srcOpen
        screen = 1
    }
    fun playNext(list: List<Song>) {
        val p = PlayerHolder.player
        if (p.mediaItemCount == 0) { play(list, 0, "Selection"); return }
        p.addMediaItems(p.currentMediaItemIndex + 1, list.map { toItem(it) })
        saveQueue()
    }
    fun enqueue(list: List<Song>) {
        val p = PlayerHolder.player
        if (p.mediaItemCount == 0) { play(list, 0, "Selection"); return }
        p.addMediaItems(list.map { toItem(it) })
        saveQueue()
    }
    var viewTick by mutableIntStateOf(0)
    var libSearch by mutableStateOf(false)
    // Every Library tab remembers its own sort and view (0 = list, 2/3/4 = grid columns)
    fun tabSort(id: String, tick: Int = 0): Int = prefs.getInt("ts_" + id, sortKey)
    fun tabAsc(id: String, tick: Int = 0): Boolean = prefs.getBoolean("ta_" + id, asc)
    fun tabView(id: String, tick: Int = 0): Int = prefs.getInt("tv_" + id, if (grid) 3 else 0)
    fun setTabSort(id: String, k: Int, a: Boolean) { prefs.edit().putInt("ts_" + id, k).putBoolean("ta_" + id, a).apply(); viewTick++ }
    fun setTabView(id: String, v: Int) { prefs.edit().putInt("tv_" + id, v).apply(); viewTick++ }
    fun stepView(id: String, bigger: Boolean) {
        val order = listOf(0, 4, 3, 2)
        val i = order.indexOf(tabView(id)).coerceAtLeast(0)
        val j = (if (bigger) i + 1 else i - 1).coerceIn(0, order.size - 1)
        setTabView(id, order[j])
    }
    var pitch by mutableIntStateOf(0)
    var countedId = ""
    lateinit var prefs: SharedPreferences

    val cur: Song? get() = songs.firstOrNull { it.id.toString() == curId }

    private fun toItem(it: Song): MediaItem = MediaItem.Builder()
        .setMediaId(it.id.toString())
        .setUri(it.uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(it.title).setArtist(it.artist).build())
        .build()

    fun play(list: List<Song>, i: Int, name: String = "All songs") {
        val p = PlayerHolder.player
        source = name
        abA = -1L
        abB = -1L
        p.setMediaItems(list.map { toItem(it) }, i, 0L)
        p.prepare()
        p.play()
        screen = 0
    }

    fun saveQueue() {
        val p = PlayerHolder.player
        if (p.mediaItemCount == 0) return
        val ids = (0 until p.mediaItemCount).joinToString(",") { p.getMediaItemAt(it).mediaId }
        prefs.edit()
            .putString("q_ids", ids)
            .putString("q_cur", curId)
            .putLong("q_pos", p.currentPosition)
            .putString("q_src", source)
            .apply()
    }

    fun restore() {
        val p = PlayerHolder.player
        if (p.mediaItemCount > 0) return
        val byId = songs.associateBy { it.id }
        val list = (prefs.getString("q_ids", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.mapNotNull { byId[it] }
        if (list.isEmpty()) {
            val first = songs.firstOrNull() ?: return
            p.setMediaItems(songs.map { toItem(it) }, 0, 0L)
            p.prepare()
            curId = first.id.toString()
            source = "All songs"
            return
        }
        val cur = prefs.getString("q_cur", "") ?: ""
        val idx = list.indexOfFirst { it.id.toString() == cur }.coerceAtLeast(0)
        p.setMediaItems(list.map { toItem(it) }, idx, prefs.getLong("q_pos", 0L))
        p.prepare()
        curId = list[idx].id.toString()
        source = prefs.getString("q_src", "All songs") ?: "All songs"
    }

    fun markPlayed(idStr: String) {
        val id = idStr.toLongOrNull() ?: return
        counts = counts + (id to ((counts[id] ?: 0) + 1))
        recent = (listOf(id) + recent.filter { it != id }).take(50)
        prefs.edit()
            .putString("pcnt", counts.entries.joinToString(",") { it.key.toString() + ":" + it.value })
            .putString("rec", recent.joinToString(","))
            .apply()
    }

    fun loadStats() {
        counts = (prefs.getString("pcnt", "") ?: "").split(",").mapNotNull { e ->
            val a = e.split(":")
            if (a.size == 2) a[0].toLongOrNull()?.let { id -> id to (a[1].toIntOrNull() ?: 0) } else null
        }.toMap()
        recent = (prefs.getString("rec", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
    }

    fun setSort(k: Int, a: Boolean) {
        sortKey = k
        asc = a
        prefs.edit().putInt("sk", k).putBoolean("asc", a).apply()
    }

    fun chooseGrid(g: Boolean) {
        grid = g
        prefs.edit().putBoolean("grid", g).apply()
    }

    fun toggleFav(id: String, add: Boolean) {
        favs = if (add) favs + id else favs - id
        prefs.edit().putStringSet("favs", favs).apply()
    }

    fun setWall(c: Context, u: Uri) {
        try {
            c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        prefs.edit().putString("wall", u.toString()).apply()
        wall = loadBmp(c, u)
        Tm.bgMode = 3
        saveLook()
    }

    fun clearWall() {
        prefs.edit().remove("wall").apply()
        wall = null
    }

    fun saveLook() {
        prefs.edit()
            .putInt("acc", Tm.accOverride?.toArgb() ?: 0)
            .putFloat("gm", Tm.glassMul)
            .putFloat("rm", Tm.radiusMul)
            .putInt("glow", Tm.glow)
            .putInt("seek", Tm.seek)
            .putInt("bgm", Tm.bgMode)
            .putInt("bg1", Tm.bg1.toArgb())
            .putInt("bg2", Tm.bg2.toArgb())
            .putInt("artglow", Tm.artGlow)
            .putFloat("gsize", Tm.glowSize)
            .putInt("specbg", Tm.specBg).putFloat("specalpha", Tm.specAlpha).putInt("specmode", Tm.specMode).putInt("speccol", Tm.specColor.toArgb())
            .apply()
    }

    private fun savePl() {
        prefs.edit().putString("pl", playlists.entries.joinToString("\n") { it.key + "|" + it.value.joinToString(",") }).apply()
    }

    fun loadPl() {
        playlists = (prefs.getString("pl", "") ?: "").lines().filter { it.contains("|") }.associate { ln ->
            ln.substringBefore("|") to ln.substringAfter("|").split(",").mapNotNull { it.toLongOrNull() }
        }
    }

    fun newPl(n: String): String {
        val k = n.trim().replace("|", "").replace("\n", "")
        if (k.isNotEmpty() && !playlists.containsKey(k)) {
            playlists = playlists + (k to emptyList<Long>())
            savePl()
        }
        return k
    }

    fun addPl(n: String, id: Long) {
        val l = playlists[n] ?: return
        if (!l.contains(id)) {
            playlists = playlists + (n to (l + id))
            savePl()
        }
    }

    fun delPl(n: String) {
        playlists = playlists - n
        savePl()
    }

    fun plSongs(n: String): List<Song> = (playlists[n] ?: emptyList()).mapNotNull { id -> songs.firstOrNull { it.id == id } }
}

fun detectOutput(c: Context): Int {
    val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    var out = 0
    for (d in am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
        when (d.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET -> return 2
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET -> out = 1
        }
    }
    return out
}

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        PlayerHolder.init(applicationContext)
        val pr = getSharedPreferences("p", 0)
        S.prefs = pr
        S.autoOut = pr.getBoolean("autoout", true)
        S.output = detectOutput(this)
        Dsp.load(pr, if (S.autoOut) S.output else pr.getInt("profile", 0))
        S.sortKey = pr.getInt("sk", 3)
        S.asc = pr.getBoolean("asc", false)
        S.grid = pr.getBoolean("grid", false)
        S.favs = pr.getStringSet("favs", emptySet()) ?: emptySet()
        S.dim = pr.getFloat("dim", 0.45f)
        S.blur = pr.getFloat("blur", 10f)
        S.focus = pr.getBoolean("focus", true)
        S.hires = pr.getBoolean("hires", false)
        // Default theme: Luxe Gold (index 0)
        Tm.idx = pr.getInt("theme", Tm.defaultIdx).coerceIn(0, Tm.themes.lastIndex)
        val acc = pr.getInt("acc", 0)
        Tm.accOverride = if (acc != 0) Color(acc) else null
        Tm.glassMul = pr.getFloat("gm", 1f)
        Tm.radiusMul = pr.getFloat("rm", 1f)
        Tm.glow = pr.getInt("glow", 1)
        Tm.seek = pr.getInt("seek", 0)
        Tm.bgMode = pr.getInt("bgm", 0)
        S.srcTab = pr.getString("srcTab", "all") ?: "all"; S.srcOpen = pr.getString("srcOpen", "") ?: ""
        S.libTab = S.srcTab; S.libOpen = if (S.srcOpen.isEmpty()) null else S.srcOpen
        Tm.artGlow = pr.getInt("artglow", 1)
        Tm.glowSize = pr.getFloat("gsize", 1.35f)
        Tm.specBg = pr.getInt("specbg", 1); Tm.specAlpha = pr.getFloat("specalpha", 0.45f); Tm.specMode = pr.getInt("specmode", 0)
        Tm.specColor = Color(pr.getInt("speccol", 0xFFE8C480.toInt()))
        Tm.bg1 = Color(pr.getInt("bg1", 0xFF0A0908.toInt()))
        Tm.bg2 = Color(pr.getInt("bg2", 0xFF1E1B4B.toInt()))
        S.loadPl()
        S.loadStats()
        S.loadTabs()
        Lyrics.init(this)
        PlayerHolder.crossfade.intValue = pr.getInt("cf", 0)
        pr.getString("wall", null)?.let { S.wall = loadBmp(this, Uri.parse(it)) }
        val p = PlayerHolder.player
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(b: Boolean) {
                S.playing = b
                if (!b) S.saveQueue()
            }

            override fun onMediaItemTransition(m: MediaItem?, r: Int) {
                S.curId = m?.mediaId ?: ""
                S.abA = -1L
                S.abB = -1L
                S.saveQueue()
                Fx.onTrack(applicationContext, S.songs.firstOrNull { it.id.toString() == S.curId })
            }
        })
        startService(Intent(this, PlayerService::class.java))
        setContent { App() }
    }
}

fun fmt(ms: Long) = "%d:%02d".format((ms / 60000).coerceAtLeast(0), (ms / 1000 % 60).coerceAtLeast(0))
fun db(v: Float) = (if (v > 0.5f) "+" else "") + v.toInt()
fun pc(v: Float) = (v * 100).toInt().toString() + "%"

@Composable
fun MI(t: String, onClick: () -> Unit) = DropdownMenuItem(text = { Text(t, color = Color(0xFFF4ECDE)) }, onClick = onClick)

@Composable
fun IBtn(k: String, box: Dp, ico: Dp, tint: Color, onClick: () -> Unit) =
    Box(Modifier.size(box).bounce(onClick), Alignment.Center) { Ico(k, ico, tint) }

@Composable
fun App() {
    val ctx = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val permL = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { m ->
        if (m[perm] == true) S.songs = loadSongs(ctx)
    }
    LaunchedEffect(Unit) {
        permL.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(perm, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(perm))
    }
    LaunchedEffect(S.songs.size) { if (S.songs.isNotEmpty()) S.restore() }
    LaunchedEffect(Unit) {
        val p = PlayerHolder.player
        var n = 0
        while (true) {
            S.pos = p.currentPosition.coerceAtLeast(0L)
            S.dur = p.duration.coerceAtLeast(0L)
            S.qi = p.currentMediaItemIndex.coerceAtLeast(0)
            S.qn = p.mediaItemCount
            PlayerHolder.tick(S.fadeMul)
            if (S.abA >= 0 && S.abB > S.abA && S.pos >= S.abB) p.seekTo(S.abA)
            if (S.sleepEnd && S.dur > 0 && S.dur - S.pos < 400 && p.isPlaying) {
                p.pause()
                S.sleepEnd = false
            }
            if (p.isPlaying && S.curId != S.countedId && S.pos > 10_000) {
                S.countedId = S.curId
                S.markPlayed(S.curId)
            }
            n++
            if (n % 5 == 0) {
                val o = detectOutput(ctx)
                if (o != S.output) {
                    S.output = o
                    if (S.autoOut) Dsp.switchProfile(o)
                }
            }
            if (n % 25 == 0 && p.isPlaying) S.saveQueue()
            delay(200)
        }
    }
    LaunchedEffect(S.sleepMin) {
        S.fadeMul = 1f
        if (S.sleepMin > 0) {
            val fade = if (S.sleepFade) 20_000L else 0L
            delay((S.sleepMin * 60_000L - fade).coerceAtLeast(0L))
            if (fade > 0) {
                for (i in 20 downTo 0) {
                    S.fadeMul = i / 20f
                    delay(1000)
                }
            }
            PlayerHolder.player.pause()
            S.fadeMul = 1f
            S.sleepMin = 0
        }
    }
    BackHandler(S.screen != 0) {
        if (S.screen == 4 && S.settingsPage.isNotEmpty()) S.settingsPage = "" else S.screen = 0
    }

    val th = Tm.cur
    val bgBrush: Brush = when (Tm.bgMode) {
        3 -> SolidColor(Color.Black)
        1 -> SolidColor(Tm.bg1)
        2 -> Brush.linearGradient(listOf(Tm.bg1, Tm.bg2))
        else -> if (th.bg.size == 1) SolidColor(th.bg[0]) else Brush.linearGradient(th.bg)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Tm.accent,
            onPrimary = Tm.onAccent,
            surface = Color(0xFF141210),
            onSurface = Color(0xFFF4ECDE),
            background = Color(0xFF0A0908),
            onBackground = Color(0xFFF4ECDE)
        )
    ) {
        CompositionLocalProvider(LocalContentColor provides Tm.text) {
            Box(Modifier.fillMaxSize().background(bgBrush)) {
                if ((Tm.idx == Tm.wallpaperIdx && Tm.bgMode == 0) || Tm.bgMode == 3) {
                    S.wall?.let {
                        Image(
                            it,
                            null,
                            Modifier.fillMaxSize().then(if (S.blur > 0.5f) Modifier.blur(S.blur.dp) else Modifier),
                            contentScale = ContentScale.Crop
                        )
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(S.dim)))
                    }
                }
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            S.screen,
                            transitionSpec = {
                                if (targetState == 0) (slideInVertically { -it / 4 } + fadeIn()) togetherWith (slideOutVertically { it / 2 } + fadeOut())
                                else if (initialState == 0) (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 4 } + fadeOut())
                                else fadeIn() togetherWith fadeOut()
                            },
                            label = "screen"
                        ) { scr ->
                            when (scr) {
                                0 -> PlayerScreen()
                                1 -> Library()
                                2 -> EqScreen()
                                else -> SettingsScreen()
                            }
                        }
                    }
                    if (S.screen != 0) Mini()
                    NavBar()
                }
            }
        }
    }
}

/** Luxe Gold Bottom Glass Nav: Library | Equalizer | Themes (Palette) | Settings */
@Composable
fun NavBar() {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .glass(26.dp, false)
            .height(56.dp)
            .padding(horizontal = 10.dp),
        Arrangement.SpaceAround,
        Alignment.CenterVertically
    ) {
        listOf(1, 2, 3, 4).forEach { k ->
            val sel = S.screen == k
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .bounce { if (k == 3) { S.libSearch = true; S.screen = 1 } else if (k == 1 && !sel) S.openSource() else S.screen = if (sel) 0 else k },
                Alignment.Center
            ) {
                NavIcon(k, sel)
            }
        }
    }
}

@Composable
fun Mini() {
    val s = S.cur ?: return
    val p = PlayerHolder.player
    var dragF by remember { mutableFloatStateOf(-1f) }
    var last by remember { mutableLongStateOf(0L) }
    val f = if (dragF >= 0f) dragF else if (S.dur > 0) (S.pos.toFloat() / S.dur).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(20.dp, true).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { S.screen = 0 }, verticalAlignment = Alignment.CenterVertically) {
            Cover(s, 11.dp, Modifier.size(44.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                T(s.title, 14.sp, lines = 1, serif = true)
                T(s.artist, 12.sp, 0.62f, lines = 1)
            }
            Box(Modifier.size(36.dp).bounce { p.seekToPrevious() }, Alignment.Center) {
                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Tm.text, modifier = Modifier.size(24.dp))
            }
            Box(Modifier.size(40.dp).bounce { if (S.playing) p.pause() else p.play() }.glass(20.dp, true), Alignment.Center) {
                Icon(if (S.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Tm.accent, modifier = Modifier.size(24.dp))
            }
            Box(Modifier.size(36.dp).bounce { p.seekToNext() }, Alignment.Center) {
                Icon(Icons.Rounded.SkipNext, "Next", tint = Tm.text, modifier = Modifier.size(24.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(24.dp)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    if (S.dur > 0) {
                        val t = ((o.x / size.width).coerceIn(0f, 1f) * S.dur).toLong()
                        p.setSeekParameters(SeekParameters.EXACT); p.seekTo(t); S.pos = t
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragF >= 0f && S.dur > 0) {
                            val t = (dragF * S.dur).toLong()
                            p.setSeekParameters(SeekParameters.EXACT); p.seekTo(t); S.pos = t
                        }
                        dragF = -1f
                    },
                    onDragCancel = { dragF = -1f }
                ) { c, _ ->
                    c.consume()
                    if (S.dur > 0) {
                        dragF = (c.position.x / size.width).coerceIn(0f, 1f)
                        val now = SystemClock.uptimeMillis()
                        if (now - last > 120) { last = now; p.setSeekParameters(SeekParameters.CLOSEST_SYNC); p.seekTo((dragF * S.dur).toLong()) }
                    }
                }
            }, contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Tm.text.copy(0.16f))) {
                Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(Tm.accent))
            }
        }
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
fun PanelDialog(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val t = Tm.cur
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (t.luxe) Color(0xFF141210) else if (t.obsidian) Color(0xFF0C0C10) else t.bg.first())
                .border(1.dp, Tm.accent.copy(0.35f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
fun NameField(name: String, hint: String, onChange: (String) -> Unit, mod: Modifier) {
    Box(mod.glass(16.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (name.isEmpty()) T(hint, 14.sp, 0.5f)
        BasicTextField(
            name,
            onChange,
            Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = Tm.text, fontSize = 14.sp),
            cursorBrush = SolidColor(Tm.accent),
            singleLine = true
        )
    }
}

@Composable
fun NameDialog(title: String, hint: String, onDone: (String) -> Unit, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    PanelDialog(onClose) {
        T(title, 18.sp, w = FontWeight.SemiBold, mod = Modifier.padding(bottom = 10.dp), serif = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            NameField(name, hint, { name = it }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Pill("Save") { onDone(name); onClose() }
        }
    }
}

@Composable
fun QueueDialog(onClose: () -> Unit) {
    val p = PlayerHolder.player
    var tick by remember { mutableIntStateOf(0) }
    PanelDialog(onClose) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T("Up Next Queue", 19.sp, w = FontWeight.Medium, serif = true)
            T("${p.mediaItemCount} tracks", 12.sp, 0.6f)
        }
        key(tick) {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(p.mediaItemCount) { i ->
                    val md = p.getMediaItemAt(i).mediaMetadata
                    val cur = i == p.currentMediaItemIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (cur) Tm.accent.copy(0.12f) else Color.Transparent)
                            .clickable { p.seekTo(i, 0L) }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        T((i + 1).toString(), 12.sp, 0.55f, Modifier.width(30.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                md.title?.toString() ?: "",
                                color = if (cur) Tm.accent else Tm.text,
                                fontWeight = if (cur) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            T(md.artist?.toString() ?: "", 12.sp, 0.6f, lines = 1)
                        }
                        T(
                            "×",
                            22.sp,
                            0.7f,
                            Modifier.clickable { p.removeMediaItem(i); S.saveQueue(); tick++ }.padding(horizontal = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistDialog(s: Song, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    PanelDialog(onClose) {
        T("Add to playlist", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp), serif = true)
        S.playlists.keys.forEach { n ->
            T(n, 15.sp, mod = Modifier.fillMaxWidth().clickable { S.addPl(n, s.id); onClose() }.padding(vertical = 10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            NameField(name, "New playlist name", { name = it }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Pill("Create") {
                val k = S.newPl(name)
                if (k.isNotEmpty()) S.addPl(k, s.id)
                onClose()
            }
        }
    }
}

@Composable
fun GlassMenu(open: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    val shape = RoundedCornerShape(22.dp * Tm.radiusMul)
    Popup(alignment = Alignment.TopEnd, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Column(
            Modifier.width(240.dp).heightIn(max = 540.dp).clip(shape).background(Color(0xF2141210))
                .border(1.dp, Tm.accent.copy(0.35f), shape).verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
            content = content
        )
    }
}

@Composable
fun MenuItem(icon: ImageVector, text: String, danger: Boolean = false, trailing: Boolean = false, onClick: () -> Unit) {
    val c = if (danger) Color(0xFFFF6B6B) else Tm.text
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (danger) c else Tm.accent.copy(0.9f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, color = c, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
        if (trailing) Icon(Icons.Rounded.ChevronRight, null, tint = Tm.text.copy(0.5f), modifier = Modifier.size(18.dp))
    }
}

@Composable
fun MenuChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = if (selected) Tm.accent else Tm.text, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
        if (selected) Icon(Icons.Rounded.Check, null, tint = Tm.accent, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun MenuLabel(text: String) = Text(text, color = Tm.text.copy(0.5f), fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 2.dp))

@Composable
fun MenuDivider() = Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).height(1.dp).background(Tm.text.copy(0.14f)))

@Composable
fun SongMenu(open: Boolean, onDismiss: () -> Unit, s: Song?, onPlaylist: () -> Unit, onLyrics: () -> Unit, onAudioInfo: () -> Unit, onTag: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    var sleepOpen by remember { mutableStateOf(false) }
    GlassMenu(open, onDismiss) {
        MenuItem(Icons.Rounded.PlaylistAdd, "Add to playlist") { onDismiss(); if (s != null) onPlaylist() }
        MenuItem(Icons.Rounded.Description, "Lyrics") { onDismiss(); if (s != null) onLyrics() }
        MenuItem(Icons.Rounded.GraphicEq, "Audio info & DSP chain") { onDismiss(); onAudioInfo() }
        MenuItem(Icons.Rounded.Edit, "Edit song info") { onDismiss(); if (s != null) onTag() }
        MenuItem(Icons.Rounded.Share, "Share") {
            onDismiss()
            if (s != null) {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"; putExtra(Intent.EXTRA_STREAM, s.uri)
                    clipData = ClipData.newRawUri("", s.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(i, "Share song"))
            }
        }
        MenuDivider()
        MenuItem(Icons.Rounded.Bedtime, "Sleep timer", trailing = true) { sleepOpen = !sleepOpen }
        if (sleepOpen) {
            listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 60 to "60 minutes").forEach { (m, n) ->
                MenuChoice(n, S.sleepMin == m && !S.sleepEnd) { S.sleepEnd = false; S.sleepMin = m; onDismiss() }
            }
            MenuChoice("End of song", S.sleepEnd) { S.sleepMin = 0; S.sleepEnd = true; onDismiss() }
            MenuChoice("Fade out before sleep", S.sleepFade) { S.sleepFade = !S.sleepFade }
        }
        MenuDivider()
        MenuItem(Icons.Rounded.Delete, "Delete from device", danger = true) { onDismiss(); if (s != null) onDelete() }
    }
}

@Composable
fun LyricsDialog(s: Song, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var lines by remember { mutableStateOf<List<Lyrics.Line>?>(null) }
    var tries by remember { mutableIntStateOf(0) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            S.prefs.edit().putString("lrc_" + s.id, u.toString()).apply()
            tries++
        }
    }
    LaunchedEffect(s.id, tries) {
        lines = withContext(Dispatchers.IO) { Lyrics.read(ctx, s, S.prefs.getString("lrc_" + s.id, null)) } ?: emptyList()
    }
    PanelDialog(onClose) {
        T(s.title, 18.sp, w = FontWeight.Medium, lines = 1, serif = true)
        T(s.artist, 13.sp, 0.6f, Modifier.padding(bottom = 10.dp), 1)
        val ls = lines
        if (ls == null) {
            T("Loading…", 14.sp, 0.6f)
        } else if (ls.isEmpty()) {
            T("No lyrics found. Embedded MP3 lyrics load automatically, or pick a .lrc file / set your lyrics folder in Settings → Lyrics.", 13.sp, 0.72f)
            Spacer(Modifier.height(12.dp))
            Pill("Choose .lrc file") { pick.launch(arrayOf("*/*")) }
        } else {
            val st = rememberLazyListState()
            val synced = ls.first().ms >= 0
            val idx = if (synced) ls.indexOfLast { it.ms <= S.pos }.coerceAtLeast(0) else -1
            LaunchedEffect(idx) { if (idx >= 0) st.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
            LazyColumn(Modifier.heightIn(max = 420.dp), state = st) {
                itemsIndexed(ls) { i, l ->
                    Text(
                        text = l.text,
                        color = if (i == idx) Tm.accent else if (!synced) Tm.text else Tm.text.copy(0.45f),
                        fontSize = if (i == idx) 19.sp else 15.sp,
                        fontWeight = if (i == idx) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.fillMaxWidth().clickable { if (synced) PlayerHolder.player.seekTo(l.ms) }.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TagDialog(s: Song, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var t by remember { mutableStateOf(s.title) }
    var a by remember { mutableStateOf(s.artist) }
    var al by remember { mutableStateOf(s.album) }
    var msg by remember { mutableStateOf("") }
    fun saveTags(): Boolean = try {
        val v = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, t)
            put(MediaStore.Audio.Media.ARTIST, a)
            put(MediaStore.Audio.Media.ALBUM, al)
        }
        ctx.contentResolver.update(s.uri, v, null, null) > 0
    } catch (_: SecurityException) {
        false
    }
    val wl = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK && saveTags()) {
            S.songs = loadSongs(ctx)
            onClose()
        } else msg = "Could not save"
    }
    PanelDialog(onClose) {
        T("Edit song info", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp), serif = true)
        NameField(t, "Title", { t = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NameField(a, "Artist", { a = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NameField(al, "Album", { al = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        T("Updates the song entry in your local library.", 12.sp, 0.55f)
        if (msg.isNotEmpty()) T(msg, 13.sp, 0.9f, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Pill("Save") {
            if (saveTags()) {
                S.songs = loadSongs(ctx)
                onClose()
            } else if (Build.VERSION.SDK_INT >= 30) {
                val pi = MediaStore.createWriteRequest(ctx.contentResolver, listOf(s.uri))
                wl.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            } else msg = "Not allowed on this Android version"
        }
    }
}

/**
 * Confirmed Luxe Gold Now Playing Screen:
 * - Top bar: Chevron Down (Library) | PLAYING FROM / Source | Horizontal 3-dot Menu
 * - Cover Pager with peeking neighbours, ArtGlow, & vertical drag-to-Library
 * - Hairline-framed track counter: ─── 51 / 832 ───
 * - Serif Song Title + Artist (Left) & Heart Icon (Right)
 * - 48-bar Glowing Gold Waveform Seek Bar + Timestamps
 * - Transport Row: Repeat | Skip Back | Glowing Gold Circular Play/Pause | Skip Next | Shuffle
 * - Glass Row 1: -10s | Centered UP NEXT (opens Queue) | +10s
 * - Glass Row 2 (2-Column): Speed 1.0x | A-B repeat
 * - Plain-text Audio Spec Line below Row 2 (no box): MP3 · 48k · 128k (tap for AudioInfoDialog)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen() {
    val ctx = LocalContext.current
    val p = PlayerHolder.player
    val s = S.cur
    val sc = rememberCoroutineScope()
    val oy = remember { Animatable(0f) }
    val appear = remember { Animatable(0.94f) }
    var menu by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf(false) }
    var pl by remember { mutableStateOf(false) }
    var lyr by remember { mutableStateOf(false) }
    var audioInfo by remember { mutableStateOf(false) }
    var tag by remember { mutableStateOf(false) }
    var pendDel by remember { mutableStateOf<Song?>(null) }
    var drag by remember { mutableFloatStateOf(-1f) }
    var lastSeek by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) { appear.animateTo(1f, tween(350)) }

    val shownPos = if (drag >= 0f && S.dur > 0) (drag * S.dur).toLong() else S.pos
    val frac = if (drag >= 0f) drag else if (S.dur > 0) (S.pos.toFloat() / S.dur).coerceIn(0f, 1f) else 0f
    val fav = s != null && S.favs.contains(s.id.toString())
    val tc = Tm.text
    val neon = Tm.cur.neon
    val byId = remember(S.songs) { S.songs.associateBy { it.id.toString() } }

    // Next track for the centered Up Next capsule
    val nextSong: Song? = remember(S.qi, S.qn, S.songs) {
        if (S.qn > 1) {
            val nextIdx = (S.qi + 1) % S.qn
            val nextId = p.getMediaItemAt(nextIdx).mediaId
            byId[nextId]
        } else null
    }

    val peaks by produceState<FloatArray?>(null, s?.id) {
        value = if (s == null) null else Wave.peek(s.id)
        if (s != null && value == null) value = withContext(Dispatchers.IO) { Wave.load(ctx, s, 48) }
    }

    val onSeek: (Float) -> Unit = { f ->
        if (S.dur > 0) {
            drag = f
            val now = SystemClock.uptimeMillis()
            if (now - lastSeek > 110) {
                lastSeek = now
                p.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                p.seekTo((f * S.dur).toLong())
            }
        }
    }
    val onDone: () -> Unit = {
        if (drag >= 0f && S.dur > 0) {
            val target = (drag * S.dur).toLong()
            p.setSeekParameters(SeekParameters.EXACT)
            p.seekTo(target)
            S.pos = target
        }
        drag = -1f
    }

    val delL = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val d = pendDel
        if (r.resultCode == Activity.RESULT_OK && d != null) {
            for (i in p.mediaItemCount - 1 downTo 0) {
                if (p.getMediaItemAt(i).mediaId == d.id.toString()) p.removeMediaItem(i)
            }
            S.songs = loadSongs(ctx)
            S.saveQueue()
        }
        pendDel = null
    }
    val onDelete: () -> Unit = {
        if (s != null && Build.VERSION.SDK_INT >= 30) {
            pendDel = s
            val pi = MediaStore.createDeleteRequest(ctx.contentResolver, listOf(s.uri))
            delL.launch(IntentSenderRequest.Builder(pi.intentSender).build())
        }
    }

    if (queue) QueueDialog { queue = false }
    if (pl && s != null) PlaylistDialog(s) { pl = false }
    if (lyr && s != null) LyricsDialog(s) { lyr = false }
    if (audioInfo) AudioInfoDialog { audioInfo = false }
    if (tag && s != null) TagDialog(s) { tag = false }

    val af = p.audioFormat
    val br = if (af == null) 0 else if (af.averageBitrate > 0) af.averageBitrate else af.bitrate
    val ext = s?.formatLabel ?: ""
    val kind = if (ext.isNotEmpty()) ext else when (af?.sampleMimeType?.substringAfter('/')) {
        "mpeg" -> "MP3"; "mp4a-latm" -> "AAC"; "flac" -> "FLAC"; "vorbis" -> "OGG"; "opus" -> "OPUS"; "raw" -> "WAV"
        else -> ""
    }
    val srText = if (af != null && af.sampleRate > 0) "${af.sampleRate / 1000}k" else ""
    val brText = if (br > 0) "${br / 1000}k" else if ((s?.estimatedKbps ?: 0) > 0) "${s?.estimatedKbps}k" else ""
    val plainSpecText = listOf(kind, srText, brText).filter { it.isNotEmpty() }.joinToString(" · ")

    // Live spectrum behind the controls: the bars rise from the top edge of the Speed / A-B repeat row
    val specOn = Tm.specBg == 1
    DisposableEffect(specOn) { if (specOn) Fx.specUse(true); onDispose { if (specOn) Fx.specUse(false) } }
    var stick by remember { mutableIntStateOf(0) }
    var specBaseRoot by remember { mutableFloatStateOf(-1f) }
    var areaRoot by remember { mutableFloatStateOf(0f) }
    val slvl by animateFloatAsState(if (S.playing) 1f else 0f, tween(700), label = "spec")
    LaunchedEffect(specOn) { while (specOn) { delay(33); if (S.playing || slvl > 0.01f) stick++ } }
    val artCols = if (specOn && Tm.specMode == 0) spectrumColors(rememberArtRim(s)) else null

    Column(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { areaRoot = it.positionInRoot().y }
            .drawBehind {
                val tk = stick
                if (specOn && specBaseRoot >= 0f) {
                    val fb = if (Tm.specMode == 2) Tm.specColor else Tm.accent
                    drawSpectrum(Fx.spec, slvl, artCols, fb, (specBaseRoot - areaRoot).coerceIn(0f, size.height), Tm.specAlpha)
                }
            }
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Chevron Down | PLAYING FROM / Source | More Dots
        Row(
            Modifier.fillMaxWidth().height(46.dp),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically
        ) {
            Box(Modifier.size(40.dp).bounce { S.openSource() }, Alignment.Center) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Library", tint = tc, modifier = Modifier.size(26.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PLAYING FROM",
                    color = Tm.labelGold,
                    fontSize = 10.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Medium
                )
                T(S.source, 14.sp, lines = 1, serif = true)
            }
            Box {
                Box(Modifier.size(40.dp).bounce { menu = true }, Alignment.Center) {
                    Icon(Icons.Rounded.MoreHoriz, "Menu", tint = tc, modifier = Modifier.size(24.dp))
                }
                SongMenu(
                    open = menu,
                    onDismiss = { menu = false },
                    s = s,
                    onPlaylist = { pl = true },
                    onLyrics = { lyr = true },
                    onAudioInfo = { audioInfo = true },
                    onTag = { tag = true },
                    onDelete = onDelete
                )
            }
        }

        // Cover Pager with Sahil's animations & cross-fading Song-Art Glow
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            val cs = minOf(maxWidth * 0.80f, maxHeight * 0.94f)
            val pad = ((maxWidth - cs) / 2).coerceAtLeast(0.dp)
            val pager = rememberPagerState(initialPage = S.qi.coerceIn(0, maxOf(0, S.qn - 1))) { maxOf(1, S.qn) }
            fun songAt(i: Int): Song? = if (S.qn == 0) null else byId[p.getMediaItemAt(i.coerceIn(0, S.qn - 1)).mediaId]

            LaunchedEffect(S.qi, S.qn) {
                if (S.qn > 0) {
                    val tgt = S.qi.coerceIn(0, S.qn - 1)
                    if (pager.currentPage != tgt && !pager.isScrollInProgress) {
                        if (abs(pager.currentPage - tgt) > 2) pager.scrollToPage(tgt) else pager.animateScrollToPage(tgt)
                    }
                }
            }
            LaunchedEffect(pager) {
                var userDrag = false
                launch { pager.interactionSource.interactions.collect { if (it is DragInteraction.Start) userDrag = true } }
                snapshotFlow { pager.isScrollInProgress }.collect { scrolling ->
                    if (!scrolling && userDrag) {
                        userDrag = false
                        val pg = pager.currentPage
                        if (S.qn > 0 && pg != p.currentMediaItemIndex) p.seekTo(pg, 0L)
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = oy.value * 0.6f
                        val z = (1f - minOf(abs(oy.value) / 1200f, 0.25f)) * appear.value
                        scaleX = z; scaleY = z
                        alpha = 1f - minOf(abs(oy.value) / 600f, 0.6f)
                    }
                    .pointerInput(Unit) {
                        var acc = 0f
                        detectVerticalDragGestures(
                            onDragStart = { acc = 0f },
                            onDragEnd = {
                                if (abs(acc) > 100f) {
                                    val dir = if (acc < 0f) -1f else 1f
                                    sc.launch { oy.animateTo(dir * 420f, tween(200)); S.openSource() }
                                } else sc.launch { oy.animateTo(0f, spring()) }
                            },
                            onDragCancel = { sc.launch { oy.animateTo(0f, spring()) } }
                        ) { _, d -> acc += d; sc.launch { oy.snapTo(acc) } }
                    }
            ) {
                if (Tm.artGlow == 1 && S.qn > 0) {
                    val cp = pager.currentPage
                    for (gi in (cp - 1)..(cp + 1)) {
                        if (gi in 0 until S.qn) key(gi) {
                            ArtGlow(songAt(gi), cs) {
                                (1f - abs(pager.currentPage + pager.currentPageOffsetFraction - gi)).coerceIn(0f, 1f)
                            }
                        }
                    }
                }
                HorizontalPager(
                    pager,
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = pad),
                    pageSize = PageSize.Fixed(cs),
                    pageSpacing = maxOf(14.dp, pad - 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) { page ->
                    val sg = if (S.qn == 0) null else byId[p.getMediaItemAt(page.coerceIn(0, S.qn - 1)).mediaId]
                    Box(
                        Modifier
                            .size(cs)
                            .graphicsLayer {
                                val a = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                val z = 1f - 0.18f * a
                                scaleX = z; scaleY = z; alpha = 1f - 0.6f * a
                            }
                            .pointerInput(Unit) { detectTapGestures { S.openSource() } }
                    ) {
                        if (Tm.showGlow) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .padding(2.dp)
                                    .blur(46.dp, BlurredEdgeTreatment.Unbounded)
                                    .background(Brush.sweepGradient(Tm.grad + Tm.grad.first()), RoundedCornerShape(20.dp))
                            )
                        }
                        Cover(sg, 18.dp, Modifier.fillMaxSize(), Tm.showGlow)
                    }
                }
            }
        }

        // Hairline-framed Centered Track Counter (─── 51 / 832 ───)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.weight(1f).height(1.dp).background(Tm.accent.copy(0.28f)))
            Text(
                text = "${if (S.qn == 0) 0 else S.qi + 1} / ${S.qn}",
                color = Tm.accent,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.bounce { queue = true }
            )
            Box(Modifier.weight(1f).height(1.dp).background(Tm.accent.copy(0.28f)))
        }

        // Song Title & Artist (Left, Serif) + Favorite Heart (Right)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Crossfade(S.curId, Modifier.weight(1f).padding(end = 10.dp), label = "title") { id ->
                val sg = S.songs.firstOrNull { it.id.toString() == id }
                Column {
                    T(
                        sg?.title ?: "One3 Infinite",
                        22.sp,
                        lines = 1,
                        w = FontWeight.Medium,
                        serif = true
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(Modifier.clickable { audioInfo = true }, verticalAlignment = Alignment.CenterVertically) {
                        T(sg?.artist ?: "Open Library to pick a song", 13.sp, 0.68f, Modifier.weight(1f, fill = false), lines = 1)
                        if (plainSpecText.isNotEmpty()) {
                            Text(
                                text = "  ·  $plainSpecText",
                                color = Tm.mutedText.copy(alpha = 0.78f),
                                fontSize = 10.5.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                        Icon(Icons.Rounded.Info, "Audio info", tint = Tm.accent.copy(0.85f), modifier = Modifier.size(14.dp))
                    }
                }
            }
            Box(
                Modifier
                    .size(42.dp)
                    .bounce { s?.let { S.toggleFav(it.id.toString(), !fav) } },
                Alignment.Center
            ) {
                Icon(
                    imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = Tm.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 48-Bar Glowing Luxe Gold Waveform Seek Bar (or Line SeekBar if user chooses Bar)
        if (Tm.barSeek) {
            SeekBar(frac, onSeek, Modifier.fillMaxWidth(), onDone)
        } else {
            Waveform(
                seed = s?.id ?: 0L,
                frac = frac,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth().height(34.dp).padding(vertical = 2.dp),
                peaks = peaks,
                onDone = onDone
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            T(fmt(shownPos), 12.sp, 0.68f)
            T(fmt(S.dur), 12.sp, 0.68f)
        }

        // Main Transport Controls: Repeat | Skip Back | Glowing Gold Play/Pause | Skip Next | Shuffle
        val onRep: () -> Unit = {
            S.rep = (S.rep + 1) % 3
            p.repeatMode = listOf(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL, Player.REPEAT_MODE_ONE)[S.rep]
        }
        val togglePlay: () -> Unit = {
            if (p.mediaItemCount == 0 && S.songs.isNotEmpty()) {
                S.play(S.songs, 0, "All songs")
            } else if (S.playing) {
                p.pause()
            } else {
                p.play()
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).bounce(onRep), Alignment.Center) {
                Icon(
                    imageVector = if (S.rep == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (S.rep != 0) Tm.accent else Tm.mutedText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(Modifier.size(48.dp).bounce { p.seekToPrevious() }, Alignment.Center) {
                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = tc, modifier = Modifier.size(32.dp))
            }
            if (neon) {
                RingPlay(S.playing, togglePlay)
            } else {
                Box(Modifier.size(74.dp), Alignment.Center) {
                    // Soft radial golden halo behind the Play/Pause orb
                    Box(
                        Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Tm.accent.copy(alpha = 0.42f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        Modifier
                            .size(64.dp)
                            .bounce(togglePlay)
                            .clip(CircleShape)
                            .background(Tm.accent),
                        Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (S.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Tm.onAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
            Box(Modifier.size(48.dp).bounce { p.seekToNext() }, Alignment.Center) {
                Icon(Icons.Rounded.SkipNext, "Next", tint = tc, modifier = Modifier.size(32.dp))
            }
            Box(Modifier.size(42.dp).bounce { S.shuffle = !S.shuffle; p.shuffleModeEnabled = S.shuffle }, Alignment.Center) {
                ShuffleIcon(if (S.shuffle) Tm.accent else Tm.mutedText, 25.dp)
            }
        }

        // Row 1: Speed 1.0x | A-B repeat (the spectrum bars start from the top edge of this row)
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { specBaseRoot = it.positionInRoot().y },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .bounce { speedMenu = true }
                        .glass(18.dp, S.speed != 1f),
                    Alignment.Center
                ) {
                    Text(
                        text = "Speed ${S.speed}x",
                        color = if (S.speed != 1f) Tm.accent else tc.copy(0.9f),
                        fontSize = 12.sp,
                        fontWeight = if (S.speed != 1f) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                DropdownMenu(speedMenu, { speedMenu = false }, modifier = Modifier.background(Color(0xFF171411))) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { x ->
                        MI((if (S.speed == x) "✓  " else "     ") + "${x}x") {
                            S.speed = x
                            p.setPlaybackSpeed(x)
                            speedMenu = false
                        }
                    }
                }
            }

            val abTxt = when {
                S.abA < 0 -> "A-B repeat"
                S.abB < 0 -> "A set ${fmt(S.abA)}"
                else -> "A-B ${fmt(S.abA)}–${fmt(S.abB)}"
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(38.dp)
                    .bounce {
                        if (S.abA < 0) S.abA = S.pos
                        else if (S.abB < 0) { if (S.pos > S.abA + 500) S.abB = S.pos }
                        else { S.abA = -1L; S.abB = -1L }
                    }
                    .glass(18.dp, S.abA >= 0),
                Alignment.Center
            ) {
                Text(
                    text = abTxt,
                    color = if (S.abA >= 0) Tm.accent else tc.copy(0.9f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (S.abA >= 0) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 2 Glass Capsule (bottom): -10s | Centered UP NEXT (tappable for Queue) | +10s
        Row(
            Modifier
                .fillMaxWidth()
                .glass(20.dp, false)
                .height(48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .bounce { p.seekTo((p.currentPosition - 10000).coerceAtLeast(0)) },
                Alignment.Center
            ) {
                Icon(Icons.Rounded.Replay10, "-10s", tint = tc, modifier = Modifier.size(22.dp))
            }

            Box(Modifier.width(1.dp).height(22.dp).background(Tm.accent.copy(0.20f)))

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { queue = true }
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "UP NEXT",
                    color = Tm.labelGold,
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = if (nextSong != null) "${nextSong.title} — ${nextSong.artist}" else "Tap to view queue",
                    color = tc,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Box(Modifier.width(1.dp).height(22.dp).background(Tm.accent.copy(0.20f)))

            Box(
                Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .bounce { p.seekTo(p.currentPosition + 10000) },
                Alignment.Center
            ) {
                Icon(Icons.Rounded.Forward10, "+10s", tint = tc, modifier = Modifier.size(22.dp))
            }
        }

        Spacer(Modifier.height(2.dp))
    }
}

/**
 * Luxe Gold Library Screen with Integrated Search Bar, 8 Reorderable Tabs,
 * Pinch-to-Zoom Grid/List View, 10 Sort Options, & Animated NowBars.
 */
@Composable
fun Library() {
    val ctx = LocalContext.current
    var searchQ by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf(setOf<Long>()) }
    var plDlg by remember { mutableStateOf(false) }
    var pendDel by remember { mutableStateOf<List<Song>>(emptyList()) }
    val delL = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK && pendDel.isNotEmpty()) {
            val p = PlayerHolder.player
            val ids = pendDel.map { it.id.toString() }.toSet()
            for (i in p.mediaItemCount - 1 downTo 0) if (p.getMediaItemAt(i).mediaId in ids) p.removeMediaItem(i)
            S.songs = loadSongs(ctx)
            S.saveQueue()
            sel = emptySet()
        }
        pendDel = emptyList()
    }
    var menu by remember { mutableStateOf(false) }
    var newPl by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    val vt = S.viewTick
    if (newPl) NameDialog("New playlist", "Playlist name", { S.newPl(it) }) { newPl = false }
    LaunchedEffect(cur, S.libOpen) { sel = emptySet() }
    androidx.activity.compose.BackHandler(sel.isNotEmpty()) { sel = emptySet() }
    LaunchedEffect(S.libSearch) { if (S.libSearch) { searchOpen = true; S.libSearch = false } }
    LaunchedEffect(searchOpen) { if (searchOpen) { try { fr.requestFocus() } catch (_: Exception) {} } }

    val tabs = S.visibleTabs
    val cur = if (S.libTab in tabs) S.libTab else "all"
    val openName = S.libOpen ?: ""
    val ti = tabs.indexOf(cur)
    val sortK = S.tabSort(cur, vt)
    val ascK = S.tabAsc(cur, vt)
    val sorted = remember(S.songs, sortK, ascK) { sortSongs(S.songs, sortK, ascK) }
    fun sortedFor(id: String): List<Song> = if (id == cur) sorted else sortSongs(S.songs, S.tabSort(id, vt), S.tabAsc(id, vt))

    // the opened folder / album / playlist is looked up by name, so the Library can reopen it from anywhere
    val open: List<Song>? = if (S.libOpen == null) null else when (cur) {
        "folders" -> sortedFor("folders").filter { it.folder == openName }
        "albums" -> sortedFor("albums").filter { it.album == openName }
        "playlists" -> S.plSongs(openName)
        else -> null
    }
    // songs (All songs and everything inside a folder / album / playlist) share one view; the folder list has its own
    fun viewKey(t: String): String = if (S.libOpen != null && t == cur) "all" else t

    fun songsOf(id: String): List<Song>? = when (id) {
        "all" -> sortedFor("all")
        "fav" -> sortSongs(S.songs.filter { S.favs.contains(it.id.toString()) }, S.tabSort("fav", vt), S.tabAsc("fav", vt))
        "added" -> S.songs.sortedByDescending { it.added }.take(100)
        "most" -> S.songs.filter { (S.counts[it.id] ?: 0) > 0 }.sortedByDescending { S.counts[it.id] ?: 0 }.take(100)
        "played" -> S.recent.mapNotNull { rid -> S.songs.firstOrNull { it.id == rid } }
        else -> null
    }

    fun build(id: String): List<Item> {
        val o = open
        if (o != null) return o.mapIndexed { i, sg -> Item(sg, sg.title, sg.artist, true) { S.setSource(cur, openName); S.play(o, i, openName) } }
        val l = songsOf(id)
        if (l != null) {
            val shown = if (searchQ.isBlank()) l else l.filter { it.title.contains(searchQ, true) || it.artist.contains(searchQ, true) || it.album.contains(searchQ, true) }
            return shown.mapIndexed { i, sg -> Item(sg, sg.title, sg.artist, true) { S.setSource(id, ""); S.play(shown, i, S.tabName(id)) } }
        }
        val base = sortedFor(id)
        val groups: List<Pair<String, List<Song>>> = when (id) {
            "folders" -> base.groupBy { it.folder }.toList().sortedBy { it.first.lowercase() }
            "albums" -> base.groupBy { it.album }.toList().sortedBy { it.first.lowercase() }
            else -> S.playlists.keys.map { n -> n to S.plSongs(n) }
        }
        val gl = if (searchQ.isBlank()) groups else groups.filter { it.first.contains(searchQ, true) }
        return gl.map { (n, l2) -> Item(l2.firstOrNull(), n, l2.size.toString() + " songs") { S.libOpen = n } }
    }

    val count = remember(cur, S.libOpen, sorted, searchQ, S.favs, S.counts, S.recent, S.playlists, S.songs) { build(cur).size }
    val srcName = if (open != null) openName else S.tabName(cur)
    fun curList(): List<Song> = open ?: songsOf(cur) ?: sorted
    val selList: List<Song> = if (sel.isEmpty()) emptyList() else curList().filter { it.id in sel }
    if (plDlg && selList.isNotEmpty()) PlaylistDialogMulti(selList) { plDlg = false; sel = emptySet() }
    val sortable = cur == "all" || cur == "fav" || cur == "folders" || cur == "albums" || cur == "playlists"

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .pinch { z -> if (z < 0.85f) S.stepView(viewKey(cur), false) else if (z > 1.18f) S.stepView(viewKey(cur), true) }
    ) {
        if (sel.isEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("Library", 28.sp, w = FontWeight.Medium, serif = true)
                    T(if (open != null) openName else count.toString() + (if (cur == "folders" || cur == "albums" || cur == "playlists") " items" else " songs"), 13.sp, 0.62f, lines = 1)
                }
                Box(Modifier.size(40.dp).bounce { searchOpen = !searchOpen; if (!searchOpen) searchQ = "" }.glass(20.dp, searchOpen), Alignment.Center) {
                    Icon(Icons.Rounded.Search, "Search", tint = if (searchOpen) Tm.accent else Tm.text, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(6.dp))
                GBtn("shuffle", 40.dp) {
                    val l = curList()
                    if (l.isNotEmpty()) { PlayerHolder.player.shuffleModeEnabled = true; S.shuffle = true; S.setSource(cur, if (open != null) openName else ""); S.play(l, 0, srcName) }
                }
                Spacer(Modifier.width(6.dp))
                GBtn("play", 40.dp) { val l = curList(); if (l.isNotEmpty()) { S.setSource(cur, if (open != null) openName else ""); S.play(l, 0, srcName) } }
                Spacer(Modifier.width(6.dp))
                Box {
                    GBtn("more", 40.dp) { menu = true }
                    GlassMenu(menu, { menu = false }) {
                        MenuLabel("VIEW")
                        MenuChoice("List", S.tabView(viewKey(cur), vt) == 0) { S.setTabView(viewKey(cur), 0) }
                        MenuChoice("Grid · 2 columns", S.tabView(viewKey(cur), vt) == 2) { S.setTabView(viewKey(cur), 2) }
                        MenuChoice("Grid · 3 columns", S.tabView(viewKey(cur), vt) == 3) { S.setTabView(viewKey(cur), 3) }
                        MenuChoice("Grid · 4 columns", S.tabView(viewKey(cur), vt) == 4) { S.setTabView(viewKey(cur), 4) }
                        if (sortable) {
                            MenuDivider()
                            MenuLabel("SORT THIS TAB")
                            sortNames.forEachIndexed { i, n -> MenuChoice(n, sortK == i) { S.setTabSort(cur, i, ascK) } }
                            MenuChoice("Ascending", ascK) { S.setTabSort(cur, sortK, true) }
                            MenuChoice("Descending", !ascK) { S.setTabSort(cur, sortK, false) }
                        }
                        MenuDivider()
                        MenuItem(Icons.Rounded.LibraryMusic, "Rescan library") { menu = false; S.songs = loadSongs(ctx) }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).bounce { sel = emptySet() }.glass(20.dp), Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Cancel selection", tint = Tm.text, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T("${sel.size} selected", 22.sp, w = FontWeight.Medium, serif = true, lines = 1)
                    T(srcName, 12.sp, 0.62f, lines = 1)
                }
                val allIds = curList().map { it.id }.toSet()
                Box(Modifier.size(40.dp).bounce { sel = if (sel.size == allIds.size) emptySet() else allIds }.glass(20.dp, sel.size == allIds.size && allIds.isNotEmpty()), Alignment.Center) {
                    Icon(Icons.Rounded.SelectAll, "Select all", tint = if (sel.size == allIds.size) Tm.accent else Tm.text, modifier = Modifier.size(20.dp))
                }
            }
        }
        if (searchOpen) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).glass(22.dp).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = Tm.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (searchQ.isEmpty()) T("Search songs, artists, albums", 14.sp, 0.5f)
                    BasicTextField(searchQ, { searchQ = it }, Modifier.fillMaxWidth().focusRequester(fr),
                        textStyle = TextStyle(color = Tm.text, fontSize = 14.sp), cursorBrush = SolidColor(Tm.accent), singleLine = true)
                }
                if (searchQ.isNotEmpty()) Icon(Icons.Rounded.Close, "Clear", tint = Tm.text.copy(0.7f), modifier = Modifier.size(18.dp).clickable { searchQ = "" })
            }
        }
        Spacer(Modifier.height(2.dp))
        // Reorderable Category Chips (Long-press and drag to reorder)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEach { id ->
                key(id) {
                    var dx by remember { mutableFloatStateOf(0f) }
                    var lifted by remember { mutableStateOf(false) }
                    val sel = cur == id
                    val shape = RoundedCornerShape(50)
                    Box(
                        Modifier
                            .graphicsLayer {
                                val z = if (lifted) 1.08f else 1f
                                scaleX = z; scaleY = z
                                alpha = if (lifted) 0.78f else 1f
                            }
                            .then(
                                if (sel) Modifier.clip(shape).background(Tm.accent, shape)
                                else Modifier.glass(22.dp, false)
                            )
                            .clickable { S.libTab = id; S.libOpen = null }
                            .then(
                                if (id != "all") Modifier.pointerInput(id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { lifted = true; dx = 0f },
                                        onDragEnd = { lifted = false },
                                        onDragCancel = { lifted = false }
                                    ) { change, d ->
                                        change.consume()
                                        dx += d.x
                                        if (dx > 160f) { S.moveVisible(id, 1); dx = 0f }
                                        else if (dx < -160f) { S.moveVisible(id, -1); dx = 0f }
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 15.dp, vertical = 8.dp),
                        Alignment.Center
                    ) {
                        Text(
                            text = S.tabName(id),
                            color = if (sel) Tm.onAccent else Tm.text.copy(0.82f),
                            fontSize = 12.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (open != null || cur == "playlists") {
            Row(Modifier.fillMaxWidth().height(36.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                T(if (open != null) "‹  Back" else "", 13.sp, 0.85f, Modifier.clickable { S.libOpen = null }.padding(horizontal = 6.dp))
                if (cur == "playlists" && open == null) {
                    Text("+ New playlist", color = Tm.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { newPl = true }.padding(horizontal = 8.dp))
                }
                if (cur == "playlists" && open != null && S.playlists.containsKey(openName)) {
                    T("Delete playlist", 13.sp, 0.85f, Modifier.clickable { S.delPl(openName); S.libOpen = null }.padding(horizontal = 8.dp))
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .swipeTabs(
                    cur,
                    { if (ti < tabs.size - 1) { S.libTab = tabs[ti + 1]; S.libOpen = null } },
                    { if (ti > 0) { S.libTab = tabs[ti - 1]; S.libOpen = null } }
                )
        ) {
            AnimatedContent(
                cur,
                transitionSpec = {
                    if (tabs.indexOf(targetState) > tabs.indexOf(initialState)) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "libtab"
            ) { t ->
                val vm = S.tabView(viewKey(t), vt)
                ItemsView(
                    build(t), vm != 0, if (vm == 0) 3 else vm,
                    selected = sel, selecting = sel.isNotEmpty(),
                    onLong = { x -> x.art?.let { a -> sel = sel + a.id } },
                    onToggle = { x -> x.art?.let { a -> sel = if (a.id in sel) sel - a.id else sel + a.id } }
                )
            }
        }
        if (sel.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp).glass(26.dp, true).padding(horizontal = 4.dp, vertical = 2.dp), Arrangement.SpaceEvenly) {
                SelAction(Icons.Rounded.PlayArrow, "Play") { if (selList.isNotEmpty()) { S.setSource(cur, if (open != null) openName else ""); S.play(selList, 0, "Selection") }; sel = emptySet() }
                SelAction(Icons.Rounded.SkipNext, "Next") { S.playNext(selList); sel = emptySet(); android.widget.Toast.makeText(ctx, "Will play next", android.widget.Toast.LENGTH_SHORT).show() }
                SelAction(Icons.Rounded.QueueMusic, "Queue") { S.enqueue(selList); sel = emptySet(); android.widget.Toast.makeText(ctx, "Added to queue", android.widget.Toast.LENGTH_SHORT).show() }
                SelAction(Icons.Rounded.PlaylistAdd, "Playlist") { plDlg = true }
                SelAction(Icons.Rounded.Favorite, "Fav") {
                    val allFav = selList.all { S.favs.contains(it.id.toString()) }
                    selList.forEach { S.toggleFav(it.id.toString(), !allFav) }
                    sel = emptySet()
                }
                SelAction(Icons.Rounded.Share, "Share") {
                    try {
                        val uris = ArrayList<android.net.Uri>(selList.map { it.uri })
                        val send = Intent(Intent.ACTION_SEND_MULTIPLE).setType("audio/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        ctx.startActivity(Intent.createChooser(send, "Share songs").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {}
                }
                SelAction(Icons.Rounded.Delete, "Delete") {
                    if (selList.isNotEmpty()) {
                        if (Build.VERSION.SDK_INT >= 30) {
                            pendDel = selList
                            val pi = MediaStore.createDeleteRequest(ctx.contentResolver, selList.map { it.uri })
                            delL.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                        } else {
                            var ok = 0
                            for (sg in selList) { try { if (ctx.contentResolver.delete(sg.uri, null, null) > 0) ok++ } catch (_: Exception) {} }
                            val p = PlayerHolder.player
                            val ids = selList.map { it.id.toString() }.toSet()
                            for (i in p.mediaItemCount - 1 downTo 0) if (p.getMediaItemAt(i).mediaId in ids) p.removeMediaItem(i)
                            S.songs = loadSongs(ctx); S.saveQueue(); sel = emptySet()
                            android.widget.Toast.makeText(ctx, "Deleted $ok song(s)", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.bounce(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = Tm.text, modifier = Modifier.size(22.dp))
        T(label, 10.sp, 0.8f, lines = 1)
    }
}

@Composable
fun PlaylistDialogMulti(songs: List<Song>, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    PanelDialog(onClose) {
        T("Add ${songs.size} songs to playlist", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp), serif = true)
        S.playlists.keys.forEach { n ->
            T(n, 15.sp, mod = Modifier.fillMaxWidth().clickable { songs.forEach { S.addPl(n, it.id) }; onClose() }.padding(vertical = 10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            NameField(name, "New playlist name", { name = it }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Pill("Create") {
                val k = S.newPl(name)
                if (k.isNotEmpty()) songs.forEach { S.addPl(k, it.id) }
                onClose()
            }
        }
    }
}

@Composable
fun EqTab0() {
    var saveDlg by remember { mutableStateOf(false) }
    if (saveDlg) NameDialog("Save preset", "Preset name", { Dsp.saveCustom(it) }) { saveDlg = false }
    SectionLabel("OUTPUT PROFILE")
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        listOf("Speaker", "Wired", "Bluetooth").forEachIndexed { i, n ->
            Chip(n + (if (S.output == i) " ●" else ""), Dsp.profile == i, Modifier.weight(1f), true) {
                Dsp.switchProfile(i)
                S.prefs.edit().putInt("profile", i).apply()
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    SectionLabel("RESPONSE AND LIVE SPECTRUM")
    FxGraph()
    Spacer(Modifier.height(14.dp))
    EqModeBar()
    if (Fx.eqMode == 0) {
        Spacer(Modifier.height(14.dp))
        SectionLabel("PRESETS")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Fx.nb == 10) Chip("+ Save", false) { saveDlg = true }
            Dsp.presets.forEach { (n, v) ->
                val sel = Fx.nb == 10 && v.indices.all { Dsp.bands[it] == v[it] }
                Chip(n, sel) { Dsp.preset(n) }
            }
            Dsp.customs.forEach { (n, v) ->
                val sel = Fx.nb == 10 && v.indices.all { Dsp.bands[it] == v[it] }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Chip(n, sel) { Dsp.applyCustom(v) }
                    T("×", 22.sp, 0.8f, Modifier.clickable { Dsp.deleteCustom(n) }.padding(horizontal = 8.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionLabel("BANDS (dB)")
        GraphicBands()
    } else {
        Spacer(Modifier.height(14.dp))
        SectionLabel("PARAMETRIC BANDS")
        PeqEditor()
    }
    Spacer(Modifier.height(14.dp))
    SectionLabel("TONE")
    Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SliderRow("Preamp", "%+.1f".format(Dsp.preamp.floatValue) + " dB", Dsp.preamp.floatValue, -24f, 24f) { Dsp.preamp.floatValue = it; Dsp.changed() }
        SliderRow("Bass", db(Dsp.bass.floatValue) + " dB", Dsp.bass.floatValue, -12f, 12f) { Dsp.bass.floatValue = it; Dsp.changed() }
        SliderRow("Treble", db(Dsp.treble.floatValue) + " dB", Dsp.treble.floatValue, -12f, 12f) { Dsp.treble.floatValue = it; Dsp.changed() }
        Pill("Reset equalizer", false, Modifier.fillMaxWidth(), true) {
            Fx.resetEq()
            Dsp.preamp.floatValue = 0f
            Dsp.bass.floatValue = 0f
            Dsp.treble.floatValue = 0f
            Dsp.changed()
        }
    }
    Spacer(Modifier.height(10.dp))
    PerSongTile()
    Spacer(Modifier.height(12.dp))
}

@Composable
fun EqTab1() {
    Tile("3D effects", null) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dsp.modes.forEachIndexed { i, n -> Pill(n, Dsp.mode == i) { Dsp.mode = i; Dsp.changed() } }
        }
        Spacer(Modifier.height(8.dp))
        SliderRow("Amount", pc(Dsp.amt.floatValue), Dsp.amt.floatValue, 0f, 1f) { Dsp.amt.floatValue = it; Dsp.changed() }
    }
    Tile("Surround sound", Dsp.onSurround, { Dsp.onSurround = it; Dsp.changed() }) {
        SliderRow("Level", pc(Dsp.surround.floatValue), Dsp.surround.floatValue, 0f, 1f) { Dsp.surround.floatValue = it; Dsp.changed() }
    }
    Tile("Stereo expand", Dsp.onExpand, { Dsp.onExpand = it; Dsp.changed() }) {
        SliderRow("Width", pc(Dsp.expand.floatValue), Dsp.expand.floatValue, 0f, 1f) { Dsp.expand.floatValue = it; Dsp.changed() }
    }
    Tile("Air", Dsp.onAir, { Dsp.onAir = it; Dsp.changed() }) {
        SliderRow("Clarity", pc(Dsp.air.floatValue), Dsp.air.floatValue, 0f, 1f) { Dsp.air.floatValue = it; Dsp.changed() }
    }
    Tile("Tube warmth", Dsp.onWarm, { Dsp.onWarm = it; Dsp.changed() }) {
        SliderRow("Warmth", pc(Dsp.warm.floatValue), Dsp.warm.floatValue, 0f, 1f) { Dsp.warm.floatValue = it; Dsp.changed() }
    }
    Tile("Balance & mono", null) {
        val b = Dsp.balance.floatValue
        SliderRow("Balance", if (abs(b) < 0.02f) "Center" else (if (b < 0) "L " else "R ") + pc(abs(b)), b, -1f, 1f) { Dsp.balance.floatValue = it; Dsp.changed() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Mono", 14.sp, 0.9f, Modifier.weight(1f))
            Toggle(Dsp.mono) { Dsp.mono = it; Dsp.changed() }
        }
    }
    CrossfeedTile()
    Spacer(Modifier.height(12.dp))
}

@Composable
fun EqTabLevel() {
    DynamicsTiles()
    Tile("Volume leveler", Dsp.onLevel, { Dsp.onLevel = it; Dsp.changed() }) {
        SliderRow("Strength", pc(Dsp.leveler.floatValue), Dsp.leveler.floatValue, 0f, 1f) { Dsp.leveler.floatValue = it; Dsp.changed() }
        T("Evens out loud and quiet songs", 12.sp, 0.55f)
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun EqTabPlay() {
    ReplayGainTile()
    TempoPitchTile()
    Spacer(Modifier.height(12.dp))
}

@Composable
fun EqTab2() {
    val names = listOf("Damp", "Filter", "Fade", "PreDly", "PD Mix", "Size", "Mix")
    SectionLabel("REVERB")
    Row(Modifier.fillMaxWidth().glass(20.dp).padding(horizontal = 12.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
        names.forEachIndexed { i, n -> Bar(Dsp.rv[i], 0f, 1f, n, "%.2f".format(Dsp.rv[i]), 160.dp) { Dsp.rv[i] = it; Dsp.changed() } }
    }
    Spacer(Modifier.height(14.dp))
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Reverb " + (if (Dsp.rvOn) "ON" else "OFF"), Dsp.rvOn) { Dsp.rvOn = !Dsp.rvOn; Dsp.changed() }
        Box(Modifier.weight(1f)) {
            Pill(Dsp.rvPreset, false, Modifier.fillMaxWidth()) { menu = true }
            DropdownMenu(menu, { menu = false }, modifier = Modifier.background(Color(0xFF171411))) {
                Dsp.rvPresets.keys.forEach { n -> MI((if (Dsp.rvPreset == n) "✓  " else "     ") + n) { Dsp.rvPick(n); menu = false } }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Save", false, Modifier.weight(1f)) { Dsp.rvSave() }
        Pill("Reset", false, Modifier.weight(1f)) { Dsp.rvReset() }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun EqScreen() {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        ScreenTitle(
            "Studio Equalizer",
            listOf("Graphic & parametric EQ with live spectrum", "3D, surround, width, air, warmth, crossfeed", "7-parameter studio reverb",
                "Limiter, compressor, headroom, leveler", "ReplayGain, tempo and pitch")[tab]
        )
        Row(Modifier.fillMaxWidth().glass(28.dp).padding(4.dp)) {
            listOf("EQ", "Sound", "Reverb", "Level", "Playback").forEachIndexed { i, n ->
                val sel = tab == i
                val shape = RoundedCornerShape(24.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (sel) Tm.accent else Color.Transparent)
                        .bounce { tab = i }
                        .padding(vertical = 10.dp),
                    Alignment.Center
                ) {
                    Text(
                        text = n,
                        color = if (sel) Tm.onAccent else Tm.text.copy(0.75f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.weight(1f).fillMaxWidth().swipeTabs(tab, { if (tab < 4) tab += 1 }, { if (tab > 0) tab -= 1 })) {
            AnimatedContent(
                tab,
                transitionSpec = {
                    if (targetState > initialState) (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                    else (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                },
                label = "eqtab"
            ) { t ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    when (t) {
                        0 -> EqTab0()
                        1 -> EqTab1()
                        2 -> EqTab2()
                        3 -> EqTabLevel()
                        else -> EqTabPlay()
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPick(label: String, c: Color, onChange: (Color) -> Unit) {
    val hsv = remember(c) { FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) } }
    T(label, 14.sp, 0.9f)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0xFF0A0908, 0xFF000000, 0xFFFFFFFF, 0xFF1E1B4B, 0xFF0B3D2A, 0xFF4A0072, 0xFFB5367A, 0xFFFF7A1A, 0xFFE8C480, 0xFF34D399, 0xFF38BDF8, 0xFFF7F1EA).forEach { v ->
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(v))
                    .border(if (c == Color(v)) 3.dp else 1.dp, Tm.text, CircleShape)
                    .clickable { onChange(Color(v)) }
            )
        }
    }
    SliderRow("Hue", hsv[0].toInt().toString() + "°", hsv[0], 0f, 360f) { onChange(Color.hsv(it, maxOf(hsv[1], 0.5f), maxOf(hsv[2], 0.35f))) }
    SliderRow("Saturation", (hsv[1] * 100).toInt().toString() + "%", hsv[1], 0f, 1f) { onChange(Color.hsv(hsv[0], it, hsv[2])) }
    SliderRow("Brightness", (hsv[2] * 100).toInt().toString() + "%", hsv[2], 0f, 1f) { onChange(Color.hsv(hsv[0], hsv[1], it)) }
}

@Composable
fun ThemeWallpaperContent(onPickPhoto: () -> Unit) {
    var hue by remember { mutableFloatStateOf(40f) }
    var showAll by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().glass(22.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(S.cur, 16.dp, Modifier.size(60.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                T("Live preview", 15.sp, w = FontWeight.Medium, serif = true)
                T(Tm.themes[Tm.idx.coerceIn(0, Tm.themes.size - 1)].name + " · " +
                    listOf("Theme background", "Solid colour", "Gradient", "Photo background")[Tm.bgMode.coerceIn(0, 3)], 12.sp, 0.6f, lines = 1)
            }
            Box(Modifier.size(38.dp).bounce { if (S.playing) PlayerHolder.player.pause() else PlayerHolder.player.play() }.glass(19.dp, true), Alignment.Center) {
                Icon(if (S.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Tm.text, modifier = Modifier.size(20.dp))
            }
        }
        SectionLabel("THEME")
        (if (showAll) Tm.themes else Tm.themes.take(4)).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { th ->
                    val i = Tm.themes.indexOf(th)
                    val shape = RoundedCornerShape(18.dp)
                    val bg: Brush = if (th.bg.size == 1) SolidColor(th.bg[0]) else Brush.linearGradient(th.bg)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(78.dp)
                            .bounce { Tm.idx = i; S.prefs.edit().putInt("theme", i).apply() }
                            .clip(shape)
                            .background(bg)
                            .border(if (Tm.idx == i) 2.dp else 1.dp, if (Tm.idx == i) th.accent else th.rim.copy(0.32f), shape)
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.78f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.verticalGradient(th.tint))
                                .border(1.dp, th.rim.copy(0.55f), RoundedCornerShape(13.dp))
                        )
                        Text(
                            th.name,
                            color = th.text,
                            fontSize = 11.sp,
                            fontWeight = if (Tm.idx == i) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                            maxLines = 1
                        )
                        Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).clip(CircleShape).background(th.accent))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        T(if (showAll) "Show fewer themes" else "Show all " + Tm.themes.size + " themes", 13.sp, 0.7f,
            Modifier.clickable { showAll = !showAll }.padding(horizontal = 4.dp, vertical = 2.dp))

        SectionLabel("BACKGROUND")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            listOf("Theme", "Solid", "Gradient", "Photo").forEachIndexed { i, n ->
                Pill(n, Tm.bgMode == i, Modifier.weight(1f), true) { Tm.bgMode = i; S.saveLook() }
            }
        }
        if (Tm.bgMode == 1 || Tm.bgMode == 2) ColorPick(if (Tm.bgMode == 2) "Gradient colour 1" else "Background colour", Tm.bg1) { Tm.bg1 = it; S.saveLook() }
        if (Tm.bgMode == 2) ColorPick("Gradient colour 2", Tm.bg2) { Tm.bg2 = it; S.saveLook() }
        if (Tm.bgMode == 3) {
            Column(Modifier.fillMaxWidth().glass(20.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Pill("Choose photo", false, Modifier.weight(1f), true) { onPickPhoto() }
                    Pill("Remove", false, Modifier.weight(1f), true) { S.clearWall(); Tm.bgMode = 0; S.saveLook() }
                }
                val bl = (S.blur / 30f).coerceIn(0f, 1f)
                SliderRow("Blur", if (bl < 0.02f) "0% (clear)" else "${(bl * 100).toInt()}%", bl, 0f, 1f) { S.blur = it * 30f; S.prefs.edit().putFloat("blur", S.blur).apply() }
                SliderRow("Dim", "${(S.dim * 100).toInt()}%", S.dim, 0f, 1f) { S.dim = it; S.prefs.edit().putFloat("dim", it).apply() }
            }
        }

        SectionLabel("ACCENT & SHAPE")
        Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("Auto", Tm.accOverride == null, compact = true) { Tm.accOverride = null; S.saveLook() }
                listOf(0xFFE8C480, 0xFFFFFFFF, 0xFFFF4FA3, 0xFFFF7A1A, 0xFFFFD700, 0xFF34D399, 0xFF38BDF8, 0xFFB06CFF).forEach { c ->
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (Tm.accOverride == Color(c)) 2.5.dp else 1.dp, Color.White, CircleShape)
                            .clickable { Tm.accOverride = Color(c); S.saveLook() }
                    )
                }
            }
            HSlider(hue, 0f, 360f) { hue = it; Tm.accOverride = Color.hsv(it, 0.55f, 0.95f); S.saveLook() }
            val gt = (Tm.glassMul / 2f).coerceIn(0f, 1f)
            SliderRow("Card transparency", "${(gt * 100).toInt()}%", gt, 0f, 1f) { Tm.glassMul = it * 2f; S.saveLook() }
            val rt = ((Tm.radiusMul - 0.4f) / 1.2f).coerceIn(0f, 1f)
            SliderRow("Corner roundness", "${(rt * 100).toInt()}%", rt, 0f, 1f) { Tm.radiusMul = 0.4f + 1.2f * it; S.saveLook() }
        }

        SectionLabel("AMBIENT GLOW")
        Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("Cover rim glow", 13.sp, 0.85f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("Auto", "On", "Off").forEachIndexed { i, n -> Pill(n, Tm.glow == i, Modifier.weight(1f), true) { Tm.glow = i; S.saveLook() } }
            }
            T("Dynamic song-art glow", 13.sp, 0.85f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("On", "Off").forEachIndexed { i, n -> Pill(n, (Tm.artGlow == 1) == (i == 0), Modifier.weight(1f), true) { Tm.artGlow = if (i == 0) 1 else 0; S.saveLook() } }
            }
            if (Tm.artGlow == 1) {
                SliderRow("Glow range", "${(Tm.glowSize * 100f).toInt()}%", Tm.glowSize, 0.5f, 1.6f) { Tm.glowSize = it; S.saveLook() }
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().glass(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("Live spectrum behind the player", 13.sp, 0.85f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("On", "Off").forEachIndexed { i, n -> Pill(n, (Tm.specBg == 1) == (i == 0), Modifier.weight(1f), true) { Tm.specBg = if (i == 0) 1 else 0; S.saveLook() } }
            }
            if (Tm.specBg == 1) {
                T("Colour", 13.sp, 0.85f)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    listOf("Song art", "Theme gold", "Custom").forEachIndexed { i, n -> Pill(n, Tm.specMode == i, Modifier.weight(1f), true) { Tm.specMode = i; S.saveLook() } }
                }
                if (Tm.specMode == 2) ColorPick("Spectrum colour", Tm.specColor) { Tm.specColor = it; S.saveLook() }
                SliderRow("Transparency", "${(Tm.specAlpha * 100f).toInt()}%", Tm.specAlpha, 0.1f, 1f) { Tm.specAlpha = it; S.saveLook() }
            }
        }

        Pill("Reset to Luxe Gold default", false, Modifier.fillMaxWidth()) {
            Tm.idx = Tm.defaultIdx
            S.prefs.edit().putInt("theme", Tm.defaultIdx).apply()
            Tm.accOverride = null; Tm.glassMul = 1f; Tm.radiusMul = 1f; Tm.glow = 1
            Tm.seek = 0; Tm.bgMode = 0; Tm.artGlow = 1; Tm.glowSize = 1.35f
            Tm.specBg = 1; Tm.specAlpha = 0.45f; Tm.specMode = 0; Tm.specColor = Color(0xFFE8C480)
            S.saveLook()
        }
        Spacer(Modifier.height(14.dp))
    }
}


@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    val ver = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "3.1" } catch (_: Exception) { "3.1" } }
    var msg by remember { mutableStateOf("") }
    var lrcMsg by remember { mutableStateOf("${Lyrics.count()} lyrics files indexed") }
    var sortMenu by remember { mutableStateOf(false) }

    val wallL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { S.setWall(ctx, it) } }
    val treeL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) sc.launch {
            lrcMsg = "Scanning…"
            val n = withContext(Dispatchers.IO) { Lyrics.scan(ctx, u) }
            lrcMsg = "$n lyrics files found"
        }
    }
    val expL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) {
            msg = try {
                ctx.contentResolver.openOutputStream(u)?.use { o -> o.write(Backup.export(S.prefs).toByteArray()) }
                "Backup saved"
            } catch (_: Exception) {
                "Backup failed"
            }
        }
    }
    val impL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            val t = try { ctx.contentResolver.openInputStream(u)?.bufferedReader()?.use { r -> r.readText() } } catch (_: Exception) { null }
            if (t != null && Backup.import(S.prefs, t)) (ctx as? Activity)?.recreate() else msg = "Could not read this backup file"
        }
    }

    val pages = listOf(
        Triple("theme", "Theme & wallpaper", "Themes, background, photo, accent, glow"),
        Triple("player", "Player", "Waveform / Bar seek style, sleep fade-out"),
        Triple("library", "Library", "Tabs, order, default view and sort"),
        Triple("audio", "Audio & Crossfade", "Crossfade, Original sound, output EQ, Hi-Res"),
        Triple("lyrics", "Lyrics", "Synced lyrics from .lrc files or embedded tags"),
        Triple("earbuds", "Earbuds & Codecs", "LHDC / LDAC Bluetooth codec info"),
        Triple("backup", "Backup & restore", "Save or load all your settings as JSON"),
        Triple("about", "About", "One3 Infinite - Music Player version and credits")
    )

    AnimatedContent(
        S.settingsPage,
        transitionSpec = {
            if (targetState.isNotEmpty()) (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
            else (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
        },
        label = "setpage"
    ) { pg ->
        if (pg.isEmpty()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                ScreenTitle("Settings", "One3 Infinite - Music Player")
                pages.forEach { (id, title, sub) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .bounce { S.settingsPage = id }
                            .glass(20.dp)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Tm.accent.copy(0.14f)).border(1.dp, Tm.accent.copy(0.4f), CircleShape), Alignment.Center) {
                            Icon(
                                when (id) {
                                    "theme" -> Icons.Rounded.Palette
                                    "player" -> Icons.Rounded.PlayCircle
                                    "library" -> Icons.Rounded.LibraryMusic
                                    "audio" -> Icons.Rounded.GraphicEq
                                    "lyrics" -> Icons.Rounded.Description
                                    "earbuds" -> Icons.Rounded.Headphones
                                    "backup" -> Icons.Rounded.Backup
                                    else -> Icons.Rounded.Info
                                }, null, tint = Tm.accent, modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            T(title, 16.sp, w = FontWeight.Medium, serif = true)
                            Spacer(Modifier.height(2.dp))
                            T(sub, 12.sp, 0.6f, lines = 1)
                        }
                        Box(Modifier.graphicsLayer { rotationZ = -90f }) { Ico("chev", 20.dp, Tm.accent.copy(0.85f)) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.graphicsLayer { rotationZ = 90f }) { IBtn("chev", 40.dp, 24.dp, Tm.accent) { S.settingsPage = "" } }
                    T(pages.first { it.first == pg }.second, 22.sp, w = FontWeight.Medium, serif = true)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (pg) {
                        "theme" -> ThemeWallpaperContent { wallL.launch(arrayOf("image/*")) }

                        "player" -> {
                            T("Seek style", 14.sp, 0.9f)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                listOf("Auto", "Waveform", "Bar").forEachIndexed { i, n -> Pill(n, Tm.seek == i, Modifier.weight(1f), true) { Tm.seek = i; S.saveLook() } }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    T("Fade out before sleep", 15.sp)
                                    T("Volume drops slowly when the sleep timer ends", 12.sp, 0.55f)
                                }
                                Toggle(S.sleepFade) { S.sleepFade = it }
                            }
                        }

                        "library" -> {
                            T("Tabs (All Songs is always first). Long-press a tab in Library and drag to reorder.", 12.sp, 0.6f)
                            S.tabOrder.forEachIndexed { i, id ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    T(S.tabName(id), 15.sp, mod = Modifier.weight(1f))
                                    T("▲", 18.sp, if (i > 0) 0.9f else 0.25f, Modifier.clickable { S.moveTab(id, -1) }.padding(10.dp))
                                    T("▼", 18.sp, if (i < S.tabOrder.size - 1) 0.9f else 0.25f, Modifier.clickable { S.moveTab(id, 1) }.padding(10.dp))
                                    Toggle(id !in S.tabHidden) { on -> S.setTabHidden(id, !on) }
                                }
                            }
                            T("Default view", 14.sp, 0.9f)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                Pill("Grid", S.grid, Modifier.weight(1f), true) { S.chooseGrid(true) }
                                Pill("List", !S.grid, Modifier.weight(1f), true) { S.chooseGrid(false) }
                            }
                            T("Default sort", 14.sp, 0.9f)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) {
                                    Pill(sortNames[S.sortKey], false, Modifier.fillMaxWidth(), true) { sortMenu = true }
                                    DropdownMenu(sortMenu, { sortMenu = false }, modifier = Modifier.background(Color(0xFF171411))) {
                                        sortNames.forEachIndexed { i, n -> MI((if (S.sortKey == i) "✓  " else "     ") + n) { S.setSort(i, S.asc); sortMenu = false } }
                                    }
                                }
                                Pill(if (S.asc) "Ascending" else "Descending", false, Modifier.weight(1f), true) { S.setSort(S.sortKey, !S.asc) }
                            }
                            Pill("Rescan library", false, Modifier.fillMaxWidth()) { S.songs = loadSongs(ctx) }
                        }

                        "audio" -> {
                            SliderRow("Crossfade", "${PlayerHolder.crossfade.intValue} sec", PlayerHolder.crossfade.intValue.toFloat(), 0f, 12f) {
                                PlayerHolder.crossfade.intValue = it.toInt()
                                S.prefs.edit().putInt("cf", it.toInt()).apply()
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    T("Original sound", 15.sp)
                                    T("Turns off all effects for the unprocessed signal", 12.sp, 0.55f)
                                }
                                Toggle(Dsp.orig) { Dsp.orig = it; Dsp.changed() }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    T("Auto output EQ", 15.sp)
                                    T("Switch EQ profile for speaker, wired and Bluetooth", 12.sp, 0.55f)
                                }
                                Toggle(S.autoOut) { S.autoOut = it; S.prefs.edit().putBoolean("autoout", it).apply(); if (it) Dsp.switchProfile(S.output) }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    T("Audio focus", 15.sp)
                                    T("Pause or duck for calls and notifications", 12.sp, 0.55f)
                                }
                                Toggle(S.focus) { S.focus = it; PlayerHolder.setFocus(it); S.prefs.edit().putBoolean("focus", it).apply() }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    T("Hi-res float output", 15.sp)
                                    T("Keeps 24/32-bit files at full quality. Restart the app to apply.", 12.sp, 0.55f)
                                }
                                Toggle(S.hires) { S.hires = it; S.prefs.edit().putBoolean("hires", it).apply() }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { T("Dither", 15.sp); T("Smoother quiet passages on 16-bit output", 12.sp, 0.55f) }
                                Toggle(Dsp.dither) { Dsp.dither = it; Dsp.changed() }
                            }
                        }

                        "lyrics" -> {
                            T("Pick the folder that holds your .lrc files once. Lyrics are matched by file name and shown from the ⋯ menu on the player.", 13.sp, 0.72f)
                            Pill("Choose lyrics folder", false, Modifier.fillMaxWidth()) { treeL.launch(null) }
                            T(lrcMsg, 12.sp, 0.6f)
                        }

                        "earbuds" -> {
                            T("Bluetooth codecs such as LDAC or LHDC are selected in Android Developer options under 'Bluetooth audio codec'.", 13.sp, 0.72f)
                            Pill("Open Developer options", false, Modifier.fillMaxWidth()) {
                                try { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } catch (_: Exception) {}
                            }
                        }

                        "backup" -> {
                            T("Saves themes, equalizer, playlists, favourites and play counts in one JSON file.", 12.sp, 0.6f)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                Pill("Export", false, Modifier.weight(1f)) { expL.launch("One3Infinite-backup.json") }
                                Pill("Import", false, Modifier.weight(1f)) { impL.launch(arrayOf("*/*")) }
                            }
                            if (msg.isNotEmpty()) T(msg, 13.sp, 0.85f)
                        }

                        "about" -> {
                            Column(Modifier.fillMaxWidth().glass(20.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                T("One3 Infinite - Music Player", 19.sp, w = FontWeight.Medium, serif = true)
                                T("Version $ver · Luxe Gold Edition", 13.sp, 0.75f)
                                T("Developer: One3 Infinite Studio", 13.sp, 0.75f)
                                T("Powered by Jetpack Compose, AndroidX Media3 ExoPlayer, and custom 32-bit Studio DSP.", 12.sp, 0.6f)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
