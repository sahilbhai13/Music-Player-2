@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.glass.player

import android.Manifest
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.animateFloatAsState
import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import android.app.Activity
import android.content.ContentValues
import android.os.SystemClock
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.media3.exoplayer.SeekParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    var screen by mutableIntStateOf(0)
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
    var grid by mutableStateOf(true)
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
    var source by mutableStateOf("Library")
    val allTabs = listOf("folders", "albums", "playlists", "fav", "added", "most", "played")
    var tabOrder by mutableStateOf(allTabs)
    var tabHidden by mutableStateOf(setOf<String>())
    val visibleTabs: List<String> get() = listOf("all") + tabOrder.filter { it !in tabHidden }
    fun tabName(id: String): String = when (id) {
        "all" -> "All Songs"; "folders" -> "Folders"; "albums" -> "Albums"; "playlists" -> "Playlists"
        "fav" -> "Favourites"; "added" -> "Recently added"; "most" -> "Most played"; "played" -> "Recently played"
        else -> id
    }
    fun saveTabs() { prefs.edit().putString("tab_order", tabOrder.joinToString(",")).putString("tab_hidden", tabHidden.joinToString(",")).apply() }
    fun loadTabs() {
        val o = (prefs.getString("tab_order", "") ?: "").split(",").filter { it in allTabs }
        tabOrder = o + allTabs.filter { it !in o }
        tabHidden = (prefs.getString("tab_hidden", "") ?: "").split(",").filter { it in allTabs }.toSet()
    }
    fun moveTab(id: String, d: Int) {
        val l = tabOrder.toMutableList(); val i = l.indexOf(id); val j = i + d
        if (i < 0 || j < 0 || j >= l.size) return
        l.removeAt(i); l.add(j, id); tabOrder = l; saveTabs()
    }
    fun moveVisible(id: String, d: Int) {
        val vis = tabOrder.filter { it !in tabHidden }
        val vi = vis.indexOf(id); val vj = vi + d
        if (vi < 0 || vj < 0 || vj >= vis.size) return
        val l = tabOrder.toMutableList(); val a = l.indexOf(id); val b = l.indexOf(vis[vj])
        l[a] = vis[vj]; l[b] = id; tabOrder = l; saveTabs()
    }
    fun setTabHidden(id: String, h: Boolean) { tabHidden = if (h) tabHidden + id else tabHidden - id; saveTabs() }
    var settingsPage by mutableStateOf("")
    var pitch by mutableIntStateOf(0)
    var countedId = ""
    lateinit var prefs: SharedPreferences

    val cur: Song? get() = songs.firstOrNull { it.id.toString() == curId }

    private fun toItem(it: Song): MediaItem = MediaItem.Builder().setMediaId(it.id.toString()).setUri(it.uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(it.title).setArtist(it.artist).build()).build()

    fun play(list: List<Song>, i: Int, name: String = "Library") {
        val p = PlayerHolder.player
        source = name; abA = -1L; abB = -1L
        p.setMediaItems(list.map { toItem(it) }, i, 0L)
        p.prepare(); p.play()
    }

    fun saveQueue() {
        val p = PlayerHolder.player
        if (p.mediaItemCount == 0) return
        val ids = (0 until p.mediaItemCount).joinToString(",") { p.getMediaItemAt(it).mediaId }
        prefs.edit().putString("q_ids", ids).putString("q_cur", curId).putLong("q_pos", p.currentPosition).putString("q_src", source).apply()
    }

    fun restore() {
        val p = PlayerHolder.player
        if (p.mediaItemCount > 0) return
        val byId = songs.associateBy { it.id }
        val list = (prefs.getString("q_ids", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.mapNotNull { byId[it] }
        if (list.isEmpty()) return
        val cur = prefs.getString("q_cur", "") ?: ""
        val idx = list.indexOfFirst { it.id.toString() == cur }.coerceAtLeast(0)
        p.setMediaItems(list.map { toItem(it) }, idx, prefs.getLong("q_pos", 0L))
        p.prepare()
        curId = list[idx].id.toString()
        source = prefs.getString("q_src", "Library") ?: "Library"
    }

    fun markPlayed(idStr: String) {
        val id = idStr.toLongOrNull() ?: return
        counts = counts + (id to ((counts[id] ?: 0) + 1))
        recent = (listOf(id) + recent.filter { it != id }).take(50)
        prefs.edit().putString("pcnt", counts.entries.joinToString(",") { it.key.toString() + ":" + it.value })
            .putString("rec", recent.joinToString(",")).apply()
    }

    fun loadStats() {
        counts = (prefs.getString("pcnt", "") ?: "").split(",").mapNotNull { e ->
            val a = e.split(":")
            if (a.size == 2) a[0].toLongOrNull()?.let { id -> id to (a[1].toIntOrNull() ?: 0) } else null
        }.toMap()
        recent = (prefs.getString("rec", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
    }

    fun setSort(k: Int, a: Boolean) { sortKey = k; asc = a; prefs.edit().putInt("sk", k).putBoolean("asc", a).apply() }
    fun chooseGrid(g: Boolean) { grid = g; prefs.edit().putBoolean("grid", g).apply() }
    fun toggleFav(id: String, add: Boolean) {
        favs = if (add) favs + id else favs - id
        prefs.edit().putStringSet("favs", favs).apply()
    }
    fun setWall(c: Context, u: Uri) {
        try { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        prefs.edit().putString("wall", u.toString()).apply()
        wall = loadBmp(c, u)
        Tm.idx = 2; prefs.edit().putInt("theme", 2).apply()
    }
    fun clearWall() { prefs.edit().remove("wall").apply(); wall = null }
    fun saveLook() {
        prefs.edit().putInt("acc", Tm.accOverride?.toArgb() ?: 0).putFloat("gm", Tm.glassMul).putFloat("rm", Tm.radiusMul)
            .putInt("glow", Tm.glow).putInt("seek", Tm.seek)
            .putInt("bgm", Tm.bgMode).putInt("bg1", Tm.bg1.toArgb()).putInt("bg2", Tm.bg2.toArgb())
            .putInt("artglow", Tm.artGlow).putFloat("gsize", Tm.glowSize).putInt("specbg", Tm.specBg).apply()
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
        if (k.isNotEmpty() && !playlists.containsKey(k)) { playlists = playlists + (k to emptyList<Long>()); savePl() }
        return k
    }
    fun addPl(n: String, id: Long) {
        val l = playlists[n] ?: return
        if (!l.contains(id)) { playlists = playlists + (n to (l + id)); savePl() }
    }
    fun delPl(n: String) { playlists = playlists - n; savePl() }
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
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        PlayerHolder.init(applicationContext)
        val pr = getSharedPreferences("p", 0)
        S.prefs = pr
        S.autoOut = pr.getBoolean("autoout", true)
        S.output = detectOutput(this)
        Dsp.load(pr, if (S.autoOut) S.output else pr.getInt("profile", 0))
        S.sortKey = pr.getInt("sk", 3); S.asc = pr.getBoolean("asc", false); S.grid = pr.getBoolean("grid", true)
        S.favs = pr.getStringSet("favs", emptySet()) ?: emptySet()
        S.dim = pr.getFloat("dim", 0.45f); S.blur = pr.getFloat("blur", 10f)
        S.focus = pr.getBoolean("focus", true); S.hires = pr.getBoolean("hires", false)
        Tm.idx = pr.getInt("theme", Tm.luxeIdx)
        if (!pr.getBoolean("luxe1", false)) { Tm.idx = Tm.luxeIdx; pr.edit().putBoolean("luxe1", true).putInt("theme", Tm.luxeIdx).apply() }
        val acc = pr.getInt("acc", 0)
        Tm.accOverride = if (acc != 0) Color(acc) else null
        Tm.glassMul = pr.getFloat("gm", 1f); Tm.radiusMul = pr.getFloat("rm", 1f)
        Tm.glow = pr.getInt("glow", 0); Tm.seek = pr.getInt("seek", 0)
        Tm.bgMode = pr.getInt("bgm", 0)
        Tm.artGlow = pr.getInt("artglow", 1); Tm.glowSize = pr.getFloat("gsize", 1f); Tm.specBg = pr.getInt("specbg", 1)
        Tm.bg1 = Color(pr.getInt("bg1", 0xFF000000.toInt())); Tm.bg2 = Color(pr.getInt("bg2", 0xFF1E1B4B.toInt()))
        S.loadPl(); S.loadStats(); S.loadTabs(); Lyrics.init(this)
        PlayerHolder.crossfade.intValue = pr.getInt("cf", 0)
        pr.getString("wall", null)?.let { S.wall = loadBmp(this, Uri.parse(it)) }
        val p = PlayerHolder.player
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(b: Boolean) { S.playing = b; if (!b) S.saveQueue() }
            override fun onMediaItemTransition(m: MediaItem?, r: Int) {
                S.curId = m?.mediaId ?: ""; S.abA = -1L; S.abB = -1L; S.saveQueue()
                Fx.onTrack(applicationContext, S.songs.firstOrNull { it.id.toString() == S.curId })
            }
        })
        startService(Intent(this, PlayerService::class.java))
        setContent { App() }
    }
}

fun fmt(ms: Long) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
fun db(v: Float) = (if (v > 0.5f) "+" else "") + v.toInt()
fun pc(v: Float) = (v * 100).toInt().toString() + "%"

@Composable
fun MI(t: String, onClick: () -> Unit) = DropdownMenuItem(text = { Text(t, color = Color.White) }, onClick = onClick)

@Composable
fun IBtn(k: String, box: Dp, ico: Dp, tint: Color, onClick: () -> Unit) =
    Box(Modifier.size(box).clickable { onClick() }, Alignment.Center) { Ico(k, ico, tint) }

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
            S.pos = p.currentPosition; S.dur = p.duration.coerceAtLeast(0)
            S.qi = p.currentMediaItemIndex; S.qn = p.mediaItemCount
            PlayerHolder.tick(S.fadeMul)
            if (S.abA >= 0 && S.abB > S.abA && S.pos >= S.abB) p.seekTo(S.abA)
            if (S.sleepEnd && S.dur > 0 && S.dur - S.pos < 400 && p.isPlaying) { p.pause(); S.sleepEnd = false }
            if (p.isPlaying && S.curId != S.countedId && S.pos > 10_000) { S.countedId = S.curId; S.markPlayed(S.curId) }
            n++
            if (n % 5 == 0) {
                val o = detectOutput(ctx)
                if (o != S.output) { S.output = o; if (S.autoOut) Dsp.switchProfile(o) }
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
            if (fade > 0) { for (i in 20 downTo 0) { S.fadeMul = i / 20f; delay(1000) } }
            PlayerHolder.player.pause(); S.fadeMul = 1f; S.sleepMin = 0
        }
    }
    BackHandler(S.screen != 0) { if (S.screen == 4 && S.settingsPage.isNotEmpty()) S.settingsPage = "" else S.screen = 0 }

    val th = Tm.cur
    val bgBrush: Brush = when (Tm.bgMode) {
        1 -> SolidColor(Tm.bg1)
        2 -> Brush.linearGradient(listOf(Tm.bg1, Tm.bg2))
        else -> if (th.bg.size == 1) SolidColor(th.bg[0]) else Brush.linearGradient(th.bg)
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Color.White, onPrimary = Color.Black,
        surface = Color(0xFF121212), onSurface = Color.White, background = Color.Black, onBackground = Color.White)) {
        CompositionLocalProvider(LocalContentColor provides Tm.text) {
            Box(Modifier.fillMaxSize().background(bgBrush)) {
                if (Tm.idx == 2 && Tm.bgMode == 0) {
                    S.wall?.let {
                        Image(it, null, Modifier.fillMaxSize().then(if (S.blur > 0.5f) Modifier.blur(S.blur.dp) else Modifier), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(S.dim)))
                    }
                }
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(S.screen, transitionSpec = {
                            if (targetState == 0) (slideInVertically { -it / 4 } + fadeIn()) togetherWith (slideOutVertically { it / 2 } + fadeOut())
                            else if (initialState == 0) (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 4 } + fadeOut())
                            else fadeIn() togetherWith fadeOut()
                        }, label = "screen") { scr ->
                            when (scr) {
                                0 -> PlayerScreen()
                                1 -> Library()
                                2 -> EqScreen()
                                3 -> SearchScreen()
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

@Composable
fun LuxeNav() {
    val keys = listOf(1, 2, 5, 4)
    val sel = keys.indexOfFirst { k ->
        when (k) { 5 -> S.screen == 4 && S.settingsPage == "theme"; 4 -> S.screen == 4 && S.settingsPage != "theme"; else -> S.screen == k }
    }
    val dot by animateFloatAsState(if (sel < 0) 0f else sel.toFloat(), tween(280), label = "navdot")
    val dotA by animateFloatAsState(if (sel < 0) 0f else 1f, tween(200), label = "navdota")
    val gold = Tm.accent
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp).glass(26.dp, true).height(52.dp)) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            keys.forEachIndexed { i, k ->
                Box(Modifier.weight(1f).fillMaxHeight().bounce {
                    when (k) {
                        5 -> { S.settingsPage = "theme"; S.screen = 4 }
                        4 -> { if (sel == i) S.screen = 0 else { S.settingsPage = ""; S.screen = 4 } }
                        else -> S.screen = if (sel == i) 0 else k
                    }
                }, Alignment.Center) { NavIcon(k, sel == i) }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val cw = size.width / 4f
            val c = Offset((dot + 0.5f) * cw, size.height - 7.dp.toPx())
            drawCircle(gold.copy(0.35f * dotA), 6.dp.toPx(), c)
            drawCircle(gold.copy(dotA), 2.dp.toPx(), c)
        }
    }
}

