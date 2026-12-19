package app.notchess.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Piece
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.play.Premoves
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.Inter
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Arrow drawn on the board (move idea, threat…). */
data class BoardArrow(val from: Int, val to: Int, val color: Color)

/** Squares of the moves queued in advance. */
private val PremoveColor = Color(0xFFB0413E)

/** Badge in the corner of a square ("??", "!", "★"). */
data class BoardBadge(val square: Int, val symbol: String, val color: Color, val ink: Color = Color.White)

/** Tint blended into a square's color. */
data class SquareTint(val square: Int, val color: Color, val amount: Float)

/**
 * Whether boards show their coordinates (the player's setting), provided at the root of
 * the app. A board drawn with `showCoordinates = false` hides them either way.
 */
val LocalBoardCoordinates = staticCompositionLocalOf { true }

/**
 * The board: squares, pieces, coordinates, last move, arrows and badges.
 * Played by tapping (from square, then to square) or by dragging the piece.
 */
@Composable
fun ChessBoard(
    position: Position,
    modifier: Modifier = Modifier,
    orientation: Side = Side.WHITE,
    lastMove: Move? = null,
    arrows: List<BoardArrow> = emptyList(),
    badges: List<BoardBadge> = emptyList(),
    tints: List<SquareTint> = emptyList(),
    /** Side the player may move; null = read-only board. */
    movableSide: Side? = position.sideToMove,
    /** False hides the file and rank letters on this board; true leaves it to [LocalBoardCoordinates]. */
    showCoordinates: Boolean = true,
    cornerRadius: Dp = 14.dp,
    onMove: (Move) -> Unit = {},
    /**
     * Moves queued in advance, drawn on their squares; [position] is then the board as the
     * player sees it with them played (see [Premoves.virtual]).
     */
    premoves: List<Move> = emptyList(),
    /**
     * Queues a move while it is the other side's turn (premove); null: no premoves. The
     * piece's patterns give the squares: blockers and checks are not known yet.
     */
    onPremove: ((Move) -> Unit)? = null,
    /** Drops the queued moves (a tap on an empty square or an opponent's piece). */
    onCancelPremoves: () -> Unit = {},
) {
    val painters = rememberPiecePainters()
    val textMeasurer = rememberTextMeasurer()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coordinates = showCoordinates && LocalBoardCoordinates.current
    val boardDescription = tr("Chessboard", "Échiquier")

    var selected by remember { mutableStateOf<Int?>(null) }
    var dragFrom by remember { mutableStateOf<Int?>(null) }
    var dragPoint by remember { mutableStateOf(Offset.Zero) }
    var pendingPromotion by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Animates the last move when the position advances by one move (not after a drag and drop).
    // Computed during composition so the piece never shows up at its destination first.
    val memory = remember { BoardMemory() }
    val slideMove: Move? = remember(position) {
        val before = memory.previous
        memory.previous = position
        selected = null
        dragFrom = null
        pendingPromotion = null
        val move = lastMove
        val advanced = before != null && move != null && before.pieceAt(move.from) != null &&
            before.isLegal(move) && before.play(move).toFen() == position.toFen()
        val animate = advanced && !memory.skipNextSlide
        memory.skipNextSlide = false
        if (animate) move else null
    }
    val slide = remember(position) { Animatable(if (slideMove != null) 0f else 1f) }
    LaunchedEffect(position) {
        if (slideMove != null) slide.animateTo(1f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
    }

    val currentPosition by rememberUpdatedState(position)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentMovable by rememberUpdatedState(movableSide)
    val currentOnPremove by rememberUpdatedState(onPremove)
    val currentOnCancelPremoves by rememberUpdatedState(onCancelPremoves)
    val currentPremoves by rememberUpdatedState(premoves)

    /** True when the player picks moves ahead, the other side being to move. */
    fun premoving(side: Side): Boolean = currentOnPremove != null && currentPosition.sideToMove != side

    fun targetsOf(from: Int, side: Side): Set<Int> {
        val pos = currentPosition
        return if (premoving(side)) {
            Premoves.targets(pos, from, side, pos.castlingRights)
        } else {
            pos.legalMovesFrom(from).map { it.to }.toSet()
        }
    }

    fun tryMove(from: Int, to: Int, dragged: Boolean): Boolean {
        val pos = currentPosition
        val side = currentMovable
        if (side != null && premoving(side)) {
            if (to !in Premoves.targets(pos, from, side, pos.castlingRights)) return false
            memory.skipNextSlide = true
            selected = null
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnPremove?.invoke(Premoves.move(pos, from, to))
            return true
        }
        val candidates = pos.legalMoves.filter { it.from == from && it.to == to }
        if (candidates.isEmpty()) return false
        if (candidates.size > 1 || pos.needsPromotion(from, to)) {
            pendingPromotion = from to to
            return true
        }
        memory.skipNextSlide = dragged
        selected = null
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnMove(candidates.first())
        return true
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(cornerRadius))
            .semantics { contentDescription = boardDescription },
    ) {
        val boardPx = with(density) { maxWidth.toPx() }
        val sq = boardPx / 8f
        val labels = remember(sq, density) { coordinateLabels(textMeasurer, sq, density) }

        fun squareAt(p: Offset): Int? {
            val col = (p.x / sq).toInt()
            val row = (p.y / sq).toInt()
            if (col !in 0..7 || row !in 0..7 || p.x < 0 || p.y < 0) return null
            return if (orientation == Side.WHITE) Squares.of(col, 7 - row) else Squares.of(7 - col, row)
        }

        fun origin(square: Int): Offset {
            val f = Squares.file(square)
            val r = Squares.rank(square)
            val col = if (orientation == Side.WHITE) f else 7 - f
            val row = if (orientation == Side.WHITE) 7 - r else r
            return Offset(col * sq, row * sq)
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(orientation, sq) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val side = currentMovable ?: return@awaitEachGesture
                        if (pendingPromotion != null) return@awaitEachGesture
                        val pos = currentPosition
                        val start = squareAt(down.position) ?: return@awaitEachGesture
                        val startPiece = pos.pieceAt(start)
                        val ahead = premoving(side)
                        val ownPiece = startPiece != null && startPiece.side == side && (pos.sideToMove == side || ahead)
                        val wasSelected = selected

                        // Tapping a valid destination square plays the move right away.
                        if (wasSelected != null && wasSelected != start && !ownPiece) {
                            tryMove(wasSelected, start, dragged = false)
                            if (selected == wasSelected) selected = null
                            return@awaitEachGesture
                        }
                        if (!ownPiece) {
                            selected = null
                            if (currentPremoves.isNotEmpty()) currentOnCancelPremoves()
                            return@awaitEachGesture
                        }
                        selected = start

                        var dragging = false
                        var last = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            last = change.position
                            if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragging = true
                                dragFrom = start
                            }
                            if (dragging) {
                                dragPoint = change.position
                                change.consume()
                            }
                            if (!change.pressed) break
                        }
                        if (dragging) {
                            dragFrom = null
                            val target = squareAt(last)
                            if (target != null && target != start) tryMove(start, target, dragged = true)
                        } else if (wasSelected == start) {
                            selected = null
                        }
                    }
                },
        ) {
            val pos = position
            val anim = slideMove
            val progress = slide.value
            val legalTargets = selected?.let { s -> movableSide?.let { targetsOf(s, it) } } ?: emptySet()
            val premoveSquares = premoves.flatMap { listOf(it.from, it.to) }.toSet()
            val checkSquare = if (pos.inCheck) pos.kingSquare(pos.sideToMove) else -1

            // Squares and highlights.
            for (square in 0 until 64) {
                val o = origin(square)
                val light = Squares.isLight(square)
                var color = if (light) Arcade.BoardLight else Arcade.BoardDark
                if (lastMove != null && (square == lastMove.from || square == lastMove.to)) {
                    // On a blue square a light blend would look grey: blend more.
                    color = lerp(color, Arcade.LastMove, if (light) 0.42f else 0.62f)
                }
                tints.filter { it.square == square }.forEach { color = lerp(color, it.color, it.amount) }
                if (square in premoveSquares) color = lerp(color, PremoveColor, if (light) 0.5f else 0.62f)
                if (square == selected) color = lerp(color, Arcade.Coral, 0.6f)
                drawRect(color, topLeft = o, size = Size(sq, sq))
                if (square == checkSquare) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(Arcade.Red, Arcade.Red.copy(alpha = 0.55f), Color.Transparent),
                            center = o + Offset(sq / 2, sq / 2),
                            radius = sq * 0.62f,
                        ),
                        topLeft = o,
                        size = Size(sq, sq),
                    )
                }
            }

            if (coordinates) drawCoordinates(labels, sq, orientation)

            // Pieces.
            for (square in 0 until 64) {
                val piece = pos.pieceAt(square) ?: continue
                if (square == dragFrom) continue
                var o = origin(square)
                if (anim != null && square == anim.to && progress < 1f) {
                    val from = origin(anim.from)
                    o = Offset(from.x + (o.x - from.x) * progress, from.y + (o.y - from.y) * progress)
                }
                drawPiece(painters.getValue(piece), o, sq)
            }

            // Possible moves of the selected piece.
            val hint = Arcade.Ink.copy(alpha = 0.24f)
            for (t in legalTargets) {
                val c = origin(t) + Offset(sq / 2, sq / 2)
                if (pos.pieceAt(t) != null) {
                    drawCircle(hint, radius = sq * 0.455f, center = c, style = Stroke(width = sq * 0.085f))
                } else {
                    drawCircle(hint, radius = sq * 0.15f, center = c)
                }
            }

            arrows.forEach { drawArrow(it, origin(it.from), origin(it.to), sq) }
            badges.forEach { drawBadge(it, origin(it.square), sq, boardPx, textMeasurer) }

            // Piece being dragged, slightly enlarged and above the finger.
            dragFrom?.let { from ->
                pos.pieceAt(from)?.let { piece ->
                    squareAt(dragPoint)?.let { hover ->
                        drawCircle(Color.White.copy(alpha = 0.28f), radius = sq * 0.75f, center = origin(hover) + Offset(sq / 2, sq / 2))
                    }
                    val size = sq * 1.25f
                    drawPiece(painters.getValue(piece), Offset(dragPoint.x - size / 2, dragPoint.y - size * 0.75f), size)
                }
            }
        }

        pendingPromotion?.let { (from, to) ->
            val side = position.pieceAt(from)?.side ?: Side.WHITE
            PromotionPicker(
                side = side,
                origin = origin(to),
                squarePx = sq,
                towardBottom = origin(to).y < sq,
                painters = painters,
                onPick = { type ->
                    pendingPromotion = null
                    selected = null
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnMove(Move(from, to, type))
                },
                onCancel = { pendingPromotion = null },
            )
        }
    }
}

