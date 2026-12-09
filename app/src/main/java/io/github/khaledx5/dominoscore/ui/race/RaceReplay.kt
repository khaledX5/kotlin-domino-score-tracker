package io.github.khaledx5.dominoscore.ui.race

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.RaceMove
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.ui.history.Loading
import io.github.khaledx5.dominoscore.ui.history.ScreenScaffold
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Motion
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers
import io.github.khaledx5.dominoscore.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** "Replay the race": the game (or one round) played again move by move, like a short film. */
@Composable
fun RaceReplayScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScoreRaceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) { viewModel.prepareTicks() }
    ScreenScaffold(
        title = stringResource(R.string.race_replay_title),
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            ScoreRaceUiState.Loading -> Loading(padding)

            ScoreRaceUiState.Missing -> LaunchedEffect(Unit) { currentOnBack() }

            is ScoreRaceUiState.Ready -> RaceReplayContent(
                race = current.race,
                steps = current.steps,
                onMovePlay = { viewModel.onReplayMove(it.points) },
                contentPadding = padding,
            )
        }
    }
}

/**
 * The replay itself. Big, plain controls so anyone at the table can use it: play / pause, one move
 * back or forward, from the start, double speed, and a slider to jump anywhere. The card says what
 * each move did and the list under it who is where. While it plays, [onMovePlay] hears every
 * move as it shows (the screen clicks on it); stepping by hand stays silent.
 */
@Composable
fun RaceReplayContent(
    race: ScoreRace,
    steps: IntRange,
    modifier: Modifier = Modifier,
    onMovePlay: (RaceMove) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    val currentOnMovePlay by rememberUpdatedState(onMovePlay)
    var step by rememberSaveable(steps.first, steps.last) { mutableIntStateOf(steps.first) }
    var playing by rememberSaveable { mutableStateOf(false) }
    var fast by rememberSaveable { mutableStateOf(false) }
    val shown = step.coerceIn(steps)

    LaunchedEffect(playing, fast, steps) {
        if (!playing) return@LaunchedEffect
        playSteps(from = step, last = steps.last, intervalMs = if (fast) FAST_MOVE_MS else MOVE_MS) {
            step = it
            currentOnMovePlay(race.move(it))
        }
        playing = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RaceCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    text = if (shown == steps.first) {
                        pluralStringResource(
                            R.plurals.race_replay_ready,
                            steps.last - steps.first,
                            steps.last - steps.first,
                        )
                    } else {
                        stringResource(R.string.race_replay_progress, shown - steps.first, steps.last - steps.first)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                ScoreRaceChart(
                    race = race,
                    steps = steps,
                    description = stringResource(R.string.race_chart_description, standingsText(race, shown)),
                    focus = ChartFocus(cursor = shown.takeIf { it > steps.first }),
                    upTo = shown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT),
                )
                val selection = if (shown >
                    steps.first
                ) {
                    RaceSelection(race.move(shown).playerId, shown)
                } else {
                    RaceSelection()
                }
                ReplayBanner(race, shown)
                RaceMoveCard(race, selection)
            }
        }
        ReplayControls(
            steps = steps,
            step = shown,
            playing = playing,
            fast = fast,
            onStep = {
                playing = false
                step = it
            },
            onPlay = {
                if (!playing && shown == steps.last) step = steps.first
                playing = !playing
            },
            onToggleSpeed = { fast = !fast },
        )
        RaceCard { ReplayStandings(race, shown) }
    }
}