@Composable
fun NavBar() {
    if (Tm.cur.luxe) { LuxeNav(); return }
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp).glass(30.dp, true).height(62.dp),
        Arrangement.SpaceEvenly, Alignment.CenterVertically) {
        listOf(1, 2, 3, 4).forEach { k ->
            val sel = S.screen == k
            Box(Modifier.weight(1f).fillMaxHeight().clickable { S.screen = if (sel) 0 else k }, Alignment.Center) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(if (sel) Tm.accent.copy(0.22f) else Color.Transparent)
                    .then(if (sel) Modifier.border(1.dp, Tm.accent.copy(0.7f), CircleShape) else Modifier), Alignment.Center) {
                    NavIcon(k, sel)
                }
            }
        }
    }
}

@Composable
fun Mini() {
    val s = S.cur ?: return
    val p = PlayerHolder.player
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).glass(24.dp, true).clickable { S.screen = 0 }.padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(s, 12.dp, Modifier.size(44.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                T(s.title, 14.sp, lines = 1)
                T(s.artist, 12.sp, 0.65f, lines = 1)
            }
            GBtn(if (S.playing) "pause" else "play", 42.dp, true) { if (S.playing) p.pause() else p.play() }
            Spacer(Modifier.width(8.dp))
            GBtn("next", 42.dp) { p.seekToNext() }
        }
        Spacer(Modifier.height(8.dp))
        val f = if (S.dur > 0) (S.pos.toFloat() / S.dur).coerceIn(0f, 1f) else 0f
        Box(Modifier.fillMaxWidth().height(3.dp).background(Tm.text.copy(0.2f))) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(Tm.accent))
        }
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
fun PanelDialog(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val t = Tm.cur
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(t.bg.first())
            .border(1.dp, t.rim.copy(0.5f), RoundedCornerShape(28.dp)).padding(16.dp), content = content)
    }
}

