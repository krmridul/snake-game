package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.Direction
import com.example.game.GamePhase
import com.example.game.SnakeGameState
import com.example.game.SpeedMode
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh

@Composable
fun NeonHudHeader(
    state: SnakeGameState,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleDpad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scorePop = remember { Animatable(1f) }
    LaunchedEffect(state.atePulse) {
        if (state.atePulse > 0L) {
            scorePop.snapTo(1.24f)
            scorePop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Score & Best Stat Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatPill(
                label = stringResource(R.string.label_score),
                value = state.score.toString(),
                accent = NeonEmerald,
                valueScale = scorePop.value,
                badge = if (state.isNewBest && state.score > 0) stringResource(R.string.badge_new_best) else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("score_display")
            )
            StatPill(
                label = stringResource(R.string.label_best),
                value = state.highScore.toString(),
                accent = NeonAmber,
                icon = Icons.Rounded.EmojiEvents,
                modifier = Modifier
                    .weight(1f)
                    .testTag("high_score_display")
            )
        }

        // Utility Controls Strip (Pause/Resume, Sound, Haptics, D-Pad toggle)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SlateSurface.copy(alpha = 0.88f),
            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val canPause = state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED
                IconButton(
                    onClick = onTogglePause,
                    enabled = canPause,
                    modifier = Modifier.testTag("pause_resume_button")
                ) {
                    val isPaused = state.phase == GamePhase.PAUSED
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(
                            if (isPaused) R.string.cd_resume else R.string.cd_pause
                        ),
                        tint = when {
                            !canPause -> InkMuted.copy(alpha = 0.45f)
                            isPaused -> NeonEmerald
                            else -> NeonCyan
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Subtle divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(OutlineSubtle.copy(alpha = 0.6f))
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (state.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(
                                if (state.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                            ),
                            tint = if (state.soundEnabled) NeonEmerald else InkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleVibration,
                        modifier = Modifier.testTag("vibration_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = stringResource(
                                if (state.vibrationEnabled) R.string.cd_vibration_on else R.string.cd_vibration_off
                            ),
                            tint = if (state.vibrationEnabled) NeonCyan else InkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleDpad,
                        modifier = Modifier.testTag("dpad_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (state.showDpad) Icons.Rounded.Gamepad else Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(
                                if (state.showDpad) R.string.cd_dpad_on else R.string.cd_dpad_off
                            ),
                            tint = if (state.showDpad) NeonEmerald else InkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    valueScale: Float = 1f,
    icon: ImageVector? = null,
    badge: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.scale(valueScale)
                )
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(NeonAmber.copy(alpha = 0.18f))
                        .border(1.dp, NeonAmber.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun NeonDPad(
    onDirectionPress: (Direction) -> Unit,
    enabled: Boolean,
    buttonSize: Dp = 62.dp,
    modifier: Modifier = Modifier
) {
    val gap = 10.dp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowUp,
            contentDescription = stringResource(R.string.cd_move_up),
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_up_button",
            onClick = { onDirectionPress(Direction.UP) }
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DPadKey(
                icon = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_move_left),
                enabled = enabled,
                size = buttonSize,
                testTag = "dpad_left_button",
                onClick = { onDirectionPress(Direction.LEFT) }
            )
            // Subtle neon center hub
            Box(
                modifier = Modifier
                    .size(buttonSize * 0.64f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = 0.18f),
                                SlateSurface
                            )
                        )
                    )
                    .border(1.dp, OutlineSubtle.copy(alpha = 0.6f), CircleShape)
            )
            DPadKey(
                icon = Icons.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_move_right),
                enabled = enabled,
                size = buttonSize,
                testTag = "dpad_right_button",
                onClick = { onDirectionPress(Direction.RIGHT) }
            )
        }
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_move_down),
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_down_button",
            onClick = { onDirectionPress(Direction.DOWN) }
        )
    }
}

@Composable
private fun DPadKey(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> OutlineSubtle.copy(alpha = 0.35f)
            pressed -> NeonEmerald
            else -> NeonCyan.copy(alpha = 0.45f)
        },
        label = "dpad_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) SlateSurfaceHigh else SlateSurface.copy(alpha = 0.92f),
        label = "dpad_bg"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .scale(if (pressed && enabled) 0.93f else 1f)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = NeonEmerald),
                enabled = enabled,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> InkMuted.copy(alpha = 0.4f)
                pressed -> NeonEmerald
                else -> InkPrimary
            },
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
fun ModeSelectors(
    selectedSpeed: SpeedMode,
    wrapWalls: Boolean,
    onSelectSpeed: (SpeedMode) -> Unit,
    onToggleWrapWalls: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.label_speed),
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SpeedMode.entries.forEach { mode ->
                    val label = when (mode) {
                        SpeedMode.CHILL -> stringResource(R.string.speed_chill)
                        SpeedMode.CLASSIC -> stringResource(R.string.speed_classic)
                        SpeedMode.TURBO -> stringResource(R.string.speed_turbo)
                    }
                    NeonOptionChip(
                        label = label,
                        selected = selectedSpeed == mode,
                        accent = if (mode == SpeedMode.TURBO) NeonAmber else NeonEmerald,
                        testTag = "speed_${mode.key}_chip",
                        onClick = { onSelectSpeed(mode) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.label_walls),
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeonOptionChip(
                    label = stringResource(R.string.walls_solid),
                    selected = !wrapWalls,
                    accent = NeonEmerald,
                    testTag = "walls_solid_chip",
                    onClick = { onToggleWrapWalls(false) }
                )
                NeonOptionChip(
                    label = stringResource(R.string.walls_wrap),
                    selected = wrapWalls,
                    accent = NeonCyan,
                    testTag = "walls_portal_chip",
                    onClick = { onToggleWrapWalls(true) }
                )
            }
        }
    }
}

@Composable
private fun NeonOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else SlateSurfaceHigh.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.85f) else OutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) accent else InkSecondary,
            maxLines = 1
        )
    }
}