@Composable
private fun ReplayControls(
    steps: IntRange,
    step: Int,
    playing: Boolean,
    fast: Boolean,
    onStep: (Int) -> Unit,
    onPlay: () -> Unit,
    onToggleSpeed: () -> Unit,
) {
    // Time runs left to right on the chart, so the controls do too, in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
            if (steps.last - steps.first > 1) {
                Slider(
                    value = step.toFloat(),
                    onValueChange = { onStep(it.roundToInt()) },
                    valueRange = steps.first.toFloat()..steps.last.toFloat(),
                    steps = steps.last - steps.first - 1,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlButton(R.drawable.ic_replay, stringResource(R.string.race_restart)) { onStep(steps.first) }
                ControlButton(R.drawable.ic_skip_previous, stringResource(R.string.race_previous_move)) {
                    onStep((step - 1).coerceAtLeast(steps.first))
                }
                val playLabel = stringResource(if (playing) R.string.race_pause else R.string.race_play)
                FilledIconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(PLAY_SIZE)
                        .semantics { contentDescription = playLabel },
                ) {
                    Icon(
                        painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                        contentDescription = null,
                    )
                }
                ControlButton(R.drawable.ic_skip_next, stringResource(R.string.race_next_move)) {
                    onStep((step + 1).coerceAtMost(steps.last))
                }
                val speedLabel = stringResource(R.string.race_speed)
                TextButton(onClick = onToggleSpeed, modifier = Modifier.semantics { contentDescription = speedLabel }) {
                    Text(
                        text = stringResource(if (fast) R.string.race_speed_fast else R.string.race_speed_normal),
                        style = MaterialTheme.typography.titleMedium.forNumbers(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Icon(painterResource(icon), contentDescription = null)
    }
}

/** Who is where after [step], with shared places for equal scores. */
@Composable
private fun ReplayStandings(race: ScoreRace, step: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.race_standings), style = MaterialTheme.typography.titleMedium)
        race.players.sortedByDescending { race.scoreOf(it.id, step) }.forEach { player ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Text(
                    text = stringResource(R.string.rank_number, race.rankAt(player.id, step)),
                    style = MaterialTheme.typography.bodyMedium.forNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PlayerDot(race, player.id)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(player.name.value, style = MaterialTheme.typography.bodyLarge)
                    ScoreBar(race, player.id, step)
                }
                Text(
                    text = race.scoreOf(player.id, step).toString(),
                    style = MaterialTheme.typography.titleMedium.forNumbers(),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** A gold line when [step] is the move that won the game or changed the leader. */
@Composable
private fun ReplayBanner(race: ScoreRace, step: Int) {
    val text = when (step) {
        race.winningStep -> race.winnerId?.let { stringResource(R.string.race_banner_win, race.player(it).name.value) }

        in race.leadChanges -> race.leaderAt(step)?.let {
            stringResource(R.string.race_banner_lead, race.player(it).name.value)
        }

        else -> null
    } ?: return
    val colors = DominoThemeExtras.gameColors
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.kingContainer, MaterialTheme.shapes.medium)
            .border(1.dp, colors.king, MaterialTheme.shapes.medium)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    )
}

/** How far a player is on the way to the target after [step], in their own color. */
@Composable
private fun ScoreBar(race: ScoreRace, playerId: PlayerId, step: Int) {
    val goal = maxOf(race.targetAt(step), race.scoresAt(step).values.max(), 1)
    val fraction by animateFloatAsState(
        targetValue = race.scoreOf(playerId, step).coerceAtLeast(0).toFloat() / goal,
        animationSpec = if (rememberReducedMotion()) snap() else tween(Motion.SHEET_MS),
        label = "scoreBar",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(BAR_HEIGHT)
                .background(raceColor(race, playerId), CircleShape),
        )
    }
}

/** Shows the next move every [intervalMs] until [last], then returns. Stopped by cancelling. */
internal suspend fun playSteps(from: Int, last: Int, intervalMs: Long, onStep: (Int) -> Unit) {
    for (next in from + 1..last) {
        delay(intervalMs)
        onStep(next)
    }
}

internal fun standingsText(race: ScoreRace, step: Int): String =
    race.players.sortedByDescending { race.scoreOf(it.id, step) }
        .joinToString { "${it.name.value} ${race.scoreOf(it.id, step)}" }

internal const val MOVE_MS = 1_200L
internal const val FAST_MOVE_MS = 500L
private val CHART_HEIGHT = 240.dp
private val PLAY_SIZE = 64.dp
private val BAR_HEIGHT = 6.dp