@Composable
fun NameField(name: String, hint: String, onChange: (String) -> Unit, mod: Modifier) {
    Box(mod.glass(18.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (name.isEmpty()) T(hint, 14.sp, 0.5f)
        BasicTextField(name, onChange, Modifier.fillMaxWidth(), textStyle = TextStyle(color = Tm.text, fontSize = 14.sp),
            cursorBrush = SolidColor(Tm.text), singleLine = true)
    }
}

@Composable
fun NameDialog(title: String, hint: String, onDone: (String) -> Unit, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    PanelDialog(onClose) {
        T(title, 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp))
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
        T("Queue", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp))
        key(tick) {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(p.mediaItemCount) { i ->
                    val md = p.getMediaItemAt(i).mediaMetadata
                    Row(Modifier.fillMaxWidth().clickable { p.seekTo(i, 0L) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        T((i + 1).toString(), 13.sp, 0.5f, Modifier.width(34.dp))
                        Column(Modifier.weight(1f)) {
                            Text(md.title?.toString() ?: "", color = if (i == p.currentMediaItemIndex) Tm.accent else Tm.text, fontSize = 15.sp, maxLines = 1)
                            T(md.artist?.toString() ?: "", 12.sp, 0.6f, lines = 1)
                        }
                        T("×", 24.sp, 0.7f, Modifier.clickable { p.removeMediaItem(i); S.saveQueue(); tick++ }.padding(horizontal = 10.dp))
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
        T("Add to playlist", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp))
        S.playlists.keys.forEach { n ->
            T(n, 16.sp, mod = Modifier.fillMaxWidth().clickable { S.addPl(n, s.id); onClose() }.padding(vertical = 12.dp))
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
fun SongMenu(open: Boolean, onDismiss: () -> Unit, s: Song?, onPlaylist: () -> Unit, onLyrics: () -> Unit, onTag: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    DropdownMenu(open, onDismiss) {
        MI("Add to playlist") { onDismiss(); if (s != null) onPlaylist() }
        MI("Lyrics") { onDismiss(); if (s != null) onLyrics() }
        MI("Edit song info") { onDismiss(); if (s != null) onTag() }
        MI("Share") {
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
        listOf(0 to "Sleep timer: off", 15 to "Sleep timer: 15 min", 30 to "Sleep timer: 30 min", 60 to "Sleep timer: 60 min").forEach { (m, n) ->
            MI(n) { S.sleepEnd = false; S.sleepMin = m; onDismiss() }
        }
        MI("Sleep timer: end of song") { S.sleepMin = 0; S.sleepEnd = true; onDismiss() }
        MI((if (S.sleepFade) "✓  " else "      ") + "Fade out before sleep") { S.sleepFade = !S.sleepFade; onDismiss() }
        MI("Delete from device") { onDismiss(); if (s != null) onDelete() }
    }
}

@Composable
fun ExtraRow(kind: String, sub: String) {
    val p = PlayerHolder.player
    var sm by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    if (info) AudioInfoDialog { info = false }
    val abText = if (S.abA < 0) "A–B repeat" else if (S.abB < 0) "A set " + fmt(S.abA) else "A–B " + fmt(S.abA) + "–" + fmt(S.abB)
    val onAb: () -> Unit = {
        if (S.abA < 0) S.abA = S.pos
        else if (S.abB < 0) { if (S.pos > S.abA + 500) S.abB = S.pos }
        else { S.abA = -1L; S.abB = -1L }
    }
    val speedBox: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            Pill("Speed " + S.speed + "x", S.speed != 1f, Modifier.fillMaxWidth(), true) { sm = true }
            DropdownMenu(sm, { sm = false }) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { x ->
                    MI((if (S.speed == x) "✓  " else "      ") + x + "x") { S.speed = x; p.setPlaybackSpeed(x); sm = false }
                }
            }
        }
    }
    if (Tm.cur.luxe) {
        // Luxe Gold: two glass buttons, and the audio format as a plain line of text (tap it for the full audio info)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            speedBox(Modifier.weight(1f))
            Pill(abText, S.abA >= 0, Modifier.weight(1f), true, onAb)
        }
        Box(Modifier.fillMaxWidth().clickable { info = true }.padding(vertical = 9.dp), Alignment.Center) {
            T((if (kind.isEmpty()) "—" else kind) + " · " + sub, 10.5.sp, 0.62f, lines = 1, col = Lx.soft, spacing = 1.4.sp)
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            speedBox(Modifier.weight(1f))
            Column(Modifier.weight(1f).glass(20.dp).clickable { info = true }.padding(vertical = 7.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T(if (kind.isEmpty()) "—" else kind, 13.sp, w = FontWeight.Medium, lines = 1)
                T(sub, 10.sp, 0.7f, lines = 1)
            }
            Pill(abText, S.abA >= 0, Modifier.weight(1f), true, onAb)
        }
    }
}

@Composable
fun LyricsDialog(s: Song, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var lines by remember { mutableStateOf<List<Lyrics.Line>?>(null) }
    var tries by remember { mutableIntStateOf(0) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            try { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            S.prefs.edit().putString("lrc_" + s.id, u.toString()).apply()
            tries++
        }
    }
    LaunchedEffect(s.id, tries) {
        lines = withContext(Dispatchers.IO) { Lyrics.read(ctx, s, S.prefs.getString("lrc_" + s.id, null)) } ?: emptyList()
    }
    PanelDialog(onClose) {
        T(s.title, 17.sp, w = FontWeight.Medium, lines = 1)
        T(s.artist, 13.sp, 0.6f, Modifier.padding(bottom = 8.dp), 1)
        val ls = lines
        if (ls == null) {
            T("Loading…", 14.sp, 0.6f)
        } else if (ls.isEmpty()) {
            T("No lyrics found. Lyrics stored inside an MP3 are read automatically. Otherwise choose this song's .lrc file, or pick your lyrics folder once in Settings → Lyrics.", 13.sp, 0.7f)
            Spacer(Modifier.height(10.dp))
            Pill("Choose .lrc file") { pick.launch(arrayOf("*/*")) }
        } else {
            val st = rememberLazyListState()
            val synced = ls.first().ms >= 0
            val idx = if (synced) ls.indexOfLast { it.ms <= S.pos }.coerceAtLeast(0) else -1
            LaunchedEffect(idx) { if (idx >= 0) st.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
            LazyColumn(Modifier.heightIn(max = 420.dp), state = st) {
                itemsIndexed(ls) { i, l ->
                    T(l.text, if (i == idx) 20.sp else 16.sp, if (i == idx || !synced) 1f else 0.5f,
                        Modifier.fillMaxWidth().clickable { if (synced) PlayerHolder.player.seekTo(l.ms) }.padding(vertical = 6.dp),
                        w = if (i == idx) FontWeight.Medium else null)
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
            put(MediaStore.Audio.Media.TITLE, t); put(MediaStore.Audio.Media.ARTIST, a); put(MediaStore.Audio.Media.ALBUM, al)
        }
        ctx.contentResolver.update(s.uri, v, null, null) > 0
    } catch (e: SecurityException) { false }
    val wl = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK && saveTags()) { S.songs = loadSongs(ctx); onClose() } else msg = "Could not save"
    }
    PanelDialog(onClose) {
        T("Edit song info", 18.sp, w = FontWeight.Medium, mod = Modifier.padding(bottom = 8.dp))
        NameField(t, "Title", { t = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NameField(a, "Artist", { a = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NameField(al, "Album", { al = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        T("Updates the song entry in your library. Other apps may still read the tags stored inside the file.", 12.sp, 0.55f)
        if (msg.isNotEmpty()) T(msg, 13.sp, 0.9f, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Pill("Save") {
            if (saveTags()) { S.songs = loadSongs(ctx); onClose() }
            else if (Build.VERSION.SDK_INT >= 30) {
                val pi = MediaStore.createWriteRequest(ctx.contentResolver, listOf(s.uri))
                wl.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            } else msg = "Not allowed on this Android version"
        }
    }
}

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
    var queue by remember { mutableStateOf(false) }
    var pl by remember { mutableStateOf(false) }
    var lyr by remember { mutableStateOf(false) }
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
    val studio = Tm.cur.studio
    val luxe = Tm.cur.luxe
    val byIdAll = remember(S.songs) { S.songs.associateBy { it.id.toString() } }
    val ni = p.nextMediaItemIndex
    val nextS = if (ni >= 0 && ni < S.qn) byIdAll[p.getMediaItemAt(ni).mediaId] else null
    val upNext = if (nextS == null) "End of queue" else nextS.title + (if (nextS.artist.isNotBlank()) " — " + nextS.artist else "")
    // Spectrum bars behind the controls (follow the real output, fade out when paused)
    val specOn = Tm.specBg == 1
    DisposableEffect(specOn) { if (specOn) Fx.specUse(true); onDispose { if (specOn) Fx.specUse(false) } }
    var stick by remember { mutableIntStateOf(0) }
    val slvl by animateFloatAsState(if (S.playing) 1f else 0f, tween(700), label = "spec")
    LaunchedEffect(specOn) { while (specOn) { delay(33); if (S.playing || slvl > 0.01f) stick++ } }
    val specCols = if (specOn) spectrumColors(rememberArtRim(s)) else null
    val peaks by produceState<FloatArray?>(null, s?.id) {
        value = if (s == null) null else Wave.peek(s.id)
        if (s != null && value == null) value = withContext(Dispatchers.IO) { Wave.load(ctx, s) }
    }
    // Live scrubbing: the sound follows the finger (fast seeks while dragging, exact seek on release)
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
    val toggleFav: () -> Unit = { s?.let { S.toggleFav(it.id.toString(), !fav) } }
    val delL = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val d = pendDel
        if (r.resultCode == Activity.RESULT_OK && d != null) {
            for (i in p.mediaItemCount - 1 downTo 0) if (p.getMediaItemAt(i).mediaId == d.id.toString()) p.removeMediaItem(i)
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
    if (tag && s != null) TagDialog(s) { tag = false }

    Column(Modifier.fillMaxSize().drawBehind { val tk = stick; if (specOn) drawSpectrum(Fx.spec, slvl, specCols, Tm.accent) }
        .statusBarsPadding().padding(horizontal = 10.dp)) {
        // Top bar
        Row(Modifier.fillMaxWidth().height(48.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            IBtn("chev", 44.dp, 28.dp, tc) { S.screen = 1 }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (luxe) T("PLAYING FROM", 10.sp, 1f, w = FontWeight.Medium, col = Lx.label, spacing = 2.5.sp) else T("PLAYING FROM", 10.sp, 0.6f)
                T(S.source, 14.sp, lines = 1, serif = luxe)
            }
            Box {
                IBtn(if (luxe) "dots" else "more", 44.dp, 26.dp, tc) { menu = true }
                SongMenu(menu, { menu = false }, s, { pl = true }, { lyr = true }, { tag = true }, onDelete)
            }
        }
        // Cover pager: swipe left/right with native fling physics; neighbours peek from the sides
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(vertical = 2.dp)) {
            val cs = minOf(maxWidth * (if (luxe) 0.70f else 0.76f), maxHeight)
            val pad = (maxWidth - cs) / 2
            val pager = rememberPagerState(initialPage = S.qi.coerceIn(0, maxOf(0, S.qn - 1))) { maxOf(1, S.qn) }
            val byId = remember(S.songs) { S.songs.associateBy { it.id.toString() } }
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
            Box(Modifier.fillMaxSize()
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
                                sc.launch { oy.animateTo(dir * 420f, tween(200)); S.screen = 1 }
                            } else sc.launch { oy.animateTo(0f, spring()) }
                        },
                        onDragCancel = { sc.launch { oy.animateTo(0f, spring()) } }
                    ) { _, d -> acc += d; sc.launch { oy.snapTo(acc) } }
                }) {
                // Glow in the colours of the song's own artwork; cross-fades while swiping between songs
                if (Tm.artGlow == 1 && S.qn > 0) {
                    val cp = pager.currentPage
                    for (gi in (cp - 1)..(cp + 1)) {
                        if (gi in 0 until S.qn) key(gi) {
                            ArtGlow(songAt(gi), cs) { (1f - abs(pager.currentPage + pager.currentPageOffsetFraction - gi)).coerceIn(0f, 1f) }
                        }
                    }
                }
                HorizontalPager(pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = pad),
                    pageSize = PageSize.Fixed(cs), pageSpacing = maxOf(12.dp, pad - 8.dp), verticalAlignment = Alignment.CenterVertically) { page ->
                    val sg = if (S.qn == 0) null else byId[p.getMediaItemAt(page.coerceIn(0, S.qn - 1)).mediaId]
                    Box(Modifier.size(cs)
                        .graphicsLayer {
                            val a = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                            val z = 1f - 0.2f * a
                            scaleX = z; scaleY = z; alpha = 1f - 0.7f * a
                        }
                        .pointerInput(Unit) { detectTapGestures { S.screen = 1 } }) {
                        if (Tm.showGlow) {
                            Box(Modifier.matchParentSize().padding(2.dp).blur(42.dp, BlurredEdgeTreatment.Unbounded)
                                .background(Brush.sweepGradient(Tm.grad + Tm.grad.first()), RoundedCornerShape(28.dp)))
                        }
                        val rimC = if (Tm.artGlow == 1 && !luxe) rememberArtRim(sg) else null
                        Cover(sg, if (luxe) 18.dp else 28.dp, Modifier.fillMaxSize(), Tm.showGlow, rimC)
                    }
                }
            }
        }
        val countText = (if (S.qn == 0) 0 else S.qi + 1).toString() + " / " + S.qn
        if (luxe) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(Lx.gold.copy(0.3f)))
                T(countText, 13.sp, col = Lx.gold, spacing = 2.sp, lines = 1)
                Box(Modifier.weight(1f).height(1.dp).background(Lx.gold.copy(0.3f)))
            }
        }
        // Title + favourite
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Crossfade(S.curId, Modifier.weight(1f), label = "title") { id ->
                val sg = S.songs.firstOrNull { it.id.toString() == id }
                Column {
                    T(sg?.title ?: "Open Library and pick a song", if (luxe) 23.sp else if (studio) 24.sp else 20.sp, lines = 1,
                        w = if (luxe) null else FontWeight.Medium, serif = luxe)
                    T(sg?.artist ?: "", if (luxe) 13.sp else 14.sp, if (luxe) 1f else 0.6f, lines = 1, col = if (luxe) Lx.muted else null)
                }
            }
            if (luxe) Box(Modifier.size(44.dp).bounce { toggleFav() }, Alignment.Center) { Ico("heart", 26.dp, Lx.gold, fav) }
            else GBtn("star", 44.dp, fav, fav) { toggleFav() }
        }
        // Song count, centred
        if (!luxe) Box(Modifier.fillMaxWidth().padding(top = 6.dp), Alignment.Center) {
            Box(Modifier.glass(16.dp).bounce { queue = true }.padding(horizontal = 16.dp, vertical = 4.dp)) {
                T(countText, 12.sp)
            }
        }
        // Seek
        Spacer(Modifier.height(4.dp))
        if (Tm.barSeek) SeekBar(frac, onSeek, Modifier.fillMaxWidth(), onDone)
        else Waveform(s?.id ?: 0L, frac, onSeek, Modifier.fillMaxWidth().height(if (luxe) 36.dp else if (studio) 64.dp else 48.dp).padding(vertical = 4.dp), peaks, onDone)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            T(fmt(shownPos), 12.sp, if (luxe) 1f else 0.7f, col = if (luxe) Lx.muted else null)
            T(fmt(S.dur), 12.sp, if (luxe) 1f else 0.7f, col = if (luxe) Lx.muted else null)
        }
        // Controls: repeat, previous, play, next, shuffle
        val repKind = listOf("repeat", "repeat", "repeat1")[S.rep]
        val onRep: () -> Unit = {
            S.rep = (S.rep + 1) % 3
            p.repeatMode = listOf(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL, Player.REPEAT_MODE_ONE)[S.rep]
        }
        if (luxe) {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IBtn(repKind, 36.dp, 22.dp, if (S.rep != 0) Lx.gold else Lx.muted) { onRep() }
                IBtn("prev", 40.dp, 28.dp, tc) { p.seekToPrevious() }
                Box(Modifier.size(66.dp).bounce { if (S.playing) p.pause() else p.play() }
                    .drawBehind {
                        val r = size.minDimension * 0.95f
                        drawCircle(Brush.radialGradient(listOf(Lx.gold.copy(0.5f), Color.Transparent), radius = r), radius = r)
                    }
                    .background(Lx.gold, CircleShape), Alignment.Center) {
                    Ico(if (S.playing) "pause" else "play", 30.dp, Color(0xFF1A1408))
                }
                IBtn("next", 40.dp, 28.dp, tc) { p.seekToNext() }
                IBtn("shuffle", 36.dp, 22.dp, if (S.shuffle) Lx.gold else Lx.muted) { S.shuffle = !S.shuffle; p.shuffleModeEnabled = S.shuffle }
            }
        } else if (studio) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                GBtn(repKind, 50.dp, S.rep != 0) { onRep() }
                GBtn("prev", 58.dp) { p.seekToPrevious() }
                Box(Modifier.size(80.dp).bounce { if (S.playing) p.pause() else p.play() }.glass(40.dp, true).border(3.dp, Color(0xFFCFCFD4), CircleShape), Alignment.Center) {
                    Ico(if (S.playing) "pause" else "play", 40.dp, tc)
                }
                GBtn("next", 58.dp) { p.seekToNext() }
                GBtn("shuffle", 50.dp, S.shuffle) { S.shuffle = !S.shuffle; p.shuffleModeEnabled = S.shuffle }
            }
        } else if (neon) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IBtn("shuffle", 48.dp, 28.dp, if (S.shuffle) Tm.accent else tc.copy(0.7f)) { S.shuffle = !S.shuffle; p.shuffleModeEnabled = S.shuffle }
                IBtn("prev", 52.dp, 34.dp, tc) { p.seekToPrevious() }
                RingPlay(S.playing) { if (S.playing) p.pause() else p.play() }
                IBtn("next", 52.dp, 34.dp, tc) { p.seekToNext() }
                IBtn(repKind, 48.dp, 28.dp, if (S.rep != 0) Tm.accent else tc.copy(0.7f)) { onRep() }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                GBtn(repKind, 46.dp, S.rep != 0) { onRep() }
                GBtn("prev", 52.dp) { p.seekToPrevious() }
                GBtn(if (S.playing) "pause" else "play", 70.dp, true) { if (S.playing) p.pause() else p.play() }
                GBtn("next", 52.dp) { p.seekToNext() }
                GBtn("shuffle", 46.dp, S.shuffle) { S.shuffle = !S.shuffle; p.shuffleModeEnabled = S.shuffle }
            }
        }
        // -10s | queue | +10s  (Luxe Gold: UP NEXT shows the next song)
        if (luxe) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp).glass(24.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(56.dp).fillMaxHeight().bounce { p.seekTo((p.currentPosition - 10000).coerceAtLeast(0)) },
                    Arrangement.Center, Alignment.CenterVertically) { Ico("rew", 20.dp, tc); T("10", 12.sp, 0.9f) }
                Box(Modifier.width(1.dp).height(24.dp).background(Lx.gold.copy(0.18f)))
                Column(Modifier.weight(1f).fillMaxHeight().bounce { queue = true }.padding(horizontal = 8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ico("queue", 12.dp, Lx.gold)
                        Spacer(Modifier.width(4.dp))
                        T("UP NEXT", 9.5.sp, col = Lx.gold, w = FontWeight.SemiBold, spacing = 1.5.sp, lines = 1)
                    }
                    T(upNext, 11.5.sp, lines = 1, mod = Modifier.padding(top = 3.dp))
                }
                Box(Modifier.width(1.dp).height(24.dp).background(Lx.gold.copy(0.18f)))
                Row(Modifier.width(56.dp).fillMaxHeight().bounce { p.seekTo(p.currentPosition + 10000) },
                    Arrangement.Center, Alignment.CenterVertically) { T("10", 12.sp, 0.9f); Ico("ff", 20.dp, tc) }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp).glass(24.dp).height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clickable { p.seekTo((p.currentPosition - 10000).coerceAtLeast(0)) }, Alignment.Center) { T("« 10s", 13.sp, 0.9f) }
                Box(Modifier.width(1.dp).height(22.dp).background(tc.copy(0.25f)))
                Box(Modifier.weight(1.2f).fillMaxHeight().clickable { queue = true }, Alignment.Center) {
                    Ico("queue", 24.dp, tc)
                }
                Box(Modifier.width(1.dp).height(22.dp).background(tc.copy(0.25f)))
                Box(Modifier.weight(1f).fillMaxHeight().clickable { p.seekTo(p.currentPosition + 10000) }, Alignment.Center) { T("10s »", 13.sp, 0.9f) }
            }
        }
        // Speed | file type | A-B repeat
        val af = p.audioFormat
        val br = if (af == null) 0 else if (af.averageBitrate > 0) af.averageBitrate else af.bitrate
        val ext = s?.file?.substringAfterLast('.', "")?.uppercase() ?: ""
        val kind = if (ext.isNotEmpty() && ext.length <= 5) ext else when (af?.sampleMimeType?.substringAfter('/')) {
            "mpeg" -> "MP3"; "mp4a-latm" -> "AAC"; "flac" -> "FLAC"; "vorbis" -> "OGG"; "opus" -> "OPUS"; "raw" -> "WAV"
            null -> ""; else -> af?.sampleMimeType?.substringAfter('/')?.uppercase() ?: ""
        }
        val sub = if (af == null) "—" else (af.sampleRate / 1000).toString() + "k · " + (if (br > 0) (br / 1000).toString() + "k" else "—")
        ExtraRow(kind, sub)
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun Library() {
    val ctx = LocalContext.current
    var tabId by remember { mutableStateOf("all") }
    var open by remember { mutableStateOf<List<Song>?>(null) }
    var openName by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var newPl by remember { mutableStateOf(false) }
    if (newPl) NameDialog("New playlist", "Playlist name", { S.newPl(it) }) { newPl = false }
    val sorted = remember(S.songs, S.sortKey, S.asc) { sortSongs(S.songs, S.sortKey, S.asc) }
    val tabs = S.visibleTabs
    val cur = if (tabId in tabs) tabId else "all"
    val ti = tabs.indexOf(cur)

    fun songsOf(id: String): List<Song>? = when (id) {
        "all" -> sorted
        "fav" -> S.songs.filter { S.favs.contains(it.id.toString()) }
        "added" -> S.songs.sortedByDescending { it.added }.take(100)
        "most" -> S.songs.filter { (S.counts[it.id] ?: 0) > 0 }.sortedByDescending { S.counts[it.id] ?: 0 }.take(100)
        "played" -> S.recent.mapNotNull { rid -> S.songs.firstOrNull { it.id == rid } }
        else -> null
    }

    fun build(id: String): List<Item> {
        val o = open
        if (o != null) return o.mapIndexed { i, s -> Item(s, s.title, s.artist, true) { S.play(o, i, openName) } }
        val l = songsOf(id)
        if (l != null) return l.mapIndexed { i, s -> Item(s, s.title, s.artist, true) { S.play(l, i, S.tabName(id)) } }
        val groups: List<Pair<String, List<Song>>> = when (id) {
            "folders" -> sorted.groupBy { it.folder }.toList().sortedBy { it.first.lowercase() }
            "albums" -> sorted.groupBy { it.album }.toList().sortedBy { it.first.lowercase() }
            else -> S.playlists.keys.map { n -> n to S.plSongs(n) }
        }
        return groups.map { (n, l2) -> Item(l2.firstOrNull(), n, l2.size.toString() + " songs") { open = l2; openName = n } }
    }

    val count = remember(cur, open, sorted, S.favs, S.counts, S.recent, S.playlists, S.songs) { build(cur).size }
    val srcName = if (open != null) openName else S.tabName(cur)
    fun curList(): List<Song> = open ?: songsOf(cur) ?: sorted

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 10.dp)
        .pinch { z -> if (z < 0.85f) S.chooseGrid(false) else if (z > 1.18f) S.chooseGrid(true) }) {
        // Header: title, count and quick actions
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("Library", 30.sp, w = FontWeight.Medium)
                T(if (open != null) openName else count.toString() + (if (cur == "folders" || cur == "albums" || cur == "playlists") " items" else " songs"), 14.sp, 0.6f, lines = 1)
            }
            Box(Modifier.size(46.dp).bounce { S.screen = 3 }.glass(23.dp), Alignment.Center) { NavIcon(3, false) }
            Spacer(Modifier.width(8.dp))
            GBtn("shuffle", 46.dp) {
                val l = curList()
                if (l.isNotEmpty()) { PlayerHolder.player.shuffleModeEnabled = true; S.shuffle = true; S.play(l, 0, srcName) }
            }
            Spacer(Modifier.width(8.dp))
            GBtn("play", 46.dp) { val l = curList(); if (l.isNotEmpty()) S.play(l, 0, srcName) }
            Spacer(Modifier.width(8.dp))
            Box {
                GBtn("more", 46.dp) { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    sortNames.forEachIndexed { i, n ->
                        MI((if (S.sortKey == i) "✓  " else "      ") + n) { S.setSort(i, S.asc); menu = false }
                    }
                    HorizontalDivider()
                    MI((if (S.asc) "✓  " else "      ") + "Ascending") { S.setSort(S.sortKey, true); menu = false }
                    MI((if (!S.asc) "✓  " else "      ") + "Descending") { S.setSort(S.sortKey, false); menu = false }
                    HorizontalDivider()
                    MI(if (S.grid) "List view" else "Grid view") { S.chooseGrid(!S.grid); menu = false }
                    MI("Rescan library") { S.songs = loadSongs(ctx); menu = false }
                }
            }
        }
        // Tab chips: tap to switch, long-press a chip and drag to change its order
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEach { id ->
                key(id) {
                    var dx by remember { mutableFloatStateOf(0f) }
                    var lifted by remember { mutableStateOf(false) }
                    val sel = cur == id
                    val a by animateFloatAsState(if (sel) 1f else 0f, tween(220), label = "chip")
                    val shape = RoundedCornerShape(22.dp * Tm.radiusMul)
                    Box(Modifier
                        .graphicsLayer { val z = if (lifted) 1.1f else 1f; scaleX = z; scaleY = z; alpha = if (lifted) 0.75f else 1f }
                        .glass(22.dp)
                        .background(Tm.accent.copy(0.25f * a)).border(1.5.dp, Tm.accent.copy(a), shape)
                        .clickable { tabId = id; open = null }
                        .then(if (id != "all") Modifier.pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { lifted = true; dx = 0f },
                                onDragEnd = { lifted = false },
                                onDragCancel = { lifted = false }
                            ) { change, d ->
                                change.consume()
                                dx += d.x
                                if (dx > 160f) { S.moveVisible(id, 1); dx = 0f } else if (dx < -160f) { S.moveVisible(id, -1); dx = 0f }
                            }
                        } else Modifier)
                        .padding(horizontal = 18.dp, vertical = 10.dp), Alignment.Center) {
                        T(S.tabName(id), 15.sp, if (sel) 1f else 0.7f, lines = 1, w = if (sel) FontWeight.Medium else null)
                    }
                }
            }
        }
        if (open != null || cur == "playlists") {
            Row(Modifier.fillMaxWidth().height(36.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                T(if (open != null) "‹  Back" else "", 14.sp, 0.8f, Modifier.clickable { open = null }.padding(horizontal = 6.dp))
                if (cur == "playlists" && open == null) T("+ New playlist", 14.sp, 0.9f, Modifier.clickable { newPl = true }.padding(horizontal = 8.dp))
                if (cur == "playlists" && open != null && S.playlists.containsKey(openName))
                    T("Delete playlist", 14.sp, 0.9f, Modifier.clickable { S.delPl(openName); open = null }.padding(horizontal = 8.dp))
            }
        } else Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth().swipeTabs(cur,
            { if (ti < tabs.size - 1) { tabId = tabs[ti + 1]; open = null } },
            { if (ti > 0) { tabId = tabs[ti - 1]; open = null } })) {
            AnimatedContent(cur, transitionSpec = {
                if (tabs.indexOf(targetState) > tabs.indexOf(initialState)) (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                else (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
            }, label = "libtab") { t -> ItemsView(build(t), S.grid) }
        }
    }
}

