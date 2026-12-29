package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.Direction
import com.example.game.FoodItem
import com.example.game.GamePhase
import com.example.game.GridPoint
import com.example.game.SnakeGameState
import com.example.ui.theme.GridLineMajor
import com.example.ui.theme.GridLineMinor
import com.example.ui.theme.MidnightArena
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonTeal
import com.example.ui.theme.VoidObsidian
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun NeonBoardCanvas(
    state: SnakeGameState,
    onDirectionSwipe: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSwipe by rememberUpdatedState(onDirectionSwipe)
    val currentPhase by rememberUpdatedState(state.phase)
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 26.dp.toPx() }
    val boardDesc = stringResource(R.string.cd_game_board)

    val infinite = rememberInfiniteTransition(label = "arena_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "food_pulse"
    )

    val borderColor = when {
        state.phase == GamePhase.GAME_OVER -> NeonCrimson
        state.phase == GamePhase.PAUSED -> NeonAmber
        state.wrapWalls -> NeonCyan
        else -> NeonEmerald
    }

    val boardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = boardDesc }
            .testTag("game_board_canvas")
            .drawWithContent {
                drawContent()
                // Outer ambient neon rim glow
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.22f),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 6.dp.toPx())
                )
            }
            .clip(boardShape)
            .background(MidnightArena)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        borderColor.copy(alpha = 0.85f),
                        borderColor.copy(alpha = 0.35f),
                        borderColor.copy(alpha = 0.75f)
                    )
                ),
                shape = boardShape
            )
            .pointerInput(swipeThresholdPx) {
                var accumX = 0f
                var accumY = 0f
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDragEnd = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDragCancel = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        if (currentPhase != GamePhase.PLAYING) return@detectDragGestures
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y

                        if (abs(accumX) >= swipeThresholdPx || abs(accumY) >= swipeThresholdPx) {
                            val dir = if (abs(accumX) > abs(accumY)) {
                                if (accumX > 0f) Direction.RIGHT else Direction.LEFT
                            } else {
                                if (accumY > 0f) Direction.DOWN else Direction.UP
                            }
                            currentOnSwipe(dir)
                            // Reset accumulator so players can chain rapid turns in one fluid swipe
                            accumX = 0f
                            accumY = 0f
                        }
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val cols = state.cols
            val rows = state.rows
            val cellW = size.width / cols
            val cellH = size.height / rows
            val cellSize = minOf(cellW, cellH)
            val boardW = cellSize * cols
            val boardH = cellSize * rows
            val offsetX = (size.width - boardW) / 2f
            val offsetY = (size.height - boardH) / 2f

            // Subtle screen shake on crash
            val shakeMag = state.screenShake * cellSize * 0.35f
            val shakeX = if (shakeMag > 0.1f) sin(pulse * 2f * PI.toFloat() * 7f) * shakeMag else 0f
            val shakeY = if (shakeMag > 0.1f) sin(pulse * 2f * PI.toFloat() * 5f + 1.1f) * shakeMag else 0f
            val originX = offsetX + shakeX
            val originY = offsetY + shakeY

            drawArenaBackdrop(originX, originY, boardW, boardH, cellSize, cols, rows, state.wrapWalls, pulse)

            // Draw pulsing magenta energy core
            drawNormalFood(originX, originY, cellSize, state.food, pulse)

            // Draw rare golden bonus orb with shrinking timer ring
            state.bonusFood?.let { bonus ->
                drawBonusFood(originX, originY, cellSize, bonus, pulse)
            }

            // Draw smoothly interpolated neon snake
            drawSmoothSnake(originX, originY, cellSize, state)

            // Draw spark burst particles
            drawParticles(originX, originY, cellSize, state)

            // Highlight collision flare
            state.collisionPoint?.let { crash ->
                val center = Offset(
                    originX + (crash.x + 0.5f) * cellSize,
                    originY + (crash.y + 0.5f) * cellSize
                )
                val flare = 0.55f + 0.25f * sin(pulse * 2f * PI.toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCrimson.copy(alpha = 0.65f),
                            NeonCrimson.copy(alpha = 0.0f)
                        ),
                        center = center,
                        radius = cellSize * (1.5f * flare)
                    ),
                    radius = cellSize * (1.5f * flare),
                    center = center
                )
            }
        }
    }
}

