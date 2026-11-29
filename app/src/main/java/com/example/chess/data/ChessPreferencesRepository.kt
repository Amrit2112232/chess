package com.example.chess.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.chess.engine.BoardTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chessPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "crown_chess_prefs")

data class UserPreferences(
    val boardTheme: BoardTheme = BoardTheme.EMERALD,
    val darkTheme: Boolean = true,
    val showCoordinates: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoFlipPassAndPlay: Boolean = false,
)

class ChessPreferencesRepository(private val context: Context) {

    private object Keys {
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_FLIP = booleanPreferencesKey("auto_flip_pass_and_play")
    }

    val preferencesFlow: Flow<UserPreferences> = context.chessPrefsDataStore.data.map { prefs ->
        val themeName = prefs[Keys.BOARD_THEME] ?: BoardTheme.EMERALD.name
        val theme = BoardTheme.entries.firstOrNull { it.name == themeName } ?: BoardTheme.EMERALD
        UserPreferences(
            boardTheme = theme,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoFlipPassAndPlay = prefs[Keys.AUTO_FLIP] ?: false,
        )
    }

    suspend fun setBoardTheme(theme: BoardTheme) {
        context.chessPrefsDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.chessPrefsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setShowCoordinates(enabled: Boolean) {
        context.chessPrefsDataStore.edit { it[Keys.SHOW_COORDINATES] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.chessPrefsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoFlipPassAndPlay(enabled: Boolean) {
        context.chessPrefsDataStore.edit { it[Keys.AUTO_FLIP] = enabled }
    }
}
