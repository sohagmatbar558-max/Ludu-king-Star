package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.findActivity
import com.example.game.LudoGameState
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.StarGold
import kotlin.random.Random

@Composable
fun MatchResultScreen(
    gameState: LudoGameState?,
    coinsEarned: Int,
    onWatchAdForBonus: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackHome: () -> Unit
) {
    BackHandler(onBack = onBackHome)
    val context = LocalContext.current

    if (gameState == null) {
        onBackHome()
        return
    }

    val winnerColor = gameState.finishedOrder.firstOrNull() ?: gameState.players.first().color
    val winner = gameState.players.first { it.color == winnerColor }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            ConfettiOverlay(modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Victory Trophy",
                    tint = StarGold,
                    modifier = Modifier.size(64.dp)
                )

                Text(
                    text = "MATCH COMPLETE!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = StarGold
                )

                // Winner Spotlight Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = winner.color.primaryColor.copy(alpha = 0.22f)
                    ),
                    border = BorderStroke(2.dp, StarGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            avatar = winner.avatar,
                            size = 76.dp,
                            ringColor = StarGold
                        )
                        Text(
                            text = "${winner.name} Wins!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StarGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, StarGold)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = StarGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+$coinsEarned Star Coins Earned",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarGold
                                )
                            }
                        }
                    }
                }

                // Rewarded Ad Bonus Option
                OutlinedButton(
                    onClick = {
                        context.findActivity()?.let { onWatchAdForBonus() } ?: onWatchAdForBonus()
                    },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.5.dp, StarGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("result_reward_ad_button")
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = StarGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Watch Ad for +50 Bonus Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = StarGold
                    )
                }

                // Standings Table
                Text(
                    text = "Final Standings",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Start)
                )

                gameState.finishedOrder.forEachIndexed { idx, color ->
                    val player = gameState.players.first { it.color == color }
                    val stats = gameState.statsByColor[color]
                    val homeTokens = gameState.tokens.count { it.color == color && it.isHome }
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, color.primaryColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (idx == 0) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                                AvatarBadge(
                                    avatar = player.avatar,
                                    size = 38.dp,
                                    ringColor = color.primaryColor
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(player.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "$homeTokens/4 Home • ${stats?.capturesMade ?: 0} Captures • ${stats?.sixesRolled ?: 0} Sixes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackHome,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("result_home_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Home")
                    }

                    Button(
                        onClick = onPlayAgain,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StarGold,
                            contentColor = Color(0xFF14103E)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("result_play_again_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Again", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val particles = remember {
        val colors = listOf(StarGold, LudoRed, LudoGreen, LudoBlue, Color.White)
        List(36) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                colors[it % colors.size]
            )
        }
    }
    val anim by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )
    Canvas(modifier = modifier) {
        particles.forEachIndexed { idx, (xFrac, yOffset, color) ->
            val y = ((yOffset + anim + idx * 0.03f) % 1f) * size.height
            val x = xFrac * size.width
            drawCircle(
                color = color.copy(alpha = 0.55f),
                radius = if (idx % 2 == 0) 6f else 4f,
                center = Offset(x, y)
            )
        }
    }
}
