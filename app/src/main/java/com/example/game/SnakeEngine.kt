package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TickResult(
    val state: SnakeGameState,
    val ateNormal: Boolean = false,
    val ateBonus: Boolean = false,
    val crashed: Boolean = false,
    val beatHighScore: Boolean = false
)

object SnakeEngine {

    const val NORMAL_FOOD_POINTS = 10
    const val BONUS_FOOD_POINTS = 30
    const val BONUS_SPAWN_EVERY = 5
    const val BONUS_LIFETIME_TICKS = 38

    fun currentTickDurationMs(speedMode: SpeedMode, foodEatenCount: Int): Long {
        val reduction = foodEatenCount * speedMode.speedupPerFoodMs
        return (speedMode.baseTickMs - reduction).coerceAtLeast(speedMode.minTickMs)
    }

    fun step(
        state: SnakeGameState,
        nextDirection: Direction,
        random: Random = Random.Default
    ): TickResult {
        val head = state.snake.first()
        var nextX = head.x + nextDirection.dx
        var nextY = head.y + nextDirection.dy

        if (state.wrapWalls) {
            nextX = (nextX + state.cols) % state.cols
            nextY = (nextY + state.rows) % state.rows
        } else {
            if (nextX < 0 || nextX >= state.cols || nextY < 0 || nextY >= state.rows) {
                val crashParticles = spawnBurst(
                    gridX = head.x + 0.5f,
                    gridY = head.y + 0.5f,
                    count = 24,
                    isBonus = false,
                    isCrash = true,
                    random = random
                )
                return TickResult(
                    state = state.copy(
                        phase = GamePhase.GAME_OVER,
                        direction = nextDirection,
                        collisionPoint = head,
                        screenShake = 1f,
                        tickProgress = 1f,
                        particles = state.particles + crashParticles
                    ),
                    crashed = true
                )
            }
        }

        val newHead = GridPoint(nextX, nextY)
        val ateNormal = newHead == state.food.position
        val ateBonus = state.bonusFood?.position == newHead

        // Tail moves out of the way on non-growth ticks so chasing own tail is legal
        val collisionBody = if (ateNormal) state.snake else state.snake.dropLast(1)
        if (collisionBody.contains(newHead)) {
            val crashParticles = spawnBurst(
                gridX = newHead.x + 0.5f,
                gridY = newHead.y + 0.5f,
                count = 24,
                isBonus = false,
                isCrash = true,
                random = random
            )
            return TickResult(
                state = state.copy(
                    phase = GamePhase.GAME_OVER,
                    direction = nextDirection,
                    collisionPoint = newHead,
                    screenShake = 1f,
                    tickProgress = 1f,
                    particles = state.particles + crashParticles
                ),
                crashed = true
            )
        }

        val updatedSnake = buildList(state.snake.size + if (ateNormal) 1 else 0) {
            add(newHead)
            val copyCount = if (ateNormal) state.snake.size else state.snake.size - 1
            for (i in 0 until copyCount) {
                add(state.snake[i])
            }
        }

        var updatedFoodCount = state.foodEatenCount
        var pointsEarned = 0
        var newParticles = state.particles
        var updatedFood = state.food
        var updatedBonus = state.bonusFood

        if (ateNormal) {
            updatedFoodCount += 1
            pointsEarned += NORMAL_FOOD_POINTS * state.speedMode.scoreMultiplier
            newParticles = newParticles + spawnBurst(
                gridX = newHead.x + 0.5f,
                gridY = newHead.y + 0.5f,
                count = 14,
                isBonus = false,
                isCrash = false,
                random = random
            )
        }

        if (ateBonus) {
            pointsEarned += BONUS_FOOD_POINTS * state.speedMode.scoreMultiplier
            updatedBonus = null
            newParticles = newParticles + spawnBurst(
                gridX = newHead.x + 0.5f,
                gridY = newHead.y + 0.5f,
                count = 22,
                isBonus = true,
                isCrash = false,
                random = random
            )
        } else if (updatedBonus != null) {
            val nextTicks = updatedBonus.remainingTicks - 1
            updatedBonus = if (nextTicks <= 0) null else updatedBonus.copy(remainingTicks = nextTicks)
        }

        val newScore = state.score + pointsEarned
        val beatHighScore = newScore > state.highScore
        val newHighScore = maxOf(state.highScore, newScore)

        if (ateNormal) {
            val occupied = HashSet<GridPoint>(updatedSnake.size + 1)
            occupied.addAll(updatedSnake)
            updatedBonus?.let { occupied.add(it.position) }
            val nextFoodPos = spawnFreeCell(state.cols, state.rows, occupied, random)
            updatedFood = FoodItem(position = nextFoodPos, type = FoodType.NORMAL)

            // Spawn rare golden bonus core every few normal orbs
            if (updatedBonus == null && updatedFoodCount > 0 && updatedFoodCount % BONUS_SPAWN_EVERY == 0) {
                occupied.add(nextFoodPos)
                val bonusPos = spawnFreeCell(state.cols, state.rows, occupied, random)
                if (bonusPos !in occupied) {
                    updatedBonus = FoodItem(
                        position = bonusPos,
                        type = FoodType.BONUS,
                        remainingTicks = BONUS_LIFETIME_TICKS,
                        maxTicks = BONUS_LIFETIME_TICKS
                    )
                }
            }
        }

        return TickResult(
            state = state.copy(
                snake = updatedSnake,
                previousSnake = state.snake,
                direction = nextDirection,
                food = updatedFood,
                bonusFood = updatedBonus,
                score = newScore,
                highScore = newHighScore,
                isNewBest = state.isNewBest || beatHighScore,
                foodEatenCount = updatedFoodCount,
                tickProgress = 0f,
                particles = newParticles,
                atePulse = if (ateNormal || ateBonus) state.atePulse + 1L else state.atePulse
            ),
            ateNormal = ateNormal,
            ateBonus = ateBonus,
            beatHighScore = beatHighScore
        )
    }

