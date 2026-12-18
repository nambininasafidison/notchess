package app.notchess.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.notchess.ui.theme.Inter

/** Marks drawn as shapes rather than letters: a thumb up ("excellent"), an open book ("book move"). */
const val MARK_THUMB = "👍"
const val MARK_BOOK = "📖"

/**
 * The mark of a badge inside its circle (centre [center], radius [radius]): the shapes for
 * [MARK_THUMB] and [MARK_BOOK], the text itself for the others ("!!", "?", "★"…).
 */
fun DrawScope.drawBadgeMark(symbol: String, center: Offset, radius: Float, ink: Color, measurer: TextMeasurer) {
    when (symbol) {
        MARK_THUMB -> drawThumb(center, radius, ink)
        MARK_BOOK -> drawBook(center, radius, ink)
        else -> {
            val layout = measurer.measure(
                symbol,
                TextStyle(fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = (radius * 0.95f).toSp(), color = ink, letterSpacing = (-0.3).sp),
            )
            drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
        }
    }
}

private fun DrawScope.drawThumb(c: Offset, r: Float, ink: Color) {
    val u = r / 10f
    // The cuff, the fist, then the thumb raised.
    drawRoundRect(ink, topLeft = Offset(c.x - 5.6f * u, c.y - 1.2f * u), size = Size(2.4f * u, 6.4f * u), cornerRadius = CornerRadius(0.6f * u))
    drawRoundRect(ink, topLeft = Offset(c.x - 2.4f * u, c.y - 1.6f * u), size = Size(7.4f * u, 6.8f * u), cornerRadius = CornerRadius(1.6f * u))
    rotate(degrees = 18f, pivot = Offset(c.x - 0.6f * u, c.y - 1.4f * u)) {
        drawRoundRect(ink, topLeft = Offset(c.x - 1.8f * u, c.y - 6.4f * u), size = Size(2.8f * u, 5.6f * u), cornerRadius = CornerRadius(1.4f * u))
    }
}

private fun DrawScope.drawBook(c: Offset, r: Float, ink: Color) {
    val u = r / 10f
    val left = Path().apply {
        moveTo(c.x - 0.5f * u, c.y - 3.4f * u)
        lineTo(c.x - 5.6f * u, c.y - 4.6f * u)
        lineTo(c.x - 5.6f * u, c.y + 3.6f * u)
        lineTo(c.x - 0.5f * u, c.y + 4.8f * u)
        close()
    }
    val right = Path().apply {
        moveTo(c.x + 0.5f * u, c.y - 3.4f * u)
        lineTo(c.x + 5.6f * u, c.y - 4.6f * u)
        lineTo(c.x + 5.6f * u, c.y + 3.6f * u)
        lineTo(c.x + 0.5f * u, c.y + 4.8f * u)
        close()
    }
    drawPath(left, ink)
    drawPath(right, ink)
}

/** A round badge with its mark, outside a board (move lists, counts, the coach's note). */
@Composable
fun BadgeIcon(symbol: String, color: Color, ink: Color, description: String?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.semantics { if (description != null) contentDescription = description }) {
        val radius = size.minDimension / 2f
        drawCircle(color, radius = radius, center = center)
        drawBadgeMark(symbol, center, radius, ink, measurer)
    }
}
