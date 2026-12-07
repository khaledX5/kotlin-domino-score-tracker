package io.github.khaledx5.dominoscore.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.khaledx5.dominoscore.domain.history.CompletedGame
import io.github.khaledx5.dominoscore.domain.history.GetGameDetailUseCase
import io.github.khaledx5.dominoscore.domain.history.ObservePlayerCountHistoryUseCase
import io.github.khaledx5.dominoscore.domain.history.PlayerCountHistory
import io.github.khaledx5.dominoscore.domain.history.months
import io.github.khaledx5.dominoscore.domain.history.rankMonth
import io.github.khaledx5.dominoscore.domain.model.Game
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.GameStatus
import io.github.khaledx5.dominoscore.domain.rules.GameSnapshot
import io.github.khaledx5.dominoscore.share.MonthCard
import io.github.khaledx5.dominoscore.share.MonthImageExporter
import io.github.khaledx5.dominoscore.ui.components.StandingUi
import io.github.khaledx5.dominoscore.ui.components.toStandings
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The game shown on the detail screen. [winnerName] is null for a game that was abandoned. */
@Immutable
data class PastGameUi(
    val gameId: Long,
    val startedAt: Instant,
    val target: Int,
    val winnerName: String?,
    val standings: List<StandingUi>,
)

internal fun GameSnapshot.toPastGameUi() = PastGameUi(
    gameId = game.id.value,
    startedAt = game.startedAt,
    target = game.target.value,
    winnerName = game.winnerId
        ?.takeIf { game.status == GameStatus.COMPLETED }
        ?.let { id -> game.player(id)?.name?.value },
    standings = toStandings(),
)

/** One completed game in the history list, with its standings as they were frozen. */
@Immutable
data class CompletedGameUi(
    val gameId: Long,
    val completedAt: Instant,
    val durationMinutes: Long,
    val rounds: Int,
    val winnerName: String,
    val winnerScore: Int,
    val standings: List<StandingUi>,
)

internal fun CompletedGame.toUi() = CompletedGameUi(
    gameId = id.value,
    completedAt = completedAt,
    durationMinutes = duration.toMinutes(),
    rounds = roundCount,
    winnerName = winner.name.value,
    winnerScore = winner.score,
    standings = standings.map {
        StandingUi(
            playerId = it.playerId.value,
            rank = it.rank,
            name = it.name.value,
            score = it.score,
            colorIndex = it.colorIndex,
            qualified = false,
            isKing = it.isKing,
            isKooz = it.isKooz,
        )
    },
)

sealed interface HistoryContentState {
    /** Before the first read of the selected category. */
    data object Loading : HistoryContentState

    /** [monthly] is the selected month of this size, or null while it has no finished game at all. */
    @Immutable
    data class Ready(val games: List<CompletedGameUi>, val statistics: StatisticsUi, val monthly: MonthlyUi? = null) :
        HistoryContentState
}

/** The month image on its way to the share sheet: being drawn, ready to hand over, or failed. */
@Immutable
data class MonthShareUi(val isSharing: Boolean = false, val pending: File? = null, val failed: Boolean = false)

/** Statistics over every game of the size, or month by month. */
enum class StatsPeriod {
    ALL_TIME,
    MONTHLY,
}

enum class HistoryTab {
    HISTORY,
    STATISTICS,
}

/**
 * The selected table size, the selected tab and what was played at that size. Every size is its
 * own category; the tab stays when the size changes.
 */
