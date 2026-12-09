package io.github.khaledx5.dominoscore.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.sound.GameSoundEvent
import io.github.khaledx5.dominoscore.ui.components.StandingRow
import io.github.khaledx5.dominoscore.ui.components.StandingUi
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.Spacing

@Composable
fun GameScreen(
    onBack: () -> Unit,
    onGameClose: () -> Unit,
    onShowRoundResults: (roundNumber: Int) -> Unit,
    onCelebrate: (gameId: Long) -> Unit,
    onSeeAllMoves: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRace: (gameId: Long) -> Unit = {},
    viewModel: GameViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnGameClose by rememberUpdatedState(onGameClose)
    val currentOnShowRoundResults by rememberUpdatedState(onShowRoundResults)
    val currentOnCelebrate by rememberUpdatedState(onCelebrate)

    LaunchedEffect(state) {
        when (val current = state) {
            GameUiState.NoActiveGame -> currentOnGameClose()
            is GameUiState.Finished -> currentOnCelebrate(current.gameId)
            else -> Unit
        }
    }
    val endedRound = (state as? GameUiState.Playing)?.endedRound
    LaunchedEffect(endedRound) {
        if (endedRound != null) {
            currentOnShowRoundResults(endedRound)
            viewModel.onRoundResultsShown()
        }
    }

    when (val current = state) {
        GameUiState.Loading, GameUiState.NoActiveGame, is GameUiState.Finished -> Box(
            modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        is GameUiState.Playing -> {
            GameContent(
                game = current.game,
                music = current.music,
                onBack = onBack,
                onPlayMusic = viewModel::playMusic,
                onPlayCrickets = viewModel::playCrickets,
                onAdd = { viewModel.openScoreEntry(it.playerId, it.name, ScoreOperationType.ADD) },
                onPenalty = { viewModel.openScoreEntry(it.playerId, it.name, ScoreOperationType.PENALTY) },
                onEditTarget = { viewModel.openTargetEdit(current.game.target) },
                onPrimaryAction = { viewModel.onPrimaryAction(current.game.primaryAction) },
                onRename = { viewModel.openRename(it.playerId, it.name) },
                onSeeAllMoves = onSeeAllMoves,
                onOpenRace = { onOpenRace(current.game.gameId) },
                changePlayersEnabled = current.changePlayersEnabled,
                onToggleChangePlayers = viewModel::toggleChangePlayers,
                reaction = current.reaction,
                undo = current.undo,
                onUndo = viewModel::undoLastScore,
                modifier = modifier,
            )
            current.rename?.let { edit ->
                RenameDialog(
                    rename = edit,
                    onTextChange = viewModel::updateRenameText,
                    onConfirm = viewModel::confirmRename,
                    onDismiss = viewModel::dismissRename,
                )
            }
            current.winnerPick?.let { pick ->
                WinnerDialog(
                    pick = pick,
                    onSelect = viewModel::selectWinner,
                    onConfirm = viewModel::confirmWinner,
                    onDismiss = viewModel::dismissWinnerPick,
                )
            }
            current.targetEdit?.let { edit ->
                TargetEditDialog(
                    edit = edit,
                    onTextChange = viewModel::updateTargetText,
                    onConfirm = viewModel::confirmTargetChange,
                    onDismiss = viewModel::dismissTargetEdit,
                )
            }
            current.scoreEntry?.let { entry ->
                ScoreEntrySheet(
                    entry = entry,
                    onAmountChange = viewModel::updateAmount,
                    onQuickAmount = viewModel::submitQuickAmount,
                    onSubmit = viewModel::submitAmount,
                    onDismiss = viewModel::dismissScoreEntry,
                )
                entry.pendingAmount?.let { amount ->
                    ScoreConfirmDialog(
                        playerName = entry.playerName,
                        type = entry.type,
                        amount = amount,
                        currentScore = current.game.players.firstOrNull { it.playerId == entry.playerId }?.score,
                        onConfirm = viewModel::confirmScore,
                        onCancel = viewModel::cancelScore,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameContent(
    game: GameUi,
    music: MusicButtonUi,
    onBack: () -> Unit,
    onPlayMusic: () -> Unit,
    onAdd: (StandingUi) -> Unit,
    onPenalty: (StandingUi) -> Unit,
    onEditTarget: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    onRename: (StandingUi) -> Unit = {},
    onSeeAllMoves: () -> Unit = {},
    onOpenRace: () -> Unit = {},
    changePlayersEnabled: Boolean = false,
    onToggleChangePlayers: () -> Unit = {},
    reaction: GameSoundEvent? = null,
    onPlayCrickets: () -> Unit = {},
    undo: UndoUi? = null,
    onUndo: () -> Unit = {},
) {
    KeepScreenOn()
    val haptics = LocalHapticFeedback.current
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // The target sits in the middle, where every player at the table can read it.
            CenterAlignedTopAppBar(
                title = { TargetChip(target = game.target, onClick = onEditTarget) },
                navigationIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.navigate_back),
                            )
                        }
                        Text(
                            text = stringResource(R.string.game_round, game.roundNumber),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                },
                actions = {
                    if (music.anyVisible) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            if (music.cricketsVisible) {
                                SoundButton(
                                    emoji = stringResource(R.string.game_crickets_emoji),
                                    description = stringResource(R.string.game_crickets),
                                    onClick = onPlayCrickets,
                                )
                            }
                            if (music.laughVisible) {
                                SoundButton(
                                    emoji = stringResource(R.string.game_laugh_emoji),
                                    description = stringResource(R.string.game_laugh),
                                    onClick = onPlayMusic,
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            PrimaryActionButton(
                action = game.primaryAction,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onPrimaryAction()
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            GameList(
                game = game,
                onAdd = onAdd,
                onPenalty = onPenalty,
                onRename = onRename,
                onSeeAllMoves = onSeeAllMoves,
                onOpenRace = onOpenRace,
                changePlayersEnabled = changePlayersEnabled,
                onToggleChangePlayers = onToggleChangePlayers,
            )
            ReactionLabel(
                reaction = reaction,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = Spacing.s),
            )
            UndoBar(undo = undo, onUndo = onUndo, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun GameList(
    game: GameUi,
    onAdd: (StandingUi) -> Unit,
    onPenalty: (StandingUi) -> Unit,
    onRename: (StandingUi) -> Unit,
    onSeeAllMoves: () -> Unit,
    onOpenRace: () -> Unit,
    changePlayersEnabled: Boolean,
    onToggleChangePlayers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        item(key = "changePlayers") {
            ChangePlayersSwitch(enabled = changePlayersEnabled, onToggle = onToggleChangePlayers)
        }
        item(key = "qualified") {
            AnimatedVisibility(
                visible = game.qualifiedNames.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                QualifiedBanner(names = game.qualifiedNames)
            }
        }
        items(game.players, key = { it.playerId }) { player ->
            PlayerCard(player = player, onRename = if (changePlayersEnabled) ({ onRename(player) }) else null) {
                ScoreButtons(onAdd = { onAdd(player) }, onPenalty = { onPenalty(player) })
            }
        }
        item(key = "ranking") {
            LiveRankingCard(standings = game.standings)
        }
        item(key = "history") {
            RecentMovesCard(moves = game.recentMoves) {
                // No moves, no race: the button shows up with the first score.
                if (game.recentMoves.isNotEmpty()) {
                    TextButton(onClick = onOpenRace) { Text(stringResource(R.string.race_open)) }
                    TextButton(onClick = onSeeAllMoves) { Text(stringResource(R.string.game_history_see_more)) }
                }
            }
        }
    }
}

/**
 * "Change players": off by default, so a tap on a name during play does nothing. While it is on,
 * a tap on any name opens the rename dialog; the new name then shows everywhere in the game.
 */
@Composable
private fun ChangePlayersSwitch(enabled: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = enabled, role = Role.Switch, onValueChange = { onToggle() }),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.game_change_players),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                // The whole row toggles; the switch itself only shows the state.
                Switch(checked = enabled, onCheckedChange = null)
            }
            AnimatedVisibility(visible = enabled) {
                val hint = stringResource(R.string.game_change_players_hint)
                val joke = stringResource(R.string.game_change_players_joke)
                val jokeColor = MaterialTheme.colorScheme.onSurface
                // The joke ends the same sentence, a shade darker so it reads as the punchline.
                Text(
                    text = buildAnnotatedString {
                        append(hint)
                        append(' ')
                        withStyle(SpanStyle(color = jokeColor, fontWeight = FontWeight.SemiBold)) { append(joke) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A game is played with the phone on the table: the screen must not go dark between hands. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun TargetChip(target: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.target_dialog_title)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_flag),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = pluralStringResource(R.plurals.points_value, target, target),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/**
 * The 😂 laugh and 🦗 crickets buttons: every tap plays the sound once, like a doorbell. They never
 * stay pressed, there is nothing to switch off. The emoji is the icon, so it reads in every language.
 */
@Composable
private fun SoundButton(emoji: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedIconButton(onClick = onClick, modifier = modifier.semantics { contentDescription = description }) {
        Text(text = emoji, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun LiveRankingCard(standings: List<StandingUi>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                text = stringResource(R.string.game_live_ranking),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = Spacing.s),
            )
            standings.forEach { StandingRow(it) }
        }
    }
}

@Preview
@Composable
private fun GameContentPreview() {
    val players = listOf(
        StandingUi(
            playerId = 1,
            rank = 1,
            name = "Ahmed",
            score = 95,
            colorIndex = 0,
            qualified = false,
            isKing = true,
        ),
        StandingUi(playerId = 2, rank = 2, name = "Khaled", score = 40, colorIndex = 1, qualified = false),
        StandingUi(playerId = 3, rank = 3, name = "Ali", score = -10, colorIndex = 2, qualified = false, isKooz = true),
    )
    DominoTheme {
        GameContent(
            game = GameUi(roundNumber = 2, target = 150, players = players, standings = players),
            music = MusicButtonUi(laughVisible = true, cricketsVisible = true),
            onBack = {},
            onPlayMusic = {},
            onAdd = {},
            onPenalty = {},
            onEditTarget = {},
            onPrimaryAction = {},
        )
    }
}
