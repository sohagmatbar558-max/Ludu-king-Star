package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.game.AvatarId
import com.example.game.BotDifficulty
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.StarGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateProfile: (String, AvatarId) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onBotDifficultyChange: (BotDifficulty) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    var draftName by remember(settings.playerName) { mutableStateOf(settings.playerName) }
    var draftAvatar by remember(settings.playerAvatar) { mutableStateOf(settings.playerAvatar) }
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Player Profile Editor
                Text("Player Profile", style = MaterialTheme.typography.titleLarge)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { if (it.length <= 18) draftName = it },
                            label = { Text("Display Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Select Avatar", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(AvatarId.entries) { avatar ->
                                val selected = draftAvatar == avatar
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { draftAvatar = avatar }
                                ) {
                                    AvatarBadge(
                                        avatar = avatar,
                                        size = 54.dp,
                                        ringColor = if (selected) StarGold else Color.Transparent
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onUpdateProfile(draftName, draftAvatar) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StarGold,
                                contentColor = Color(0xFF14103E)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_save_profile_button")
                        ) {
                            Text("Save Profile")
                        }
                    }
                }

                // Audio, Haptics & Theme
                Text("Audio & Display", style = MaterialTheme.typography.titleLarge)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingSwitchRow(
                            title = "Sound Effects",
                            subtitle = "Dice roll, pawn hops, captures, and fanfare",
                            checked = settings.soundEnabled,
                            onCheckedChange = onToggleSound,
                            testTag = "settings_sound_switch"
                        )
                        SettingSwitchRow(
                            title = "Background Music",
                            subtitle = "Gentle ambient tabletop soundtrack",
                            checked = settings.musicEnabled,
                            onCheckedChange = onToggleMusic,
                            testTag = "settings_music_switch"
                        )
                        SettingSwitchRow(
                            title = "Haptic Feedback",
                            subtitle = "Tactile vibration on rolls and captures",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            testTag = "settings_haptics_switch"
                        )
                        SettingSwitchRow(
                            title = "Royal Dark Theme",
                            subtitle = "Deep indigo tabletop visual mode",
                            checked = settings.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            testTag = "settings_dark_theme_switch"
                        )
                    }
                }

                // Gameplay Preferences
                Text("Gameplay", style = MaterialTheme.typography.titleLarge)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Default AI Difficulty", style = MaterialTheme.typography.titleMedium)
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

                // Fair Play & Architecture Info
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("About Ludo King Star", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Family-friendly classic Ludo board game. Star Coins are earned purely through gameplay and optional rewarded ads for cosmetic themes and dice skins—no real-money gambling, wagering, or cash prizes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showResetDialog = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Local Stats & Leaderboard", color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Local Stats?") },
            text = { Text("This will clear your match history and leaderboard records. Your unlocked themes, dice skins, and Star Coins will be kept.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetStats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
