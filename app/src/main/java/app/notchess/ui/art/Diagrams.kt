package app.notchess.ui.art

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ArtPiece.BISHOP
import app.notchess.ui.art.ArtPiece.KING
import app.notchess.ui.art.ArtPiece.KNIGHT
import app.notchess.ui.art.ArtPiece.PAWN
import app.notchess.ui.art.ArtPiece.QUEEN
import app.notchess.ui.art.ArtPiece.ROOK
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/*
 * The puzzle themes, each on a corner of a board: the player's pieces are gold and play
 * up, the opponent's have the colour of the theme's family. Every diagram shows the idea
 * itself, and the mates are mates.
 */

/** The diagram of the puzzle theme [theme]; it plays its move when it first shows. */
@Composable
internal fun ThemeDiagram(theme: String, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val diagram = Diagrams[theme] ?: OtherTheme
    val palette = Arcade.palette
    val tones = remember(diagram, palette) { ArtTones.of(WorldColors.of(diagram.world), palette) }
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.2f)).background(tones.sky)) {
        MovingPicture(tones, Modifier.fillMaxSize()) { DiagramBuilder(this, diagram.squares).apply(diagram.draw).build() }
    }
}

/** A theme's diagram on [squares] by [squares] squares, in the colours of world [world]. */
internal class Diagram(val world: Int, val squares: Int = 3, val draw: DiagramBuilder.() -> Unit)

/** Sets a diagram: squares are given by column and row, from the top left. */
internal class DiagramBuilder(private val art: ArtBuilder, private val squares: Int) {
    private val side = 100f / squares
    private val tones = art.tones
    private val foes =
        if (tones.isNight) PieceTones(Color.White, tones.gleam, tones.light, tones.base, tones.dark)
        else PieceTones(tones.light, tones.base, tones.shade, tones.dark, tones.dark)

    // Laid out in any order, drawn from the ground up.
    private val ground = mutableListOf<() -> Unit>()
    private val arrows = mutableListOf<() -> Unit>()
    private val pieces = mutableListOf<Pair<Int, () -> Unit>>()
    private val signs = mutableListOf<() -> Unit>()

    private fun x(column: Int) = (column + 0.5f) * side
    private fun y(row: Int) = (row + 0.5f) * side

    fun build() {
        for (row in 0 until squares) for (column in 0 until squares) {
            val light = (row + column) % 2 == 0
            val color = if (tones.isNight) (if (light) tones.far else tones.near) else (if (light) tones.halo else tones.far)
            art.box(color, x(column), (row + 1) * side + 0.2f, side + 0.4f, side + 0.4f)
        }
        ground.forEach { it() }
        arrows.forEach { it() }
        // The nearer rows stand in front.
        pieces.sortedBy { it.first }.forEach { it.second() }
        signs.forEach { it() }
    }

    /** One of the player's pieces, come from ([fromColumn], [fromRow]) if it has just moved. */
    fun mine(piece: ArtPiece, column: Int, row: Int, fromColumn: Int = column, fromRow: Int = row) = stand(piece, column, row, fromColumn, fromRow, GoldTones)

    /** One of the opponent's. */
    fun foe(piece: ArtPiece, column: Int, row: Int, fromColumn: Int = column, fromRow: Int = row) = stand(piece, column, row, fromColumn, fromRow, foes)

    private fun stand(piece: ArtPiece, column: Int, row: Int, fromColumn: Int, fromRow: Int, colors: PieceTones) {
        val moved = fromColumn != column || fromRow != row
        if (moved) lit(fromColumn, fromRow)
        pieces += row to {
            art.group(motion = if (!moved) null else { t ->
                val left = 1f - slowing(part(t, 0.1f, 0.5f))
                dx = art.u((fromColumn - column) * side * left)
                dy = art.u((fromRow - row) * side * left - side * 0.3f * sin(PI * part(t, 0.1f, 0.5f)).toFloat())
            }) { art.at(x(column), (row + 1) * side - side * 0.07f, side * 0.0087f) { piece(piece, colors) } }
        }
    }

    /** A square lit up: where a piece comes from, or what is at stake. */
    fun lit(column: Int, row: Int) {
        ground += { art.box(GoldTones.light.copy(alpha = if (tones.isNight) 0.4f else 0.75f), x(column), (row + 1) * side, side, side) }
    }

