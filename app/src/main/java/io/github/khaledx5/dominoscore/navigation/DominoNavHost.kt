package io.github.khaledx5.dominoscore.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.khaledx5.dominoscore.ui.credits.CreditsScreen
import io.github.khaledx5.dominoscore.ui.game.GameScreen
import io.github.khaledx5.dominoscore.ui.game.MovesScreen
import io.github.khaledx5.dominoscore.ui.history.GameDetailScreen
import io.github.khaledx5.dominoscore.ui.history.HistoryScreen
import io.github.khaledx5.dominoscore.ui.history.PlayerCardScreen
import io.github.khaledx5.dominoscore.ui.home.HomeScreen
import io.github.khaledx5.dominoscore.ui.race.RaceReplayScreen
import io.github.khaledx5.dominoscore.ui.race.ScoreRaceScreen
import io.github.khaledx5.dominoscore.ui.results.RoundResultsScreen
import io.github.khaledx5.dominoscore.ui.setup.SetupScreen
import io.github.khaledx5.dominoscore.ui.summary.SummaryScreen
import io.github.khaledx5.dominoscore.ui.theme.Motion
import kotlinx.serialization.Serializable

/** Type-safe destinations: arguments are checked by the compiler instead of being built into route strings. */
@Serializable
data object HomeDestination

@Serializable
data object SetupDestination

@Serializable
data object GameDestination

/** Every move of the game in progress, newest first. */
@Serializable
data object MovesDestination

@Serializable
data object HistoryDestination

/** The people thanked for ideas and for helping the app reach the store. */
@Serializable
data object CreditsDestination

/** The rounds of one past game. */
@Serializable
data class GameDetailDestination(val gameId: Long)

@Serializable
data class PlayerCardDestination(val profileId: Long, val playerCount: Int)

/** The score race of one game: live during play, and kept for every finished game. */
@Serializable
data class RaceDestination(val gameId: Long)

/** The race played again move by move, for the whole game or the [round] picked on the race screen. */
@Serializable
data class RaceReplayDestination(val gameId: Long, val round: Int? = null)

/** The celebration and final rankings of a finished game. */
@Serializable
data class SummaryDestination(val gameId: Long)

/** The standings after [roundNumber] ended. The game itself goes on, so Continue just returns to it. */
@Serializable
data class RoundResultsDestination(val roundNumber: Int)

@Composable
fun DominoNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    launchTarget: LaunchTarget? = null,
    onLaunchHandle: () -> Unit = {},
) {
    NavHost(navController = navController, startDestination = HomeDestination, modifier = modifier) {
        composable<HomeDestination> {
            HomeScreen(
                onNewGame = { navController.navigate(SetupDestination) },
                onContinueGame = { navController.navigate(GameDestination) },
                onOpenHistory = { navController.navigate(HistoryDestination) },
                onOpenCredits = { navController.navigate(CreditsDestination) },
            )
        }
        composable<CreditsDestination> {
            CreditsScreen(onBack = { navController.popBackStack() })
        }
        composable<MovesDestination> {
            MovesScreen(
                onBack = { navController.popBackStack() },
                onGameClose = { navController.popBackStack(HomeDestination, inclusive = false) },
            )
        }
        composable<HistoryDestination> {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onOpenGame = { navController.navigate(GameDetailDestination(it)) },
                onOpenPlayer = { profileId, playerCount ->
                    navController.navigate(PlayerCardDestination(profileId, playerCount))
                },
            )
        }
        composable<PlayerCardDestination> {
            PlayerCardScreen(onBack = { navController.popBackStack() })
        }
        composable<GameDetailDestination> {
            val gameId = it.toRoute<GameDetailDestination>().gameId
            GameDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenRace = { navController.navigate(RaceDestination(gameId)) },
                onReplayRace = { navController.navigate(RaceReplayDestination(gameId)) },
            )
        }
        composable<SetupDestination> {
            SetupScreen(
                onBack = { navController.popBackStack() },
                onGameStart = {
                    navController.navigate(GameDestination) { popUpTo(HomeDestination) }
                },
            )
        }
        composable<GameDestination> {
            GameScreen(
                onBack = { navController.popBackStack() },
                onGameClose = { navController.popBackStack(HomeDestination, inclusive = false) },
                onShowRoundResults = { navController.navigate(RoundResultsDestination(it)) },
                onSeeAllMoves = { navController.navigate(MovesDestination) },
                onOpenRace = { navController.navigate(RaceDestination(it)) },
                onCelebrate = { gameId ->
                    navController.navigate(SummaryDestination(gameId)) { popUpTo(HomeDestination) }
                },
            )
        }
        composable<RaceDestination> { entry ->
            val gameId = entry.toRoute<RaceDestination>().gameId
            ScoreRaceScreen(
                onBack = { navController.popBackStack() },
                onReplay = { round -> navController.navigate(RaceReplayDestination(gameId, round)) },
            )
        }
        composable<RaceReplayDestination> {
            RaceReplayScreen(onBack = { navController.popBackStack() })
        }
        composable<SummaryDestination>(enterTransition = { fadeIn(tween(Motion.SHEET_MS)) }) {
            val gameId = it.toRoute<SummaryDestination>().gameId
            SummaryScreen(
                onOpenRace = { navController.navigate(RaceDestination(gameId)) },
                onReplayRace = { navController.navigate(RaceReplayDestination(gameId)) },
                onClose = { navController.popBackStack(HomeDestination, inclusive = false) },
                onOpenGame = { navController.navigate(GameDestination) { popUpTo(HomeDestination) } },
                onNewGame = { navController.navigate(SetupDestination) { popUpTo(HomeDestination) } },
            )
        }
        composable<RoundResultsDestination>(
            enterTransition = { slideInVertically(tween(Motion.SHEET_MS)) { it } + fadeIn() },
            exitTransition = { fadeOut(tween(Motion.QUICK_MS)) },
            popExitTransition = { slideOutVertically(tween(Motion.SHEET_MS)) { it } + fadeOut() },
        ) {
            RoundResultsScreen(
                onContinue = { navController.popBackStack() },
                onGameClose = { navController.popBackStack(HomeDestination, inclusive = false) },
            )
        }
    }
    // After NavHost, so its graph is set before the effect navigates.
    OpenLaunchTarget(navController = navController, launchTarget = launchTarget, onLaunchHandle = onLaunchHandle)
}

/**
 * Opens the screen a widget tap asked for, on top of Home so Back still leads there. The game
 * screen goes back to Home by itself when no game is in progress any more.
 */
@Composable
private fun OpenLaunchTarget(
    navController: NavHostController,
    launchTarget: LaunchTarget?,
    onLaunchHandle: () -> Unit,
) {
    val currentOnLaunchHandle by rememberUpdatedState(onLaunchHandle)
    LaunchedEffect(launchTarget) {
        val destination: Any = when (launchTarget) {
            LaunchTarget.GAME -> GameDestination
            LaunchTarget.NEW_GAME -> SetupDestination
            null -> return@LaunchedEffect
        }
        navController.navigate(destination) {
            popUpTo(HomeDestination)
            launchSingleTop = true
        }
        currentOnLaunchHandle()
    }
}
