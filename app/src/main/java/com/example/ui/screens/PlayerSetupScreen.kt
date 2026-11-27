package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.game.AvatarId
import com.example.game.BotDifficulty
import com.example.game.GameMode
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.StarGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSetupScreen(
    initialMode: GameMode,
    settings: UserSettings,
    onBotDifficultyChange: (BotDifficulty) -> Unit,
    onBack: () -> Unit,
    onStartMatch: (GameMode, List<PlayerConfig>) -> Unit
) {
    var selectedMode by remember { mutableStateOf(initialMode) }
    var playerCount by remember { mutableIntStateOf(4) }

    val defaultBots = listOf("Captain Emerald", "Solar Bot", "Azure Knight")
    val defaultAvatars = listOf(
        settings.playerAvatar,
        AvatarId.QUEEN,
        AvatarId.WIZARD,
        AvatarId.SHIELD
    )

    val seatNames = remember {
        mutableStateListOf(
            settings.playerName,
            "Player 2",
            "Player 3",
            "Player 4"
        )
    }
    val seatAvatars = remember {
        mutableStateListOf(
            defaultAvatars[0],
            defaultAvatars[1],
            defaultAvatars[2],
            defaultAvatars[3]
        )
    }
    val seatIsAi = remember {
        mutableStateListOf(
            false,
            initialMode == GameMode.VS_AI,
            initialMode == GameMode.VS_AI,
            initialMode == GameMode.VS_AI
        )
    }

    val activeColors = PlayerColor.forPlayerCount(playerCount)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Match Setup", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = {
                            val configs = activeColors.mapIndexed { idx, color ->
                                val rawName = seatNames[idx].trim()
                                val fallbackName = if (seatIsAi[idx]) {
                                    defaultBots.getOrElse(idx - 1) { "Star Bot ${idx + 1}" }
                                } else {
                                    "Player ${idx + 1}"
                                }
                                PlayerConfig(
                                    color = color,
                                    name = rawName.ifEmpty { fallbackName },
                                    isAi = seatIsAi[idx],
                                    avatar = seatAvatars[idx]
                                )
                            }
                            onStartMatch(selectedMode, configs)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StarGold,
                            contentColor = Color(0xFF14103E)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_match_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START MATCH",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Mode Selector
                Text("Game Mode", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    GameMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = selectedMode == mode,
                            onClick = {
                                selectedMode = mode
                                for (i in 1..3) {
                                    seatIsAi[i] = (mode == GameMode.VS_AI)
                                    if (mode == GameMode.VS_AI && seatNames[i].startsWith("Player ")) {
                                        seatNames[i] = defaultBots.getOrElse(i - 1) { "Bot $i" }
                                    } else if (mode == GameMode.PASS_AND_PLAY && seatNames[i] in defaultBots) {
                                        seatNames[i] = "Player ${i + 1}"
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, GameMode.entries.size),
                            icon = {
                                Icon(
                                    imageVector = if (mode == GameMode.VS_AI) Icons.Filled.SmartToy else Icons.Filled.Groups,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }

                // Player Count Selector
                Text("Number of Players", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = playerCount == count
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) StarGold else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) StarGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { playerCount = count }
                                .testTag("player_count_$count")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count Players",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color(0xFF14103E) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // AI Difficulty Selector when any AI is active
                if (seatIsAi.take(playerCount).any { it }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Bot Difficulty", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = settings.botDifficulty == diff,
                                    onClick = { onBotDifficultyChange(diff) },
                                    label = { Text(diff.label) }
                                )
                            }
                        }
                        Text(
                            text = settings.botDifficulty.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Player Seat Customizer Cards
                Text("Players (${activeColors.size})", style = MaterialTheme.typography.titleMedium)
                activeColors.forEachIndexed { idx, color ->
                    val isAi = seatIsAi[idx]
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.5.dp, color.primaryColor.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(
                                        avatar = seatAvatars[idx],
                                        size = 44.dp,
                                        ringColor = color.primaryColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                val all = AvatarId.entries
                                                val next = all[(all.indexOf(seatAvatars[idx]) + 1) % all.size]
                                                seatAvatars[idx] = next
                                            }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${color.displayName} Corner",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = color.primaryColor
                                        )
                                        Text(
                                            text = "Tap avatar to switch",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (idx > 0) {
                                    FilterChip(
                                        selected = isAi,
                                        onClick = {
                                            seatIsAi[idx] = !seatIsAi[idx]
                                            if (seatIsAi[idx] && seatNames[idx].startsWith("Player ")) {
                                                seatNames[idx] = defaultBots.getOrElse(idx - 1) { "Bot ${idx + 1}" }
                                            } else if (!seatIsAi[idx] && seatNames[idx] in defaultBots) {
                                                seatNames[idx] = "Player ${idx + 1}"
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isAi) Icons.Filled.SmartToy else Icons.Filled.Person,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (isAi) "AI Bot" else "Human") }
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = color.primaryColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "Host",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = color.primaryColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = seatNames[idx],
                                onValueChange = { if (it.length <= 16) seatNames[idx] = it },
                                singleLine = true,
                                label = { Text("Player Name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