    /** An attack from one square to another; [faint] for what it leads to. */
    fun aim(column: Int, row: Int, toColumn: Int, toRow: Int, faint: Boolean = false, through: Boolean = false, short: Float = 0.3f) {
        val x0 = x(column)
        val y0 = y(row)
        val length = hypot(x(toColumn) - x0, y(toRow) - y0)
        val ux = (x(toColumn) - x0) / length
        val uy = (y(toRow) - y0) / length
        val from = side * 0.3f
        val to = length - side * short
        val half = side * 0.11f
        val head = side * 0.34f
        (if (through) signs else arrows) += {
            art.group(x0, y0, motion = { t ->
                scaleX = springing(part(t, if (faint) 0.65f else 0.45f, if (faint) 1f else 0.85f)).coerceAtLeast(0f)
                scaleY = scaleX
            }) {
                fun px(along: Float, across: Float) = x0 + ux * along - uy * across
                fun py(along: Float, across: Float) = y0 + uy * along + ux * across
                art.poly(
                    if (faint) (if (tones.isNight) tones.gleam else tones.base) else tones.ember,
                    px(from, half), py(from, half), px(to - head, half), py(to - head, half), px(to - head, head * 0.62f), py(to - head, head * 0.62f), px(to, 0f), py(to, 0f),
                    px(to - head, -head * 0.62f), py(to - head, -head * 0.62f), px(to - head, -half), py(to - head, -half), px(from, -half), py(from, -half),
                )
            }
        }
    }

    /** A ring around the target. */
    fun target(column: Int, row: Int) {
        ground += { appearing(column, row, 0.5f) { art.ring(tones.ember, x(column), y(row), side * 0.38f, side * 0.49f) } }
    }

    /** A square the piece cannot go to. */
    fun closed(column: Int, row: Int) {
        val order = signs.size
        signs += {
            appearing(column, row, 0.2f + 0.08f * order) {
                val x = x(column)
                val y = y(row)
                val a = side * 0.2f
                val b = side * 0.08f
                for (k in listOf(1f, -1f)) art.poly(Forbidden, x - a - b * k, y - a * k + b, x - a + b * k, y - a * k - b, x + a + b * k, y + a * k - b, x + a - b * k, y + a * k + b)
            }
        }
    }

    /** The flash of a sacrifice or a promotion. */
    fun flash(column: Int, row: Int) {
        arrows += { appearing(column, row, 0.45f) { art.star(tones.base, x(column), y(row), side * 0.46f, side * 0.72f, 10) } }
    }

    /** The mated king, down, and as many marks as there are moves to find. */
    fun mated(moves: Int) {
        pieces += 0 to {
            art.oval(tones.shade.copy(alpha = 0.35f), 54f, 58f, 34f, 5f)
            art.group(36f, 55f, motion = { t -> turn = 64f * springing(part(t, 0.15f, 0.6f)) }) { art.at(36f, 55f, 0.56f) { piece(KING, foes) } }
        }
        for (i in 0 until moves) {
            val x = 50f + (i - (moves - 1) / 2f) * 17.5f
            signs += {
                art.group(x, 84f, motion = { t ->
                    scaleX = springing(part(t, 0.4f + 0.09f * i, 0.62f + 0.09f * i)).coerceAtLeast(0f)
                    scaleY = scaleX
                }) {
                    art.oval(GoldTones.dark, x, 85.4f, 7.4f)
                    art.oval(GoldTones.base, x, 84f, 7.4f)
                    art.oval(GoldTones.gleam, x - 2f, 82f, 2.4f)
                }
            }
        }
    }

