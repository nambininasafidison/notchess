package app.notchess.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.notchess.core.notice.NoticePicture
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors

/*
 * The pictures of the notifications, painted once outside of the app's screens: a scene for
 * the open notification, and a tile with an icon for the folded one.
 */

/** What a notification shows: its icon, and its scene in the colours of [world]. */
private class NoticeLook(val icon: ActionIcon, val world: Int, val scene: (Float, Float, PagePalette) -> Art)

private fun NoticePicture.look(world: Int, cast: Scene.Cast): NoticeLook {
    fun of(icon: ActionIcon, scene: Scene) = NoticeLook(icon, scene.world) { w, h, palette -> scene.picture(w, h, h * 0.06f, palette, cast) }
    fun of(icon: ActionIcon, colors: Int, lay: ArtBuilder.() -> Unit) = NoticeLook(icon, colors) { w, h, palette ->
        ArtBuilder(h / 100f, w / h * 100f, 100f, ArtTones.of(WorldColors.of(colors), palette)).apply(lay).build()
    }
    return when (this) {
        NoticePicture.JOURNEY -> of(ActionIcon.JOURNEY, world) { place(world) }
        NoticePicture.PUZZLES -> of(ActionIcon.TARGET, Scene.TACTICS)
        NoticePicture.GAME -> of(ActionIcon.SWORDS, Scene.PLAY)
        NoticePicture.STREAK -> of(ActionIcon.STREAK, STREAK_WORLD) { vigil() }
        NoticePicture.REVIEWS -> of(ActionIcon.REVIEW, Scene.REVIEWS)
        NoticePicture.SUMMIT -> of(ActionIcon.VICTORY, Scene.COACH)
        NoticePicture.BOSS -> of(ActionIcon.CROWN, BOSS_WORLD) { challenge(cast.piece) }
        NoticePicture.HISTORY -> of(ActionIcon.CROWN, Scene.HISTORY)
        NoticePicture.WEEK -> of(ActionIcon.REPORT, Scene.GAMES)
        NoticePicture.WELCOME_BACK -> of(ActionIcon.BOARD, 1) { interlude(cx) }
    }
}

private const val STREAK_WORLD = 5
private const val BOSS_WORLD = 4

/** The scene of [picture], [width] by [height] pixels, for a player in world [world]. */
internal fun noticeBanner(picture: NoticePicture, world: Int, cast: Scene.Cast, width: Int, height: Int, palette: PagePalette): ImageBitmap {
    val look = picture.look(world, cast)
    return paint(width, height) {
        drawRect(ArtTones.sky(WorldColors.of(look.world), palette))
        drawArt(look.scene(size.width, size.height, palette), time = 0f)
    }
}

/** The icon of [picture] on a tile of its colour, [side] pixels wide. */
internal fun noticeBadge(picture: NoticePicture, world: Int, side: Int, palette: PagePalette): ImageBitmap {
    val look = picture.look(world, Scene.Cast())
    return iconBadge(look.icon, look.world, side, palette)
}

/** [icon] on a tile of the colour of [world], [side] pixels wide. */
internal fun iconBadge(icon: ActionIcon, world: Int, side: Int, palette: PagePalette): ImageBitmap = paint(side, side) {
    drawRoundRect(ArtTones.sky(WorldColors.of(world), palette), cornerRadius = CornerRadius(side * 0.28f))
    val inner = side * 0.74f
    translate((side - inner) / 2, (side - inner) / 2) { drawArt(icon.art(inner, night = !palette.isLight), time = 1f) }
}

/** The colour of [picture] for the phone, which tints the app's name and buttons with it. */
internal fun noticeColor(picture: NoticePicture, world: Int): Color = WorldColors.of(picture.look(world, Scene.Cast()).world).face

private fun paint(width: Int, height: Int, content: DrawScope.() -> Unit): ImageBitmap {
    val bitmap = ImageBitmap(width, height)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(width.toFloat(), height.toFloat()), content)
    return bitmap
}

/** The fire to keep alive: a great bowl in flames, and the smaller ones of the days before; 100 units tall. */
internal fun ArtBuilder.vigil() {
    stars(60, 701, bottom = 70f)
    oval(tones.far, cx, 46f, 45f)
    oval(tones.halo, cx, 46f, 35f)
    hills(tones.far, 80f, 6f, 2.2f, 0.7f)
    hills(tones.mid, 88f, 4f, 1.7f, 2f)
    for (side in listOf(-1f, 1f)) for (i in 0..2) {
        val s = 1.5f - i * 0.34f
        at(cx + side * (40f + i * 22f - i * i * 2f), 93f - i * 2.4f, s) { brazier(0f, 0f) }
    }
    oval(lerp(tones.mid, tones.dark, 0.3f), cx, 94.4f, 22f, 2.8f)
    box(tones.shade, cx, 94f, 30f, 6f, 2f)
    box(tones.base, cx, 88f, 9f, 18f)
    box(tones.shade, cx + 2.6f, 88f, 3.8f, 18f)
    shape(GoldTones.shade) { rounded(cx - 25f, 58f, 3f, cx + 25f, 58f, 3f, cx + 13f, 73f, 8f, cx - 13f, 73f, 8f) }
    shape(GoldTones.base) { rounded(cx - 25f, 58f, 3f, cx + 9f, 58f, 1f, cx + 4f, 73f, 3f, cx - 13f, 73f, 8f) }
    flame(cx, 60f, 50f)
    box(GoldTones.light, cx, 61f, 54f, 5f, 2.5f)
    glints(cx, 34f, 34f, 26f, 9, 71, tones.warm, 3.4f)
    mist(98f)
}

/** The boss: a tall king in the light of his crown, and the player's golden [piece] in front of him; 100 units tall. */
internal fun ArtBuilder.challenge(piece: ArtPiece) {
    stars(50, 711)
    val bossX = cx + 26f
    group(bossX, 48f) { rays(bossX, 48f, 20f, 120f, 18, listOf(lerp(tones.sky, tones.far, 0.75f), lerp(tones.sky, tones.far, 0.4f))) }
    oval(tones.far, bossX, 48f, 40f)
    hills(tones.far, 84f, 5f, 2.2f, 0.7f)
    hills(tones.mid, 90f, 3.4f, 1.7f, 2f)
    for ((x, r) in listOf(bossX to 21f, cx - 44f to 12f)) oval(lerp(tones.mid, tones.dark, 0.3f), x, 93.6f, r, r * 0.16f)
    statue(ArtPiece.KING, bossX, 93f, 86f, plinth = false, colors = PieceTones(tones))
    statue(piece, cx - 44f, 93f, 42f, plinth = false, colors = GoldTones)
    glints(bossX, 26f, 34f, 18f, 7, 72, tones.warm, 3.6f)
    mist(98f)
}
