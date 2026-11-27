package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_stats")
data class PlayerStatEntity(
    @PrimaryKey val playerKey: String,
    val displayName: String,
    val avatarName: String,
    val isHuman: Boolean,
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val capturesMade: Int = 0,
    val sixesRolled: Int = 0,
    val totalScore: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeName: String,
    val playerCount: Int,
    val winnerName: String,
    val winnerColorName: String,
    val humanWon: Boolean,
    val totalTurns: Int,
    val totalCaptures: Int,
    val coinsEarned: Int,
    val playedAtMillis: Long = System.currentTimeMillis()
)
