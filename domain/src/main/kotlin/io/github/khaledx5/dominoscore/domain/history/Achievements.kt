package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.messages.ScoreLog
import io.github.khaledx5.dominoscore.domain.messages.TitleTimeline
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.Player
import io.github.khaledx5.dominoscore.domain.model.ProfileId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.repository.GameRepository

/** Things a person can earn at one table size. Each one is earned once, in the game that first met it. */
enum class Achievement {
    /** Won a game. */
    FIRST_WIN,

    /** Won [HAT_TRICK_WINS] games in a row. */
    HAT_TRICK,

    /** Finished [TABLE_KING_FINISHES] games as KING. */
    TABLE_KING,

    /** Finished [OFFICIAL_KOOZ_FINISHES] games in a row as KOOZ. */
    OFFICIAL_KOOZ,

    /** Was KOOZ when a round ended, and still won that game. */
    COMEBACK,

    /** Got an add of [KNOCKOUT_ADD] or more in one move. */
    KNOCKOUT,

    /** Took a penalty of [ROASTED_PENALTY] or more in one move. */
    ROASTED,

    /** Won a game without taking a single penalty in it. */
    CLEAN_WIN,

    /** Won with at least twice the score of the best of the others. */
    CRUSHING_WIN,

    /** Played [VETERAN_GAMES] games. */
    VETERAN,
    ;

    companion object {
        const val HAT_TRICK_WINS = 3
        const val TABLE_KING_FINISHES = 5
        const val OFFICIAL_KOOZ_FINISHES = 3
        const val KNOCKOUT_ADD = 6
        const val ROASTED_PENALTY = 8
        const val VETERAN_GAMES = 10
    }
}

/** What one person did in one finished game: the facts every achievement and the card are worked out from. */
data class GameFacts(
    val gameId: GameId,
    val won: Boolean,
    val finishedKing: Boolean,
    val finishedKooz: Boolean,
    val koozAtARoundEnd: Boolean,
    val biggestAdd: Int?,
    val biggestPenalty: Int?,
    val crushingWin: Boolean,
)

/** The facts of [standing] in [game], from its frozen standings and its score log. */
fun factsOf(game: CompletedGame, standing: FinalStanding, log: ScoreLog): GameFacts {
    val moves = log.operations.filter { it.playerId == standing.playerId }
    val players = game.standings.mapIndexed { seat, it -> Player(it.playerId, seat, it.name, it.score, it.colorIndex) }
    val won = game.winnerId == standing.playerId
    val bestOfOthers = game.standings.filter { it.playerId != standing.playerId }.maxOf { it.score }
    return GameFacts(
        gameId = game.id,
        won = won,
        finishedKing = standing.isKing,
        finishedKooz = standing.isKooz,
        koozAtARoundEnd = TitleTimeline(players, log).untilNow.getValue(standing.playerId).koozAtARoundEnd,
        biggestAdd = moves.filter { it.type == ScoreOperationType.ADD }.maxOfOrNull { it.amount.value },
        biggestPenalty = moves.filter { it.type == ScoreOperationType.PENALTY }.maxOfOrNull { it.amount.value },
        crushingWin = won && standing.score > 0 && standing.score >= 2L * bestOfOthers,
    )
}

/** Each earned achievement with the game that earned it. [oldestFirst] are one person's games of one size. */
fun achievementsFrom(oldestFirst: List<GameFacts>): Map<Achievement, GameId> {
    val earned = linkedMapOf<Achievement, GameId>()
    var winStreak = 0
    var koozStreak = 0
    var kingFinishes = 0
    oldestFirst.forEachIndexed { index, game ->
        winStreak = if (game.won) winStreak + 1 else 0
        koozStreak = if (game.finishedKooz) koozStreak + 1 else 0
        if (game.finishedKing) kingFinishes++
        val metNow = buildList {
            if (game.won) add(Achievement.FIRST_WIN)
            if (winStreak >= Achievement.HAT_TRICK_WINS) add(Achievement.HAT_TRICK)
            if (kingFinishes >= Achievement.TABLE_KING_FINISHES) add(Achievement.TABLE_KING)
            if (koozStreak >= Achievement.OFFICIAL_KOOZ_FINISHES) add(Achievement.OFFICIAL_KOOZ)
            if (game.won && game.koozAtARoundEnd) add(Achievement.COMEBACK)
            if ((game.biggestAdd ?: 0) >= Achievement.KNOCKOUT_ADD) add(Achievement.KNOCKOUT)
            if ((game.biggestPenalty ?: 0) >= Achievement.ROASTED_PENALTY) add(Achievement.ROASTED)
            if (game.won && game.biggestPenalty == null) add(Achievement.CLEAN_WIN)
            if (game.crushingWin) add(Achievement.CRUSHING_WIN)
            if (index + 1 >= Achievement.VETERAN_GAMES) add(Achievement.VETERAN)
        }
        metNow.forEach { earned.putIfAbsent(it, game.gameId) }
    }
    return earned
}

/** The facts of every finished game of [history] the person played, newest first, read from the score logs. */
suspend fun GameRepository.factsOf(profileId: ProfileId, history: PlayerCountHistory): List<GameFacts> =
    history.resultsOf(profileId).map { (game, standing) -> factsOf(game, standing, findScoreLog(game.id)) }