@Immutable
data class HistoryUiState(
    val playerCount: Int = DEFAULT_PLAYER_COUNT,
    val tab: HistoryTab = HistoryTab.HISTORY,
    val content: HistoryContentState = HistoryContentState.Loading,
    val statsPeriod: StatsPeriod = StatsPeriod.ALL_TIME,
    val monthShare: MonthShareUi = MonthShareUi(),
) {
    companion object {
        val DEFAULT_PLAYER_COUNT = Game.PLAYER_COUNT.first
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    observeHistory: ObservePlayerCountHistoryUseCase,
    private val clock: Clock,
    private val zone: ZoneId,
    private val monthExporter: MonthImageExporter,
) : ViewModel() {

    private val monthShare = MutableStateFlow(MonthShareUi())

    private val playerCount = savedStateHandle.getStateFlow(PLAYER_COUNT_KEY, HistoryUiState.DEFAULT_PLAYER_COUNT)

    private val tab = savedStateHandle.getStateFlow(TAB_KEY, HistoryTab.HISTORY)

    private val statsPeriod = savedStateHandle.getStateFlow(STATS_PERIOD_KEY, StatsPeriod.ALL_TIME)

    /** The month picked by the table, as "2026-12"; null means this month, or the latest one with games. */
    private val pickedMonth = savedStateHandle.getStateFlow<String?>(MONTH_KEY, null)

    val uiState: StateFlow<HistoryUiState> = playerCount
        .flatMapLatest { count ->
            observeHistory(count)
                .map<PlayerCountHistory, PlayerCountHistory?> { it }
                .onStart { emit(null) }
                .map { history -> count to history }
        }
        .combine(combine(tab, statsPeriod, pickedMonth, monthShare, ::Selection)) { (count, history), selection ->
            HistoryUiState(
                playerCount = count,
                tab = selection.tab,
                statsPeriod = selection.period,
                content = history?.let { ready(it, selection.month) } ?: HistoryContentState.Loading,
                monthShare = selection.share,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryUiState())

    private fun ready(history: PlayerCountHistory, picked: String?): HistoryContentState.Ready {
        val months = history.months(zone)
        val thisMonth = YearMonth.from(clock.instant().atZone(zone))
        val shown = picked?.let(YearMonth::parse)?.takeIf { it in months }
            ?: thisMonth.takeIf { it in months }
            ?: months.firstOrNull()
        return HistoryContentState.Ready(
            games = history.games.map { it.toUi() },
            statistics = history.toStatisticsUi(),
            monthly = shown?.let { history.rankMonth(it, zone).toUi(months) },
        )
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        savedStateHandle[STATS_PERIOD_KEY] = period
    }

    fun selectMonth(month: YearMonth) {
        savedStateHandle[MONTH_KEY] = month.toString()
    }

    /** Draws [card] off the main thread; the screen opens the share sheet once the file is ready. */
    fun shareMonth(card: MonthCard) {
        if (monthShare.value.isSharing) return
        monthShare.value = MonthShareUi(isSharing = true)
        viewModelScope.launch {
            val file = try {
                monthExporter.export(card)
            } catch (_: IOException) {
                // A full disk is the realistic cause; the screen says the image could not be made.
                null
            }
            monthShare.value = MonthShareUi(pending = file, failed = file == null)
        }
    }

    fun onMonthShareHandled() {
        monthShare.value = MonthShareUi()
    }

    /** What the table picked on this screen, besides the table size. */
    private data class Selection(
        val tab: HistoryTab,
        val period: StatsPeriod,
        val month: String?,
        val share: MonthShareUi,
    )

    fun selectPlayerCount(count: Int) {
        require(count in Game.PLAYER_COUNT) { "Unsupported player count $count" }
        savedStateHandle[PLAYER_COUNT_KEY] = count
    }

    fun selectTab(tab: HistoryTab) {
        savedStateHandle[TAB_KEY] = tab
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val PLAYER_COUNT_KEY = "playerCount"
        const val TAB_KEY = "tab"
        const val STATS_PERIOD_KEY = "statsPeriod"
        const val MONTH_KEY = "month"
    }
}

/** One round in the detail: each player's points in it and their total after it, in seat order. */
@Immutable
data class RoundRowUi(val number: Int, val completed: Boolean, val cells: List<RoundCellUi>)

@Immutable
data class RoundCellUi(val name: String, val points: Int, val total: Int)

sealed interface GameDetailUiState {
    data object Loading : GameDetailUiState

    data object Missing : GameDetailUiState

    @Immutable
    data class Ready(val game: PastGameUi, val rounds: List<RoundRowUi>) : GameDetailUiState
}

@HiltViewModel
class GameDetailViewModel @Inject constructor(savedStateHandle: SavedStateHandle, getDetail: GetGameDetailUseCase) :
    ViewModel() {

    private val gameId = GameId(checkNotNull(savedStateHandle.get<Long>(GAME_ID_ARG)) { "The route has a game id" })
    private val _uiState = MutableStateFlow<GameDetailUiState>(GameDetailUiState.Loading)
    val uiState: StateFlow<GameDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val detail = getDetail(gameId)
            _uiState.value = if (detail == null) {
                GameDetailUiState.Missing
            } else {
                val players = detail.snapshot.game.players
                GameDetailUiState.Ready(
                    game = detail.snapshot.toPastGameUi(),
                    rounds = detail.rounds.map { round ->
                        RoundRowUi(
                            number = round.number,
                            completed = round.completed,
                            cells = players.map { player ->
                                RoundCellUi(
                                    name = player.name.value,
                                    points = round.pointsByPlayer.getValue(player.id),
                                    total = round.totalsAfter.getValue(player.id),
                                )
                            },
                        )
                    },
                )
            }
        }
    }

    internal companion object {
        /** Property name in GameDetailDestination: type-safe routes store each argument under it. */
        const val GAME_ID_ARG = "gameId"
    }
}
