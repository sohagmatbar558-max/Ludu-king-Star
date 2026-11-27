package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMobManager
import com.example.ads.RewardedAdController
import com.example.audio.SoundEffectsManager
import com.example.data.local.LudoDatabase
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.PlayerStatEntity
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.UserSettings
import com.example.data.repository.LudoRepository
import com.example.game.AvatarId
import com.example.game.BoardThemeId
import com.example.game.BotDifficulty
import com.example.game.DiceSkinId
import com.example.game.GameMode
import com.example.game.LudoGameState
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.RollOutcome
import com.example.game.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LudoRepository(
        dao = LudoDatabase.getInstance(application).ludoDao(),
        settingsStore = SettingsDataStore(application)
    )

    val soundManager = SoundEffectsManager()
    val rewardedAdController = RewardedAdController(application)

    val settings: StateFlow<UserSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val leaderboard: StateFlow<List<PlayerStatEntity>> = repository.leaderboardFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentMatches: StateFlow<List<MatchHistoryEntity>> = repository.recentMatchesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _gameState = MutableStateFlow<LudoGameState?>(null)
    val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

    private val _lastMatchCoinsEarned = MutableStateFlow(0)
    val lastMatchCoinsEarned: StateFlow<Int> = _lastMatchCoinsEarned.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _hapticPulseEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val hapticPulseEvent: SharedFlow<Unit> = _hapticPulseEvent.asSharedFlow()

    private var turnPipelineJob: Job? = null
    private var lastConfig: Pair<GameMode, List<PlayerConfig>>? = null

    init {
        AdMobManager.initialize(application)
        rewardedAdController.preload()
        viewModelScope.launch {
            settings.collect { userSettings ->
                soundManager.soundEnabled = userSettings.soundEnabled
                soundManager.musicEnabled = userSettings.musicEnabled
            }
        }
    }

    fun onAppForegroundChanged(isForeground: Boolean) {
        soundManager.onForegroundChanged(isForeground)
    }

    fun startNewMatch(mode: GameMode, players: List<PlayerConfig>) {
        turnPipelineJob?.cancel()
        lastConfig = mode to players
        _lastMatchCoinsEarned.value = 0
        val initial = LudoRulesEngine.createInitialState(players, mode)
        _gameState.value = initial
        scheduleBotTurnIfNeeded(initial)
    }

    fun rematch() {
        val config = lastConfig ?: return
        startNewMatch(config.first, config.second)
    }

    fun onDiceTapped() {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.WAITING_FOR_ROLL) return
        if (current.currentPlayer.isAi) return
        executeRoll()
    }

    private fun executeRoll() {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.WAITING_FOR_ROLL) return

        turnPipelineJob?.cancel()
        turnPipelineJob = viewModelScope.launch {
            _gameState.value = current.copy(
                phase = TurnPhase.ROLLING,
                statusMessage = "${current.currentPlayer.name} is rolling..."
            )
            soundManager.playDiceRoll()
            emitHapticIfEnabled()

            // Brief visual dice tumble cycle
            repeat(5) {
                val previewFace = Random.nextInt(1, 7)
                _gameState.value = _gameState.value?.copy(lastDiceValue = previewFace)
                delay(65)
            }

            val finalDice = Random.nextInt(1, 7)
            val preRollState = _gameState.value?.copy(phase = TurnPhase.WAITING_FOR_ROLL) ?: return@launch
            when (val outcome = LudoRulesEngine.applyDiceRoll(preRollState, finalDice)) {
                is RollOutcome.TripleSixForfeit -> {
                    _gameState.value = outcome.intermediateState
                    delay(1050)
                    _gameState.value = outcome.nextTurnState
                    scheduleBotTurnIfNeeded(outcome.nextTurnState)
                }
                is RollOutcome.NoMovesAutoPass -> {
                    _gameState.value = outcome.intermediateState
                    delay(850)
                    _gameState.value = outcome.nextTurnState
                    scheduleBotTurnIfNeeded(outcome.nextTurnState)
                }
                is RollOutcome.AwaitTokenSelection -> {
                    _gameState.value = outcome.updatedState
                    val player = outcome.updatedState.currentPlayer
                    if (player.isAi) {
                        delay(420)
                        val chosenId = LudoRulesEngine.chooseAiTokenMove(
                            state = outcome.updatedState,
                            diceValue = finalDice,
                            difficulty = settings.value.botDifficulty
                        )
                        if (chosenId != null) {
                            executeTokenMove(chosenId)
                        }
                    } else {
                        // Auto-move if all movable tokens are functionally identical (e.g., all in yard or only 1 valid token)
                        val movableTokens = outcome.updatedState.tokens.filter {
                            it.color == player.color && it.id in outcome.movableTokenIds
                        }
                        val distinctProgress = movableTokens.map { it.progress }.distinct()
                        if (movableTokens.size == 1 || distinctProgress.size == 1) {
                            delay(240)
                            executeTokenMove(movableTokens.first().id)
                        }
                    }
                }
            }
        }
    }

    fun onTokenTapped(tokenId: Int, color: PlayerColor) {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.SELECTING_TOKEN) return
        if (current.currentPlayer.isAi) return
        if (current.currentPlayer.color != color) return
        if (tokenId !in current.movableTokenIds) return

        turnPipelineJob?.cancel()
        turnPipelineJob = viewModelScope.launch {
            executeTokenMove(tokenId)
        }
    }

    private suspend fun executeTokenMove(tokenId: Int) {
        val current = _gameState.value ?: return
        val activeColor = current.currentPlayer.color
        val outcome = LudoRulesEngine.applyTokenMove(current, tokenId)

        // Animate hop-by-hop along the path for crisp physical tabletop feel
        _gameState.value = current.copy(
            phase = TurnPhase.ANIMATING_MOVE,
            movableTokenIds = emptyList()
        )
        outcome.stepProgressPath.forEachIndexed { idx, stepProg ->
            soundManager.playTokenHop(idx)
            val updatedTokens = _gameState.value?.tokens?.map { token ->
                if (token.color == activeColor && token.id == tokenId) {
                    token.copy(progress = stepProg)
                } else token
            } ?: emptyList()
            _gameState.value = _gameState.value?.copy(tokens = updatedTokens)
            delay(115)
        }

        if (outcome.capturedTokens.isNotEmpty()) {
            soundManager.playCapture()
            emitHapticIfEnabled()
        } else if (outcome.reachedHome) {
            soundManager.playHomeReached()
            emitHapticIfEnabled()
        }

        _gameState.value = outcome.updatedState

        if (outcome.matchWinner != null) {
            soundManager.playVictoryFanfare()
            val earned = repository.recordMatchResult(outcome.updatedState)
            _lastMatchCoinsEarned.value = earned
        } else {
            scheduleBotTurnIfNeeded(outcome.updatedState)
        }
    }

    private fun scheduleBotTurnIfNeeded(state: LudoGameState) {
        if (state.phase == TurnPhase.WAITING_FOR_ROLL && state.currentPlayer.isAi) {
            turnPipelineJob?.cancel()
            turnPipelineJob = viewModelScope.launch {
                delay(550)
                executeRoll()
            }
        }
    }

    private fun emitHapticIfEnabled() {
        if (settings.value.hapticsEnabled) {
            _hapticPulseEvent.tryEmit(Unit)
        }
    }

    // Settings & Cosmetic Shop actions
    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMusicEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkThemeEnabled(enabled) }
    }

    fun setBotDifficulty(difficulty: BotDifficulty) {
        viewModelScope.launch { repository.setBotDifficulty(difficulty) }
    }

    fun updateProfile(name: String, avatar: AvatarId) {
        viewModelScope.launch {
            repository.updateProfile(name, avatar)
            _toastEvents.tryEmit("Profile saved!")
        }
    }

    fun selectOrBuyTheme(theme: BoardThemeId) {
        viewModelScope.launch {
            val current = settings.first()
            if (theme in current.unlockedBoardThemes) {
                repository.selectBoardTheme(theme)
                _toastEvents.tryEmit("${theme.displayName} theme equipped!")
            } else {
                val purchased = repository.unlockBoardTheme(theme, theme.priceCoins)
                if (purchased) {
                    _toastEvents.tryEmit("Unlocked & equipped ${theme.displayName}!")
                } else {
                    _toastEvents.tryEmit("Need ${theme.priceCoins} Star Coins or watch a Rewarded Ad!")
                }
            }
        }
    }

    fun selectOrBuyDiceSkin(skin: DiceSkinId) {
        viewModelScope.launch {
            val current = settings.first()
            if (skin in current.unlockedDiceSkins) {
                repository.selectDiceSkin(skin)
                _toastEvents.tryEmit("${skin.displayName} dice equipped!")
            } else {
                val purchased = repository.unlockDiceSkin(skin, skin.priceCoins)
                if (purchased) {
                    _toastEvents.tryEmit("Unlocked & equipped ${skin.displayName}!")
                } else {
                    _toastEvents.tryEmit("Need ${skin.priceCoins} Star Coins or watch a Rewarded Ad!")
                }
            }
        }
    }

    fun unlockThemeViaRewardedAd(activity: Activity?, theme: BoardThemeId) {
        rewardedAdController.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.unlockBoardTheme(theme, coinCost = 0)
                    _toastEvents.tryEmit("Reward earned! ${theme.displayName} unlocked!")
                }
            },
            onUnavailable = { message ->
                _toastEvents.tryEmit(message)
            }
        )
    }

    fun unlockDiceViaRewardedAd(activity: Activity?, skin: DiceSkinId) {
        rewardedAdController.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.unlockDiceSkin(skin, coinCost = 0)
                    _toastEvents.tryEmit("Reward earned! ${skin.displayName} unlocked!")
                }
            },
            onUnavailable = { message ->
                _toastEvents.tryEmit(message)
            }
        )
    }

    fun earnBonusCoinsViaRewardedAd(activity: Activity?) {
        rewardedAdController.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    repository.addBonusCoins(50)
                    _toastEvents.tryEmit("+50 Star Coins added!")
                }
            },
            onUnavailable = { message ->
                _toastEvents.tryEmit(message)
            }
        )
    }

    fun clearLocalStats() {
        viewModelScope.launch {
            repository.clearAllStats()
            _toastEvents.tryEmit("Local stats & leaderboard cleared.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
