package com.glass.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

// Font for the Studio dark theme. To use a handwriting font like the sample, add a .ttf to app/src/main/res/font/
// (for example caveat.ttf) and change this to FontFamily(Font(R.font.caveat)).
val StudioFont: FontFamily = FontFamily.Default

/** Luxe Gold palette (deep black, ivory text, gold accents). */
object Lx {
    val label = Color(0xFFC9A96A)
    val muted = Color(0xFFB9A98A)
    val gold = Color(0xFFE8C480)
    val goldBright = Color(0xFFF7DFB0)
    val soft = Color(0xFFE9DCC4)
}

class Th(val name: String, val bg: List<Color>, val tint: List<Color>, val rim: Color, val text: Color,
         val accent: Color, val flat: Boolean = false, val neon: Boolean = false,
         val grad: List<Color> = listOf(accent, accent), val studio: Boolean = false, val luxe: Boolean = false)

object Tm {
    var idx by mutableIntStateOf(0)
    var accOverride by mutableStateOf<Color?>(null)
    var glassMul by mutableFloatStateOf(1f)
    var radiusMul by mutableFloatStateOf(1f)
    var glow by mutableIntStateOf(0)   // 0 auto, 1 on, 2 off
    var seek by mutableIntStateOf(0)   // 0 auto, 1 waveform, 2 bar
    var bgMode by mutableIntStateOf(0) // 0 theme, 1 solid colour, 2 gradient
    var specBg by mutableIntStateOf(1)    // spectrum bars behind the player controls: 1 on, 0 off
    var artGlow by mutableIntStateOf(1)   // glow made from the song artwork: 1 on, 0 off
    var glowSize by mutableFloatStateOf(1f) // how far the artwork glow reaches
    var bg1 by mutableStateOf(Color.Black)
    var bg2 by mutableStateOf(Color(0xFF1E1B4B))

    val themes = listOf(
        Th("Liquid glass", listOf(Color.Black), listOf(Color(0x8CFF7A1A), Color(0x4D8A2B10)), Color.White, Color.White, Color.White),
        Th("Transparent glass", listOf(Color.Black), listOf(Color(0x2EFFFFFF), Color(0x0FFFFFFF)), Color.White, Color.White, Color.White),
        Th("Custom wallpaper", listOf(Color.Black), listOf(Color(0x33FFFFFF), Color(0x14FFFFFF)), Color.White, Color.White, Color.White),
        Th("Dark smoke glass", listOf(Color(0xFF0B0B0D), Color(0xFF22232A)), listOf(Color(0x3D9AA0A6), Color(0x1F9AA0A6)), Color(0xFFD7DAE0), Color(0xFFF1F2F4), Color(0xFFCFD3D8)),
        Th("Minimal flat pastel", listOf(Color(0xFFF7F1EA)), listOf(Color(0xE6FFFFFF), Color(0xE6FFFFFF)), Color(0x22000000), Color(0xFF2B2B33), Color(0xFFE29A8E), true),
        Th("Aurora gradient", listOf(Color(0xFF031A2B), Color(0xFF0B6E5B), Color(0xFF5B2A86)), listOf(Color(0x2EFFFFFF), Color(0x0FFFFFFF)), Color.White, Color.White, Color(0xFF7CFFCB)),
        Th("Traditional kesariya", listOf(Color(0xFFFF9933), Color(0xFFD9480F)), listOf(Color(0x40FFF3E0), Color(0x1FFFF3E0)), Color(0xFFFFE0B2), Color(0xFFFFF8E1), Color(0xFF7B1E00)),
        Th("AMOLED + kesariya", listOf(Color.Black), listOf(Color(0x14FFFFFF), Color(0x08FFFFFF)), Color(0xFFFF9933), Color.White, Color(0xFFFF9933)),
        Th("Sunrise gradient", listOf(Color(0xFF1E1B4B), Color(0xFFD9467A), Color(0xFFFFB347)), listOf(Color(0x33FFFFFF), Color(0x14FFFFFF)), Color.White, Color.White, Color(0xFFFFE08A)),
        Th("Midnight blue & gold", listOf(Color(0xFF050A24), Color(0xFF0E1A4F)), listOf(Color(0x1FFFD700), Color(0x0AFFD700)), Color(0xFFD4AF37), Color(0xFFF5E6B3), Color(0xFFD4AF37)),
        Th("Neon night", listOf(Color(0xFF0B0B10)), listOf(Color(0x22FFFFFF), Color(0x0AFFFFFF)), Color(0xFFB06CFF), Color.White, Color(0xFFFF4FA3), neon = true,
            grad = listOf(Color(0xFFFF4FA3), Color(0xFFB06CFF), Color(0xFF29D7E6))),
        Th("Ocean deep", listOf(Color(0xFF021B2B), Color(0xFF053B5C)), listOf(Color(0x2638BDF8), Color(0x0F38BDF8)), Color(0xFF7DD3FC), Color(0xFFE6F6FF), Color(0xFF38BDF8),
            grad = listOf(Color(0xFF22D3EE), Color(0xFF3B82F6))),
        Th("Rose gold", listOf(Color(0xFF2A1518), Color(0xFF4A2530)), listOf(Color(0x2BF5C6AA), Color(0x10F5C6AA)), Color(0xFFF5C6AA), Color(0xFFFFF0EA), Color(0xFFE8B4A0),
            grad = listOf(Color(0xFFF5C6AA), Color(0xFFE59AA8))),
        Th("Emerald forest", listOf(Color(0xFF04180F), Color(0xFF0B3D2A)), listOf(Color(0x2634D399), Color(0x0F34D399)), Color(0xFF6EE7B7), Color(0xFFE8FFF4), Color(0xFF34D399),
            grad = listOf(Color(0xFF34D399), Color(0xFFA3E635))),
        Th("Synthwave sunset", listOf(Color(0xFF140A2B), Color(0xFF4B1D6E), Color(0xFFB5367A)), listOf(Color(0x2EFFFFFF), Color(0x10FFFFFF)), Color(0xFFFF9AD5), Color.White, Color(0xFFFF6EC7),
            grad = listOf(Color(0xFFFF6EC7), Color(0xFFFFB86B))),
        Th("Studio dark", listOf(Color.Black), listOf(Color(0xFF1C1C1E), Color(0xFF1C1C1E)), Color(0xFF48484A), Color.White, Color(0xFFF2F2F7),
            flat = true, studio = true),
        Th("Luxe Gold", listOf(Color(0xFF0A0908)), listOf(Color(0x0DFFF0D2), Color(0x0DFFF0D2)), Color(0x38E8C480), Color(0xFFF4ECDE), Color(0xFFE8C480),
            flat = true, luxe = true)
    )
    val studioIdx: Int get() = themes.indexOfFirst { it.studio }
    val luxeIdx: Int get() = themes.indexOfFirst { it.luxe }
    val cur: Th get() = themes[idx.coerceIn(0, themes.size - 1)]
    private fun lum(c: Color) = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
    /** Text colour: theme colour, or auto light/dark when the user picks a custom background */
    val text: Color get() {
        if (bgMode == 0) return cur.text
        val l = if (bgMode == 1) lum(bg1) else (lum(bg1) + lum(bg2)) / 2f
        return if (l > 0.6f) Color(0xFF1B1B22) else Color.White
    }
    val accent: Color get() = accOverride ?: cur.accent
    val grad: List<Color> get() = accOverride?.let { listOf(it, it) } ?: cur.grad
    val showGlow: Boolean get() = if (glow == 0) cur.neon else glow == 1
    val barSeek: Boolean get() = if (seek == 0) cur.neon else seek == 2
}
