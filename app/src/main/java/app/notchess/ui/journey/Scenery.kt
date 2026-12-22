package app.notchess.ui.journey

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * The journey's illustrations: a chess piece in the world's colours floating over a
 * small board seen in perspective, with sparkles around it. Drawn like the app's
 * emblem: flat shapes, a light half and a shaded half.
 */
internal enum class ScenePiece { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

/** The colours of a scene on [palette]'s page. */
internal class SceneColors(world: WorldColors, palette: JourneyPalette) {
    val light: Color = if (palette.isLight) lerp(world.face, Color.White, 0.3f) else lerp(world.face, Color.White, 0.15f)
    val shade: Color = if (palette.isLight) world.face else world.shadow
    val tileLight: Color = if (palette.isLight) lerp(world.tint, Color.White, 0.4f) else lerp(palette.page, world.face, 0.42f)
    val tileDark: Color = if (palette.isLight) lerp(world.tint, world.face, 0.3f) else lerp(palette.page, world.face, 0.24f)
    val edge: Color = if (palette.isLight) lerp(world.tint, world.face, 0.55f) else lerp(palette.page, world.face, 0.1f)
    val edgeShade: Color = if (palette.isLight) lerp(world.tint, world.shadow, 0.7f) else lerp(palette.page, Color.Black, 0.25f)
    val shadow: Color = (if (palette.isLight) world.shadow else Color.Black).copy(alpha = 0.18f)
    val sparkle: Color = if (palette.isLight) world.face else lerp(world.face, Color.White, 0.5f)
}

/**
 * A scene standing on ([x], [y]), the centre of its board, [height] tall; [time] runs
 * from 0 to 1 over and over, [phase] shifts this scene's float and twinkle.
 */
internal fun DrawScope.drawScene(
    piece: ScenePiece,
    x: Float,
    y: Float,
    height: Float,
    colors: SceneColors,
    time: Float,
    phase: Float,
) {
    val wave = sin(2 * PI * (time + phase)).toFloat()
    val halfWidth = height * 0.62f
    drawBoard(x, y, halfWidth, halfWidth * 0.5f, height * 0.08f, colors)
    // The piece floats over the board; its shadow shrinks as it rises.
    val lift = height * (0.07f + 0.04f * wave)
    val shadowWidth = height * (0.46f - 0.06f * wave)
    drawOval(colors.shadow, topLeft = Offset(x - shadowWidth / 2, y - height * 0.06f), size = Size(shadowWidth, height * 0.12f))
    val pieceHeight = height * 0.78f
    drawPiece(piece, x, y - lift, pieceHeight, colors)
    // Sparkles, each twinkling in turn.
    val spots = listOf(-0.72f to -0.9f, 0.68f to -0.62f, -0.55f to -0.28f)
    spots.forEachIndexed { i, (dx, dy) ->
        val glow = (sin(2 * PI * (time * 2 + phase + i / 3f)).toFloat() + 1f) / 2f
        drawSparkle(Offset(x + dx * height, y + dy * height), height * (0.05f + 0.05f * glow), colors.sparkle.copy(alpha = 0.25f + 0.65f * glow))
    }
}

/**
 * Single tiles floating over the map, faint, in the world's colour: [count] of them
 * placed from [seed] over the whole area, each drifting up and down on [time].
 */
internal fun DrawScope.drawFloatingTiles(count: Int, seed: Int, colors: SceneColors, time: Float, avoid: (Offset) -> Boolean) {
    val random = kotlin.random.Random(seed)
    repeat(count) { n ->
        val at = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val half = (7f + random.nextFloat() * 9f) * density
        val phase = random.nextFloat()
        val light = random.nextBoolean()
        if (avoid(at)) return@repeat
        val drift = sin(2 * PI * (time + phase)).toFloat() * 5f * density
        val c = at + Offset(0f, drift)
        val tile = polygon(
            c + Offset(0f, -half * 0.5f),
            c + Offset(half, 0f),
            c + Offset(0f, half * 0.5f),
            c + Offset(-half, 0f),
        )
        drawPath(tile, (if (light) colors.tileLight else colors.tileDark).copy(alpha = if (n % 3 == 0) 0.9f else 0.55f))
        val down = Offset(0f, half * 0.22f)
        drawPath(polygon(c + Offset(-half, 0f), c + Offset(0f, half * 0.5f), c + Offset(0f, half * 0.5f) + down, c + Offset(-half, 0f) + down), colors.edge.copy(alpha = 0.6f))
        drawPath(polygon(c + Offset(0f, half * 0.5f), c + Offset(half, 0f), c + Offset(half, 0f) + down, c + Offset(0f, half * 0.5f) + down), colors.edgeShade.copy(alpha = 0.6f))
    }
}

/** A 3 by 3 board seen in perspective, centred on ([x], [y]), with its thickness below. */
private fun DrawScope.drawBoard(x: Float, y: Float, halfWidth: Float, halfHeight: Float, depth: Float, colors: SceneColors) {
    val top = Offset(x, y - halfHeight)
    val right = Offset(x + halfWidth, y)
    val bottom = Offset(x, y + halfHeight)
    val left = Offset(x - halfWidth, y)
    val down = Offset(0f, depth)
    drawPath(polygon(left, bottom, bottom + down, left + down), colors.edge)
    drawPath(polygon(bottom, right, right + down, bottom + down), colors.edgeShade)
    fun at(u: Float, v: Float) = top + (right - top) * (u / 3f) + (left - top) * (v / 3f)
    for (i in 0 until 3) {
        for (j in 0 until 3) {
            val tile = polygon(at(i.toFloat(), j.toFloat()), at(i + 1f, j.toFloat()), at(i + 1f, j + 1f), at(i.toFloat(), j + 1f))
            drawPath(tile, if ((i + j) % 2 == 0) colors.tileLight else colors.tileDark)
        }
    }
}

/** A four-pointed star. */
private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}