@Composable
private fun PromotionPicker(
    side: Side,
    origin: Offset,
    squarePx: Float,
    towardBottom: Boolean,
    painters: Map<Piece, VectorPainter>,
    onPick: (PieceType) -> Unit,
    onCancel: () -> Unit,
) {
    val density = LocalDensity.current
    val sqDp = with(density) { squarePx.toDp() }
    val choices = listOf(PieceType.QUEEN, PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP)
    val language = LocalLanguage.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
    ) {
        choices.forEachIndexed { i, type ->
            val y = if (towardBottom) origin.y + i * squarePx else origin.y - i * squarePx
            val description = language.pick("Promote to ${pieceName(type, language)}", "Promouvoir en ${pieceName(type, language)}")
            Box(
                Modifier
                    .offset { IntOffset(origin.x.roundToInt(), y.roundToInt()) }
                    .size(sqDp)
                    .padding(sqDp * 0.04f)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (i == 0) Arcade.Coral else Arcade.Text)
                    .clickable { onPick(type) }
                    .semantics { contentDescription = description },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawPiece(painters.getValue(Piece.of(type, side)), Offset(size.width * 0.06f, size.height * 0.06f), size.width * 0.88f)
                }
            }
        }
    }
}

/** Name of a piece, in lower case, in [language]. */
private fun pieceName(type: PieceType, language: Language) = when (type) {
    PieceType.QUEEN -> language.pick("queen", "dame")
    PieceType.ROOK -> language.pick("rook", "tour")
    PieceType.BISHOP -> language.pick("bishop", "fou")
    PieceType.KNIGHT -> language.pick("knight", "cavalier")
    PieceType.KING -> language.pick("king", "roi")
    PieceType.PAWN -> language.pick("pawn", "pion")
}