private fun DrawScope.drawArenaBackdrop(
    ox: Float,
    oy: Float,
    boardW: Float,
    boardH: Float,
    cell: Float,
    cols: Int,
    rows: Int,
    wrapWalls: Boolean,
    pulse: Float
) {
    // Radial ambient floor glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF0E1B2E),
                MidnightArena,
                VoidObsidian
            ),
            center = Offset(ox + boardW / 2f, oy + boardH / 2f),
            radius = boardW * 0.72f
        ),
        topLeft = Offset(ox, oy),
        size = Size(boardW, boardH)
    )

    // Subtle checkerboard cell tint for crisp spatial readability
    val tileTint = Color(0xFF0C1525)
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if ((r + c) % 2 == 0) {
                drawRect(
                    color = tileTint.copy(alpha = 0.55f),
                    topLeft = Offset(ox + c * cell, oy + r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }

    // Crisp neon grid lines
    for (c in 1 until cols) {
        val x = ox + c * cell
        val major = c % 3 == 0
        drawLine(
            color = if (major) GridLineMajor else GridLineMinor,
            start = Offset(x, oy),
            end = Offset(x, oy + boardH),
            strokeWidth = if (major) 1.3f else 0.8f
        )
    }
    for (r in 1 until rows) {
        val y = oy + r * cell
        val major = r % 3 == 0
        drawLine(
            color = if (major) GridLineMajor else GridLineMinor,
            start = Offset(ox, y),
            end = Offset(ox + boardW, y),
            strokeWidth = if (major) 1.3f else 0.8f
        )
    }

    // Subtle intersection dots at major grid junctions
    for (r in 3 until rows step 3) {
        for (c in 3 until cols step 3) {
            drawCircle(
                color = NeonCyan.copy(alpha = 0.14f),
                radius = cell * 0.06f,
                center = Offset(ox + c * cell, oy + r * cell)
            )
        }
    }

    // Dashed portal indicator along edges when wrap-walls mode is active
    if (wrapWalls) {
        val dash = cell * 0.45f
        val gap = cell * 0.35f
        drawRect(
            color = NeonCyan.copy(alpha = 0.38f + 0.18f * sin(pulse * 2f * PI.toFloat())),
            topLeft = Offset(ox + 1.5f, oy + 1.5f),
            size = Size(boardW - 3f, boardH - 3f),
            style = Stroke(
                width = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), pulse * (dash + gap))
            )
        )
    }
}

private fun DrawScope.drawNormalFood(
    ox: Float,
    oy: Float,
    cell: Float,
    food: FoodItem,
    pulse: Float
) {
    val wave = 0.5f + 0.5f * sin(pulse * 2f * PI.toFloat())
    val center = Offset(
        ox + (food.position.x + 0.5f) * cell,
        oy + (food.position.y + 0.5f) * cell
    )

    // Wide outer magenta halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NeonMagenta.copy(alpha = 0.50f + 0.22f * wave),
                NeonMagenta.copy(alpha = 0.12f),
                Color.Transparent
            ),
            center = center,
            radius = cell * (1.15f + 0.22f * wave)
        ),
        radius = cell * (1.15f + 0.22f * wave),
        center = center
    )

    // Expanding sonar ring
    drawCircle(
        color = NeonMagenta.copy(alpha = (1f - pulse) * 0.55f),
        radius = cell * (0.35f + pulse * 0.52f),
        center = center,
        style = Stroke(width = 1.8f)
    )

    // Solid glowing core
    drawCircle(
        color = NeonMagenta,
        radius = cell * (0.30f + 0.04f * wave),
        center = center
    )

    // Bright hot center specular
    drawCircle(
        color = Color(0xFFFFB8D8),
        radius = cell * (0.14f + 0.02f * wave),
        center = Offset(center.x - cell * 0.06f, center.y - cell * 0.06f)
    )
}

