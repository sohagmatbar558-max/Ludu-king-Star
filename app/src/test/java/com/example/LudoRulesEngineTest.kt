package com.example

import com.example.game.AvatarId
import com.example.game.BotDifficulty
import com.example.game.GameMode
import com.example.game.LudoBoardGeometry
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.RollOutcome
import com.example.game.TokenState
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoRulesEngineTest {

    private fun twoPlayerConfigs() = listOf(
        PlayerConfig(PlayerColor.RED, "Alice", isAi = false, AvatarId.KNIGHT),
        PlayerConfig(PlayerColor.YELLOW, "Bot", isAi = true, AvatarId.WIZARD)
    )

    @Test
    fun `board geometry has 52 unique outer cells and 8 safe zones`() {
        assertEquals(52, LudoBoardGeometry.outerTrackCoords.size)
        assertEquals(52, LudoBoardGeometry.outerTrackCoords.distinct().size)
        assertEquals(8, LudoBoardGeometry.allSafeOuterIndices.size)
    }

    @Test
    fun `token in yard only moves on rolling 6`() {
        val state = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.VS_AI)
        assertTrue(LudoRulesEngine.getMovableTokenIds(state, 5).isEmpty())
        assertEquals(listOf(0, 1, 2, 3), LudoRulesEngine.getMovableTokenIds(state, 6))
    }

    @Test
    fun `rolling three consecutive sixes forfeits turn`() {
        var state = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.PASS_AND_PLAY)
        state = state.copy(consecutiveSixes = 2)
        val outcome = LudoRulesEngine.applyDiceRoll(state, 6)
        assertTrue(outcome is RollOutcome.TripleSixForfeit)
        val next = (outcome as RollOutcome.TripleSixForfeit).nextTurnState
        assertEquals(PlayerColor.YELLOW, next.currentPlayer.color)
        assertEquals(0, next.consecutiveSixes)
    }

    @Test
    fun `exact roll required to enter home goal at 56`() {
        val state = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.PASS_AND_PLAY)
        val customTokens = state.tokens.map {
            if (it.color == PlayerColor.RED && it.id == 0) it.copy(progress = 54) else it
        }
        val testState = state.copy(tokens = customTokens)

        assertTrue(LudoRulesEngine.getMovableTokenIds(testState, 2).contains(0))
        assertFalse(LudoRulesEngine.getMovableTokenIds(testState, 3).contains(0))
    }

    @Test
    fun `landing on opponent on non-safe cell captures and grants bonus turn`() {
        val base = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.PASS_AND_PLAY)
        // Red progress 3 => global track index (1 + 3) % 52 = 4 (non-safe).
        // Yellow starts at 27. Yellow progress 29 => (27 + 29) % 52 = 4!
        val tokens = base.tokens.map {
            when {
                it.color == PlayerColor.RED && it.id == 0 -> it.copy(progress = 0) // at index 1
                it.color == PlayerColor.YELLOW && it.id == 0 -> it.copy(progress = 29) // at index 4
                else -> it
            }
        }
        val state = base.copy(tokens = tokens, lastDiceValue = 3, phase = TurnPhase.SELECTING_TOKEN)
        val outcome = LudoRulesEngine.applyTokenMove(state, 0)

        assertEquals(1, outcome.capturedTokens.size)
        assertEquals(PlayerColor.YELLOW, outcome.capturedTokens.first().color)
        assertTrue(outcome.bonusTurnGranted)
        val victimAfter = outcome.updatedState.tokens.first { it.color == PlayerColor.YELLOW && it.id == 0 }
        assertEquals(-1, victimAfter.progress)
        assertEquals(PlayerColor.RED, outcome.updatedState.currentPlayer.color)
    }

    @Test
    fun `landing on opponent on safe star cell does not capture`() {
        val base = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.PASS_AND_PLAY)
        // Global index 9 is a star safe zone. Red progress 8 -> index 9. Yellow progress 34 -> (27+34)%52 = 9.
        val tokens = base.tokens.map {
            when {
                it.color == PlayerColor.RED && it.id == 0 -> it.copy(progress = 5)
                it.color == PlayerColor.YELLOW && it.id == 0 -> it.copy(progress = 34)
                else -> it
            }
        }
        val state = base.copy(tokens = tokens, lastDiceValue = 3, phase = TurnPhase.SELECTING_TOKEN)
        val outcome = LudoRulesEngine.applyTokenMove(state, 0)

        assertTrue(outcome.capturedTokens.isEmpty())
        val yellowToken = outcome.updatedState.tokens.first { it.color == PlayerColor.YELLOW && it.id == 0 }
        assertEquals(34, yellowToken.progress)
    }

    @Test
    fun `getting fourth token home wins match and ranks players`() {
        val base = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.VS_AI)
        val tokens = base.tokens.map {
            when {
                it.color == PlayerColor.RED && it.id in 0..2 -> it.copy(progress = 56)
                it.color == PlayerColor.RED && it.id == 3 -> it.copy(progress = 53)
                else -> it
            }
        }
        val state = base.copy(tokens = tokens, lastDiceValue = 3, phase = TurnPhase.SELECTING_TOKEN)
        val outcome = LudoRulesEngine.applyTokenMove(state, 3)

        assertEquals(PlayerColor.RED, outcome.matchWinner)
        assertEquals(TurnPhase.MATCH_FINISHED, outcome.updatedState.phase)
        assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), outcome.updatedState.finishedOrder)
    }

    @Test
    fun `smart AI chooses capture move over regular move`() {
        val base = LudoRulesEngine.createInitialState(twoPlayerConfigs(), GameMode.VS_AI)
        val tokens = base.tokens.map {
            when {
                it.color == PlayerColor.YELLOW && it.id == 0 -> it.copy(progress = 0) // index 27
                it.color == PlayerColor.YELLOW && it.id == 1 -> it.copy(progress = 10) // index 37
                it.color == PlayerColor.RED && it.id == 0 -> it.copy(progress = 30) // (1+30)%52 = 31 (4 steps from yellow 27)
                else -> it
            }
        }
        val state = base.copy(tokens = tokens, currentTurnIndex = 1)
        val choice = LudoRulesEngine.chooseAiTokenMove(state, diceValue = 4, difficulty = BotDifficulty.SMART)
        assertNotNull(choice)
        assertEquals(0, choice)
    }
}
