package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LudoDao {

    @Query("SELECT * FROM player_stats ORDER BY wins DESC, totalScore DESC, capturesMade DESC")
    fun observeLeaderboard(): Flow<List<PlayerStatEntity>>

    @Query("SELECT * FROM player_stats WHERE playerKey = :key LIMIT 1")
    suspend fun getPlayerStat(key: String): PlayerStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerStat(stat: PlayerStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchHistory(history: MatchHistoryEntity)

    @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC LIMIT 25")
    fun observeRecentMatches(): Flow<List<MatchHistoryEntity>>

    @Query("DELETE FROM player_stats")
    suspend fun clearPlayerStats()

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()
}