private fun DrawScope.drawBonusFood(
    ox: Float,
    oy: Float,
    cell: Float,
    bonus: FoodItem,
    pulse: Float
) {
    val wave = 0.5f + 0.5f * sin(pulse * 4f * PI.toFloat())
    val center = Offset(
        ox + (bonus.position.x + 0.5f) * cell,
        oy + (bonus.position.y + 0.5f) * cell
    )

    // Golden radiant halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NeonAmber.copy(alpha = 0.55f + 0.2f * wave),
                NeonAmber.copy(alpha = 0.1f),
                Color.Transparent
            ),
            center = center,
            radius = cell * (1.35f + 0.18f * wave)
        ),
        radius = cell * (1.35f + 0.18f * wave),
        center = center
    )

    // Remaining lifetime countdown arc
    val frac = if (bonus.maxTicks > 0) {
        (bonus.remainingTicks.toFloat() / bonus.maxTicks.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val arcRadius = cell * 0.46f
    drawArc(
        color = NeonAmber.copy(alpha = 0.85f),
        startAngle = -90f,
        sweepAngle = 360f * frac,
        useCenter = false,
        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
        size = Size(arcRadius * 2f, arcRadius * 2f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )

    // Diamond crystal shape inside
    val r = cell * (0.28f + 0.04f * wave)
    val diamond = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(path = diamond, color = NeonAmber)
    drawCircle(color = Color(0xFFFFF3CC), radius = cell * 0.10f, center = center)
}

private fun DrawScope.drawSmoothSnake(
    ox: Float,
    oy: Float,
    cell: Float,
    state: SnakeGameState
) {
    val snake = state.snake
    if (snake.isEmpty()) return
    val prev = state.previousSnake
    val t = state.tickProgress.coerceIn(0f, 1f)
    val isDead = state.phase == GamePhase.GAME_OVER

    // Compute smoothly interpolated center point for every segment
    val points = ArrayList<Offset>(snake.size)
    for (i in snake.indices) {
        val curr = snake[i]
        val from = if (i < prev.size) prev[i] else prev.lastOrNull() ?: curr
        val dx = curr.x - from.x
        val dy = curr.y - from.y

        // Avoid streaking across the screen when wrapping through a portal wall
        val interpX: Float
        val interpY: Float
        if (abs(dx) > 1 || abs(dy) > 1) {
            interpX = curr.x + 0.5f
            interpY = curr.y + 0.5f
        } else {
            interpX = from.x + dx * t + 0.5f
            interpY = from.y + dy * t + 0.5f
        }
        points.add(Offset(ox + interpX * cell, oy + interpY * cell))
    }

    val headColor = if (isDead) NeonCrimson else NeonEmerald
    val tailColor = if (isDead) Color(0xFF7A1D33) else NeonTeal
    val maxDist = cell * 1.6f

    // Draw continuous ribbon segments (split automatically across portal wraps)
    val ribbonWidth = cell * 0.72f
    val glowWidth = cell * 1.08f
    for (i in points.size - 1 downTo 1) {
        val a = points[i]
        val b = points[i - 1]
        if (abs(a.x - b.x) > maxDist || abs(a.y - b.y) > maxDist) continue

        val frac = i.toFloat() / points.size.coerceAtLeast(1)
        val segColor = lerp(headColor, tailColor, frac)
        val widthFactor = 1f - frac * 0.30f

        // Soft outer neon bloom
        drawLine(
            color = segColor.copy(alpha = 0.24f),
            start = a,
            end = b,
            strokeWidth = glowWidth * widthFactor,
            cap = StrokeCap.Round
        )
        // Main saturated body segment
        drawLine(
            color = segColor,
            start = a,
            end = b,
            strokeWidth = ribbonWidth * widthFactor,
            cap = StrokeCap.Round
        )
        // Subtle inner bright spine highlight
        drawLine(
            color = Color.White.copy(alpha = 0.22f * (1f - frac * 0.5f)),
            start = a,
            end = b,
            strokeWidth = cell * 0.20f * widthFactor,
            cap = StrokeCap.Round
        )
    }

    // Draw glowing head cap + directional eyes
    val head = points.first()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                headColor.copy(alpha = 0.55f),
                headColor.copy(alpha = 0.0f)
            ),
            center = head,
            radius = cell * 0.92f
        ),
        radius = cell * 0.92f,
        center = head
    )

    drawCircle(
        color = headColor,
        radius = cell * 0.42f,
        center = head
    )

    // Sleek dark visor eyes oriented along movement direction
    val dir = state.direction
    val perpX = -dir.dy.toFloat()
    val perpY = dir.dx.toFloat()
    val forwardOffset = cell * 0.14f
    val sideOffset = cell * 0.17f
    val eyeRadius = cell * 0.085f

    val leftEye = Offset(
        head.x + dir.dx * forwardOffset + perpX * sideOffset,
        head.y + dir.dy * forwardOffset + perpY * sideOffset
    )
    val rightEye = Offset(
        head.x + dir.dx * forwardOffset - perpX * sideOffset,
        head.y + dir.dy * forwardOffset - perpY * sideOffset
    )

    drawCircle(color = VoidObsidian, radius = eyeRadius, center = leftEye)
    drawCircle(color = VoidObsidian, radius = eyeRadius, center = rightEye)
    if (!isDead) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = eyeRadius * 0.42f,
            center = Offset(leftEye.x + dir.dx * eyeRadius * 0.18f, leftEye.y + dir.dy * eyeRadius * 0.18f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = eyeRadius * 0.42f,
            center = Offset(rightEye.x + dir.dx * eyeRadius * 0.18f, rightEye.y + dir.dy * eyeRadius * 0.18f)
        )
    } else {
        // Subtle neon X glint on head when crashed
        val r = eyeRadius * 0.9f
        val xStroke = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        listOf(leftEye, rightEye).forEach { eye ->
            drawLine(Color.White, Offset(eye.x - r, eye.y - r), Offset(eye.x + r, eye.y + r), strokeWidth = xStroke.width)
            drawLine(Color.White, Offset(eye.x + r, eye.y - r), Offset(eye.x - r, eye.y + r), strokeWidth = xStroke.width)
        }
    }
}

private fun DrawScope.drawParticles(
    ox: Float,
    oy: Float,
    cell: Float,
    state: SnakeGameState
) {
    for (p in state.particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val color = when {
            p.isCrash -> NeonCrimson
            p.isBonus -> NeonAmber
            else -> NeonMagenta
        }
        val center = Offset(ox + p.x * cell, oy + p.y * cell)
        drawCircle(
            color = color.copy(alpha = alpha * 0.45f),
            radius = p.size * cell * 1.9f,
            center = center
        )
        drawCircle(
            color = lerp(color, Color.White, 0.45f).copy(alpha = alpha),
            radius = p.size * cell * alpha.coerceAtLeast(0.35f),
            center = center
        )
    }
}
