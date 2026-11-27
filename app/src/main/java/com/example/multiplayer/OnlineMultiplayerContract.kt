package com.example.multiplayer

import com.example.game.AvatarId
import com.example.game.PlayerColor
import kotlinx.coroutines.flow.Flow

/**
 * Clean online multiplayer architecture contract designed for future expansion
 * (e.g., Firebase Realtime Database, Firestore, or WebSocket room transport).
 */
enum class ConnectionState {
    OFFLINE,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class OnlineLobbySeat(
    val playerId: String,
    val displayName: String,
    val avatar: AvatarId,
    val color: PlayerColor,
    val isReady: Boolean,
    val isHost: Boolean
)

data class OnlineRoomSession(
    val roomCode: String,
    val maxPlayers: Int,
    val seats: List<OnlineLobbySeat>,
    val isMatchStarted: Boolean
)

sealed interface RemoteMatchEvent {
    data class DiceRolled(val playerId: String, val diceValue: Int, val turnCounter: Int) : RemoteMatchEvent
    data class TokenMoved(val playerId: String, val tokenId: Int, val turnCounter: Int) : RemoteMatchEvent
    data class PlayerLeft(val playerId: String) : RemoteMatchEvent
}

interface OnlineMatchRepository {
    val connectionState: Flow<ConnectionState>
    suspend fun createRoom(hostName: String, avatar: AvatarId, maxPlayers: Int): Result<OnlineRoomSession>
    suspend fun joinRoom(roomCode: String, playerName: String, avatar: AvatarId): Result<OnlineRoomSession>
    fun observeRoom(roomCode: String): Flow<OnlineRoomSession>
    fun observeMatchEvents(roomCode: String): Flow<RemoteMatchEvent>
    suspend fun broadcastDiceRoll(roomCode: String, diceValue: Int, turnCounter: Int): Result<Unit>
    suspend fun broadcastTokenMove(roomCode: String, tokenId: Int, turnCounter: Int): Result<Unit>
    suspend fun leaveRoom(roomCode: String): Result<Unit>
}
