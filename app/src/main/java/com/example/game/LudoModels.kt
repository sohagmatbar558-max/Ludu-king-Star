package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowSoft

enum class PlayerColor(
    val displayName: String,
    val primaryColor: Color,
    val darkColor: Color,
    val softColor: Color
) {
    RED("Red", LudoRed, LudoRedDark, LudoRedSoft),
    GREEN("Green", LudoGreen, LudoGreenDark, LudoGreenSoft),
    YELLOW("Yellow", LudoYellow, LudoYellowDark, LudoYellowSoft),
    BLUE("Blue", LudoBlue, LudoBlueDark, LudoBlueSoft);

    companion object {
        fun forPlayerCount(count: Int): List<PlayerColor> = when (count.coerceIn(2, 4)) {
            2 -> listOf(RED, YELLOW) // Classic opposite corners
            3 -> listOf(RED, GREEN, YELLOW)
            else -> listOf(RED, GREEN, YELLOW, BLUE)
        }
    }
}

enum class GameMode(val label: String) {
    VS_AI("Solo vs AI Bots"),
    PASS_AND_PLAY("Pass & Play")
}

enum class BotDifficulty(val label: String, val description: String) {
    CASUAL("Casual", "Balanced bot moves with light strategy"),
    SMART("Smart", "Prioritizes captures, safe zones, and home runs")
}

enum class AvatarId(val displayName: String) {
    KNIGHT("Royal Knight"),
    QUEEN("Star Queen"),
    WIZARD("Star Wizard"),
    CROWN("Golden Crown"),
    DICE_STAR("Lucky Die"),
    SHIELD("Valor Shield")
}

enum class BoardThemeId(
    val displayName: String,
    val subtitle: String,
    val priceCoins: Int,
    val isPremium: Boolean,
    val frameColor: Color,
    val cellLight: Color,
    val cellAlt: Color,
    val gridLineColor: Color,
    val safeStarTint: Color
) {
    CLASSIC_ROYAL(
        displayName = "Classic Royal",
        subtitle = "Crisp ivory board with rich indigo framing",
        priceCoins = 0,
        isPremium = false,
        frameColor = Color(0xFF1F185E),
        cellLight = Color(0xFFFFFDF7),
        cellAlt = Color(0xFFF3EFFA),
        gridLineColor = Color(0xFFD0C9E2),
        safeStarTint = Color(0xFF7B61FF)
    ),
    EMERALD_PALACE(
        displayName = "Emerald Palace",
        subtitle = "Jade marble court with champagne gold accents",
        priceCoins = 150,
        isPremium = true,
        frameColor = Color(0xFF0A4D3C),
        cellLight = Color(0xFFF4FBF7),
        cellAlt = Color(0xFFE1F2EA),
        gridLineColor = Color(0xFFA9D6C3),
        safeStarTint = Color(0xFFD49B00)
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        subtitle = "Obsidian arena with electric starlight contrast",
        priceCoins = 200,
        isPremium = true,
        frameColor = Color(0xFF0B0D1F),
        cellLight = Color(0xFF1B1F3B),
        cellAlt = Color(0xFF252A4D),
        gridLineColor = Color(0xFF45508A),
        safeStarTint = Color(0xFF00E5FF)
    ),
    WOODEN_HERITAGE(
        displayName = "Wooden Heritage",
        subtitle = "Handcrafted walnut wood & warm parchment",
        priceCoins = 250,
        isPremium = true,
        frameColor = Color(0xFF4E2B14),
        cellLight = Color(0xFFFFF6E5),
        cellAlt = Color(0xFFF5E5CA),
        gridLineColor = Color(0xFFC9A679),
        safeStarTint = Color(0xFFB56917)
    )
}

enum class DiceSkinId(
    val displayName: String,
    val subtitle: String,
    val priceCoins: Int,
    val isPremium: Boolean,
    val bodyColor: Color,
    val borderColor: Color,
    val pipColor: Color
) {
    IVORY_CLASSIC(
        displayName = "Ivory Classic",
        subtitle = "Timeless pearl finish with deep indigo pips",
        priceCoins = 0,
        isPremium = false,
        bodyColor = Color(0xFFFFFDF8),
        borderColor = Color(0xFFD5CEEC),
        pipColor = Color(0xFF1A1446)
    ),
    GOLDEN_ROYAL(
        displayName = "Golden Royal",
        subtitle = "Brushed 24K gold die with ruby pips",
        priceCoins = 120,
        isPremium = true,
        bodyColor = Color(0xFFFFD147),
        borderColor = Color(0xFFD48800),
        pipColor = Color(0xFFA61212)
    ),
    RUBY_CRYSTAL(
        displayName = "Ruby Crystal",
        subtitle = "Polished crimson gem with sunlit gold pips",
        priceCoins = 180,
        isPremium = true,
        bodyColor = Color(0xFFD32F2F),
        borderColor = Color(0xFFFFC107),
        pipColor = Color(0xFFFFEB3B)
    ),
    STARLIGHT_NEON(
        displayName = "Starlight Neon",
        subtitle = "Midnight cosmic cube with cyan glow pips",
        priceCoins = 220,
        isPremium = true,
        bodyColor = Color(0xFF181C3E),
        borderColor = Color(0xFF00E5FF),
        pipColor = Color(0xFF00E5FF)
    )
}

data class TokenState(
    val id: Int, // 0..3 per player
    val color: PlayerColor,
    val progress: Int = -1 // -1 = Yard, 0..50 = Outer Track, 51..55 = Home Stretch, 56 = Home
) {
    val isInYard: Boolean get() = progress == -1
    val isHome: Boolean get() = progress == 56
    val isOnOuterTrack: Boolean get() = progress in 0..50
    val isOnHomeStretch: Boolean get() = progress in 51..55
}

data class PlayerConfig(
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean,
    val avatar: AvatarId
)

data class PlayerMatchStats(
    val color: PlayerColor,
    val capturesMade: Int = 0,
    val timesCaptured: Int = 0,
    val sixesRolled: Int = 0,
    val turnsTaken: Int = 0,
    val finishRank: Int? = null
)

enum class TurnPhase {
    WAITING_FOR_ROLL,
    ROLLING,
    SELECTING_TOKEN,
    ANIMATING_MOVE,
    MATCH_FINISHED
}

data class LudoGameState(
    val mode: GameMode,
    val players: List<PlayerConfig>,
    val tokens: List<TokenState>,
    val currentTurnIndex: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val lastDiceValue: Int = 6,
    val consecutiveSixes: Int = 0,
    val movableTokenIds: List<Int> = emptyList(),
    val statusMessage: String = "Tap the dice to roll!",
    val statsByColor: Map<PlayerColor, PlayerMatchStats> = emptyMap(),
    val finishedOrder: List<PlayerColor> = emptyList(),
    val turnCounter: Int = 1
) {
    val currentPlayer: PlayerConfig get() = players[currentTurnIndex]
}