@Composable
fun SearchScreen() {
    var q by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 10.dp)) {
        NameField(q, "Search songs, artists or albums", { q = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        val res = remember(q, S.songs) {
            if (q.isBlank()) emptyList() else S.songs.filter { it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
        }
        ItemsView(res.mapIndexed { i, s -> Item(s, s.title, s.artist, true) { S.play(res, i, "Search") } }, false)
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
                Dsp.switchProfile(i); S.prefs.edit().putInt("profile", i).apply()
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
    Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SliderRow("Preamp", "%+.1f".format(Dsp.preamp.floatValue) + " dB", Dsp.preamp.floatValue, -24f, 24f) { Dsp.preamp.floatValue = it; Dsp.changed() }
        SliderRow("Bass", db(Dsp.bass.floatValue) + " dB", Dsp.bass.floatValue, -12f, 12f) { Dsp.bass.floatValue = it; Dsp.changed() }
        SliderRow("Treble", db(Dsp.treble.floatValue) + " dB", Dsp.treble.floatValue, -12f, 12f) { Dsp.treble.floatValue = it; Dsp.changed() }
        Pill("Reset equalizer", false, Modifier.fillMaxWidth(), true) { Fx.resetEq(); Dsp.preamp.floatValue = 0f; Dsp.bass.floatValue = 0f; Dsp.treble.floatValue = 0f; Dsp.changed() }
    }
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
    Tile("Virtual bass", Dsp.onVBass, { Dsp.onVBass = it; Dsp.changed() }) {
        SliderRow("Level", pc(Dsp.vbass.floatValue), Dsp.vbass.floatValue, 0f, 1f) { Dsp.vbass.floatValue = it; Dsp.changed() }
        SliderRow("Cutoff", Dsp.vcut.floatValue.toInt().toString() + " Hz", Dsp.vcut.floatValue, 60f, 150f) { Dsp.vcut.floatValue = it; Dsp.changed() }
        T("Adds bass you can hear on small speakers and earbuds. A lower cutoff sounds deeper.", 12.sp, 0.55f)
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
    Tile("Volume leveler", Dsp.onLevel, { Dsp.onLevel = it; Dsp.changed() }) {
        SliderRow("Strength", pc(Dsp.leveler.floatValue), Dsp.leveler.floatValue, 0f, 1f) { Dsp.leveler.floatValue = it; Dsp.changed() }
        T("Evens out loud and quiet songs", 12.sp, 0.55f)
    }
    Tile("Hi-res", null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("Hi-res float output", 15.sp)
                T("Keeps 24/32-bit files at full quality. Restart the app to apply.", 12.sp, 0.55f)
            }
            Toggle(S.hires) { S.hires = it; S.prefs.edit().putBoolean("hires", it).apply() }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("Dither", 15.sp)
                T("Smoother quiet passages on 16-bit output", 12.sp, 0.55f)
            }
            Toggle(Dsp.dither) { Dsp.dither = it; Dsp.changed() }
        }
        val af = PlayerHolder.player.audioFormat
        Spacer(Modifier.height(10.dp))
        T("Now playing: " + (if (af == null) "—" else "%.1f kHz".format(af.sampleRate / 1000.0)), 12.sp, 0.7f)
    }
    SectionLabel("LEVEL AND DYNAMICS")
    DynamicsTiles()
    SectionLabel("PLAYBACK")
    ReplayGainTile()
    PerSongTile()
    TempoPitchTile()
}

