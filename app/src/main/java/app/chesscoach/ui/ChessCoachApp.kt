package app.chesscoach.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chesscoach.data.AppServices
import app.chesscoach.ui.coach.CoachScreen
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.game.GameScreen
import app.chesscoach.ui.journey.JourneyScreen
import app.chesscoach.ui.play.FreeBoardScreen
import app.chesscoach.ui.play.PlayScreen
import app.chesscoach.ui.puzzles.PuzzleScreen
import app.chesscoach.ui.reviews.ReviewsScreen
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

enum class Tab(val label: String, val icon: ImageVector) {
    JOURNEY("Parcours", AppIcons.Map),
    PLAY("Jouer", AppIcons.Board),
    TACTICS("Tactiques", AppIcons.Target),
    REVIEWS("Révisions", AppIcons.Review),
    COACH("Coach", AppIcons.Trend),
}

/** Full-screen view shown on top of the tabs. */
enum class Overlay { NONE, FREE_BOARD, GAME }

/** App root: four tabs, with the free board or the game full screen on top. */
@Composable
fun ChessCoachApp(services: AppServices) {
    var tab by rememberSaveable { mutableStateOf(Tab.JOURNEY) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.NONE) }
    val profiles = services.profiles
    val profile = profiles.profile

    PlatformBackHandler(enabled = overlay != Overlay.NONE) { overlay = Overlay.NONE }
    PlatformBackHandler(enabled = overlay == Overlay.NONE && tab != Tab.JOURNEY) { tab = Tab.JOURNEY }

    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background),
    ) {
        AnimatedContent(
            targetState = overlay,
            transitionSpec = {
                if (targetState != Overlay.NONE) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
                } else {
                    fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "screen",
        ) { shown ->
            when (shown) {
                Overlay.FREE_BOARD -> FreeBoardScreen(onBack = { overlay = Overlay.NONE })
                Overlay.GAME -> GameScreen(services, onBack = { overlay = Overlay.NONE })
                Overlay.NONE -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            Tab.JOURNEY -> JourneyScreen(profile)
                            Tab.PLAY -> PlayScreen(
                                profile = profile,
                                savedGame = profiles.savedGame,
                                nextSide = profiles.nextSide(),
                                onPlay = { overlay = Overlay.GAME },
                                onOpenFreeBoard = { overlay = Overlay.FREE_BOARD },
                            )
                            Tab.TACTICS -> PuzzleScreen(services.puzzles, profiles)
                            Tab.REVIEWS -> ReviewsScreen(profile.reviews, onPlay = { tab = Tab.PLAY })
                            Tab.COACH -> CoachScreen(profile, onOpenJourney = { tab = Tab.JOURNEY })
                        }
                    }
                    BottomNav(selected = tab, onSelect = { tab = it })
                }
            }
        }
    }
}

@Composable
private fun BottomNav(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Arcade.NavBackground)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = Arcade.NavLine)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            for (tab in Tab.entries) {
                val active = tab == selected
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .semantics { this.selected = active }
                        .clickable(role = Role.Tab) { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = null,
                        tint = if (active) Arcade.Coral else Arcade.Inactive,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        tab.label,
                        style = ArcadeType.Label.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (active) Arcade.Text else Arcade.Inactive,
                    )
                }
            }
        }
    }
}
