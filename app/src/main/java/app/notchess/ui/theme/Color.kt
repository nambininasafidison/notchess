package app.notchess.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The app's colours. The page, its cards, its texts and the inks written on them follow
 * [palette], light or dark; the colours of the buttons, the board and the badges are the
 * same in both. Read while composing or drawing: a change redraws what used it.
 */
object Arcade {
    /** What the app is drawn on; set by [NotchessTheme]. */
    var palette: PagePalette by mutableStateOf(PagePalette.DARK)
        internal set

    val isLight: Boolean get() = palette.isLight

    val Background: Color get() = palette.page
    val Surface: Color get() = palette.surface

    /** What stands out of a card: fields, quiet buttons, tracks. */
    val Surface2: Color get() = palette.well
    val LockedShadow: Color get() = palette.lockedShadow
    val Scrim: Color get() = palette.scrim

    val Text: Color get() = palette.ink
    val TextSoft: Color get() = palette.inkSoft
    val Muted: Color get() = palette.muted
    val Faint: Color get() = palette.faint

    // Coloured texts and icons, readable on the page and on its cards.
    val CobaltInk: Color get() = palette.accent
    val GreenInk: Color get() = palette.green
    val RedInk: Color get() = palette.red
    val CoralInk: Color get() = palette.coral
    val YellowInk: Color get() = palette.yellow
    val OrangeInk: Color get() = palette.orange

    /** The soft fill of what is chosen, under [Text]. */
    val CobaltSoft: Color get() = palette.chosen

    /** Dark ink on a bright fill, whatever the page. */
    val Ink = Color(0xFF121317)

    val Cobalt = Color(0xFF3B55E6)
    val CobaltShadow = Color(0xFF2236A8)
    val OnCobalt = Color(0xFFFFFFFF)
    val OnCobaltSoft = Color(0xFFE3E8FF)

    val Coral = Color(0xFFFF6A4D)
    val CoralShadow = Color(0xFFB8381F)
    val OnCoral = Color(0xFF1B0B06)

    val BoardLight = Color(0xFFDEE3EF)
    val BoardDark = Color(0xFF5B6FBF)
    val LastMove = Color(0xFFFFD84A)

    val Green = Color(0xFF2FBF63)
    val Blue = Color(0xFF4C8DFF)
    val Yellow = Color(0xFFF2C230)
    val OnYellow = Color(0xFF1B1400)
    val Orange = Color(0xFFFF8A3D)
    val Red = Color(0xFFFF4D5E)
    val Cyan = Color(0xFF19B5D8)
}

/** What is White's and what is Black's in the figures of a game, on any page. */
object SideColors {
    val White = Color(0xFFF4F6FB)
    val OnWhite = Color(0xFF15171C)
    val Even = Color(0xFF7F879C)
    val Black = Color(0xFF3B4163)
}

/**
 * What the app is drawn on: [LIGHT], a bright page; [DARK], a blue night lit by the colour
 * of each world. The worlds keep their colours in both.
 */
data class PagePalette(
    val isLight: Boolean,
    val page: Color,
    /** Cards on the page. */
    val surface: Color,
    /** Cards on a world's sky. */
    val raised: Color,
    /** What slides over the page, and the areas set in a card or in a sheet. */
    val sheet: Color,
    val well: Color,
    val locked: Color,
    val lockedShadow: Color,
    val lockedInk: Color,
    val path: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val faint: Color,
    val accent: Color,
    val green: Color,
    val red: Color,
    val coral: Color,
    val yellow: Color,
    val orange: Color,
    /** The soft fill of what is chosen. */
    val chosen: Color,
    val scrim: Color,
) {
    /** What stands out of a [raised] card: the day's tasks still to do. */
    val todo: Color get() = if (isLight) well else lerp(raised, Color.White, 0.1f)

    /** A soft fill of [world]'s colour. */
    fun tint(world: WorldColors): Color = if (isLight) world.tint else lerp(surface, world.face, 0.3f)

    /** The raised edge of a [tint] fill. */
    fun tintShadow(world: WorldColors): Color = if (isLight) lerp(world.tint, world.face, 0.35f) else lerp(page, world.face, 0.12f)

    /** [world]'s colour for text on the page. */
    fun deep(world: WorldColors): Color = if (isLight) world.deep else lerp(world.face, Color.White, 0.45f)

    companion object {
        val LIGHT = PagePalette(
            isLight = true,
            page = Color(0xFFF1F4FC),
            surface = Color(0xFFFFFFFF),
            raised = Color(0xFFFFFFFF),
            sheet = Color(0xFFFFFFFF),
            well = Color(0xFFE8ECF8),
            locked = Color(0xFFDFE4F0),
            lockedShadow = Color(0xFFC5CCDD),
            lockedInk = Color(0xFF9AA2B5),
            path = Color(0xFFD9DFEC),
            ink = Color(0xFF1A1D2B),
            inkSoft = Color(0xFF434960),
            muted = Color(0xFF5E657C),
            faint = Color(0xFF6C7389),
            accent = Color(0xFF3650DE),
            green = Color(0xFF14793F),
            red = Color(0xFFCB2438),
            coral = Color(0xFFC23B1C),
            yellow = Color(0xFF836000),
            orange = Color(0xFFAC4D05),
            chosen = Color(0xFFD9E0FF),
            scrim = Color(0x80161820),
        )

        val DARK = PagePalette(
            isLight = false,
            page = Color(0xFF171B36),
            surface = Color(0xFF232849),
            raised = Color(0xFF2F355F),
            sheet = Color(0xFF212644),
            well = Color(0xFF303762),
            locked = Color(0xFF2C3154),
            lockedShadow = Color(0xFF1C2039),
            lockedInk = Color(0xFF636A8E),
            path = Color(0xFF303660),
            ink = Color(0xFFF3F1EC),
            inkSoft = Color(0xFFCACDDC),
            muted = Color(0xFFA6ACC8),
            faint = Color(0xFF959CBF),
            accent = Color(0xFF9DADFF),
            green = Color(0xFF6FDB8F),
            red = Color(0xFFFF8691),
            coral = Color(0xFFFF9379),
            yellow = Color(0xFFF2C230),
            orange = Color(0xFFFFA061),
            chosen = Color(0xFF33449F),
            scrim = Color(0xA6070916),
        )
    }
}

/**
 * A world's colours: [face] for its banner and stages, [shadow] for their raised edge,
 * [tint] for soft fills and [deep] for text, on a light page (see [PagePalette]).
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
