package com.example.game

import kotlin.random.Random

sealed interface RollOutcome {
    data class AwaitTokenSelection(
        val updatedState: LudoGameState,
        val movableTokenIds: List<Int>
    ) : RollOutcome

    data class NoMovesAutoPass(
        val intermediateState: LudoGameState,
        val nextTurnState: LudoGameState
    ) : RollOutcome

    data class TripleSixForfeit(
        val intermediateState: LudoGameState,
        val nextTurnState: LudoGameState
    ) : RollOutcome
}

data class MoveOutcome(
    val updatedState: LudoGameState,
    val stepProgressPath: List<Int>,
    val capturedTokens: List<TokenState>,
    val reachedHome: Boolean,
    val bonusTurnGranted: Boolean,
    val matchWinner: PlayerColor?
)

object LudoRulesEngine {

    fun createInitialState(
        players: List<PlayerConfig>,
        mode: GameMode
    ): LudoGameState {
        require(players.size in 2..4) { "Ludo requires 2 to 4 players" }
        val tokens = players.flatMap { player ->
            (0..3).map { tokenId -> TokenState(id = tokenId, color = player.color, progress = -1) }
        }
        val initialStats = players.associate { it.color to PlayerMatchStats(color = it.color) }
        return LudoGameState(
            mode = mode,
            players = players,
            tokens = tokens,
            currentTurnIndex = 0,
            phase = TurnPhase.WAITING_FOR_ROLL,
            lastDiceValue = 6,
            consecutiveSixes = 0,
            movableTokenIds = emptyList(),
            statusMessage = "${players.first().name}'s turn — Roll the dice!",
            statsByColor = initialStats,
            finishedOrder = emptyList(),
            turnCounter = 1
        )
    }

    fun getMovableTokenIds(state: LudoGameState, diceValue: Int): List<Int> {
        val activeColor = state.currentPlayer.color
        return state.tokens
            .filter { it.color == activeColor }
            .filter { canTokenMove(it, diceValue) }
            .map { it.id }
    }

    fun canTokenMove(token: TokenState, diceValue: Int): Boolean {
        if (token.isHome) return false
        if (token.isInYard) return diceValue == 6
        return token.progress + diceValue <= 56
    }

    fun applyDiceRoll(state: LudoGameState, diceValue: Int): RollOutcome {
        val player = state.currentPlayer
        val currentStats = state.statsByColor[player.color] ?: PlayerMatchStats(player.color)
        val updatedStats = state.statsByColor.toMutableMap()
        updatedStats[player.color] = currentStats.copy(
            sixesRolled = currentStats.sixesRolled + if (diceValue == 6) 1 else 0,
            turnsTaken = currentStats.turnsTaken + 1
        )

        val newSixStreak = if (diceValue == 6) state.consecutiveSixes + 1 else 0
        if (newSixStreak >= 3) {
            val intermediate = state.copy(
                lastDiceValue = diceValue,
                consecutiveSixes = 0,
                movableTokenIds = emptyList(),
                statsByColor = updatedStats,
                statusMessage = "${player.name} rolled three 6s! Turn forfeited."
            )
            val passed = passTurnToNextPlayer(intermediate)
            return RollOutcome.TripleSixForfeit(intermediate, passed)
        }

        val movableIds = getMovableTokenIds(state, diceValue)
        if (movableIds.isEmpty()) {
            val intermediate = state.copy(
                lastDiceValue = diceValue,
                consecutiveSixes = 0,
                movableTokenIds = emptyList(),
                statsByColor = updatedStats,
                statusMessage = "${player.name} rolled $diceValue — no valid moves."
            )
            val passed = passTurnToNextPlayer(intermediate)
            return RollOutcome.NoMovesAutoPass(intermediate, passed)
        }

        val awaitingState = state.copy(
            lastDiceValue = diceValue,
            consecutiveSixes = newSixStreak,
            phase = TurnPhase.SELECTING_TOKEN,
            movableTokenIds = movableIds,
            statsByColor = updatedStats,
            statusMessage = if (player.isAi) {
                "${player.name} rolled $diceValue..."
            } else {
                "${player.name} rolled $diceValue — tap a highlighted token!"
            }
        )
        return RollOutcome.AwaitTokenSelection(awaitingState, movableIds)
    }