/** Board memory between compositions (outside observed state). */
private class BoardMemory {
    var previous: Position? = null
    var skipNextSlide = false
}

/** The 12 piece painters, created once per composition. */
@Composable
fun rememberPiecePainters(): Map<Piece, VectorPainter> {
    fun vector(piece: Piece): ImageVector {
        val white = piece.side == Side.WHITE
        return when (piece.type) {
            PieceType.KING -> if (white) PieceVectors.WhiteKing else PieceVectors.BlackKing
            PieceType.QUEEN -> if (white) PieceVectors.WhiteQueen else PieceVectors.BlackQueen
            PieceType.ROOK -> if (white) PieceVectors.WhiteRook else PieceVectors.BlackRook
            PieceType.BISHOP -> if (white) PieceVectors.WhiteBishop else PieceVectors.BlackBishop
            PieceType.KNIGHT -> if (white) PieceVectors.WhiteKnight else PieceVectors.BlackKnight
            PieceType.PAWN -> if (white) PieceVectors.WhitePawn else PieceVectors.BlackPawn
        }
    }
    val result = LinkedHashMap<Piece, VectorPainter>()
    for (side in Side.entries) {
        for (type in PieceType.entries) {
            val piece = Piece.of(type, side)
            result[piece] = rememberVectorPainter(vector(piece))
        }
    }
    return result
}

