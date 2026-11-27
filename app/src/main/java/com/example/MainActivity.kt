package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ads.findActivity
import com.example.game.GameMode
import com.example.ui.LudoViewModel
import com.example.ui.screens.GameBoardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardStatsScreen
import com.example.ui.screens.MatchResultScreen
import com.example.ui.screens.PlayerSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopThemesScreen
import com.example.ui.theme.LudoKingStarTheme
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class PlayerSetupRoute(val modeName: String)

@Serializable
data object GameBoardRoute

@Serializable
data object MatchResultRoute

@Serializable
data object ShopThemesRoute

@Serializable
data object LeaderboardStatsRoute

@Serializable
data object SettingsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoKingStarApp()
        }
    }
}

@Composable
fun LudoKingStarApp(
    viewModel: LudoViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()
    val lastCoinsEarned by viewModel.lastMatchCoinsEarned.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.hapticPulseEvent.collect {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LudoKingStarTheme(darkTheme = settings.darkThemeEnabled) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        settings = settings,
                        onPlayClick = { mode ->
                            navController.navigate(PlayerSetupRoute(mode.name))
                        },
                        onOpenShop = { navController.navigate(ShopThemesRoute) },
                        onOpenLeaderboard = { navController.navigate(LeaderboardStatsRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) }
                    )
                }

                composable<PlayerSetupRoute> { backStackEntry ->
                    val route = backStackEntry.toRoute<PlayerSetupRoute>()
                    val initialMode = runCatching { GameMode.valueOf(route.modeName) }
                        .getOrDefault(GameMode.VS_AI)
                    PlayerSetupScreen(
                        initialMode = initialMode,
                        settings = settings,
                        onBotDifficultyChange = viewModel::setBotDifficulty,
                        onBack = { navController.popBackStack() },
                        onStartMatch = { mode, players ->
                            viewModel.startNewMatch(mode, players)
                            navController.navigate(GameBoardRoute)
                        }
                    )
                }

                composable<GameBoardRoute> {
                    GameBoardScreen(
                        gameState = gameState,
                        settings = settings,
                        onDiceClick = viewModel::onDiceTapped,
                        onTokenClick = viewModel::onTokenTapped,
                        onToggleSound = viewModel::setSoundEnabled,
                        onToggleMusic = viewModel::setMusicEnabled,
                        onMatchFinished = {
                            navController.navigate(MatchResultRoute) {
                                popUpTo<GameBoardRoute> { inclusive = true }
                            }
                        },
                        onExitMatch = {
                            navController.popBackStack<HomeRoute>(inclusive = false)
                        }
                    )
                }

                composable<MatchResultRoute> {
                    MatchResultScreen(
                        gameState = gameState,
                        coinsEarned = lastCoinsEarned,
                        onWatchAdForBonus = {
                            viewModel.earnBonusCoinsViaRewardedAd(context.findActivity())
                        },
                        onPlayAgain = {
                            viewModel.rematch()
                            navController.navigate(GameBoardRoute) {
                                popUpTo<MatchResultRoute> { inclusive = true }
                            }
                        },
                        onBackHome = {
                            navController.popBackStack<HomeRoute>(inclusive = false)
                        }
                    )
                }

                composable<ShopThemesRoute> {
                    ShopThemesScreen(
                        settings = settings,
                        onSelectOrBuyTheme = viewModel::selectOrBuyTheme,
                        onUnlockThemeAd = viewModel::unlockThemeViaRewardedAd,
                        onSelectOrBuyDice = viewModel::selectOrBuyDiceSkin,
                        onUnlockDiceAd = viewModel::unlockDiceViaRewardedAd,
                        onEarnCoinsAd = viewModel::earnBonusCoinsViaRewardedAd,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<LeaderboardStatsRoute> {
                    LeaderboardStatsScreen(
                        leaderboard = leaderboard,
                        recentMatches = recentMatches,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        settings = settings,
                        onUpdateProfile = viewModel::updateProfile,
                        onToggleSound = viewModel::setSoundEnabled,
                        onToggleMusic = viewModel::setMusicEnabled,
                        onToggleHaptics = viewModel::setHapticsEnabled,
                        onToggleDarkTheme = viewModel::setDarkThemeEnabled,
                        onBotDifficultyChange = viewModel::setBotDifficulty,
                        onResetStats = viewModel::clearLocalStats,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 64.dp)
            )
        }
    }
}
