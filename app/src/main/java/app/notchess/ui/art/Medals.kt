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
import app.notchess.ui.journey.NightPalette
import app.notchess.ui.journey.walker
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors

/** The medal of world [number], with the piece that walks there. */
@Composable
internal fun WorldMedal(number: Int, modifier: Modifier = Modifier, piece: ArtPiece = walker(number)) {
    ArtPicture(WorldColors.of(number), NightPalette, modifier.popIn()) { medal(number, piece) }
}

/** An exercise's [score]; between golden laurels when it is [perfect]. */
@Composable
internal fun ScoreMedal(score: String, perfect: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(if (perfect) 170.dp else 112.dp), contentAlignment = Alignment.Center) {
        if (perfect) {
            ArtPicture(WorldColors.of(SCORE_WORLD), NightPalette, Modifier.fillMaxSize()) {
                laurel(cx, 50f, 40f, GoldTones)
                glints(cx, 46f, 44f, 38f, 8, 23, tones.warm, 3.6f)
            }
        }
        Box(
            Modifier
                .size(112.dp)
                .popIn()
                .clip(CircleShape)
                .background(if (perfect) Arcade.Green else Arcade.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Text(score, style = ArcadeType.Display, color = if (perfect) Color.White else Arcade.Text)
        }
    }
}

/** The world whose colours light a perfect score: a green one, as its disc. */
private const val SCORE_WORLD = 8
