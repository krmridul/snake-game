package com.example.game

import androidx.compose.runtime.Immutable

const val GRID_COLS = 18
const val GRID_ROWS = 18

@Immutable
data class GridPoint(val x: Int, val y: Int)

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun isOpposite(other: Direction): Boolean {
        return dx + other.dx == 0 && dy + other.dy == 0
    }
}

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class SpeedMode(
    val key: String,
    val baseTickMs: Long,
    val minTickMs: Long,
    val speedupPerFoodMs: Long,
    val scoreMultiplier: Int
) {
    CHILL("chill", baseTickMs = 185L, minTickMs = 105L, speedupPerFoodMs = 2L, scoreMultiplier = 1),
    CLASSIC("classic", baseTickMs = 140L, minTickMs = 70L, speedupPerFoodMs = 3L, scoreMultiplier = 1),
    TURBO("turbo", baseTickMs = 100L, minTickMs = 52L, speedupPerFoodMs = 2L, scoreMultiplier = 2);

    companion object {
        fun fromKey(key: String?): SpeedMode {
            return entries.firstOrNull { it.key == key } ?: CLASSIC
        }
    }
}

enum class FoodType {
    NORMAL,
    BONUS
}

@Immutable
data class FoodItem(
    val position: GridPoint,
    val type: FoodType = FoodType.NORMAL,
    val remainingTicks: Int = -1,
    val maxTicks: Int = -1
)

@Immutable
data class SparkParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val isBonus: Boolean,
    val isCrash: Boolean = false
)

@Immutable
data class GamePreferences(
    val highScore: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showDpad: Boolean = true,
    val speedMode: SpeedMode = SpeedMode.CLASSIC,
    val wrapWalls: Boolean = false
)

@Immutable
data class SnakeGameState(
    val phase: GamePhase = GamePhase.READY,
    val cols: Int = GRID_COLS,
    val rows: Int = GRID_ROWS,
    val snake: List<GridPoint> = defaultInitialSnake(GRID_COLS, GRID_ROWS),
    val previousSnake: List<GridPoint> = defaultInitialSnake(GRID_COLS, GRID_ROWS),
    val direction: Direction = Direction.RIGHT,
    val food: FoodItem = FoodItem(GridPoint(GRID_COLS / 2 + 4, GRID_ROWS / 2)),
    val bonusFood: FoodItem? = null,
    val score: Int = 0,
    val highScore: Int = 0,
    val isNewBest: Boolean = false,
    val foodEatenCount: Int = 0,
    val tickProgress: Float = 1f,
    val screenShake: Float = 0f,
    val collisionPoint: GridPoint? = null,
    val particles: List<SparkParticle> = emptyList(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showDpad: Boolean = true,
    val speedMode: SpeedMode = SpeedMode.CLASSIC,
    val wrapWalls: Boolean = false,
    val atePulse: Long = 0L
) {
    val snakeLength: Int get() = snake.size
}

fun defaultInitialSnake(cols: Int, rows: Int): List<GridPoint> {
    val cx = cols / 2 - 1
    val cy = rows / 2
    return listOf(
        GridPoint(cx, cy),
        GridPoint(cx - 1, cy),
        GridPoint(cx - 2, cy),
        GridPoint(cx - 3, cy)
    )
}
