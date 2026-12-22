package app.notchess.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** "Night arcade" palette. */
object Arcade {
    val Background = Color(0xFF0E0F12)
    val Surface = Color(0xFF17191F)
    val Surface2 = Color(0xFF20232B)
    val Line = Color(0xFF2B2F39)
    val PathIdle = Color(0xFF252832)
    val LockedShadow = Color(0xFF14161B)

    val Text = Color(0xFFF3F1EC)
    val TextSoft = Color(0xFFC9CCD4)
    val Muted = Color(0xFFA4A9B6)
    val Inactive = Color(0xFF8F95A3)
    val Faint = Color(0xFF6E7482)
    val Ink = Color(0xFF121317)

    val Cobalt = Color(0xFF3B55E6)
    val CobaltShadow = Color(0xFF2236A8)
    val CobaltLight = Color(0xFF8EA0FF)
    val CobaltTint = Color(0xFFE3E8FF)
    val CobaltDeep = Color(0xFF1E2A66)

    val Coral = Color(0xFFFF6A4D)
    val CoralShadow = Color(0xFFB8381F)
    val CoralLight = Color(0xFFFF8A6E)
    val OnCoral = Color(0xFF1B0B06)
    val CoralNight = Color(0xFF1A1411)

    val BoardLight = Color(0xFFDEE3EF)
    val BoardDark = Color(0xFF5B6FBF)
    val LastMove = Color(0xFFFFD84A)

    val Green = Color(0xFF2FBF63)
    val GreenLight = Color(0xFF6FDB8F)
    val Blue = Color(0xFF4C8DFF)
    val Yellow = Color(0xFFF2C230)
    val OnYellow = Color(0xFF1B1400)
    val Orange = Color(0xFFFF8A3D)

    /** What the opponent threatens, in the coach's words. */
    val Threat = Color(0xFFFF9F66)
    val Red = Color(0xFFFF4D5E)
    val RedLight = Color(0xFFFF7A85)
    val Cyan = Color(0xFF19B5D8)
}

/**
 * The journey's page: [LIGHT], a bright page; [DARK], a night page lit by the colour of
 * each world. The worlds keep their colours in both.
 */
data class JourneyPalette(
    val isLight: Boolean,
    val page: Color,
    /** Cards on the page. */
    val surface: Color,
    /** Cards on a world's sky. */
    val raised: Color,
    /** The stage's sheet, and the area set in it. */
    val sheet: Color,
    val well: Color,
    val locked: Color,
    val lockedShadow: Color,
    val lockedInk: Color,
    val path: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val green: Color,
    val accent: Color,
    val scrim: Color,
) {
    /** What stands out of a [raised] card: the day's tasks still to do. */
    val todo: Color get() = if (isLight) surface else lerp(raised, Color.White, 0.1f)

    /** A soft fill of [world]'s colour. */
    fun tint(world: WorldColors): Color = if (isLight) world.tint else lerp(surface, world.face, 0.3f)

    /** The raised edge of a [tint] fill. */
    fun tintShadow(world: WorldColors): Color = if (isLight) lerp(world.tint, world.face, 0.35f) else lerp(page, world.face, 0.12f)

    /** [world]'s colour for text on the page. */
    fun deep(world: WorldColors): Color = if (isLight) world.deep else lerp(world.face, Color.White, 0.45f)

    companion object {
        val LIGHT = JourneyPalette(
            isLight = true,
            page = Color(0xFFFAFAFC),
            surface = Color(0xFFF0F2F7),
            raised = Color(0xFFFFFFFF),
            sheet = Color(0xFFFFFFFF),
            well = Color(0xFFF0F2F7),
            locked = Color(0xFFE5E8EE),
            lockedShadow = Color(0xFFCAD0DA),
            lockedInk = Color(0xFFA1A8B6),
            path = Color(0xFFDDE1E9),
            ink = Color(0xFF1B1D24),
            inkSoft = Color(0xFF454A57),
            muted = Color(0xFF6B7182),
            green = Color(0xFF178A47),
            accent = Color(0xFF3B55E6),
            scrim = Color(0x73161820),
        )

        val DARK = JourneyPalette(
            isLight = false,
            page = Color(0xFF13162B),
            surface = Color(0xFF1E2240),
            raised = Color(0xFF2A3056),
            sheet = Color(0xFF1C203D),
            well = Color(0xFF282E52),
            locked = Color(0xFF282D4D),
            lockedShadow = Color(0xFF181B31),
            lockedInk = Color(0xFF636A8E),
            path = Color(0xFF2B3157),
            ink = Color(0xFFF3F1EC),
            inkSoft = Color(0xFFCACDDC),
            muted = Color(0xFF9DA3BF),
            green = Color(0xFF6FDB8F),
            accent = Color(0xFF8EA0FF),
            scrim = Color(0x99000000),
        )
    }
}

/**
 * A world's colours: [face] for its banner and stages, [shadow] for their raised edge,
 * [tint] for soft fills and [deep] for text, on a light page (see [JourneyPalette]).
 */
data class WorldColors(val face: Color, val shadow: Color, val tint: Color, val deep: Color) {
    companion object {
        private val palette = listOf(
            WorldColors(Color(0xFF3B55E6), Color(0xFF2638B0), Color(0xFFE6EAFF), Color(0xFF2A3DB8)),
            WorldColors(Color(0xFFEE5236), Color(0xFFB8371F), Color(0xFFFFE8E2), Color(0xFFB63A22)),
            WorldColors(Color(0xFF0E9C89), Color(0xFF09705F), Color(0xFFDCF4EF), Color(0xFF0A7666)),
            WorldColors(Color(0xFF7A4FE6), Color(0xFF5733B5), Color(0xFFEEE8FF), Color(0xFF5C37BE)),
            WorldColors(Color(0xFFEA7410), Color(0xFFB15606), Color(0xFFFFEFDD), Color(0xFFA34F06)),
            WorldColors(Color(0xFFD93C84), Color(0xFFA42963), Color(0xFFFFE6F1), Color(0xFFA62A65)),
            WorldColors(Color(0xFF0A8CCC), Color(0xFF066797), Color(0xFFDFF2FC), Color(0xFF07699B)),
            WorldColors(Color(0xFF219F57), Color(0xFF157540), Color(0xFFE0F5E8), Color(0xFF157843)),
        )

        /** World [number]'s colours: the palette in turn. */
        fun of(number: Int): WorldColors = palette[(number - 1).mod(palette.size)]
    }
}