/** Draws a piece in a square of side [size] whose top-left corner is [topLeft]. */
fun DrawScope.drawPiece(painter: VectorPainter, topLeft: Offset, size: Float) {
    val inset = size * 0.02f
    translate(topLeft.x + inset, topLeft.y + inset) {
        with(painter) { draw(Size(size - 2 * inset, size - 2 * inset)) }
    }
}

private class CoordinateLabels(val files: List<TextLayoutResult>, val ranks: List<TextLayoutResult>, val filesDark: List<TextLayoutResult>, val ranksDark: List<TextLayoutResult>)

private fun coordinateLabels(measurer: TextMeasurer, sq: Float, density: Density): CoordinateLabels {
    // Size derived from the square size, whatever the phone's font scale.
    val fontSize = with(density) { (sq * 0.215f).toSp() }
    fun style(color: Color) = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = fontSize, color = color)
    fun measure(text: String, color: Color) = measurer.measure(text, style(color))
    return CoordinateLabels(
        files = ('a'..'h').map { measure(it.toString(), Arcade.BoardDark) },
        ranks = ('1'..'8').map { measure(it.toString(), Arcade.BoardDark) },
        filesDark = ('a'..'h').map { measure(it.toString(), Arcade.BoardLight) },
        ranksDark = ('1'..'8').map { measure(it.toString(), Arcade.BoardLight) },
    )
}

/** Letters on the bottom rank, digits on the left file, in the opposite square color. */
private fun DrawScope.drawCoordinates(labels: CoordinateLabels, sq: Float, orientation: Side) {
    for (col in 0..7) {
        val file = if (orientation == Side.WHITE) col else 7 - col
        val rank = if (orientation == Side.WHITE) 0 else 7
        val light = Squares.isLight(Squares.of(file, rank))
        val layout = if (light) labels.files[file] else labels.filesDark[file]
        drawText(layout, topLeft = Offset((col + 1) * sq - sq * 0.06f - layout.size.width, 8 * sq - sq * 0.04f - layout.size.height))
    }
    for (row in 0..7) {
        val rank = if (orientation == Side.WHITE) 7 - row else row
        val file = if (orientation == Side.WHITE) 0 else 7
        val light = Squares.isLight(Squares.of(file, rank))
        val layout = if (light) labels.ranks[rank] else labels.ranksDark[rank]
        drawText(layout, topLeft = Offset(sq * 0.05f, row * sq + sq * 0.03f))
    }
}

private fun DrawScope.drawArrow(arrow: BoardArrow, fromOrigin: Offset, toOrigin: Offset, sq: Float) {
    val a = fromOrigin + Offset(sq / 2, sq / 2)
    val b = toOrigin + Offset(sq / 2, sq / 2)
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy)
    if (len < 1f) return
    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val tip = Offset(b.x - ux * sq * 0.176f, b.y - uy * sq * 0.176f)
    val headLen = sq * 0.52f
    val headHalf = sq * 0.29f
    val shaftHalf = sq * 0.128f
    val start = Offset(a.x + ux * sq * 0.12f, a.y + uy * sq * 0.12f)
    val neck = Offset(tip.x - ux * headLen, tip.y - uy * headLen)
    val path = Path().apply {
        moveTo(start.x + nx * shaftHalf, start.y + ny * shaftHalf)
        lineTo(neck.x + nx * shaftHalf, neck.y + ny * shaftHalf)
        lineTo(neck.x + nx * headHalf, neck.y + ny * headHalf)
        lineTo(tip.x, tip.y)
        lineTo(neck.x - nx * headHalf, neck.y - ny * headHalf)
        lineTo(neck.x - nx * shaftHalf, neck.y - ny * shaftHalf)
        lineTo(start.x - nx * shaftHalf, start.y - ny * shaftHalf)
        close()
    }
    drawPath(path, arrow.color.copy(alpha = 0.88f))
    drawCircle(arrow.color.copy(alpha = 0.88f), radius = shaftHalf, center = start)
}

private fun DrawScope.drawBadge(
    badge: BoardBadge,
    o: Offset,
    sq: Float,
    boardPx: Float,
    measurer: TextMeasurer,
) {
    val radius = sq * 0.272f
    val cx = min(o.x + sq - sq * 0.096f, boardPx - sq * 0.296f)
    val cy = max(o.y + sq * 0.096f, sq * 0.296f)
    val center = Offset(cx, cy)
    drawCircle(Color.Black.copy(alpha = 0.35f), radius = radius + sq * 0.05f, center = center + Offset(0f, sq * 0.035f))
    drawCircle(Color.White, radius = radius + sq * 0.04f, center = center)
    drawCircle(badge.color, radius = radius, center = center)
    drawBadgeMark(badge.symbol, center, radius, badge.ink, measurer)
}