    /** A shield behind the piece that saves the day. */
    fun shield(column: Int, row: Int) {
        ground += {
            appearing(column, row, 0.3f) {
                val x = x(column)
                val y = y(row)
                fun outline(color: Color, k: Float) = art.shape(color) {
                    move(x, y - side * 0.72f * k)
                    curve(x + side * 0.3f * k, y - side * 0.56f * k, x + side * 0.5f * k, y - side * 0.56f * k, x + side * 0.62f * k, y - side * 0.54f * k)
                    curve(x + side * 0.66f * k, y + side * 0.1f * k, x + side * 0.4f * k, y + side * 0.5f * k, x, y + side * 0.72f * k)
                    curve(x - side * 0.4f * k, y + side * 0.5f * k, x - side * 0.66f * k, y + side * 0.1f * k, x - side * 0.62f * k, y - side * 0.54f * k)
                    curve(x - side * 0.5f * k, y - side * 0.56f * k, x - side * 0.3f * k, y - side * 0.56f * k, x, y - side * 0.72f * k)
                    close()
                }
                outline(tones.shade, 1f)
                outline(tones.gleam, 0.8f)
            }
        }
    }

    private fun appearing(column: Int, row: Int, at: Float, content: () -> Unit) = art.group(x(column), y(row), motion = { t ->
        scaleX = springing(part(t, at, at + 0.35f)).coerceAtLeast(0f)
        scaleY = scaleX
    }, content = content)

    private companion object {
        val Forbidden = Color(0xFFE5484D)
    }
}

// The families' colours.
private const val PHASES = 1
private const val MOTIFS = 6
private const val ADVANCED = 4
private const val MATES = 2
private const val SPECIAL = 3

/** An ending: the player's [pieces] and a passed pawn, against [foe] in front of it. */
private fun ending(foe: ArtPiece, vararg pieces: ArtPiece) = Diagram(PHASES) {
    pieces.forEachIndexed { i, piece -> mine(piece, 0, 1 + i) }
    mine(PAWN, 2, 1)
    foe(foe, 2, 0)
}

private val OtherTheme = Diagram(MOTIFS) {
    mine(QUEEN, 0, 2)
    aim(0, 2, 2, 0)
    target(2, 0)
    foe(KING, 2, 0)
}