    fun applyTokenMove(state: LudoGameState, tokenId: Int): MoveOutcome {
        val activePlayer = state.currentPlayer
        val activeColor = activePlayer.color
        val dice = state.lastDiceValue
        val movingToken = state.tokens.first { it.color == activeColor && it.id == tokenId }
        require(canTokenMove(movingToken, dice)) { "Illegal move for token $tokenId with dice $dice" }

        val targetProgress = if (movingToken.isInYard) 0 else movingToken.progress + dice
        val stepPath = if (movingToken.isInYard) {
            listOf(0)
        } else {
            ((movingToken.progress + 1)..targetProgress).toList()
        }

        // Check captures on non-safe outer cells
        val capturedList = mutableListOf<TokenState>()
        val targetGlobalIdx = LudoBoardGeometry.globalTrackIndex(activeColor, targetProgress)
        val landingOnSafeCell = targetGlobalIdx != null && targetGlobalIdx in LudoBoardGeometry.allSafeOuterIndices

        val updatedTokens = state.tokens.map { token ->
            when {
                token.color == activeColor && token.id == tokenId -> {
                    token.copy(progress = targetProgress)
                }
                targetGlobalIdx != null &&
                    !landingOnSafeCell &&
                    token.color != activeColor &&
                    token.isOnOuterTrack &&
                    LudoBoardGeometry.globalTrackIndex(token.color, token.progress) == targetGlobalIdx -> {
                    capturedList.add(token)
                    token.copy(progress = -1)
                }
                else -> token
            }
        }

        val updatedStats = state.statsByColor.toMutableMap()
        if (capturedList.isNotEmpty()) {
            val attackerStats = updatedStats[activeColor] ?: PlayerMatchStats(activeColor)
            updatedStats[activeColor] = attackerStats.copy(
                capturesMade = attackerStats.capturesMade + capturedList.size
            )
            capturedList.forEach { victim ->
                val victimStats = updatedStats[victim.color] ?: PlayerMatchStats(victim.color)
                updatedStats[victim.color] = victimStats.copy(
                    timesCaptured = victimStats.timesCaptured + 1
                )
            }
        }

        val reachedHome = targetProgress == 56
        val playerAllHome = updatedTokens
            .filter { it.color == activeColor }
            .all { it.isHome }

        var finishedOrder = state.finishedOrder
        if (playerAllHome && activeColor !in finishedOrder) {
            finishedOrder = finishedOrder + activeColor
            val rank = finishedOrder.size
            val winnerStats = updatedStats[activeColor] ?: PlayerMatchStats(activeColor)
            updatedStats[activeColor] = winnerStats.copy(finishRank = rank)
        }

        // Match ends as soon as the first player gets all 4 tokens home (rank remaining players by progress)
        if (playerAllHome) {
            val remainingRanked = state.players
                .map { it.color }
                .filter { it !in finishedOrder }
                .sortedByDescending { color ->
                    val pTokens = updatedTokens.filter { it.color == color }
                    val homeCount = pTokens.count { it.isHome }
                    val progressSum = pTokens.sumOf { it.progress.coerceAtLeast(0) }
                    homeCount * 1000 + progressSum
                }
            val fullRanking = finishedOrder + remainingRanked
            fullRanking.forEachIndexed { idx, color ->
                val st = updatedStats[color] ?: PlayerMatchStats(color)
                updatedStats[color] = st.copy(finishRank = idx + 1)
            }
            val finalState = state.copy(
                tokens = updatedTokens,
                phase = TurnPhase.MATCH_FINISHED,
                movableTokenIds = emptyList(),
                statsByColor = updatedStats,
                finishedOrder = fullRanking,
                statusMessage = "${activePlayer.name} wins the match!"
            )
            return MoveOutcome(
                updatedState = finalState,
                stepProgressPath = stepPath,
                capturedTokens = capturedList,
                reachedHome = reachedHome,
                bonusTurnGranted = false,
                matchWinner = activeColor
            )
        }

        val bonusTurn = (dice == 6) || capturedList.isNotEmpty() || reachedHome
        val nextState = if (bonusTurn) {
            val reason = when {
                capturedList.isNotEmpty() -> "Captured opponent! Bonus roll for ${activePlayer.name}!"
                reachedHome -> "Token reached Home! Bonus roll for ${activePlayer.name}!"
                else -> "Rolled a 6! Bonus roll for ${activePlayer.name}!"
            }
            state.copy(
                tokens = updatedTokens,
                phase = TurnPhase.WAITING_FOR_ROLL,
                movableTokenIds = emptyList(),
                statsByColor = updatedStats,
                finishedOrder = finishedOrder,
                statusMessage = reason
            )
        } else {
            passTurnToNextPlayer(
                state.copy(
                    tokens = updatedTokens,
                    movableTokenIds = emptyList(),
                    consecutiveSixes = 0,
                    statsByColor = updatedStats,
                    finishedOrder = finishedOrder
                )
            )
        }

        return MoveOutcome(
            updatedState = nextState,
            stepProgressPath = stepPath,
            capturedTokens = capturedList,
            reachedHome = reachedHome,
            bonusTurnGranted = bonusTurn,
            matchWinner = null
        )
    }

