package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GamePhase
import com.example.game.StarCatcherViewModel

@Composable
fun StarCatcherApp(
    viewModel: StarCatcherViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-pause if app moves to background during active gameplay
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseGame()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back button behavior for natural Android UX
    BackHandler(enabled = state.phase != GamePhase.START) {
        when (state.phase) {
            GamePhase.PLAYING -> viewModel.pauseGame()
            GamePhase.PAUSED -> viewModel.resumeGame()
            GamePhase.GAME_OVER -> viewModel.returnToMenu()
            GamePhase.START -> Unit
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.coerceAtLeast(1).toFloat()
        val heightPx = constraints.maxHeight.coerceAtLeast(1).toFloat()
        val aspectRatio = widthPx / heightPx

        // Fixed-timestep-safe smooth game loop synced to display refresh rate
        LaunchedEffect(aspectRatio) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos == 0L) {
                        lastNanos = frameNanos
                    } else {
                        val dt = (frameNanos - lastNanos) / 1_000_000_000f
                        lastNanos = frameNanos
                        viewModel.step(dt, aspectRatio)
                    }
                }
            }
        }

        // Playfield drag-anywhere touch control layer
        val dragModifier = if (state.phase == GamePhase.PLAYING) {
            Modifier.pointerInput(widthPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    viewModel.onDragStartOrMove(down.position.x / size.width.coerceAtLeast(1))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            viewModel.onDragEnd()
                            break
                        }
                        viewModel.onDragStartOrMove(change.position.x / size.width.coerceAtLeast(1))
                    }
                }
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(dragModifier)) {
            StarCatcherWorldCanvas(
                state = state,
                ambientStars = viewModel.ambientStars,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // HUD shown during gameplay & dimmed underneath Pause / Game Over
        AnimatedVisibility(
            visible = state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            GameHud(
                state = state,
                onToggleMute = viewModel::toggleMute,
                onPause = viewModel::pauseGame,
            )
        }

        // Ergonomic thumb arrow controls along bottom edge during active play
        AnimatedVisibility(
            visible = state.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            TouchControlPad(
                onLeftPressChanged = viewModel::setLeftPressed,
                onRightPressChanged = viewModel::setRightPressed,
                onQuickNudgeLeft = { viewModel.nudgeBasket(-1f) },
                onQuickNudgeRight = { viewModel.nudgeBasket(1f) },
            )
        }

        // Start screen overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.START,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.96f),
        ) {
            StartScreenOverlay(
                bestScore = state.bestScore,
                isMuted = state.isMuted,
                onPlay = viewModel::startGame,
                onToggleMute = viewModel::toggleMute,
            )
        }

        // Pause screen overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.PAUSED,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            PauseOverlay(
                score = state.score,
                bestScore = state.bestScore,
                onResume = viewModel::resumeGame,
                onRestart = viewModel::restartGame,
                onMenu = viewModel::returnToMenu,
            )
        }

        // Game Over overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            GameOverOverlay(
                state = state,
                onRestart = viewModel::restartGame,
                onMenu = viewModel::returnToMenu,
            )
        }
    }
}
