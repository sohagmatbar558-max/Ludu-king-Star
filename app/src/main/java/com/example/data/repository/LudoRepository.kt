package com.example.data.repository

import com.example.data.local.LudoDao
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.PlayerStatEntity
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.UserSettings
import com.example.game.AvatarId
import com.example.game.BoardThemeId
import com.example.game.BotDifficulty
import com.example.game.DiceSkinId
import com.example.game.GameMode
import com.example.game.LudoGameState
import kotlinx.coroutines.flow.Flow

class LudoRepository(
    private val dao: LudoDao,
    val settingsStore: SettingsDataStore
) {
    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow
    val leaderboardFlow: Flow<List<PlayerStatEntity>> = dao.observeLeaderboard()
    val recentMatchesFlow: Flow<List<MatchHistoryEntity>> = dao.observeRecentMatches()

    suspend fun recordMatchResult(finalState: LudoGameState): Int {
        val winnerColor = finalState.finishedOrder.firstOrNull() ?: return 0
        val winnerPlayer = finalState.players.first { it.color == winnerColor }
        val humanWon = !winnerPlayer.isAi
        val coinsEarned = when {
            finalState.mode == GameMode.PASS_AND_PLAY -> 40
            humanWon -> 60
            else -> 20
        }

        val totalCaptures = finalState.statsByColor.values.sumOf { it.capturesMade }

        dao.insertMatchHistory(
            MatchHistoryEntity(
                modeName = finalState.mode.label,
                playerCount = finalState.players.size,
                winnerName = winnerPlayer.name,
                winnerColorName = winnerColor.displayName,
                humanWon = humanWon,
                totalTurns = finalState.turnCounter,
                totalCaptures = totalCaptures,
                coinsEarned = coinsEarned
            )
        )

        finalState.players.forEach { player ->
            val stats = finalState.statsByColor[player.color]
            val rank = stats?.finishRank ?: finalState.players.size
            val isWinner = rank == 1
            val key = if (player.isAi) {
                "bot_${player.name.lowercase().replace(" ", "_")}"
            } else {
                "human_${player.name.lowercase().replace(" ", "_")}"
            }
            val existing = dao.getPlayerStat(key)
            val pointsEarned = (if (isWinner) 100 else 25) + (stats?.capturesMade ?: 0) * 15
            dao.upsertPlayerStat(
                PlayerStatEntity(
                    playerKey = key,
                    displayName = player.name,
                    avatarName = player.avatar.name,
                    isHuman = !player.isAi,
                    matchesPlayed = (existing?.matchesPlayed ?: 0) + 1,
                    wins = (existing?.wins ?: 0) + if (isWinner) 1 else 0,
                    capturesMade = (existing?.capturesMade ?: 0) + (stats?.capturesMade ?: 0),
                    sixesRolled = (existing?.sixesRolled ?: 0) + (stats?.sixesRolled ?: 0),
                    totalScore = (existing?.totalScore ?: 0) + pointsEarned,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }

        settingsStore.addStarCoins(coinsEarned)
        return coinsEarned
    }

    suspend fun clearAllStats() {
        dao.clearPlayerStats()
        dao.clearMatchHistory()
    }

    suspend fun setSoundEnabled(enabled: Boolean) = settingsStore.setSoundEnabled(enabled)
    suspend fun setMusicEnabled(enabled: Boolean) = settingsStore.setMusicEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = settingsStore.setHapticsEnabled(enabled)
    suspend fun setDarkThemeEnabled(enabled: Boolean) = settingsStore.setDarkThemeEnabled(enabled)
    suspend fun setBotDifficulty(difficulty: BotDifficulty) = settingsStore.setBotDifficulty(difficulty)
    suspend fun updateProfile(name: String, avatar: AvatarId) = settingsStore.updateProfile(name, avatar)
    suspend fun addBonusCoins(amount: Int) = settingsStore.addStarCoins(amount)
    suspend fun selectBoardTheme(theme: BoardThemeId) = settingsStore.selectBoardTheme(theme)
    suspend fun unlockBoardTheme(theme: BoardThemeId, coinCost: Int) = settingsStore.unlockBoardTheme(theme, coinCost)
    suspend fun selectDiceSkin(skin: DiceSkinId) = settingsStore.selectDiceSkin(skin)
    suspend fun unlockDiceSkin(skin: DiceSkinId, coinCost: Int) = settingsStore.unlockDiceSkin(skin, coinCost)
}