    fun passTurnToNextPlayer(state: LudoGameState): LudoGameState {
        val playerCount = state.players.size
        var nextIdx = (state.currentTurnIndex + 1) % playerCount
        var guard = 0
        while (state.players[nextIdx].color in state.finishedOrder && guard < playerCount) {
            nextIdx = (nextIdx + 1) % playerCount
            guard++
        }
        val nextPlayer = state.players[nextIdx]
        return state.copy(
            currentTurnIndex = nextIdx,
            phase = TurnPhase.WAITING_FOR_ROLL,
            consecutiveSixes = 0,
            movableTokenIds = emptyList(),
            turnCounter = state.turnCounter + 1,
            statusMessage = if (nextPlayer.isAi) {
                "${nextPlayer.name}'s turn..."
            } else {
                "${nextPlayer.name}'s turn — Tap the dice!"
            }
        )
    }

    fun chooseAiTokenMove(
        state: LudoGameState,
        diceValue: Int,
        difficulty: BotDifficulty
    ): Int? {
        val movableIds = getMovableTokenIds(state, diceValue)
        if (movableIds.isEmpty()) return null
        if (movableIds.size == 1) return movableIds.first()

        val activeColor = state.currentPlayer.color
        val playerTokens = state.tokens.filter { it.color == activeColor }

        if (difficulty == BotDifficulty.CASUAL && Random.nextFloat() < 0.25f) {
            return movableIds.random()
        }

        return movableIds.maxByOrNull { tokenId ->
            val token = playerTokens.first { it.id == tokenId }
            scoreMove(state, token, diceValue)
        }
    }

    private fun scoreMove(state: LudoGameState, token: TokenState, dice: Int): Double {
        val activeColor = token.color
        val targetProgress = if (token.isInYard) 0 else token.progress + dice
        var score = 0.0

        // 1. Reaching Home Goal
        if (targetProgress == 56) score += 120.0

        // 2. Entering safe Home Stretch
        if (token.progress <= 50 && targetProgress in 51..55) score += 75.0

        // 3. Capturing opponent token
        val targetGlobal = LudoBoardGeometry.globalTrackIndex(activeColor, targetProgress)
        if (targetGlobal != null && targetGlobal !in LudoBoardGeometry.allSafeOuterIndices) {
            val captures = state.tokens.count { other ->
                other.color != activeColor &&
                    other.isOnOuterTrack &&
                    LudoBoardGeometry.globalTrackIndex(other.color, other.progress) == targetGlobal
            }
            if (captures > 0) score += 130.0 * captures
        }

        // 4. Leaving Yard on 6
        if (token.isInYard && dice == 6) score += 70.0

        // 5. Landing on Safe Zone
        if (targetGlobal != null && targetGlobal in LudoBoardGeometry.allSafeOuterIndices) {
            score += 55.0
        }

        // 6. Escaping current danger if threatened behind by 1..6 steps
        if (token.isOnOuterTrack && !LudoBoardGeometry.isSafePosition(activeColor, token.progress)) {
            val currentGlobal = LudoBoardGeometry.globalTrackIndex(activeColor, token.progress)!!
            val currentlyThreatened = state.tokens.any { other ->
                other.color != activeColor && other.isOnOuterTrack && run {
                    val otherGlobal = LudoBoardGeometry.globalTrackIndex(other.color, other.progress)!!
                    val dist = (currentGlobal - otherGlobal + 52) % 52
                    dist in 1..6
                }
            }
            if (currentlyThreatened) score += 42.0
        }

        // 7. Penalty for leaving a safe cell into danger
        if (token.isOnOuterTrack && LudoBoardGeometry.isSafePosition(activeColor, token.progress)) {
            score -= 12.0
        }
        if (targetGlobal != null && targetGlobal !in LudoBoardGeometry.allSafeOuterIndices) {
            val threatenedAfter = state.tokens.any { other ->
                other.color != activeColor && other.isOnOuterTrack && run {
                    val otherGlobal = LudoBoardGeometry.globalTrackIndex(other.color, other.progress)!!
                    val dist = (targetGlobal - otherGlobal + 52) % 52
                    dist in 1..6
                }
            }
            if (threatenedAfter) score -= 24.0
        }

        // 8. General forward progress preference
        score += targetProgress * 0.4
        return score
    }
}
