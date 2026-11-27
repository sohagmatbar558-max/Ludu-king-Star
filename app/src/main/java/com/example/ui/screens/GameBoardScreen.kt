package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobBanner
import com.example.data.preferences.UserSettings
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.TurnPhase
import com.example.ui.components.AnimatedDiceView
import com.example.ui.components.AvatarBadge
import com.example.ui.components.LudoBoardView
import com.example.ui.theme.StarGold
import kotlinx.coroutines.delay

@Composable
fun GameBoardScreen(
    gameState: LudoGameState?,
    settings: UserSettings,
    onDiceClick: () -> Unit,
    onTokenClick: (Int, PlayerColor) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onMatchFinished: () -> Unit,
    onExitMatch: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitDialog = true
    }

    LaunchedEffect(gameState?.phase) {
        if (gameState?.phase == TurnPhase.MATCH_FINISHED) {
            delay(1100)
            onMatchFinished()
        }
    }

    if (gameState == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Preparing Ludo Board...", style = MaterialTheme.typography.titleLarge)
        }
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier.navigationBarsPadding()
            ) {
                AdMobBanner(modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth > 620.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1.1f),
                        contentAlignment = Alignment.Center
                    ) {
                        LudoBoardView(
                            gameState = gameState,
                            theme = settings.selectedBoardTheme,
                            onTokenClick = onTokenClick
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameTopControls(
                            turnCounter = gameState.turnCounter,
                            soundEnabled = settings.soundEnabled,
                            musicEnabled = settings.musicEnabled,
                            onToggleSound = onToggleSound,
                            onToggleMusic = onToggleMusic,
                            onShowRules = { showRulesDialog = true },
                            onExitClick = { showExitDialog = true }
                        )

                        PlayerGridPanel(gameState = gameState)

                        DiceControlDeck(
                            gameState = gameState,
                            settings = settings,
                            onDiceClick = onDiceClick
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GameTopControls(
                        turnCounter = gameState.turnCounter,
                        soundEnabled = settings.soundEnabled,
                        musicEnabled = settings.musicEnabled,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                        onShowRules = { showRulesDialog = true },
                        onExitClick = { showExitDialog = true }
                    )

                    // Top two seats (Red & Green)
                    TopBottomSeatRow(
                        leftColor = PlayerColor.RED,
                        rightColor = PlayerColor.GREEN,
                        gameState = gameState
                    )

                    // Centerpiece 15x15 Ludo Board
                    LudoBoardView(
                        gameState = gameState,
                        theme = settings.selectedBoardTheme,
                        onTokenClick = onTokenClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 4.dp)
                    )

                    // Bottom two seats (Blue & Yellow)
                    TopBottomSeatRow(
                        leftColor = PlayerColor.BLUE,
                        rightColor = PlayerColor.YELLOW,
                        gameState = gameState
                    )

                    DiceControlDeck(
                        gameState = gameState,
                        settings = settings,
                        onDiceClick = onDiceClick
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Leave Current Match?") },
            text = { Text("Your ongoing board progress will be lost if you exit to the home menu.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitMatch()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Leave Match")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Keep Playing")
                }
            }
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            title = { Text("Ludo King Star Rules") },
            text = {
                Text(
                    "• Roll a 6 to release a token from your home yard.\n" +
                        "• Rolling a 6, capturing an opponent, or reaching the center Home grants a bonus roll.\n" +
                        "• Rolling three 6s in a row forfeits the turn.\n" +
                        "• Star squares and colored Start squares are Safe Zones where no captures happen.\n" +
                        "• Exact roll is required to enter the center Home triangle. First player with all 4 tokens Home wins!"
                )
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun GameTopControls(
    turnCounter: Int,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onShowRules: () -> Unit,
    onExitClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExitClick, modifier = Modifier.testTag("game_exit_button")) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit match")
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Turn $turnCounter",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onToggleSound(!soundEnabled) }) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Toggle sound effects"
                )
            }
            IconButton(onClick = { onToggleMusic(!musicEnabled) }) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    contentDescription = "Toggle background music"
                )
            }
            IconButton(onClick = onShowRules) {
                Icon(Icons.Filled.HelpOutline, contentDescription = "Ludo rules")
            }
        }
    }
}

@Composable
private fun TopBottomSeatRow(
    leftColor: PlayerColor,
    rightColor: PlayerColor,
    gameState: LudoGameState
) {
    val leftPlayer = gameState.players.firstOrNull { it.color == leftColor }
    val rightPlayer = gameState.players.firstOrNull { it.color == rightColor }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leftPlayer != null) {
            PlayerSeatCard(
                player = leftPlayer,
                homeCount = gameState.tokens.count { it.color == leftPlayer.color && it.isHome },
                isCurrentTurn = gameState.currentPlayer.color == leftPlayer.color,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (rightPlayer != null) {
            PlayerSeatCard(
                player = rightPlayer,
                homeCount = gameState.tokens.count { it.color == rightPlayer.color && it.isHome },
                isCurrentTurn = gameState.currentPlayer.color == rightPlayer.color,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerGridPanel(gameState: LudoGameState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gameState.players.forEach { player ->
            PlayerSeatCard(
                player = player,
                homeCount = gameState.tokens.count { it.color == player.color && it.isHome },
                isCurrentTurn = gameState.currentPlayer.color == player.color,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlayerSeatCard(
    player: PlayerConfig,
    homeCount: Int,
    isCurrentTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (isCurrentTurn) StarGold else player.color.primaryColor.copy(alpha = 0.35f),
        label = "seat_border"
    )
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentTurn) {
                player.color.primaryColor.copy(alpha = 0.20f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            }
        ),
        border = BorderStroke(if (isCurrentTurn) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            AvatarBadge(
                avatar = player.avatar,
                size = 32.dp,
                ringColor = player.color.primaryColor
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (player.isAi) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = "AI Bot",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "$homeCount/4 Home",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrentTurn) StarGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DiceControlDeck(
    gameState: LudoGameState,
    settings: UserSettings,
    onDiceClick: () -> Unit
) {
    val currentPlayer = gameState.currentPlayer
    val canHumanRoll = gameState.phase == TurnPhase.WAITING_FOR_ROLL && !currentPlayer.isAi

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.5.dp, currentPlayer.color.primaryColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${currentPlayer.name} (${currentPlayer.color.displayName})",
                    style = MaterialTheme.typography.titleMedium,
                    color = currentPlayer.color.primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = gameState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("game_status_text")
                )
            }

            AnimatedDiceView(
                value = gameState.lastDiceValue,
                skin = settings.selectedDiceSkin,
                isRolling = gameState.phase == TurnPhase.ROLLING,
                isEnabled = canHumanRoll,
                accentColor = currentPlayer.color.primaryColor,
                size = 60.dp,
                onClick = onDiceClick
            )
        }
    }
}
