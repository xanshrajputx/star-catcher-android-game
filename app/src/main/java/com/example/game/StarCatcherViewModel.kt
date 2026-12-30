package com.example.game

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class StarCatcherViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = GamePreferences(application)
    private val soundManager = SoundManager(application)

    private val _uiState = MutableStateFlow(
        GameUiState(
            bestScore = preferences.getBestScore(),
            isMuted = preferences.isMuted(),
        ),
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Smooth input targets (updated directly from touch/button controls without recomposition lag)
    @Volatile
    private var dragTargetX: Float? = null

    @Volatile
    private var leftPressed: Boolean = false

    @Volatile
    private var rightPressed: Boolean = false

    private var nextEntityId: Long = 1L
    private var spawnTimer: Float = 0.65f
    private var shootingStarTimer: Float = 2.8f
    private var lastSpawnX: Float = 0.5f
    private var hasPlayedNewBestThisRun: Boolean = false

    val ambientStars: List<AmbientStar> = List(78) {
        val tints = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFCDE6FF),
            Color(0xFFE7D4FF),
            Color(0xFFFFF1C1),
        )
        AmbientStar(
            x = Random.nextFloat(),
            y = Random.nextFloat(),
            sizeDp = 1.0f + Random.nextFloat() * 2.4f,
            baseAlpha = 0.25f + Random.nextFloat() * 0.65f,
            twinkleSpeed = 1.2f + Random.nextFloat() * 2.8f,
            twinkleOffset = Random.nextFloat() * 6.283f,
            driftSpeed = 0.004f + Random.nextFloat() * 0.011f,
            tintColor = tints[Random.nextInt(tints.size)],
        )
    }

    init {
        soundManager.isMuted = _uiState.value.isMuted
    }

    fun startGame() {
        soundManager.playButtonTap()
        resetRun(GamePhase.PLAYING)
    }

    fun restartGame() {
        soundManager.playButtonTap()
        resetRun(GamePhase.PLAYING)
    }

    fun pauseGame() {
        val current = _uiState.value.phase
        if (current == GamePhase.PLAYING) {
            soundManager.playButtonTap()
            clearInputs()
            _uiState.update { it.copy(phase = GamePhase.PAUSED, basketVelocity = 0f) }
        }
    }

    fun resumeGame() {
        val current = _uiState.value.phase
        if (current == GamePhase.PAUSED) {
            soundManager.playButtonTap()
            _uiState.update { it.copy(phase = GamePhase.PLAYING) }
        }
    }

    fun returnToMenu() {
        soundManager.playButtonTap()
        clearInputs()
        hasPlayedNewBestThisRun = false
        _uiState.update {
            it.copy(
                phase = GamePhase.START,
                score = 0,
                lives = GameUiState.MAX_LIVES,
                level = 1,
                currentStreak = 0,
                isNewBest = false,
                basketX = 0.5f,
                basketVelocity = 0f,
                basketBounce = 0f,
                missFlash = 0f,
                screenShake = 0f,
                newBestPulse = 0f,
                stars = emptyList(),
                particles = emptyList(),
                popups = emptyList(),
            )
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        soundManager.isMuted = nextMuted
        preferences.setMuted(nextMuted)
        _uiState.update { it.copy(isMuted = nextMuted) }
        if (!nextMuted) {
            soundManager.playButtonTap()
        }
    }

    fun onDragStartOrMove(normalizedX: Float) {
        val clamped = normalizedX.coerceIn(basketHalfWidth(), 1f - basketHalfWidth())
        dragTargetX = clamped
    }

    fun onDragEnd() {
        dragTargetX = null
    }

    fun setLeftPressed(pressed: Boolean) {
        leftPressed = pressed
        if (pressed) dragTargetX = null
    }

    fun setRightPressed(pressed: Boolean) {
        rightPressed = pressed
        if (pressed) dragTargetX = null
    }

    fun nudgeBasket(direction: Float) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        val halfW = basketHalfWidth()
        _uiState.update { state ->
            val nextX = (state.basketX + direction * 0.085f).coerceIn(halfW, 1f - halfW)
            state.copy(basketX = nextX, basketVelocity = direction * 0.8f)
        }
    }

    private fun resetRun(targetPhase: GamePhase) {
        clearInputs()
        spawnTimer = 0.45f
        hasPlayedNewBestThisRun = false
        lastSpawnX = 0.5f
        _uiState.update {
            it.copy(
                phase = targetPhase,
                score = 0,
                lives = GameUiState.MAX_LIVES,
                level = 1,
                currentStreak = 0,
                bestStreak = 0,
                isNewBest = false,
                basketX = 0.5f,
                basketVelocity = 0f,
                basketBounce = 0f,
                missFlash = 0f,
                screenShake = 0f,
                newBestPulse = 0f,
                stars = emptyList(),
                particles = emptyList(),
                popups = emptyList(),
            )
        }
    }

    private fun clearInputs() {
        dragTargetX = null
        leftPressed = false
        rightPressed = false
    }

    /**
     * Advances the simulation by [rawDt] seconds. Safe to call every frame from Compose.
     */
    fun step(rawDt: Float, aspectRatio: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return

        val state = _uiState.value
        val nextElapsed = state.elapsedTime + dt

        // Update shooting stars in every phase for living sky ambience
        val nextShootingStars = updateShootingStars(state.shootingStars, dt)

        // When not actively playing, gently animate basket on start screen and decay effects
        if (state.phase != GamePhase.PLAYING) {
            val nextParticles = updateParticles(state.particles, dt)
            val nextPopups = updatePopups(state.popups, dt)
            val gentleBasketX = if (state.phase == GamePhase.START) {
                0.5f + sin(nextElapsed * 0.85f) * 0.19f
            } else {
                state.basketX
            }
            val gentleVel = if (state.phase == GamePhase.START) {
                cos(nextElapsed * 0.85f) * 0.16f
            } else {
                state.basketVelocity * 0.85f
            }
            _uiState.update {
                it.copy(
                    elapsedTime = nextElapsed,
                    basketX = gentleBasketX,
                    basketVelocity = gentleVel,
                    basketBounce = max(0f, it.basketBounce - dt * 4.5f),
                    missFlash = max(0f, it.missFlash - dt * 2.4f),
                    screenShake = max(0f, it.screenShake - dt * 4.0f),
                    newBestPulse = max(0f, it.newBestPulse - dt * 1.4f),
                    particles = nextParticles,
                    popups = nextPopups,
                    shootingStars = nextShootingStars,
                )
            }
            return
        }

        // --- Basket movement ---
        val halfW = basketHalfWidth()
        val oldBasketX = state.basketX
        val targetFromButtons = when {
            leftPressed && !rightPressed -> (oldBasketX - BUTTON_MOVE_SPEED * dt)
            rightPressed && !leftPressed -> (oldBasketX + BUTTON_MOVE_SPEED * dt)
            else -> null
        }

        val desiredX = when {
            dragTargetX != null -> {
                val follow = 1f - kotlin.math.exp(-22f * dt)
                oldBasketX + (dragTargetX!! - oldBasketX) * follow
            }
            targetFromButtons != null -> targetFromButtons
            else -> oldBasketX
        }
        val newBasketX = desiredX.coerceIn(halfW, 1f - halfW)
        val rawVel = (newBasketX - oldBasketX) / dt
        val smoothedVel = state.basketVelocity + (rawVel - state.basketVelocity) * min(1f, dt * 14f)

        // --- Spawn stars ---
        var stars = state.stars.toMutableList()
        val level = (state.score / 8) + 1
        val spawnInterval = (1.22f - (level - 1) * 0.085f).coerceAtLeast(0.46f)
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            stars.add(createStar(level))
            // Small jitter for organic arcade rhythm
            val jitter = 0.85f + Random.nextFloat() * 0.30f
            spawnTimer = spawnInterval * jitter
        }

        // --- Update falling stars & check catch/miss ---
        var score = state.score
        var bestScore = state.bestScore
        var isNewBest = state.isNewBest
        var lives = state.lives
        var streak = state.currentStreak
        var bestStreak = state.bestStreak
        var basketBounce = max(0f, state.basketBounce - dt * 4.8f)
        var missFlash = max(0f, state.missFlash - dt * 2.5f)
        var screenShake = max(0f, state.screenShake - dt * 4.2f)
        var newBestPulse = max(0f, state.newBestPulse - dt * 1.4f)
        var lastLostLifeTick = state.lastLostLifeTick

        val particles = updateParticles(state.particles, dt).toMutableList()
        val popups = updatePopups(state.popups, dt).toMutableList()
        val remainingStars = ArrayList<FallingStar>(stars.size)

        val catchTopY = GameUiState.BASKET_Y_RATIO - 0.032f
        val catchBottomY = GameUiState.BASKET_Y_RATIO + 0.048f
        val catchHalfWidth = halfW * 1.08f
        val safeAspect = aspectRatio.coerceIn(0.4f, 1.5f)

        var caughtCountThisFrame = 0
        var missedCountThisFrame = 0

        for (star in stars) {
            val nextY = star.y + star.speed * dt
            val swayDelta = sin(nextElapsed * 2.2f + star.swayPhase) * star.swayAmplitude * dt
            val nextX = (star.x + swayDelta).coerceIn(0.06f, 0.94f)
            val nextRot = star.rotationDeg + star.spinSpeedDeg * dt

            // Forgiving circular-vs-rim catch test
            val starRadiusX = star.radiusRatio / safeAspect * 0.55f
            val inVerticalBand = nextY >= catchTopY && nextY <= catchBottomY
            val inHorizontalBand = abs(nextX - newBasketX) <= (catchHalfWidth + starRadiusX)

            if (inVerticalBand && inHorizontalBand) {
                // Caught! Strictly +1 score per star.
                score += 1
                streak += 1
                if (streak > bestStreak) bestStreak = streak
                basketBounce = 1f
                caughtCountThisFrame += 1

                if (score > bestScore) {
                    val wasAlreadyBest = hasPlayedNewBestThisRun
                    bestScore = score
                    isNewBest = true
                    preferences.saveBestScore(bestScore)
                    if (!wasAlreadyBest && state.bestScore > 0) {
                        hasPlayedNewBestThisRun = true
                        newBestPulse = 1f
                        soundManager.playNewBest()
                    }
                }

                // Spark burst at catch location
                spawnCatchBurst(particles, nextX, GameUiState.BASKET_Y_RATIO - 0.015f, star.style)
                popups.add(
                    FloatingPopup(
                        id = nextEntityId++,
                        x = nextX.coerceIn(0.12f, 0.88f),
                        y = GameUiState.BASKET_Y_RATIO - 0.06f,
                        text = "+1",
                        life = 0.72f,
                        maxLife = 0.72f,
                        color = if (star.style == StarStyle.CYAN_STAR) Color(0xFF9FF2FF) else Color(0xFFFFE57F),
                    ),
                )
            } else if (nextY > MISS_THRESHOLD_Y) {
                // Missed!
                lives = max(0, lives - 1)
                streak = 0
                missFlash = 1f
                screenShake = 1f
                lastLostLifeTick = nextEntityId++
                missedCountThisFrame += 1
                spawnMissBurst(particles, nextX, 0.94f)
            } else {
                remainingStars.add(
                    star.copy(
                        x = nextX,
                        y = nextY,
                        rotationDeg = nextRot,
                    ),
                )
            }
        }

        // Play audio feedback
        if (caughtCountThisFrame > 0) {
            soundManager.playCatch(streak)
        }
        if (missedCountThisFrame > 0) {
            if (lives <= 0) {
                soundManager.playGameOver()
                clearInputs()
            } else {
                soundManager.playMiss()
            }
        }

        val nextPhase = if (lives <= 0) GamePhase.GAME_OVER else GamePhase.PLAYING

        _uiState.value = state.copy(
            phase = nextPhase,
            score = score,
            bestScore = bestScore,
            lives = lives,
            level = (score / 8) + 1,
            currentStreak = streak,
            bestStreak = bestStreak,
            isNewBest = isNewBest,
            basketX = newBasketX,
            basketVelocity = smoothedVel,
            basketBounce = basketBounce,
            missFlash = missFlash,
            screenShake = screenShake,
            newBestPulse = newBestPulse,
            stars = remainingStars,
            particles = particles,
            popups = popups,
            shootingStars = nextShootingStars,
            elapsedTime = nextElapsed,
            lastLostLifeTick = lastLostLifeTick,
        )
    }

    private fun createStar(level: Int): FallingStar {
        // Keep stars reachable by limiting extreme instant cross-screen spawns
        val minMargin = 0.08f
        val maxMargin = 0.92f
        val maxStep = (0.58f - (level - 1) * 0.02f).coerceAtLeast(0.38f)
        val rawX = if (Random.nextFloat() < 0.72f) {
            (lastSpawnX + (Random.nextFloat() * 2f - 1f) * maxStep).coerceIn(minMargin, maxMargin)
        } else {
            minMargin + Random.nextFloat() * (maxMargin - minMargin)
        }
        lastSpawnX = rawX

        val baseSpeed = (0.31f + (level - 1) * 0.042f).coerceAtMost(0.72f)
        val speed = baseSpeed * (0.90f + Random.nextFloat() * 0.24f)
        val styleRoll = Random.nextFloat()
        val style = when {
            styleRoll < 0.58f -> StarStyle.GOLD
            styleRoll < 0.84f -> StarStyle.SOLAR
            else -> StarStyle.CYAN_STAR
        }

        return FallingStar(
            id = nextEntityId++,
            x = rawX,
            y = -0.06f,
            speed = speed,
            radiusRatio = 0.042f + Random.nextFloat() * 0.011f,
            rotationDeg = Random.nextFloat() * 360f,
            spinSpeedDeg = (if (Random.nextBoolean()) 1f else -1f) * (38f + Random.nextFloat() * 55f),
            swayPhase = Random.nextFloat() * 6.283f,
            swayAmplitude = 0.015f + Random.nextFloat() * 0.025f,
            pulsePhase = Random.nextFloat() * 6.283f,
            style = style,
        )
    }

    private fun spawnCatchBurst(
        particles: MutableList<SparkParticle>,
        x: Float,
        y: Float,
        style: StarStyle,
    ) {
        val count = 14
        val colors = listOf(style.coreColor, style.glowColor, Color(0xFF8BE9FF), Color(0xFFFFFFFF))
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * 6.28318f + (Random.nextFloat() - 0.5f) * 0.35f
            val spd = 0.14f + Random.nextFloat() * 0.24f
            particles.add(
                SparkParticle(
                    id = nextEntityId++,
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd * 0.65f - 0.10f,
                    sizeRatio = 0.008f + Random.nextFloat() * 0.012f,
                    life = 0.42f + Random.nextFloat() * 0.28f,
                    maxLife = 0.70f,
                    color = colors[Random.nextInt(colors.size)],
                ),
            )
        }
    }

    private fun spawnMissBurst(
        particles: MutableList<SparkParticle>,
        x: Float,
        y: Float,
    ) {
        val colors = listOf(Color(0xFFFF5D7A), Color(0xFFFF8FA3), Color(0xFFB55CFF))
        for (i in 0 until 10) {
            val angle = -PI.toFloat() * (0.12f + Random.nextFloat() * 0.76f)
            val spd = 0.08f + Random.nextFloat() * 0.18f
            particles.add(
                SparkParticle(
                    id = nextEntityId++,
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd * 0.55f,
                    sizeRatio = 0.009f + Random.nextFloat() * 0.010f,
                    life = 0.36f + Random.nextFloat() * 0.24f,
                    maxLife = 0.60f,
                    color = colors[Random.nextInt(colors.size)],
                ),
            )
        }
    }

    private fun updateParticles(list: List<SparkParticle>, dt: Float): List<SparkParticle> {
        if (list.isEmpty()) return emptyList()
        val result = ArrayList<SparkParticle>(list.size)
        for (p in list) {
            val nextLife = p.life - dt
            if (nextLife > 0f) {
                result.add(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy + 0.48f * dt, // gentle gravity
                        life = nextLife,
                    ),
                )
            }
        }
        return result
    }

    private fun updatePopups(list: List<FloatingPopup>, dt: Float): List<FloatingPopup> {
        if (list.isEmpty()) return emptyList()
        val result = ArrayList<FloatingPopup>(list.size)
        for (pop in list) {
            val nextLife = pop.life - dt
            if (nextLife > 0f) {
                result.add(
                    pop.copy(
                        y = pop.y - 0.13f * dt,
                        life = nextLife,
                    ),
                )
            }
        }
        return result
    }

    private fun updateShootingStars(list: List<ShootingStar>, dt: Float): List<ShootingStar> {
        shootingStarTimer -= dt
        val result = ArrayList<ShootingStar>(list.size + 1)
        for (s in list) {
            val nextLife = s.life - dt
            if (nextLife > 0f) {
                result.add(
                    s.copy(
                        x = s.x + s.vx * dt,
                        y = s.y + s.vy * dt,
                        life = nextLife,
                    ),
                )
            }
        }
        if (shootingStarTimer <= 0f && result.size < 2) {
            shootingStarTimer = 3.2f + Random.nextFloat() * 4.5f
            val fromLeft = Random.nextBoolean()
            result.add(
                ShootingStar(
                    x = if (fromLeft) -0.05f else 1.05f,
                    y = 0.04f + Random.nextFloat() * 0.34f,
                    vx = if (fromLeft) 0.55f + Random.nextFloat() * 0.25f else -(0.55f + Random.nextFloat() * 0.25f),
                    vy = 0.18f + Random.nextFloat() * 0.12f,
                    life = 0.95f,
                    maxLife = 0.95f,
                    length = 0.11f + Random.nextFloat() * 0.07f,
                ),
            )
        }
        return result
    }

    private fun basketHalfWidth(): Float = GameUiState.BASKET_WIDTH_RATIO * 0.5f

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }

    companion object {
        private const val BUTTON_MOVE_SPEED = 0.88f
        private const val MISS_THRESHOLD_Y = 0.975f
        private const val PI = kotlin.math.PI
    }
}