    fun spawnFreeCell(
        cols: Int,
        rows: Int,
        occupied: Set<GridPoint>,
        random: Random = Random.Default
    ): GridPoint {
        val total = cols * rows
        if (occupied.size >= total) return GridPoint(0, 0)

        // Fast random probing first
        repeat(48) {
            val candidate = GridPoint(random.nextInt(cols), random.nextInt(rows))
            if (candidate !in occupied) return candidate
        }

        // Deterministic fallback scan when board is nearly full
        val freeCells = ArrayList<GridPoint>(total - occupied.size)
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                val p = GridPoint(x, y)
                if (p !in occupied) freeCells.add(p)
            }
        }
        return freeCells[random.nextInt(freeCells.size)]
    }

    fun spawnBurst(
        gridX: Float,
        gridY: Float,
        count: Int,
        isBonus: Boolean,
        isCrash: Boolean,
        random: Random = Random.Default
    ): List<SparkParticle> {
        return List(count) {
            val angle = random.nextFloat() * (2f * PI.toFloat())
            val speed = if (isCrash) {
                2.2f + random.nextFloat() * 5.2f
            } else {
                1.8f + random.nextFloat() * 4.0f
            }
            val maxLife = if (isCrash) 0.55f + random.nextFloat() * 0.35f else 0.32f + random.nextFloat() * 0.25f
            SparkParticle(
                x = gridX,
                y = gridY,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                life = maxLife,
                maxLife = maxLife,
                size = if (isBonus || isCrash) 0.14f + random.nextFloat() * 0.14f else 0.10f + random.nextFloat() * 0.11f,
                isBonus = isBonus,
                isCrash = isCrash
            )
        }
    }

    fun advanceEffects(particles: List<SparkParticle>, dtSeconds: Float): List<SparkParticle> {
        if (particles.isEmpty()) return particles
        val drag = (1f - dtSeconds * 3.2f).coerceIn(0.6f, 1f)
        val out = ArrayList<SparkParticle>(particles.size)
        for (p in particles) {
            val nextLife = p.life - dtSeconds
            if (nextLife > 0f) {
                out.add(
                    p.copy(
                        x = p.x + p.vx * dtSeconds,
                        y = p.y + p.vy * dtSeconds,
                        vx = p.vx * drag,
                        vy = p.vy * drag,
                        life = nextLife
                    )
                )
            }
        }
        return out
    }
}
