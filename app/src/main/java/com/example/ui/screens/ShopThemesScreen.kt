package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobBanner
import com.example.ads.findActivity
import com.example.data.preferences.UserSettings
import com.example.game.BoardThemeId
import com.example.game.DiceSkinId
import com.example.ui.components.AnimatedDiceView
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.StarGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopThemesScreen(
    settings: UserSettings,
    onSelectOrBuyTheme: (BoardThemeId) -> Unit,
    onUnlockThemeAd: (Activity?, BoardThemeId) -> Unit,
    onSelectOrBuyDice: (DiceSkinId) -> Unit,
    onUnlockDiceAd: (Activity?, DiceSkinId) -> Unit,
    onEarnCoinsAd: (Activity?) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val activity = LocalContext.current.findActivity()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Themes & Dice Skins", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StarGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, StarGold),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${settings.starCoins}", style = MaterialTheme.typography.labelLarge, color = StarGold)
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                AdMobBanner(modifier = Modifier.padding(vertical = 2.dp))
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
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Board Themes") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Dice Skins") }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Free Star Coins Rewarded Ad Banner
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = StarGold.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, StarGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("Earn Free Star Coins", style = MaterialTheme.typography.titleMedium, color = StarGold)
                                Text(
                                    "Watch a short rewarded ad or play matches to unlock premium cosmetics!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onEarnCoinsAd(activity) },
                                colors = ButtonDefaults.buttonColors(containerColor = StarGold, contentColor = Color(0xFF14103E)),
                                modifier = Modifier.testTag("shop_watch_coins_ad")
                            ) {
                                Text("+50", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (selectedTab == 0) {
                        BoardThemeId.entries.forEach { theme ->
                            val isUnlocked = theme in settings.unlockedBoardThemes
                            val isEquipped = settings.selectedBoardTheme == theme
                            ThemeCosmeticCard(
                                theme = theme,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                canAfford = settings.starCoins >= theme.priceCoins,
                                onEquipOrBuy = { onSelectOrBuyTheme(theme) },
                                onWatchAd = { onUnlockThemeAd(activity, theme) }
                            )
                        }
                    } else {
                        DiceSkinId.entries.forEach { skin ->
                            val isUnlocked = skin in settings.unlockedDiceSkins
                            val isEquipped = settings.selectedDiceSkin == skin
                            DiceCosmeticCard(
                                skin = skin,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                canAfford = settings.starCoins >= skin.priceCoins,
                                onEquipOrBuy = { onSelectOrBuyDice(skin) },
                                onWatchAd = { onUnlockDiceAd(activity, skin) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCosmeticCard(
    theme: BoardThemeId,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onEquipOrBuy: () -> Unit,
    onWatchAd: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(if (isEquipped) 2.dp else 1.dp, if (isEquipped) StarGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Miniature 2x2 Board Swatch Preview
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.frameColor)
                        .border(2.dp, StarGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(6.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)).background(LudoRed))
                            Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)).background(LudoGreen))
                        }
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)).background(LudoBlue))
                            Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)).background(LudoYellow))
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(theme.displayName, style = MaterialTheme.typography.titleMedium)
                        if (isEquipped) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = StarGold, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isUnlocked) {
                Button(
                    onClick = onEquipOrBuy,
                    enabled = !isEquipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) MaterialTheme.colorScheme.surface else StarGold,
                        contentColor = Color(0xFF14103E)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEquipped) "Equipped" else "Equip Theme")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onEquipOrBuy,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = StarGold, contentColor = Color(0xFF14103E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${theme.priceCoins} Coins")
                    }
                    OutlinedButton(
                        onClick = onWatchAd,
                        border = BorderStroke(1.dp, StarGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = StarGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Watch Ad", color = StarGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceCosmeticCard(
    skin: DiceSkinId,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onEquipOrBuy: () -> Unit,
    onWatchAd: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(if (isEquipped) 2.dp else 1.dp, if (isEquipped) StarGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedDiceView(
                    value = 6,
                    skin = skin,
                    isRolling = false,
                    isEnabled = false,
                    accentColor = StarGold,
                    size = 56.dp,
                    onClick = {}
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(skin.displayName, style = MaterialTheme.typography.titleMedium)
                        if (isEquipped) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = StarGold, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = skin.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isUnlocked) {
                Button(
                    onClick = onEquipOrBuy,
                    enabled = !isEquipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) MaterialTheme.colorScheme.surface else StarGold,
                        contentColor = Color(0xFF14103E)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEquipped) "Equipped" else "Equip Dice")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onEquipOrBuy,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = StarGold, contentColor = Color(0xFF14103E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${skin.priceCoins} Coins")
                    }
                    OutlinedButton(
                        onClick = onWatchAd,
                        border = BorderStroke(1.dp, StarGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = StarGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Watch Ad", color = StarGold)
                    }
                }
            }
        }
    }
}
