package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.feedback.GameFeedbackManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SnakeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = GamePreferencesRepository(application)
    private val feedback = GameFeedbackManager(application)

    private val _uiState = MutableStateFlow(SnakeGameState())
    val uiState: StateFlow<SnakeGameState> = _uiState.asStateFlow()

    private val inputQueue = ArrayDeque<Direction>(3)
    private var tickAccumulatorMs = 0f

    init {
        viewModelScope.launch {
            val initialPrefs = prefsRepo.preferencesFlow.first()
            _uiState.update { current ->
                current.copy(
                    highScore = maxOf(current.highScore, initialPrefs.highScore),
                    soundEnabled = initialPrefs.soundEnabled,
                    vibrationEnabled = initialPrefs.vibrationEnabled,
                    showDpad = initialPrefs.showDpad,
                    speedMode = initialPrefs.speedMode,
                    wrapWalls = initialPrefs.wrapWalls
                )
            }
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        highScore = maxOf(current.highScore, prefs.highScore),
                        soundEnabled = prefs.soundEnabled,
                        vibrationEnabled = prefs.vibrationEnabled,
                        showDpad = prefs.showDpad,
                        speedMode = prefs.speedMode,
                        wrapWalls = prefs.wrapWalls
                    )
                }
            }
        }
    }

    fun startNewGame() {
        val current = _uiState.value
        val startSnake = defaultInitialSnake(current.cols, current.rows)
        val foodPos = SnakeEngine.spawnFreeCell(current.cols, current.rows, startSnake.toSet())
        inputQueue.clear()
        tickAccumulatorMs = 0f

        _uiState.value = current.copy(
            phase = GamePhase.PLAYING,
            snake = startSnake,
            previousSnake = startSnake,
            direction = Direction.RIGHT,
            food = FoodItem(foodPos, FoodType.NORMAL),
            bonusFood = null,
            score = 0,
            isNewBest = false,
            foodEatenCount = 0,
            tickProgress = 1f,
            screenShake = 0f,
            collisionPoint = null,
            particles = emptyList()
        )
        feedback.onGameStart(current.soundEnabled, current.vibrationEnabled)
    }

    fun togglePause() {
        val current = _uiState.value
        when (current.phase) {
            GamePhase.PLAYING -> {
                _uiState.update { it.copy(phase = GamePhase.PAUSED) }
                feedback.onPauseToggle(current.soundEnabled, current.vibrationEnabled)
            }
            GamePhase.PAUSED -> {
                tickAccumulatorMs = 0f
                _uiState.update { it.copy(phase = GamePhase.PLAYING) }
                feedback.onPauseToggle(current.soundEnabled, current.vibrationEnabled)
            }
            else -> Unit
        }
    }

    fun pauseIfPlaying() {
        if (_uiState.value.phase == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun returnToMenu() {
        val current = _uiState.value
        val startSnake = defaultInitialSnake(current.cols, current.rows)
        val foodPos = SnakeEngine.spawnFreeCell(current.cols, current.rows, startSnake.toSet())
        inputQueue.clear()
        tickAccumulatorMs = 0f
        _uiState.value = current.copy(
            phase = GamePhase.READY,
            snake = startSnake,
            previousSnake = startSnake,
            direction = Direction.RIGHT,
            food = FoodItem(foodPos, FoodType.NORMAL),
            bonusFood = null,
            score = 0,
            isNewBest = false,
            foodEatenCount = 0,
            tickProgress = 1f,
            screenShake = 0f,
            collisionPoint = null,
            particles = emptyList()
        )
    }

    fun changeDirection(requested: Direction) {
        val current = _uiState.value
        if (current.phase != GamePhase.PLAYING) return

        val referenceDirection = inputQueue.lastOrNull() ?: current.direction
        if (requested == referenceDirection || requested.isOpposite(referenceDirection)) return

        if (inputQueue.size < 2) {
            inputQueue.addLast(requested)
            feedback.onTurn(current.soundEnabled, current.vibrationEnabled)
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) feedback.onTurn(soundEnabled = true, vibrationEnabled = false)
        viewModelScope.launch { prefsRepo.setSoundEnabled(next) }
    }

    fun toggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        _uiState.update { it.copy(vibrationEnabled = next) }
        if (next) feedback.onTurn(soundEnabled = false, vibrationEnabled = true)
        viewModelScope.launch { prefsRepo.setVibrationEnabled(next) }
    }

    fun toggleDpad() {
        val next = !_uiState.value.showDpad
        _uiState.update { it.copy(showDpad = next) }
        viewModelScope.launch { prefsRepo.setShowDpad(next) }
    }

    fun setSpeedMode(mode: SpeedMode) {
        _uiState.update { it.copy(speedMode = mode) }
        viewModelScope.launch { prefsRepo.setSpeedMode(mode) }
    }

    fun setWrapWalls(wrap: Boolean) {
        _uiState.update { it.copy(wrapWalls = wrap) }
        viewModelScope.launch { prefsRepo.setWrapWalls(wrap) }
    }

    /**
     * Driven by Compose's vsync MonotonicFrameClock so movement interpolation,
     * particles, and screen shake remain silky-smooth across 60/90/120Hz displays.
     */
    fun onFrameTick(rawDtMs: Float) {
        val dtMs = rawDtMs.coerceIn(0f, 50f)
        val dtSeconds = dtMs / 1000f
        val snapshot = _uiState.value

        if (snapshot.phase == GamePhase.PLAYING) {
            val tickDurationMs = SnakeEngine.currentTickDurationMs(
                speedMode = snapshot.speedMode,
                foodEatenCount = snapshot.foodEatenCount
            ).toFloat()

            tickAccumulatorMs += dtMs
            var updatedState = snapshot

            if (tickAccumulatorMs >= tickDurationMs) {
                tickAccumulatorMs -= tickDurationMs
                if (tickAccumulatorMs >= tickDurationMs) {
                    tickAccumulatorMs = 0f
                }
                val nextDir = inputQueue.removeFirstOrNull() ?: updatedState.direction
                val result = SnakeEngine.step(updatedState, nextDir)
                updatedState = result.state

                if (result.ateBonus) {
                    feedback.onEatBonus(updatedState.soundEnabled, updatedState.vibrationEnabled)
                } else if (result.ateNormal) {
                    feedback.onEatFood(updatedState.soundEnabled, updatedState.vibrationEnabled)
                }

                if (result.beatHighScore) {
                    val scoreToSave = updatedState.highScore
                    viewModelScope.launch { prefsRepo.saveHighScore(scoreToSave) }
                }

                if (result.crashed) {
                    feedback.onGameOver(updatedState.soundEnabled, updatedState.vibrationEnabled)
                    val finalBest = updatedState.highScore
                    viewModelScope.launch { prefsRepo.saveHighScore(finalBest) }
                }
            }

            val decayedParticles = SnakeEngine.advanceEffects(updatedState.particles, dtSeconds)
            val decayedShake = (updatedState.screenShake - dtSeconds * 3.8f).coerceAtLeast(0f)
            val progress = if (updatedState.phase == GamePhase.PLAYING) {
                (tickAccumulatorMs / tickDurationMs).coerceIn(0f, 1f)
            } else {
                1f
            }

            _uiState.value = updatedState.copy(
                tickProgress = progress,
                particles = decayedParticles,
                screenShake = decayedShake
            )
        } else if (snapshot.particles.isNotEmpty() || snapshot.screenShake > 0.005f) {
            val decayedParticles = SnakeEngine.advanceEffects(snapshot.particles, dtSeconds)
            val decayedShake = (snapshot.screenShake - dtSeconds * 3.8f).coerceAtLeast(0f)
            _uiState.value = snapshot.copy(
                particles = decayedParticles,
                screenShake = decayedShake
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        feedback.release()
    }
}