@Composable
fun EqTab2() {
    val names = listOf("Damp", "Filter", "Fade", "PreDly", "PD Mix", "Size", "Mix")
    SectionLabel("REVERB")
    Row(Modifier.fillMaxWidth().glass(24.dp).padding(horizontal = 12.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
        names.forEachIndexed { i, n -> Bar(Dsp.rv[i], 0f, 1f, n, "%.2f".format(Dsp.rv[i]), 170.dp) { Dsp.rv[i] = it; Dsp.changed() } }
    }
    Spacer(Modifier.height(14.dp))
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Reverb " + (if (Dsp.rvOn) "ON" else "OFF"), Dsp.rvOn) { Dsp.rvOn = !Dsp.rvOn; Dsp.changed() }
        Box(Modifier.weight(1f)) {
            Pill(Dsp.rvPreset, false, Modifier.fillMaxWidth()) { menu = true }
            DropdownMenu(menu, { menu = false }) {
                Dsp.rvPresets.keys.forEach { n -> MI((if (Dsp.rvPreset == n) "✓  " else "      ") + n) { Dsp.rvPick(n); menu = false } }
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
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 10.dp)) {
        ScreenTitle("Equalizer", listOf("Graphic and parametric EQ with live spectrum", "3D, limiter, compressor, ReplayGain and more", "Reverb")[tab])
        Row(Modifier.fillMaxWidth().glass(30.dp).padding(4.dp)) {
            listOf("Equalizer", "Sound", "Reverb").forEachIndexed { i, n ->
                val sel = tab == i
                val a by animateFloatAsState(if (sel) 1f else 0f, tween(220), label = "eqt")
                val shape = RoundedCornerShape(26.dp)
                Box(Modifier.weight(1f).clip(shape).background(Tm.accent.copy(0.2f * a)).border(1.dp, Tm.accent.copy(0.8f * a), shape)
                    .clickable { tab = i }.padding(vertical = 12.dp), Alignment.Center) { T(n, 15.sp, if (sel) 1f else 0.7f, w = if (sel) FontWeight.Medium else null) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.weight(1f).fillMaxWidth().swipeTabs(tab, { if (tab < 2) tab += 1 }, { if (tab > 0) tab -= 1 })) {
            AnimatedContent(tab, transitionSpec = {
                if (targetState > initialState) (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                else (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
            }, label = "eqtab") { t ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    when (t) { 0 -> EqTab0(); 1 -> EqTab1(); else -> EqTab2() }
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
        listOf(0xFF000000, 0xFFFFFFFF, 0xFF0B0B10, 0xFF1E1B4B, 0xFF0B3D2A, 0xFF4A0072, 0xFFB5367A, 0xFFFF7A1A, 0xFFFFD166, 0xFF34D399, 0xFF38BDF8, 0xFFF7F1EA).forEach { v ->
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(v))
                .border(if (c == Color(v)) 3.dp else 1.dp, Tm.text, CircleShape).clickable { onChange(Color(v)) })
        }
    }
    SliderRow("Hue", hsv[0].toInt().toString() + "°", hsv[0], 0f, 360f) { onChange(Color.hsv(it, maxOf(hsv[1], 0.5f), maxOf(hsv[2], 0.35f))) }
    SliderRow("Saturation", (hsv[1] * 100).toInt().toString() + "%", hsv[1], 0f, 1f) { onChange(Color.hsv(hsv[0], it, hsv[2])) }
    SliderRow("Brightness", (hsv[2] * 100).toInt().toString() + "%", hsv[2], 0f, 1f) { onChange(Color.hsv(hsv[0], hsv[1], it)) }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    val ver = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (_: Exception) { "" } }
    var hue by remember { mutableFloatStateOf(300f) }
    var msg by remember { mutableStateOf("") }
    var lrcMsg by remember { mutableStateOf(Lyrics.count().toString() + " lyrics files indexed") }
    var sortMenu by remember { mutableStateOf(false) }
    val wallL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { S.setWall(ctx, it) } }
    val treeL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) sc.launch {
            lrcMsg = "Scanning…"
            val n = withContext(Dispatchers.IO) { Lyrics.scan(ctx, u) }
            lrcMsg = n.toString() + " lyrics files found"
        }
    }
    val expL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) {
            msg = try {
                ctx.contentResolver.openOutputStream(u)?.use { o -> o.write(Backup.export(S.prefs).toByteArray()) }
                "Backup saved"
            } catch (_: Exception) { "Backup failed" }
        }
    }
    val impL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            val t = try { ctx.contentResolver.openInputStream(u)?.bufferedReader()?.use { r -> r.readText() } } catch (_: Exception) { null }
            if (t != null && Backup.import(S.prefs, t)) (ctx as? Activity)?.recreate() else msg = "Could not read this backup file"
        }
    }
    val pages = listOf(
        Triple("theme", "Theme", "Themes, background, accent, corners, glow"),
        Triple("wallpaper", "Wallpaper", "Photo, blur, dim, card transparency"),
        Triple("player", "Player", "Seek style, sleep fade-out"),
        Triple("library", "Library", "Tabs, order, default view and sort"),
        Triple("audio", "Audio", "Crossfade, Replay Gain, output EQ, focus"),
        Triple("lyrics", "Lyrics", "Synced lyrics from .lrc files or the song itself"),
        Triple("earbuds", "Earbuds", "Bluetooth codec info"),
        Triple("backup", "Backup & restore", "Save or load all your settings"),
        Triple("about", "About", "Version and licences")
    )
    AnimatedContent(S.settingsPage, transitionSpec = {
        if (targetState.isNotEmpty()) (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
        else (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
    }, label = "setpage") { pg ->
        if (pg.isEmpty()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 14.dp).verticalScroll(rememberScrollState())) {
                T("Settings", 28.sp, w = FontWeight.Medium, mod = Modifier.padding(vertical = 10.dp))
                pages.forEach { (id, title, sub) ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).bounce { S.settingsPage = id }.glass(24.dp).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T(title, 17.sp, w = FontWeight.Medium)
                            T(sub, 12.sp, 0.55f, lines = 1)
                        }
                        Box(Modifier.graphicsLayer { rotationZ = -90f }) { Ico("chev", 24.dp, Tm.text) }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 14.dp)) {
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.graphicsLayer { rotationZ = 90f }) { IBtn("chev", 44.dp, 28.dp, Tm.text) { S.settingsPage = "" } }
                    T(pages.first { it.first == pg }.second, 22.sp, w = FontWeight.Medium)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (pg) {

                "theme" -> {
            T("Background", 14.sp, 0.9f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("Theme", "Solid", "Gradient").forEachIndexed { i, n -> Pill(n, Tm.bgMode == i, Modifier.weight(1f), true) { Tm.bgMode = i; S.saveLook() } }
            }
            if (Tm.bgMode != 0) ColorPick(if (Tm.bgMode == 2) "Gradient colour 1" else "Background colour", Tm.bg1) { Tm.bg1 = it; S.saveLook() }
            if (Tm.bgMode == 2) ColorPick("Gradient colour 2", Tm.bg2) { Tm.bg2 = it; S.saveLook() }
            Tm.themes.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { th ->
                        val i = Tm.themes.indexOf(th)
                        val shape = RoundedCornerShape(18.dp)
                        val bg: Brush = if (th.bg.size == 1) SolidColor(th.bg[0]) else Brush.linearGradient(th.bg)
                        Box(Modifier.weight(1f).height(76.dp).clip(shape).background(bg)
                            .border(if (Tm.idx == i) 2.dp else 1.dp, if (Tm.idx == i) th.accent else th.rim.copy(0.4f), shape)
                            .clickable { Tm.idx = i; S.prefs.edit().putInt("theme", i).apply() }) {
                            Box(Modifier.align(Alignment.Center).fillMaxWidth(0.8f).height(26.dp).clip(RoundedCornerShape(13.dp))
                                .background(Brush.verticalGradient(th.tint)).border(1.dp, th.rim.copy(0.6f), RoundedCornerShape(13.dp)))
                            Text(th.name, color = th.text, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp), maxLines = 1)
                            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).clip(CircleShape).background(th.accent))
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            T("Accent colour", 14.sp, 0.9f)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("Auto", Tm.accOverride == null, compact = true) { Tm.accOverride = null; S.saveLook() }
                listOf(0xFFFF4FA3, 0xFFFF7A1A, 0xFFFFD700, 0xFF34D399, 0xFF38BDF8, 0xFFB06CFF, 0xFFE8B4A0, 0xFFFFFFFF).forEach { c ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                        .border(if (Tm.accOverride == Color(c)) 3.dp else 1.dp, Color.White, CircleShape)
                        .clickable { Tm.accOverride = Color(c); S.saveLook() })
                }
            }
            HSlider(hue, 0f, 360f) { hue = it; Tm.accOverride = Color.hsv(it, 0.65f, 1f); S.saveLook() }
            val rt = ((Tm.radiusMul - 0.4f) / 1.2f).coerceIn(0f, 1f)
            SliderRow("Corner roundness", (rt * 100).toInt().toString() + "%", rt, 0f, 1f) { Tm.radiusMul = 0.4f + 1.2f * it; S.saveLook() }
            T("Cover glow", 14.sp, 0.9f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("Auto", "On", "Off").forEachIndexed { i, n -> Pill(n, Tm.glow == i, Modifier.weight(1f), true) { Tm.glow = i; S.saveLook() } }
            }
            T("Song-art glow", 14.sp, 0.9f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("On", "Off").forEachIndexed { i, n -> Pill(n, (Tm.artGlow == 1) == (i == 0), Modifier.weight(1f), true) { Tm.artGlow = if (i == 0) 1 else 0; S.saveLook() } }
            }
            if (Tm.artGlow == 1) SliderRow("Glow range", (Tm.glowSize * 100f).toInt().toString() + "%", Tm.glowSize, 0.5f, 1.6f) { Tm.glowSize = it; S.saveLook() }
            T("Spectrum bars behind the player", 14.sp, 0.9f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("On", "Off").forEachIndexed { i, n -> Pill(n, (Tm.specBg == 1) == (i == 0), Modifier.weight(1f), true) { Tm.specBg = if (i == 0) 1 else 0; S.saveLook() } }
            }
            Pill("Reset customization", false, Modifier.fillMaxWidth()) {
                Tm.accOverride = null; Tm.glassMul = 1f; Tm.radiusMul = 1f; Tm.glow = 0; Tm.seek = 0; Tm.bgMode = 0; Tm.artGlow = 1; Tm.glowSize = 1f; Tm.specBg = 1; S.saveLook()
            }
        }

                "wallpaper" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Choose photo") { wallL.launch(arrayOf("image/*")) }
                Pill("Remove") { S.clearWall() }
            }
            T("Used by the Custom wallpaper theme", 12.sp, 0.55f)
            val bl = (S.blur / 30f).coerceIn(0f, 1f)
            SliderRow("Blur", if (bl < 0.02f) "0% (clear)" else (bl * 100).toInt().toString() + "%", bl, 0f, 1f) { S.blur = it * 30f; S.prefs.edit().putFloat("blur", S.blur).apply() }
            SliderRow("Dim", (S.dim * 100).toInt().toString() + "%", S.dim, 0f, 1f) { S.dim = it; S.prefs.edit().putFloat("dim", it).apply() }
            val gt = (Tm.glassMul / 2f).coerceIn(0f, 1f)
            SliderRow("Card transparency", (gt * 100).toInt().toString() + "%", gt, 0f, 1f) { Tm.glassMul = it * 2f; S.saveLook() }
            T("0% makes cards fully clear. 50% is the normal look.", 12.sp, 0.55f)
        }

                "player" -> {
            T("Seek style", 14.sp, 0.9f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("Auto", "Waveform", "Bar").forEachIndexed { i, n -> Pill(n, Tm.seek == i, Modifier.weight(1f), true) { Tm.seek = i; S.saveLook() } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T("Fade out before sleep", 15.sp); T("Volume drops slowly when the sleep timer ends", 12.sp, 0.55f) }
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
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        sortNames.forEachIndexed { i, n -> MI((if (S.sortKey == i) "✓  " else "      ") + n) { S.setSort(i, S.asc); sortMenu = false } }
                    }
                }
                Pill(if (S.asc) "Ascending" else "Descending", false, Modifier.weight(1f), true) { S.setSort(S.sortKey, !S.asc) }
            }
            Pill("Rescan library", false, Modifier.fillMaxWidth()) { S.songs = loadSongs(ctx) }
        }

                "audio" -> {
            SliderRow("Crossfade", PlayerHolder.crossfade.intValue.toString() + " sec", PlayerHolder.crossfade.intValue.toFloat(), 0f, 12f) {
                PlayerHolder.crossfade.intValue = it.toInt(); S.prefs.edit().putInt("cf", it.toInt()).apply()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T("Original sound", 15.sp); T("Turns off all effects for the unprocessed signal", 12.sp, 0.55f) }
                Toggle(Dsp.orig) { Dsp.orig = it; Dsp.changed() }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T("Auto output EQ", 15.sp); T("Switch EQ profile for speaker, wired and Bluetooth", 12.sp, 0.55f) }
                Toggle(S.autoOut) { S.autoOut = it; S.prefs.edit().putBoolean("autoout", it).apply(); if (it) Dsp.switchProfile(S.output) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T("Audio focus", 15.sp); T("Pause or duck for calls and notifications", 12.sp, 0.55f) }
                Toggle(S.focus) { S.focus = it; PlayerHolder.setFocus(it); S.prefs.edit().putBoolean("focus", it).apply() }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T("Hi-res float output", 15.sp); T("Keeps 24/32-bit files at full quality. Restart the app to apply.", 12.sp, 0.55f) }
                Toggle(S.hires) { S.hires = it; S.prefs.edit().putBoolean("hires", it).apply() }
            }
        }

                "lyrics" -> {
            T("Pick the folder that holds your .lrc files once. Lyrics are matched by file name and shown from the ⋮ menu on the player.", 13.sp, 0.7f)
            Pill("Choose lyrics folder", false, Modifier.fillMaxWidth()) { treeL.launch(null) }
            T(lrcMsg, 12.sp, 0.6f)
        }

                "earbuds" -> {
            T("Bluetooth codecs such as LDAC or LHDC are chosen by Android, not by apps. Pick one in Developer options under 'Bluetooth audio codec'. It works only if your phone and earbuds both support it.", 13.sp, 0.7f)
            Pill("Open Developer options", false, Modifier.fillMaxWidth()) {
                try { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } catch (_: Exception) {}
            }
        }

                "backup" -> {
            T("Saves themes, equalizer, playlists, favourites and play counts in one file. Playlists and favourites match songs by this phone's library, so restore on the same phone.", 12.sp, 0.6f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Pill("Export", false, Modifier.weight(1f)) { expL.launch("SahilStudioPlayer-backup.json") }
                Pill("Import", false, Modifier.weight(1f)) { impL.launch(arrayOf("*/*")) }
            }
            if (msg.isNotEmpty()) T(msg, 13.sp, 0.8f)
        }

                "about" -> {
            T("Sahil Studio Player", 15.sp)
            T("Version " + ver, 13.sp, 0.7f)
            T("Built with Jetpack Compose and AndroidX Media3 (Apache License 2.0).", 12.sp, 0.6f)
        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
