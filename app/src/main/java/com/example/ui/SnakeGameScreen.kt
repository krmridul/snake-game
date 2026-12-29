package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.GamePhase
import com.example.game.SnakeViewModel
import com.example.ui.components.ArenaStateOverlay
import com.example.ui.components.NeonBoardCanvas
import com.example.ui.components.NeonDPad
import com.example.ui.components.NeonHudHeader
import com.example.ui.theme.InkMuted
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.isActive

@Composable
fun SnakeGameScreen(
    viewModel: SnakeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val runFrameLoop = state.phase == GamePhase.PLAYING ||
        state.particles.isNotEmpty() ||
        state.screenShake > 0.005f

    // Vsync-synchronized frame loop using Compose's MonotonicFrameClock
    LaunchedEffect(runFrameLoop) {
        if (!runFrameLoop) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (isActive) {
            val frameNanos = withFrameNanos { it }
            val dtMs = (frameNanos - lastFrameNanos) / 1_000_000f
            lastFrameNanos = frameNanos
            viewModel.onFrameTick(dtMs)
        }
    }

    // Auto-pause cleanly when the user leaves the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseIfPlaying()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back gesture pauses active gameplay or returns from Pause/Game Over to Ready menu
    BackHandler(enabled = state.phase != GamePhase.READY) {
        when (state.phase) {
            GamePhase.PLAYING -> viewModel.togglePause()
            GamePhase.PAUSED, GamePhase.GAME_OVER -> viewModel.returnToMenu()
            GamePhase.READY -> Unit
        }
    }

    // Ambient dark obsidian backdrop with subtle corner neon washes
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0C1628),
                        VoidObsidian
                    ),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val isWideLayout = maxWidth >= 680.dp && maxWidth > maxHeight

            if (isWideLayout) {
                // Canonical side-by-side adaptive layout for tablets & landscape foldables
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NeonBoardCanvas(
                                state = state,
                                onDirectionSwipe = viewModel::changeDirection
                            )
                            ArenaStateOverlay(
                                state = state,
                                onPlay = viewModel::startNewGame,
                                onResume = viewModel::togglePause,
                                onRestart = viewModel::startNewGame,
                                onReturnToMenu = viewModel::returnToMenu,
                                onSelectSpeed = viewModel::setSpeedMode,
                                onToggleWrapWalls = viewModel::setWrapWalls,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .widthIn(max = 360.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        NeonHudHeader(
                            state = state,
                            onTogglePause = viewModel::togglePause,
                            onToggleSound = viewModel::toggleSound,
                            onToggleVibration = viewModel::toggleVibration,
                            onToggleDpad = viewModel::toggleDpad
                        )

                        AnimatedVisibility(
                            visible = state.showDpad,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            NeonDPad(
                                onDirectionPress = viewModel::changeDirection,
                                enabled = state.phase == GamePhase.PLAYING,
                                buttonSize = 66.dp
                            )
                        }

                        Text(
                            text = stringResource(
                                if (state.showDpad) R.string.hint_controls else R.string.hint_swipe_only
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                }
            } else {
                // Compact portrait layout (phones & vertical split-screen)
                val compactHeight = maxHeight < 700.dp
                val dpadSize = if (compactHeight) 54.dp else 62.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    NeonHudHeader(
                        state = state,
                        onTogglePause = viewModel::togglePause,
                        onToggleSound = viewModel::toggleSound,
                        onToggleVibration = viewModel::toggleVibration,
                        onToggleDpad = viewModel::toggleDpad
                    )

                    // Flexible glowing game board fills available center space
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = if (compactHeight) 8.dp else 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NeonBoardCanvas(
                                state = state,
                                onDirectionSwipe = viewModel::changeDirection
                            )
                            ArenaStateOverlay(
                                state = state,
                                onPlay = viewModel::startNewGame,
                                onResume = viewModel::togglePause,
                                onRestart = viewModel::startNewGame,
                                onReturnToMenu = viewModel::returnToMenu,
                                onSelectSpeed = viewModel::setSpeedMode,
                                onToggleWrapWalls = viewModel::setWrapWalls,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }

                    // Optional translucent neon D-Pad + subtle hint
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = state.showDpad,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            NeonDPad(
                                onDirectionPress = viewModel::changeDirection,
                                enabled = state.phase == GamePhase.PLAYING,
                                buttonSize = dpadSize
                            )
                        }

                        if (!state.showDpad || !compactHeight) {
                            Text(
                                text = stringResource(
                                    if (state.showDpad) R.string.hint_controls else R.string.hint_swipe_only
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}
