package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GamePreferences
import com.example.game.SpeedMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.snakeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "neon_snake_prefs"
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SHOW_DPAD = booleanPreferencesKey("show_dpad")
        val SPEED_MODE = stringPreferencesKey("speed_mode")
        val WRAP_WALLS = booleanPreferencesKey("wrap_walls")
    }

    val preferencesFlow: Flow<GamePreferences> = context.snakeDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            GamePreferences(
                highScore = prefs[Keys.HIGH_SCORE] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                showDpad = prefs[Keys.SHOW_DPAD] ?: true,
                speedMode = SpeedMode.fromKey(prefs[Keys.SPEED_MODE]),
                wrapWalls = prefs[Keys.WRAP_WALLS] ?: false
            )
        }

    suspend fun saveHighScore(score: Int) {
        context.snakeDataStore.edit { prefs ->
            val current = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > current) {
                prefs[Keys.HIGH_SCORE] = score
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.snakeDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.snakeDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setShowDpad(show: Boolean) {
        context.snakeDataStore.edit { prefs ->
            prefs[Keys.SHOW_DPAD] = show
        }
    }

    suspend fun setSpeedMode(mode: SpeedMode) {
        context.snakeDataStore.edit { prefs ->
            prefs[Keys.SPEED_MODE] = mode.key
        }
    }

    suspend fun setWrapWalls(wrap: Boolean) {
        context.snakeDataStore.edit { prefs ->
            prefs[Keys.WRAP_WALLS] = wrap
        }
    }
}
