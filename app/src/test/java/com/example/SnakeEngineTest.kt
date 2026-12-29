package com.example

import com.example.game.Direction
import com.example.game.FoodItem
import com.example.game.FoodType
import com.example.game.GamePhase
import com.example.game.GridPoint
import com.example.game.SnakeEngine
import com.example.game.SnakeGameState
import com.example.game.SpeedMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnakeEngineTest {

    @Test
    fun stepMovesSnakeForwardInDirection() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 10,
            rows = 10,
            snake = listOf(GridPoint(5, 5), GridPoint(4, 5), GridPoint(3, 5)),
            direction = Direction.RIGHT,
            food = FoodItem(GridPoint(9, 9))
        )
        val result = SnakeEngine.step(initial, Direction.RIGHT, Random(42))
        assertEquals(GamePhase.PLAYING, result.state.phase)
        assertEquals(listOf(GridPoint(6, 5), GridPoint(5, 5), GridPoint(4, 5)), result.state.snake)
        assertFalse(result.ateNormal)
        assertFalse(result.crashed)
    }

    @Test
    fun stepEatingFoodGrowsSnakeAndUpdatesScoreAndHighScore() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 10,
            rows = 10,
            snake = listOf(GridPoint(5, 5), GridPoint(4, 5), GridPoint(3, 5)),
            direction = Direction.RIGHT,
            food = FoodItem(GridPoint(6, 5)),
            score = 0,
            highScore = 5
        )
        val result = SnakeEngine.step(initial, Direction.RIGHT, Random(7))
        assertTrue(result.ateNormal)
        assertTrue(result.beatHighScore)
        assertEquals(4, result.state.snake.size)
        assertEquals(SnakeEngine.NORMAL_FOOD_POINTS, result.state.score)
        assertEquals(SnakeEngine.NORMAL_FOOD_POINTS, result.state.highScore)
        assertTrue(result.state.isNewBest)
    }

    @Test
    fun stepWallCollisionEndsGameInSolidMode() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 8,
            rows = 8,
            snake = listOf(GridPoint(7, 3), GridPoint(6, 3), GridPoint(5, 3)),
            direction = Direction.RIGHT,
            food = FoodItem(GridPoint(0, 0)),
            wrapWalls = false
        )
        val result = SnakeEngine.step(initial, Direction.RIGHT, Random(1))
        assertTrue(result.crashed)
        assertEquals(GamePhase.GAME_OVER, result.state.phase)
    }

    @Test
    fun stepPortalModeWrapsAroundEdges() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 8,
            rows = 8,
            snake = listOf(GridPoint(7, 3), GridPoint(6, 3), GridPoint(5, 3)),
            direction = Direction.RIGHT,
            food = FoodItem(GridPoint(0, 0)),
            wrapWalls = true
        )
        val result = SnakeEngine.step(initial, Direction.RIGHT, Random(1))
        assertFalse(result.crashed)
        assertEquals(GridPoint(0, 3), result.state.snake.first())
    }

    @Test
    fun stepChasingOwnTailIsSafeWhenNotGrowing() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 8,
            rows = 8,
            snake = listOf(
                GridPoint(3, 3),
                GridPoint(4, 3),
                GridPoint(4, 4),
                GridPoint(3, 4)
            ),
            direction = Direction.UP,
            food = FoodItem(GridPoint(7, 7))
        )
        val result = SnakeEngine.step(initial, Direction.DOWN, Random(1))
        assertFalse(result.crashed)
        assertEquals(GridPoint(3, 4), result.state.snake.first())
    }

    @Test
    fun stepBonusFoodAwardsBonusPointsAndClearsBonus() {
        val initial = SnakeGameState(
            phase = GamePhase.PLAYING,
            cols = 10,
            rows = 10,
            snake = listOf(GridPoint(2, 2), GridPoint(1, 2), GridPoint(0, 2)),
            direction = Direction.RIGHT,
            food = FoodItem(GridPoint(9, 9)),
            bonusFood = FoodItem(GridPoint(3, 2), FoodType.BONUS, remainingTicks = 10, maxTicks = 20),
            speedMode = SpeedMode.TURBO
        )
        val result = SnakeEngine.step(initial, Direction.RIGHT, Random(1))
        assertTrue(result.ateBonus)
        assertEquals(SnakeEngine.BONUS_FOOD_POINTS * SpeedMode.TURBO.scoreMultiplier, result.state.score)
        assertEquals(null, result.state.bonusFood)
    }

    @Test
    fun tickDurationScalesDownAndClampsAtMinimum() {
        assertEquals(SpeedMode.CLASSIC.baseTickMs, SnakeEngine.currentTickDurationMs(SpeedMode.CLASSIC, 0))
        assertEquals(SpeedMode.CLASSIC.minTickMs, SnakeEngine.currentTickDurationMs(SpeedMode.CLASSIC, 200))
    }
}
