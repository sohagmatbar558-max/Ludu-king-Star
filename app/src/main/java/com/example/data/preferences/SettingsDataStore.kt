package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AvatarId
import com.example.game.BoardThemeId
import com.example.game.BotDifficulty
import com.example.game.DiceSkinId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_king_star_prefs")

data class UserSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val botDifficulty: BotDifficulty = BotDifficulty.SMART,
    val playerName: String = "Star Player",
    val playerAvatar: AvatarId = AvatarId.KNIGHT,
    val starCoins: Int = 100,
    val selectedBoardTheme: BoardThemeId = BoardThemeId.CLASSIC_ROYAL,
    val unlockedBoardThemes: Set<BoardThemeId> = setOf(BoardThemeId.CLASSIC_ROYAL),
    val selectedDiceSkin: DiceSkinId = DiceSkinId.IVORY_CLASSIC,
    val unlockedDiceSkins: Set<DiceSkinId> = setOf(DiceSkinId.IVORY_CLASSIC)
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val BOT_DIFFICULTY = stringPreferencesKey("bot_difficulty")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val PLAYER_AVATAR = stringPreferencesKey("player_avatar")
        val STAR_COINS = intPreferencesKey("star_coins")
        val SELECTED_BOARD_THEME = stringPreferencesKey("selected_board_theme")
        val UNLOCKED_BOARD_THEMES = stringSetPreferencesKey("unlocked_board_themes")
        val SELECTED_DICE_SKIN = stringPreferencesKey("selected_dice_skin")
        val UNLOCKED_DICE_SKINS = stringSetPreferencesKey("unlocked_dice_skins")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val difficulty = prefs[Keys.BOT_DIFFICULTY]?.let {
            runCatching { BotDifficulty.valueOf(it) }.getOrNull()
        } ?: BotDifficulty.SMART

        val avatar = prefs[Keys.PLAYER_AVATAR]?.let {
            runCatching { AvatarId.valueOf(it) }.getOrNull()
        } ?: AvatarId.KNIGHT

        val selectedTheme = prefs[Keys.SELECTED_BOARD_THEME]?.let {
            runCatching { BoardThemeId.valueOf(it) }.getOrNull()
        } ?: BoardThemeId.CLASSIC_ROYAL

        val unlockedThemes = prefs[Keys.UNLOCKED_BOARD_THEMES]
            ?.mapNotNull { runCatching { BoardThemeId.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?.plus(BoardThemeId.CLASSIC_ROYAL)
            ?: setOf(BoardThemeId.CLASSIC_ROYAL)

        val selectedDice = prefs[Keys.SELECTED_DICE_SKIN]?.let {
            runCatching { DiceSkinId.valueOf(it) }.getOrNull()
        } ?: DiceSkinId.IVORY_CLASSIC

        val unlockedDice = prefs[Keys.UNLOCKED_DICE_SKINS]
            ?.mapNotNull { runCatching { DiceSkinId.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?.plus(DiceSkinId.IVORY_CLASSIC)
            ?: setOf(DiceSkinId.IVORY_CLASSIC)

        UserSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            botDifficulty = difficulty,
            playerName = prefs[Keys.PLAYER_NAME]?.takeIf { it.isNotBlank() } ?: "Star Player",
            playerAvatar = avatar,
            starCoins = prefs[Keys.STAR_COINS] ?: 100,
            selectedBoardTheme = selectedTheme,
            unlockedBoardThemes = unlockedThemes,
            selectedDiceSkin = selectedDice,
            unlockedDiceSkins = unlockedDice
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setBotDifficulty(difficulty: BotDifficulty) {
        context.dataStore.edit { it[Keys.BOT_DIFFICULTY] = difficulty.name }
    }

    suspend fun updateProfile(name: String, avatar: AvatarId) {
        val cleanName = name.trim().take(18).ifEmpty { "Star Player" }
        context.dataStore.edit {
            it[Keys.PLAYER_NAME] = cleanName
            it[Keys.PLAYER_AVATAR] = avatar.name
        }
    }

    suspend fun addStarCoins(amount: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.STAR_COINS] ?: 100
            prefs[Keys.STAR_COINS] = (current + amount).coerceAtLeast(0)
        }
    }

    suspend fun selectBoardTheme(theme: BoardThemeId) {
        context.dataStore.edit { it[Keys.SELECTED_BOARD_THEME] = theme.name }
    }

    suspend fun unlockBoardTheme(theme: BoardThemeId, coinCost: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentCoins = prefs[Keys.STAR_COINS] ?: 100
            val unlocked = prefs[Keys.UNLOCKED_BOARD_THEMES]?.toMutableSet()
                ?: mutableSetOf(BoardThemeId.CLASSIC_ROYAL.name)
            if (theme.name in unlocked) {
                prefs[Keys.SELECTED_BOARD_THEME] = theme.name
                success = true
            } else if (currentCoins >= coinCost) {
                prefs[Keys.STAR_COINS] = currentCoins - coinCost
                unlocked.add(theme.name)
                prefs[Keys.UNLOCKED_BOARD_THEMES] = unlocked
                prefs[Keys.SELECTED_BOARD_THEME] = theme.name
                success = true
            }
        }
        return success
    }

    suspend fun selectDiceSkin(skin: DiceSkinId) {
        context.dataStore.edit { it[Keys.SELECTED_DICE_SKIN] = skin.name }
    }

    suspend fun unlockDiceSkin(skin: DiceSkinId, coinCost: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentCoins = prefs[Keys.STAR_COINS] ?: 100
            val unlocked = prefs[Keys.UNLOCKED_DICE_SKINS]?.toMutableSet()
                ?: mutableSetOf(DiceSkinId.IVORY_CLASSIC.name)
            if (skin.name in unlocked) {
                prefs[Keys.SELECTED_DICE_SKIN] = skin.name
                success = true
            } else if (currentCoins >= coinCost) {
                prefs[Keys.STAR_COINS] = currentCoins - coinCost
                unlocked.add(skin.name)
                prefs[Keys.UNLOCKED_DICE_SKINS] = unlocked
                prefs[Keys.SELECTED_DICE_SKIN] = skin.name
                success = true
            }
        }
        return success
    }
}