private val Diagrams: Map<String, Diagram> = mapOf(
    // Phases.
    "opening" to Diagram(PHASES, squares = 4) {
        for (column in 0..3) foe(PAWN, column, 0)
        for (column in 0..3) if (column != 1) mine(PAWN, column, 3)
        mine(PAWN, 1, 2, 1, 3)
    },
    "middlegame" to Diagram(PHASES) {
        foe(KNIGHT, 2, 0)
        foe(BISHOP, 0, 0)
        foe(PAWN, 1, 0)
        mine(PAWN, 1, 1)
        mine(KNIGHT, 0, 2)
        mine(QUEEN, 2, 2)
    },
    "endgame" to Diagram(PHASES) {
        foe(KING, 1, 0)
        mine(PAWN, 1, 1)
        mine(KING, 1, 2)
    },
    "rookEndgame" to ending(ROOK, ROOK),
    "bishopEndgame" to ending(BISHOP, BISHOP),
    "pawnEndgame" to ending(KING, KING),
    "knightEndgame" to ending(KNIGHT, KNIGHT),
    "queenEndgame" to ending(QUEEN, QUEEN),
    "queenRookEndgame" to ending(ROOK, QUEEN, ROOK),

    // Motifs.
    "fork" to Diagram(MOTIFS) {
        mine(KNIGHT, 1, 2)
        aim(1, 2, 0, 0)
        aim(1, 2, 2, 0)
        foe(KING, 0, 0)
        foe(ROOK, 2, 0)
    },
    "pin" to Diagram(MOTIFS) {
        mine(BISHOP, 0, 2)
        aim(0, 2, 1, 1, short = 0.2f)
        aim(1, 1, 2, 0, faint = true, short = 0.2f)
        foe(KNIGHT, 1, 1)
        foe(KING, 2, 0)
    },
    "skewer" to Diagram(MOTIFS) {
        mine(ROOK, 0, 2)
        aim(0, 2, 1, 2, short = 0.2f)
        aim(1, 2, 2, 2, faint = true, short = 0.2f)
        foe(KING, 1, 2, 1, 2)
        foe(QUEEN, 2, 2)
    },
    "discoveredAttack" to Diagram(MOTIFS) {
        mine(ROOK, 0, 1)
        mine(BISHOP, 2, 2, 1, 1)
        aim(0, 1, 2, 1)
        foe(QUEEN, 2, 1)
    },
    "doubleCheck" to Diagram(MOTIFS) {
        mine(BISHOP, 0, 2)
        mine(ROOK, 2, 2)
        aim(0, 2, 2, 0)
        aim(2, 2, 2, 0)
        foe(KING, 2, 0)
    },
    "hangingPiece" to Diagram(MOTIFS) {
        mine(ROOK, 0, 2)
        aim(0, 2, 0, 0)
        target(0, 0)
        foe(KNIGHT, 0, 0)
    },
    "trappedPiece" to Diagram(MOTIFS) {
        foe(KNIGHT, 2, 0)
        mine(ROOK, 0, 2)
        closed(0, 1)
        closed(1, 2)
    },
    "capturingDefender" to Diagram(MOTIFS) {
        mine(ROOK, 1, 2)
        aim(1, 2, 1, 0)
        aim(1, 0, 2, 1, faint = true, short = 0.2f)
        foe(BISHOP, 1, 0)
        foe(KNIGHT, 2, 1)
    },
    "sacrifice" to Diagram(MOTIFS) {
        foe(PAWN, 0, 0)
        foe(PAWN, 2, 0)
        flash(1, 1)
        mine(QUEEN, 1, 1, 1, 2)
    },
    "exposedKing" to Diagram(MOTIFS) {
        target(1, 1)
        foe(KING, 1, 1)
        aim(1, 3, 1, 1, short = 0.46f)
        aim(-1, 1, 1, 1, short = 0.46f)
        aim(3, 1, 1, 1, short = 0.46f)
    },
    "kingsideAttack" to Diagram(MOTIFS) {
        foe(KING, 2, 0)
        mine(PAWN, 1, 2)
        mine(QUEEN, 2, 2)
        aim(1, 2, 1, 1, short = 0f)
        aim(2, 2, 2, 1, short = 0f)
    },
    "queensideAttack" to Diagram(MOTIFS) {
        foe(KING, 0, 0)
        mine(QUEEN, 0, 2)
        mine(PAWN, 1, 2)
        aim(0, 2, 0, 1, short = 0f)
        aim(1, 2, 1, 1, short = 0f)
    },
    "attackingF2F7" to Diagram(MOTIFS) {
        foe(KING, 1, 0)
        foe(PAWN, 2, 1)
        target(2, 1)
        mine(BISHOP, 1, 2)
        aim(1, 2, 2, 1, short = 0.2f)
    },
    "advancedPawn" to Diagram(MOTIFS) {
        for (column in 0..2) lit(column, 0)
        mine(PAWN, 1, 1, 1, 2)
        aim(1, 1, 1, 0, short = 0f)
    },

    // Advanced.
    "attraction" to Diagram(ADVANCED) {
        foe(KING, 2, 0)
        mine(ROOK, 1, 1, 1, 2)
        aim(2, 0, 1, 1, short = 0.2f)
        target(1, 1)
    },
    "deflection" to Diagram(ADVANCED) {
        foe(ROOK, 1, 0)
        mine(KNIGHT, 2, 0)
        aim(1, 0, 2, 0, short = 0.2f)
        foe(QUEEN, 1, 2)
        target(1, 2)
    },
    "clearance" to Diagram(ADVANCED) {
        mine(ROOK, 0, 1)
        mine(BISHOP, 2, 0, 1, 1)
        aim(0, 1, 2, 1, short = 0f)
    },
    "interference" to Diagram(ADVANCED) {
        foe(ROOK, 0, 1)
        foe(QUEEN, 2, 1)
        flash(1, 1)
        mine(KNIGHT, 1, 1, 0, 3)
    },
    "intermezzo" to Diagram(ADVANCED) {
        mine(QUEEN, 0, 2)
        aim(0, 2, 0, 0)
        aim(0, 2, 2, 2, faint = true)
        foe(KING, 0, 0)
        foe(ROOK, 2, 2)
    },
    "xRayAttack" to Diagram(ADVANCED) {
        mine(ROOK, 0, 1)
        foe(ROOK, 1, 1)
        foe(QUEEN, 2, 1)
        aim(0, 1, 2, 1, through = true)
    },
    "quietMove" to Diagram(ADVANCED) {
        foe(KING, 2, 0)
        mine(KING, 1, 2, 0, 2)
    },
    "defensiveMove" to Diagram(ADVANCED) {
        foe(ROOK, 1, 0)
        shield(1, 1)
        mine(BISHOP, 1, 1, 0, 2)
        mine(KING, 1, 2)
    },
    "zugzwang" to Diagram(ADVANCED) {
        foe(KING, 1, 0)
        mine(KING, 1, 2)
        closed(0, 0)
        closed(0, 1)
        closed(1, 1)
        closed(2, 1)
        closed(2, 0)
    },

    // Mates.
    "mateIn1" to Diagram(MATES) { mated(1) },
    "mateIn2" to Diagram(MATES) { mated(2) },
    "mateIn3" to Diagram(MATES) { mated(3) },
    "mateIn4" to Diagram(MATES) { mated(4) },
    "mateIn5" to Diagram(MATES) { mated(5) },
    "backRankMate" to Diagram(MATES) {
        foe(KING, 2, 0)
        foe(PAWN, 1, 1)
        foe(PAWN, 2, 1)
        mine(ROOK, 0, 0, 0, 2)
        aim(0, 0, 2, 0)
    },
    "smotheredMate" to Diagram(MATES) {
        foe(KING, 2, 0)
        foe(ROOK, 1, 0)
        foe(PAWN, 1, 1)
        foe(PAWN, 2, 1)
        mine(KNIGHT, 0, 1, 1, 3)
        aim(0, 1, 2, 0)
    },
    "anastasiaMate" to Diagram(MATES, squares = 4) {
        foe(KING, 3, 1)
        foe(PAWN, 2, 1)
        mine(KNIGHT, 0, 1)
        mine(ROOK, 3, 3, 0, 3)
        aim(3, 3, 3, 1)
    },
    "arabianMate" to Diagram(MATES) {
        foe(KING, 2, 0)
        mine(KNIGHT, 0, 2)
        mine(ROOK, 2, 1, 0, 1)
        aim(0, 2, 2, 1, faint = true)
    },
    "bodenMate" to Diagram(MATES, squares = 4) {
        foe(KING, 2, 0)
        foe(ROOK, 3, 0)
        foe(PAWN, 3, 1)
        mine(BISHOP, 3, 2)
        mine(BISHOP, 0, 2, 1, 3)
        aim(0, 2, 2, 0)
        aim(3, 2, 1, 0, faint = true, short = 0f)
    },
    "doubleBishopMate" to Diagram(MATES, squares = 4) {
        foe(KING, 3, 0)
        foe(PAWN, 3, 1)
        mine(BISHOP, 0, 2)
        mine(BISHOP, 1, 2, 0, 3)
        aim(1, 2, 3, 0)
        aim(0, 2, 2, 0, faint = true, short = 0f)
    },
    "dovetailMate" to Diagram(MATES, squares = 4) {
        foe(KING, 1, 1)
        foe(ROOK, 1, 0)
        foe(PAWN, 0, 1)
        mine(QUEEN, 2, 2, 2, 3)
        mine(PAWN, 3, 3)
        aim(2, 2, 1, 1, short = 0.2f)
    },
    "hookMate" to Diagram(MATES, squares = 4) {
        foe(KING, 2, 1)
        foe(PAWN, 1, 1)
        mine(ROOK, 2, 0, 0, 0)
        mine(KNIGHT, 1, 2)
        mine(PAWN, 2, 3)
        aim(1, 2, 2, 0, faint = true)
    },

    // Special moves.
    "promotion" to Diagram(SPECIAL) {
        flash(1, 0)
        mine(QUEEN, 1, 0, 1, 1)
        foe(KING, 2, 2)
    },
    "underPromotion" to Diagram(SPECIAL) {
        flash(1, 0)
        mine(KNIGHT, 1, 0, 1, 1)
        foe(KING, 0, 2)
        aim(1, 0, 0, 2)
    },
    "castling" to Diagram(SPECIAL) {
        mine(ROOK, 1, 2, 3, 2)
        mine(KING, 2, 2, 0, 2)
        aim(0, 1, 2, 1, short = 0f)
        aim(2, 0, 0, 0, faint = true, short = 0f)
    },
    "enPassant" to Diagram(SPECIAL) {
        foe(PAWN, 2, 1, 2, -1)
        mine(PAWN, 1, 1)
        aim(1, 1, 2, 0, short = 0f)
    },
)