/**
 * [piece] standing on ([x], [y]), [height] tall: drawn once in the light colour, then
 * again in the shade colour on its right half.
 */
private fun DrawScope.drawPiece(piece: ScenePiece, x: Float, y: Float, height: Float, colors: SceneColors) {
    val unit = height / 100f
    // Shapes are laid out on a 100 by 100 grid, x centred on 50, the base at 100.
    // A little wider than tall pieces would be: stout, like the emblem's king.
    val wide = unit * 1.3f
    fun o(px: Float, py: Float) = Offset(x + (px - 50f) * wide, y + (py - 100f) * unit)
    fun p(px: Float, py: Float) = (x + (px - 50f) * wide) to (y + (py - 100f) * unit)
    fun shapes(color: Color) {
        drawPath(polygon(p(22f, 90f), p(78f, 90f), p(78f, 100f), p(22f, 100f)), color)
        drawPath(polygon(p(30f, 82f), p(70f, 82f), p(70f, 90f), p(30f, 90f)), color)
        when (piece) {
            ScenePiece.PAWN -> {
                drawPath(polygon(p(40f, 50f), p(60f, 50f), p(65f, 82f), p(35f, 82f)), color)
                drawPath(polygon(p(33f, 44f), p(67f, 44f), p(67f, 51f), p(33f, 51f)), color)
                drawCircle(color, radius = 15f * unit, center = o(50f, 30f))
            }
            ScenePiece.ROOK -> {
                drawPath(polygon(p(35f, 40f), p(65f, 40f), p(68f, 82f), p(32f, 82f)), color)
                drawPath(
                    polygon(
                        p(27f, 14f), p(37f, 14f), p(37f, 22f), p(45f, 22f), p(45f, 14f), p(55f, 14f), p(55f, 22f),
                        p(63f, 22f), p(63f, 14f), p(73f, 14f), p(73f, 34f), p(66f, 40f), p(34f, 40f), p(27f, 34f),
                    ),
                    color,
                )
            }
            ScenePiece.BISHOP -> {
                drawPath(polygon(p(42f, 58f), p(58f, 58f), p(65f, 82f), p(35f, 82f)), color)
                drawPath(polygon(p(36f, 52f), p(64f, 52f), p(64f, 59f), p(36f, 59f)), color)
                val mitre = Path().apply {
                    val top = o(50f, 14f)
                    moveTo(top.x, top.y)
                    o(70f, 32f).let { c -> o(62f, 52f).let { e -> quadraticBezierTo(c.x, c.y, e.x, e.y) } }
                    o(38f, 52f).let { lineTo(it.x, it.y) }
                    o(30f, 32f).let { c -> quadraticBezierTo(c.x, c.y, top.x, top.y) }
                    close()
                }
                drawPath(mitre, color)
                drawCircle(color, radius = 6f * unit, center = o(50f, 10f))
            }
            ScenePiece.KNIGHT -> drawPath(
                polygon(
                    p(32f, 82f), p(38f, 60f), p(28f, 54f), p(24f, 44f), p(40f, 26f), p(44f, 12f),
                    p(52f, 20f), p(62f, 22f), p(72f, 38f), p(74f, 60f), p(68f, 82f),
                ),
                color,
            )
            ScenePiece.QUEEN -> {
                drawPath(polygon(p(36f, 42f), p(64f, 42f), p(68f, 82f), p(32f, 82f)), color)
                drawPath(
                    polygon(p(30f, 44f), p(25f, 18f), p(38f, 32f), p(44f, 12f), p(50f, 30f), p(56f, 12f), p(62f, 32f), p(75f, 18f), p(70f, 44f)),
                    color,
                )
                for ((bx, by) in listOf(25f to 16f, 44f to 10f, 56f to 10f, 75f to 16f)) {
                    drawCircle(color, radius = 4.5f * unit, center = o(bx, by))
                }
            }
            ScenePiece.KING -> {
                drawPath(polygon(p(38f, 42f), p(62f, 42f), p(67f, 82f), p(33f, 82f)), color)
                drawPath(polygon(p(33f, 22f), p(67f, 22f), p(62f, 42f), p(38f, 42f)), color)
                drawPath(polygon(p(46f, 2f), p(54f, 2f), p(54f, 22f), p(46f, 22f)), color)
                drawPath(polygon(p(40f, 8f), p(60f, 8f), p(60f, 15f), p(40f, 15f)), color)
            }
        }
    }
    shapes(colors.light)
    val middle = o(50f, 0f).x
    clipRect(middle, y - height * 2, middle + height * 2, y + height) { shapes(colors.shade) }
    if (piece == ScenePiece.KNIGHT) drawCircle(colors.shade, radius = 3.5f * unit, center = o(45f, 32f))
}

private fun polygon(vararg points: Pair<Float, Float>): Path = Path().apply {
    moveTo(points[0].first, points[0].second)
    for (point in points.drop(1)) lineTo(point.first, point.second)
    close()
}

private fun polygon(a: Offset, b: Offset, c: Offset, d: Offset): Path = polygon(a.x to a.y, b.x to b.y, c.x to c.y, d.x to d.y)
