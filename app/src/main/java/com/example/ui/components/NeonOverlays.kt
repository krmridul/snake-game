package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GamePhase
import com.example.game.SnakeGameState
import com.example.game.SpeedMode
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidObsidian

@Composable
fun ArenaStateOverlay(
    state: SnakeGameState,
    onPlay: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit,
    onSelectSpeed: (SpeedMode) -> Unit,
    onToggleWrapWalls: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.phase != GamePhase.PLAYING

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(VoidObsidian.copy(alpha = 0.80f))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            when (state.phase) {
                GamePhase.READY -> ReadyOverlayCard(
                    state = state,
                    onPlay = onPlay,
                    onSelectSpeed = onSelectSpeed,
                    onToggleWrapWalls = onToggleWrapWalls
                )
                GamePhase.PAUSED -> PausedOverlayCard(
                    onResume = onResume,
                    onRestart = onRestart,
                    onReturnToMenu = onReturnToMenu
                )
                GamePhase.GAME_OVER -> GameOverOverlayCard(
                    state = state,
                    onRestart = onRestart,
                    onReturnToMenu = onReturnToMenu,
                    onSelectSpeed = onSelectSpeed,
                    onToggleWrapWalls = onToggleWrapWalls
                )
                GamePhase.PLAYING -> Unit
            }
        }
    }
}

@Composable
private fun ReadyOverlayCard(
    state: SnakeGameState,
    onPlay: () -> Unit,
    onSelectSpeed: (SpeedMode) -> Unit,
    onToggleWrapWalls: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .testTag("ready_overlay"),
        shape = RoundedCornerShape(22.dp),
        color = SlateSurface.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(NeonEmerald.copy(alpha = 0.7f), NeonCyan.copy(alpha = 0.45f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Neon title emblem
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.title_neon),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NeonCyan,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.title_snake),
                    style = MaterialTheme.typography.displaySmall,
                    color = NeonEmerald,
                    textAlign = TextAlign.Center
                )
            }

            // High score badge if player has played before
            if (state.highScore > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeonAmber.copy(alpha = 0.14f))
                        .border(1.dp, NeonAmber.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.label_best)}  ${state.highScore}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber
                    )
                }
            }

            ModeSelectors(
                selectedSpeed = state.speedMode,
                wrapWalls = state.wrapWalls,
                onSelectSpeed = onSelectSpeed,
                onToggleWrapWalls = onToggleWrapWalls
            )

            Spacer(modifier = Modifier.height(2.dp))

            NeonPrimaryButton(
                text = stringResource(R.string.btn_play),
                icon = Icons.Rounded.PlayArrow,
                accent = NeonEmerald,
                testTag = "play_button",
                onClick = onPlay
            )
        }
    }
}

@Composable
private fun PausedOverlayCard(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .testTag("paused_overlay"),
        shape = RoundedCornerShape(22.dp),
        color = SlateSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, NeonAmber.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.status_paused),
                style = MaterialTheme.typography.headlineMedium,
                color = NeonAmber
            )

            Spacer(modifier = Modifier.height(2.dp))

            NeonPrimaryButton(
                text = stringResource(R.string.btn_resume),
                icon = Icons.Rounded.PlayArrow,
                accent = NeonEmerald,
                testTag = "resume_overlay_button",
                onClick = onResume
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("paused_restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary)
                ) {
                    Text(
                        text = stringResource(R.string.btn_restart),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onReturnToMenu,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("paused_menu_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary)
                ) {
                    Text(
                        text = stringResource(R.string.btn_title),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GameOverOverlayCard(
    state: SnakeGameState,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit,
    onSelectSpeed: (SpeedMode) -> Unit,
    onToggleWrapWalls: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .testTag("game_over_overlay"),
        shape = RoundedCornerShape(22.dp),
        color = SlateSurface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 1.4.dp,
            color = if (state.isNewBest) NeonAmber.copy(alpha = 0.85f) else NeonCrimson.copy(alpha = 0.78f)
        )
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = stringResource(R.string.status_game_over),
                style = MaterialTheme.typography.headlineMedium,
                color = NeonCrimson,
                textAlign = TextAlign.Center
            )

            if (state.isNewBest && state.score > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeonAmber.copy(alpha = 0.16f))
                        .border(1.dp, NeonAmber.copy(alpha = 0.75f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.badge_new_best),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber
                    )
                }
            }

            // Score breakdown strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidObsidian.copy(alpha = 0.65f))
                    .border(1.dp, OutlineSubtle.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BreakdownItem(
                    label = stringResource(R.string.label_score),
                    value = state.score.toString(),
                    color = NeonEmerald
                )
                BreakdownItem(
                    label = stringResource(R.string.label_best),
                    value = state.highScore.toString(),
                    color = NeonAmber
                )
                BreakdownItem(
                    label = stringResource(R.string.label_length),
                    value = state.snakeLength.toString(),
                    color = NeonCyan
                )
            }

            ModeSelectors(
                selectedSpeed = state.speedMode,
                wrapWalls = state.wrapWalls,
                onSelectSpeed = onSelectSpeed,
                onToggleWrapWalls = onToggleWrapWalls
            )

            NeonPrimaryButton(
                text = stringResource(R.string.btn_restart),
                icon = Icons.Rounded.Refresh,
                accent = NeonEmerald,
                testTag = "restart_button",
                onClick = onRestart
            )

            OutlinedButton(
                onClick = onReturnToMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("game_over_menu_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary)
            ) {
                Text(
                    text = stringResource(R.string.btn_title),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun BreakdownItem(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = color
        )
    }
}

@Composable
private fun NeonPrimaryButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = VoidObsidian
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
