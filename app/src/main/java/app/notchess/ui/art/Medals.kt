package app.notchess.ui.art

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.notchess.ui.components.popIn
import app.notchess.ui.journey.walker
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors

/** The medal of world [number], with the piece that walks there. */
@Composable
internal fun WorldMedal(number: Int, modifier: Modifier = Modifier, piece: ArtPiece = walker(number)) {
    ArtPicture(WorldColors.of(number), Arcade.palette, modifier.popIn()) { medal(number, piece) }
}

/** An exercise's score, [found] out of [asked], in a laurel whose leaves turn to gold with it. */
@Composable
internal fun ScoreMedal(found: Int, asked: Int, modifier: Modifier = Modifier) {
    val perfect = found == asked
    val share = if (asked == 0) 0f else found.toFloat() / asked
    val night = !Arcade.isLight
    Box(modifier.size(170.dp), contentAlignment = Alignment.Center) {
        ArtPicture(WorldColors.of(SCORE_WORLD), Arcade.palette, Modifier.fillMaxSize()) {
            laurel(cx, 50f, 40f, GoldTones, share, if (night) NightLeaves else DayLeaves)
            if (perfect) glints(cx, 46f, 44f, 38f, 8, 23, tones.warm, 3.6f)
        }
        Box(
            Modifier
                .size(112.dp)
                .popIn()
                .clip(CircleShape)
                .background(if (perfect) Arcade.Green else Arcade.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Text("$found/$asked", style = ArcadeType.Display, color = if (perfect) Color.White else Arcade.Text)
        }
    }
}

/** Leaves still to earn, by day and by night. */
private val DayLeaves = PieceTones(Color(0xFFEFF1FA), Color(0xFFDDE1F1), Color(0xFFCCD2E8), Color(0xFFB9C0DC), Color(0xFF8E97BB))
private val NightLeaves = PieceTones(Color(0xFF515B85), Color(0xFF434C74), Color(0xFF384064), Color(0xFF2D3454), Color(0xFF1C2138))

/** The world whose colours light a perfect score: a green one, as its disc. */
private const val SCORE_WORLD = 8
