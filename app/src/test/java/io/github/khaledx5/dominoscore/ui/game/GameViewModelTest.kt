package io.github.khaledx5.dominoscore.ui.game

import app.cash.turbine.test
import io.github.khaledx5.dominoscore.audio.GameSoundEvents
import io.github.khaledx5.dominoscore.audio.MusicController
import io.github.khaledx5.dominoscore.audio.MusicTrack
import io.github.khaledx5.dominoscore.domain.command.GameCommandRunner
import io.github.khaledx5.dominoscore.domain.history.ObserveMovesUseCase
import io.github.khaledx5.dominoscore.domain.messages.MessageCategory
import io.github.khaledx5.dominoscore.domain.messages.MessageLibrary
import io.github.khaledx5.dominoscore.domain.messages.MessageTone
import io.github.khaledx5.dominoscore.domain.messages.RankingMessage
import io.github.khaledx5.dominoscore.domain.messages.RankingMessageEngine
import io.github.khaledx5.dominoscore.domain.messages.RankingMessageSelector
import io.github.khaledx5.dominoscore.domain.model.GameStatus
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.rules.PrimaryAction
import io.github.khaledx5.dominoscore.domain.sound.GameSoundEvent
import io.github.khaledx5.dominoscore.domain.sound.GameSoundEventDetector
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.testing.FakePlayerMessageRepository
import io.github.khaledx5.dominoscore.domain.usecase.ChangeTargetUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ConfirmWinnerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.EndRoundUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ObserveActiveGameUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ObservePlayerMessagesUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RenamePlayerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.domain.usecase.UndoScoreUseCase
import io.github.khaledx5.dominoscore.testing.FakeMusicSettingsStore
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.testing.RecordingAudio
import io.github.khaledx5.dominoscore.testing.testClock
import io.github.khaledx5.dominoscore.ui.setup.NameFieldError
import kotlin.random.Random
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val games = FakeGameRepository()
    private val settings = FakeMusicSettingsStore()
    private val recordingAudio = RecordingAudio()
    private val music = MusicController(
        audio = recordingAudio.manager,
        settingsStore = settings,
        observeActiveGame = ObserveActiveGameUseCase(games),
        scope = TestScope(mainDispatcherRule.dispatcher),
    )
    private val soundEvents = GameSoundEvents(GameSoundEventDetector(), music)
    private val startGame = StartGameUseCase(games, testClock)
    private val recordScore = RecordScoreUseCase(games, testClock)

    private val messages = FakePlayerMessageRepository()
    private val library = MessageLibrary(
        MessageCategory.entries.flatMap { category ->
            (1..3).map { RankingMessage("${category.name.lowercase()}_$it", category, "line $it") }
        },
    )
    private val trashTalk = RankingMessageEngine(
        messages,
        { library },
        RankingMessageSelector(Random(1)),
        testClock,
    )

    private fun viewModel() = GameViewModel(
        ObserveActiveGameUseCase(games),
        ObservePlayerMessagesUseCase(messages, { library }),
        ObserveMovesUseCase(games),
        recordScore,
        ChangeTargetUseCase(games, testClock),
        EndRoundUseCase(games, testClock),
        ConfirmWinnerUseCase(games, testClock),
        RenamePlayerUseCase(games, testClock),
        UndoScoreUseCase(games, messages),
        GameCommandRunner(games, setOf(trashTalk, soundEvents)),
        music,
        soundEvents,
    )

    @Test
    fun keepsCardsInSeatOrderAndTheRankingInScoreOrder() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona", "Ali"))
        recordScore(games.activeGame().players[2].id, ScoreOperationType.ADD, 30)

        viewModel().uiState.test {
            val game = (expectMostRecentItem() as GameUiState.Playing).game
            assertEquals(listOf("Omar", "Mona", "Ali"), game.players.map { it.name })
            assertEquals(listOf("Ali", "Omar", "Mona"), game.standings.map { it.name })
            assertTrue(game.players.last().isKing)
        }
    }

    @Test
    fun theMusicButtonPlaysTheTune() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.playMusic()

        assertEquals(listOf(MusicTrack.GAMEPLAY), recordingAudio.started)
    }

    @Test
    fun theMusicButtonIsHiddenWhenGameplayMusicIsOff() = runTest {
        settings.setGameplayEnabled(false)
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))

        viewModel().uiState.test {
            val music = (expectMostRecentItem() as GameUiState.Playing).music
            assertFalse(music.laughVisible)
            assertTrue(music.cricketsVisible)
        }
    }

    @Test
    fun theCricketsButtonIsHiddenWhenItsSwitchIsOff() = runTest {
        settings.setCricketsEnabled(false)
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))

        viewModel().uiState.test {
            val music = (expectMostRecentItem() as GameUiState.Playing).music
            assertFalse(music.cricketsVisible)
            assertTrue(music.laughVisible)
        }
    }

    @Test
    fun reportsWhenThereIsNoGameAnyMore() = runTest {
        viewModel().uiState.test {
            assertEquals(GameUiState.NoActiveGame, expectMostRecentItem())
        }
    }

    private fun GameUiState.entry() = (this as GameUiState.Playing).scoreEntry

    private fun GameUiState.reaction() = (this as GameUiState.Playing).reaction

    @Test
    fun aGameEventShowsAShortReactionAndPlaysItsSound() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        recordScore(omar.id, ScoreOperationType.ADD, 30)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.PENALTY)
            viewModel.submitQuickAmount(10)
            viewModel.confirmScore()

            assertEquals(GameSoundEvent.LARGE_PENALTY, expectMostRecentItem().reaction())
            assertEquals(MusicTrack.EVENT_LARGE_PENALTY, recordingAudio.started.last())

            this@runTest.advanceTimeBy(GameViewModel.REACTION_MS + 1)
            assertEquals(null, expectMostRecentItem().reaction())
        }
    }

    @Test
    fun withEventSoundsOffTheReactionStillShows() = runTest {
        settings.setEventSoundsEnabled(false)
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        recordScore(omar.id, ScoreOperationType.ADD, 30)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.PENALTY)
            viewModel.submitQuickAmount(10)
            viewModel.confirmScore()

            assertEquals(GameSoundEvent.LARGE_PENALTY, expectMostRecentItem().reaction())
            assertEquals(false, MusicTrack.EVENT_LARGE_PENALTY in recordingAudio.started)
        }
    }

    private fun GameUiState.scores() = (this as GameUiState.Playing).game.players.map { it.score }

    @Test
    fun aQuickAmountWaitsForConfirmationThenSavesAndClosesTheSheet() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            assertEquals("Omar", awaitItem().entry()?.playerName)

            viewModel.submitQuickAmount(15)
            assertEquals(15, expectMostRecentItem().entry()?.pendingAmount)
            assertEquals(0, games.operations.size)

            viewModel.confirmScore()

            val after = expectMostRecentItem()
            assertEquals(null, after.entry())
            assertEquals(listOf(15, 0), after.scores())
        }
    }

    private fun GameUiState.undo() = (this as GameUiState.Playing).undo

    @Test
    fun aSavedScoreIsOfferedForUndoForFiveSeconds() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            viewModel.submitQuickAmount(7)
            viewModel.confirmScore()

            assertEquals(UndoUi("Omar", ScoreOperationType.ADD, 7), expectMostRecentItem().undo())

            this@runTest.advanceTimeBy(GameViewModel.UNDO_WINDOW_MS + 1)
            assertEquals(null, expectMostRecentItem().undo())
        }
    }

    @Test
    fun undoTakesTheMoveBackAndClosesTheBar() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val mona = games.activeGame().players[1]
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(mona.id.value, mona.name.value, ScoreOperationType.PENALTY)
            viewModel.submitQuickAmount(4)
            viewModel.confirmScore()
            assertEquals(listOf(0, -4), expectMostRecentItem().scores())

            viewModel.undoLastScore()

            val after = expectMostRecentItem()
            assertEquals(listOf(0, 0), after.scores())
            assertEquals(null, after.undo())
            assertEquals(emptyList<Any>(), games.operations)
        }
    }

    @Test
    fun endingTheRoundClosesTheUndoBar() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            viewModel.submitQuickAmount(3)
            viewModel.confirmScore()
            viewModel.onPrimaryAction(PrimaryAction.END_ROUND)

            assertEquals(null, expectMostRecentItem().undo())
            // Nothing to take back any more: the tap does nothing and the score stays.
            viewModel.undoLastScore()
            expectNoEvents()
            assertEquals(3, games.activeGame().players.first().score)
        }
    }

    @Test
    fun cancellingTheConfirmationSavesNothingAndKeepsTheSheetOpen() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.PENALTY)
            viewModel.submitQuickAmount(5)
            viewModel.cancelScore()

            val entry = expectMostRecentItem().entry()
            assertEquals("Omar", entry?.playerName)
            assertEquals(null, entry?.pendingAmount)
            assertEquals(0, games.operations.size)
        }
    }

    @Test
    fun aDoubleTapOnConfirmSavesOnce() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            viewModel.submitQuickAmount(4)
            viewModel.confirmScore()
            viewModel.confirmScore()

            assertEquals(listOf(4, 0), expectMostRecentItem().scores())
            assertEquals(1, games.operations.size)
        }
    }

    @Test
    fun aTypedPenaltyCanTakeTheScoreBelowZero() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val mona = games.activeGame().players.last()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(mona.id.value, mona.name.value, ScoreOperationType.PENALTY)
            viewModel.updateAmount("3a0")
            viewModel.submitAmount()
            viewModel.confirmScore()

            assertEquals(listOf(0, -30), expectMostRecentItem().scores())
        }
    }

    @Test
    fun wrongAmountsStayInTheSheetWithAnError() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)

            viewModel.submitAmount()
            assertEquals(ScoreEntryError.NOT_A_NUMBER, expectMostRecentItem().entry()?.error)

            viewModel.updateAmount("0")
            viewModel.submitAmount()
            val tooLow = expectMostRecentItem().entry()
            assertEquals(ScoreEntryError.TOO_LOW, tooLow?.error)
            assertEquals(null, tooLow?.pendingAmount)
            assertEquals(0, games.operations.size)
        }
    }

    @Test
    fun dismissingTheSheetSavesNothing() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            viewModel.updateAmount("20")
            viewModel.dismissScoreEntry()

            assertEquals(null, expectMostRecentItem().entry())
            assertEquals(0, games.operations.size)
        }
    }

    private fun GameUiState.game() = (this as GameUiState.Playing).game

    private fun GameUiState.targetEdit() = (this as GameUiState.Playing).targetEdit

    @Test
    fun aConfirmedTargetChangeIsSavedAndClosesTheDialog() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openTargetEdit(100)
            assertEquals("100", awaitItem().targetEdit()?.text)

            viewModel.updateTargetText("250")
            viewModel.confirmTargetChange()

            val after = expectMostRecentItem()
            assertEquals(null, after.targetEdit())
            assertEquals(250, after.game().target)
        }
    }

    @Test
    fun cancellingTheTargetDialogChangesNothing() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openTargetEdit(100)
            viewModel.updateTargetText("40")
            viewModel.dismissTargetEdit()

            assertEquals(100, expectMostRecentItem().game().target)
        }
    }

    @Test
    fun theSameTargetOrZeroStayInTheDialogWithAnError() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.openTargetEdit(100)
            viewModel.confirmTargetChange()
            assertEquals(TargetEditError.UNCHANGED, expectMostRecentItem().targetEdit()?.error)

            viewModel.updateTargetText("0")
            viewModel.confirmTargetChange()
            assertEquals(TargetEditError.TOO_LOW, expectMostRecentItem().targetEdit()?.error)
        }
    }

    @Test
    fun loweringTheTargetQualifiesPlayersForTheBanner() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        recordScore(games.activeGame().players.first().id, ScoreOperationType.ADD, 60)
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(emptyList<String>(), expectMostRecentItem().game().qualifiedNames)

            viewModel.openTargetEdit(100)
            viewModel.updateTargetText("50")
            viewModel.confirmTargetChange()

            assertEquals(listOf("Omar"), expectMostRecentItem().game().qualifiedNames)
        }
    }

    @Test
    fun endingTheRoundKeepsScoresAndStartsTheNextRound() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        recordScore(games.activeGame().players.first().id, ScoreOperationType.ADD, 40)
        val viewModel = viewModel()

        viewModel.uiState.test {
            val before = expectMostRecentItem().game()
            assertEquals(1, before.roundNumber)
            assertEquals(PrimaryAction.END_ROUND, before.primaryAction)

            viewModel.onPrimaryAction(PrimaryAction.END_ROUND)

            val after = expectMostRecentItem() as GameUiState.Playing
            assertEquals(2, after.game.roundNumber)
            assertEquals(40, after.game.players.first().score)
            // The screen opens the results of round 1 once, then the request is cleared.
            assertEquals(1, after.endedRound)

            viewModel.onRoundResultsShown()
            assertEquals(null, (awaitItem() as GameUiState.Playing).endedRound)
        }
    }

    @Test
    fun theMainButtonTurnsIntoEndGameOnceSomeoneQualifies() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertEquals(PrimaryAction.END_ROUND, expectMostRecentItem().game().primaryAction)

            recordScore(games.activeGame().players.first().id, ScoreOperationType.ADD, 100)
            assertEquals(PrimaryAction.END_GAME, expectMostRecentItem().game().primaryAction)

            // A stale End round tap after someone qualified is refused: the round stays open.
            viewModel.onPrimaryAction(PrimaryAction.END_ROUND)
            expectNoEvents()
            assertEquals(1, games.activeGame().currentRound?.number)
        }
    }

    @Test
    fun aScoreTapThatCrownsSomeoneSavesTheirMessages() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            val omar = games.activeGame().players.first()
            viewModel.openScoreEntry(omar.id.value, omar.name.value, ScoreOperationType.ADD)
            viewModel.submitQuickAmount(10)
            viewModel.confirmScore()

            assertEquals(
                listOf(MessageCategory.FIRST_TIME_KING, MessageCategory.FIRST_TIME_KOOZ),
                messages.all.map { it.category },
            )
            // Omar's card shows his KING line, Mona's her KOOZ line, straight from the library.
            val cards = expectMostRecentItem().game().players
            assertEquals(library.find(messages.all[0].messageId)?.text, cards[0].message?.text)
            assertEquals(MessageTone.KOOZ, cards[1].message?.tone)
        }
    }

    @Test
    fun collectingTheStateAgainNeverAddsMessages() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val viewModel = viewModel()
        viewModel.onPrimaryAction(PrimaryAction.END_ROUND)
        val saved = messages.all.size

        // Re-collecting, a new screen instance and repeated emissions only read the state.
        repeat(3) { viewModel.uiState.test { expectMostRecentItem() } }
        viewModel().uiState.test { expectMostRecentItem() }

        assertEquals(2, saved)
        assertEquals(saved, messages.all.size)
    }

    private fun GameUiState.winnerPick() = (this as GameUiState.Playing).winnerPick

    @Test
    fun endGameOpensTheWinnerDialogWithTheLeaderPicked() = runTest {
        startGame(targetScore = 50, playerNames = listOf("Omar", "Mona", "Ali"))
        val (omar, mona, _) = games.activeGame().players
        recordScore(omar.id, ScoreOperationType.ADD, 70)
        recordScore(mona.id, ScoreOperationType.ADD, 55)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onPrimaryAction(PrimaryAction.END_GAME)

            val pick = expectMostRecentItem().winnerPick()!!
            assertEquals(listOf("Omar", "Mona"), pick.candidates.map { it.name })
            assertEquals(omar.id.value, pick.selectedId)
            assertFalse(pick.tieAtTop)
        }
    }

    @Test
    fun aTieAtTheTopWaitsForTheTableToPick() = runTest {
        startGame(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        recordScore(omar.id, ScoreOperationType.ADD, 60)
        recordScore(mona.id, ScoreOperationType.ADD, 60)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onPrimaryAction(PrimaryAction.END_GAME)
            val tie = expectMostRecentItem().winnerPick()!!
            assertTrue(tie.tieAtTop)
            assertFalse(tie.canConfirm)

            viewModel.selectWinner(mona.id.value)
            assertTrue(expectMostRecentItem().winnerPick()!!.canConfirm)
        }
    }

    @Test
    fun confirmingEndsTheGameWithThePickedWinner() = runTest {
        startGame(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        recordScore(omar.id, ScoreOperationType.ADD, 70)
        recordScore(mona.id, ScoreOperationType.ADD, 55)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onPrimaryAction(PrimaryAction.END_GAME)
            // House rules: any qualified player may be confirmed, not only the top score.
            viewModel.selectWinner(mona.id.value)
            viewModel.confirmWinner()

            // Not "the game is gone": the screen opens the celebration of this game.
            val finished = games.allGames().single()
            assertEquals(GameUiState.Finished(finished.id.value), expectMostRecentItem())
            assertEquals(GameStatus.COMPLETED, finished.status)
            assertEquals(mona.id, finished.winnerId)
        }
        assertEquals(listOf(MusicTrack.WINNER), recordingAudio.started)
    }

    @Test
    fun cancellingKeepsTheGameGoing() = runTest {
        startGame(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        recordScore(games.activeGame().players.first().id, ScoreOperationType.ADD, 70)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onPrimaryAction(PrimaryAction.END_GAME)
            viewModel.dismissWinnerPick()

            assertEquals(null, expectMostRecentItem().winnerPick())
        }
        assertEquals(GameStatus.ACTIVE, games.activeGame().status)
        assertEquals(emptyList<MusicTrack>(), recordingAudio.started)
    }

    @Test
    fun aPlayerWhoIsNotACandidateCannotBeSelected() = runTest {
        startGame(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        recordScore(omar.id, ScoreOperationType.ADD, 70)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onPrimaryAction(PrimaryAction.END_GAME)
            viewModel.selectWinner(mona.id.value)

            assertEquals(omar.id.value, expectMostRecentItem().winnerPick()!!.selectedId)
        }
    }

    private fun GameUiState.rename() = (this as GameUiState.Playing).rename

    private fun GameUiState.changePlayersOn() = (this as GameUiState.Playing).changePlayersEnabled

    @Test
    fun renamingKeepsThePlayerAndTheScore() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        recordScore(omar.id, ScoreOperationType.ADD, 30)
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.toggleChangePlayers()
            viewModel.openRename(omar.id.value, "Omar")
            viewModel.updateRenameText("  Omar K  ")
            viewModel.confirmRename()

            val state = expectMostRecentItem()
            assertEquals(null, state.rename())
            val card = state.game().players.first()
            assertEquals("Omar K", card.name)
            assertEquals(omar.id.value, card.playerId)
            assertEquals(30, card.score)
        }
    }

    @Test
    fun namesAreLockedUntilChangePlayersIsTurnedOn() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertFalse(expectMostRecentItem().changePlayersOn())
            viewModel.openRename(omar.id.value, "Omar")
            expectNoEvents()

            viewModel.toggleChangePlayers()
            viewModel.openRename(omar.id.value, "Omar")
            val open = expectMostRecentItem()
            assertTrue(open.changePlayersOn())
            assertEquals("Omar", open.rename()?.currentName)

            viewModel.toggleChangePlayers()
            val closed = expectMostRecentItem()
            assertFalse(closed.changePlayersOn())
            assertEquals(null, closed.rename())
        }
    }

    @Test
    fun aTakenOrBlankNameStaysInTheDialogWithAnError() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val viewModel = viewModel()

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.toggleChangePlayers()
            viewModel.openRename(omar.id.value, "Omar")
            viewModel.updateRenameText("mona")
            viewModel.confirmRename()
            assertEquals(NameFieldError.DUPLICATE, expectMostRecentItem().rename()?.error)

            viewModel.updateRenameText("   ")
            viewModel.confirmRename()
            assertEquals(NameFieldError.BLANK, expectMostRecentItem().rename()?.error)
        }
    }

    @Test
    fun theHistoryShowsTheLastSixMovesNewestFirst() = runTest {
        startGame(targetScore = 500, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        listOf(5, 10, 15, 20).forEach { recordScore(omar.id, ScoreOperationType.ADD, it) }
        EndRoundUseCase(games, testClock)()
        recordScore(mona.id, ScoreOperationType.PENALTY, 3)
        recordScore(mona.id, ScoreOperationType.ADD, 25)
        recordScore(omar.id, ScoreOperationType.PENALTY, 7)

        viewModel().uiState.test {
            val moves = expectMostRecentItem().game().recentMoves
            assertEquals(listOf(-7, 25, -3, 20, 15, 10), moves.map { it.points })
            assertEquals(listOf("Omar", "Mona", "Mona", "Omar", "Omar", "Omar"), moves.map { it.playerName })
            assertEquals(listOf(2, 2, 2, 1, 1, 1), moves.map { it.roundNumber })
            assertEquals(listOf(43, 22, -3, 50, 30, 15), moves.map { it.total })
        }
    }
}
