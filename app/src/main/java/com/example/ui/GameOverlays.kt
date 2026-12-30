package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.GameUiState
import com.example.ui.theme.CosmicDeep
import com.example.ui.theme.CosmicMidnight
import com.example.ui.theme.CosmicPlum
import com.example.ui.theme.CosmicRoyalBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.LifeCoral
import com.example.ui.theme.LifeLostSlate
import com.example.ui.theme.NebulaCyan
import com.example.ui.theme.NebulaMagenta
import com.example.ui.theme.StarAmber
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldLight
import com.example.ui.theme.TextMist
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextStarlight

@Composable
fun GameHud(
    state: GameUiState,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Subtle score pop animation whenever score increases
    val scoreScale = remember { Animatable(1f) }
    LaunchedEffect(state.score) {
        if (state.score > 0) {
            scoreScale.snapTo(1.24f)
            scoreScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        // Left: Score pill + Best/Level mini row
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .scale(scoreScale.value)
                    .clip(RoundedCornerShape(50))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorderBright, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("hud_score"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = stringResource(R.string.cd_star_icon),
                    tint = StarGold,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = state.score.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextStarlight,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TinyHudBadge(
                    text = stringResource(R.string.best_prefix, state.bestScore),
                    tint = StarGoldLight,
                )
                TinyHudBadge(
                    text = stringResource(R.string.level_label, state.level),
                    tint = NebulaCyan,
                )
            }
        }

        // Center: Lives hearts
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GlassSurface)
                .border(1.dp, GlassBorder, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("hud_lives"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (index in 1..GameUiState.MAX_LIVES) {
                val active = index <= state.lives
                val heartScale by animateFloatAsState(
                    targetValue = if (active) 1f else 0.78f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 360f),
                    label = "heart_scale_$index",
                )
                Icon(
                    imageVector = if (active) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(
                        if (active) R.string.cd_life_active else R.string.cd_life_lost,
                    ),
                    tint = if (active) LifeCoral else LifeLostSlate,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(heartScale),
                )
            }
        }

        // Right: Mute & Pause circular buttons (48.dp min touch targets)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GlassIconButton(
                onClick = onToggleMute,
                contentDescription = stringResource(
                    if (state.isMuted) R.string.cd_unmute else R.string.cd_mute,
                ),
                testTag = "mute_button",
            ) {
                Icon(
                    imageVector = if (state.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (state.isMuted) TextMist else NebulaCyan,
                    modifier = Modifier.size(22.dp),
                )
            }
            GlassIconButton(
                onClick = onPause,
                contentDescription = stringResource(R.string.cd_pause),
                testTag = "pause_button",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = TextStarlight,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun TinyHudBadge(
    text: String,
    tint: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = tint,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(CosmicMidnight.copy(alpha = 0.65f))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(GlassSurface)
            .border(1.dp, GlassBorder, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
    ) {
        content()
    }
}

@Composable
fun TouchControlPad(
    onLeftPressChanged: (Boolean) -> Unit,
    onRightPressChanged: (Boolean) -> Unit,
    onQuickNudgeLeft: () -> Unit,
    onQuickNudgeRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArcadeHoldButton(
            isLeft = true,
            contentDescription = stringResource(R.string.cd_move_left),
            testTag = "control_left",
            onPressChanged = onLeftPressChanged,
            onQuickTap = onQuickNudgeLeft,
        )

        ArcadeHoldButton(
            isLeft = false,
            contentDescription = stringResource(R.string.cd_move_right),
            testTag = "control_right",
            onPressChanged = onRightPressChanged,
            onQuickTap = onQuickNudgeRight,
        )
    }
}

@Composable
private fun ArcadeHoldButton(
    isLeft: Boolean,
    contentDescription: String,
    testTag: String,
    onPressChanged: (Boolean) -> Unit,
    onQuickTap: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "arrow_scale",
    )

    Box(
        modifier = Modifier
            .size(64.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (pressed) {
                    Brush.linearGradient(listOf(NebulaCyan.copy(alpha = 0.45f), CosmicPlum.copy(alpha = 0.85f)))
                } else {
                    Brush.linearGradient(listOf(GlassSurfaceStrong.copy(alpha = 0.72f), CosmicRoyalBlue.copy(alpha = 0.52f)))
                },
            )
            .border(
                width = 1.5.dp,
                color = if (pressed) NebulaCyan else GlassBorder,
                shape = CircleShape,
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .testTag(testTag)
            .pointerInput(isLeft) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    onQuickTap()
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isLeft) {
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft
            } else {
                Icons.AutoMirrored.Rounded.KeyboardArrowRight
            },
            contentDescription = null,
            tint = if (pressed) StarGoldLight else TextStarlight.copy(alpha = 0.9f),
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
fun StartScreenOverlay(
    bestScore: Int,
    isMuted: Boolean,
    onPlay: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "start_pulse")
    val emblemFloat by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emblem_float",
    )
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "play_pulse",
    )

    val previewEmblem = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_star_catcher_fg)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Top-right mute toggle
        GlassIconButton(
            onClick = onToggleMute,
            contentDescription = stringResource(
                if (isMuted) R.string.cd_unmute else R.string.cd_mute,
            ),
            testTag = "start_mute_button",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = null,
                tint = if (isMuted) TextMist else NebulaCyan,
                modifier = Modifier.size(22.dp),
            )
        }

        // Centered hero stack
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 440.dp)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Glowing custom emblem badge
            Box(
                modifier = Modifier
                    .padding(bottom = (14 + emblemFloat).dp.coerceAtLeast(8.dp))
                    .size(96.dp)
                    .shadow(24.dp, CircleShape, ambientColor = NebulaCyan, spotColor = StarGold)
                    .clip(CircleShape)
                    .border(2.dp, Brush.linearGradient(listOf(StarGold, NebulaCyan)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.ic_star_catcher_fg,
                    contentDescription = stringResource(R.string.cd_app_emblem),
                    placeholder = previewEmblem,
                    error = previewEmblem,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Title lockup
            Text(
                text = stringResource(R.string.game_title_top),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp, lineHeight = 52.sp),
                color = StarGold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.game_title_bottom),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp, lineHeight = 42.sp),
                color = NebulaCyan,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Best score trophy pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GlassSurfaceStrong)
                    .border(1.dp, StarGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("start_best_score"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = stringResource(R.string.cd_trophy_icon),
                    tint = StarGold,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.best_prefix, bestScore),
                    style = MaterialTheme.typography.titleMedium,
                    color = StarGoldLight,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.start_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = TextMist,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Primary Play CTA button
            GlowingGoldButton(
                text = stringResource(R.string.play_button),
                icon = Icons.Rounded.PlayArrow,
                onClick = onPlay,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .scale(playPulse)
                    .testTag("play_button"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.touch_hint),
                style = MaterialTheme.typography.labelMedium,
                color = TextMist.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun PauseOverlay(
    score: Int,
    bestScore: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicMidnight.copy(alpha = 0.62f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .border(1.5.dp, GlassBorderBright, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = GlassSurfaceStrong,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(CosmicRoyalBlue.copy(alpha = 0.75f))
                        .border(1.dp, NebulaCyan.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = NebulaCyan,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextStarlight,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.paused_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMist,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatTile(
                        label = stringResource(R.string.score_label),
                        value = score.toString(),
                        accent = StarGold,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = stringResource(R.string.best_label),
                        value = bestScore.toString(),
                        accent = NebulaCyan,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                GlowingGoldButton(
                    text = stringResource(R.string.resume_button),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_button"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                SecondaryCosmicButton(
                    text = stringResource(R.string.restart_button),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pause_restart_button"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_menu_button"),
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMist),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.menu_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                    )
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    state: GameUiState,
    onRestart: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicMidnight.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 368.dp)
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        if (state.isNewBest) {
                            listOf(StarGold, NebulaCyan, NebulaMagenta)
                        } else {
                            listOf(LifeCoral.copy(alpha = 0.8f), GlassBorderBright)
                        },
                    ),
                    shape = RoundedCornerShape(28.dp),
                ),
            shape = RoundedCornerShape(28.dp),
            color = GlassSurfaceStrong,
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.isNewBest) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(StarAmber, StarGold)))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .testTag("new_best_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TextOnGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.new_best_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextOnGold,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (state.isNewBest) StarGoldLight else TextStarlight,
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatTile(
                        label = stringResource(R.string.score_label),
                        value = state.score.toString(),
                        accent = StarGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_over_score"),
                    )
                    StatTile(
                        label = stringResource(R.string.best_label),
                        value = state.bestScore.toString(),
                        accent = NebulaCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_over_best"),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiniStatChip(
                        label = stringResource(R.string.stars_caught_label),
                        value = state.score.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatChip(
                        label = stringResource(R.string.max_streak_label),
                        value = state.bestStreak.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                GlowingGoldButton(
                    text = stringResource(R.string.play_again_button),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restart_button"),
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gameover_menu_button"),
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMist),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.menu_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CosmicDeep.copy(alpha = 0.85f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMist,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp, lineHeight = 36.sp),
            color = accent,
        )
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CosmicMidnight.copy(alpha = 0.55f))
            .border(1.dp, GlassBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMist,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextStarlight,
        )
    }
}

@Composable
private fun GlowingGoldButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = TextOnGold,
        ),
        modifier = modifier
            .height(54.dp)
            .shadow(16.dp, RoundedCornerShape(50), ambientColor = StarAmber, spotColor = StarGold),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(listOf(StarAmber, StarGold, StarGoldLight)),
                    shape = RoundedCornerShape(50),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(text = text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SecondaryCosmicButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = CosmicRoyalBlue,
            contentColor = TextStarlight,
        ),
        modifier = modifier
            .height(50.dp)
            .border(1.dp, NebulaCyan.copy(alpha = 0.45f), RoundedCornerShape(50)),
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
    }
}
