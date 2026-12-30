package com.example.game

import androidx.compose.ui.graphics.Color

enum class GamePhase {
    START,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

enum class StarStyle(
    val coreColor: Color,
    val glowColor: Color,
    val rimColor: Color,
) {
    GOLD(
        coreColor = Color(0xFFFFF4B8),
        glowColor = Color(0xFFFFC93C),
        rimColor = Color(0xFFFF9A1F),
    ),
    SOLAR(
        coreColor = Color(0xFFFFFFFF),
        glowColor = Color(0xFFFFDF73),
        rimColor = Color(0xFFFFB238),
    ),
    CYAN_STAR(
        coreColor = Color(0xFFE8FCFF),
        glowColor = Color(0xFF7BE8FF),
        rimColor = Color(0xFF47B8FF),
    ),
}

data class FallingStar(
    val id: Long,
    val x: Float,          // Normalized 0f..1f
    val y: Float,          // Normalized -0.1f..1.1f
    val speed: Float,      // Normalized screen heights per second
    val radiusRatio: Float, // Relative to min playfield dimension
    val rotationDeg: Float,
    val spinSpeedDeg: Float,
    val swayPhase: Float,
    val swayAmplitude: Float,
    val pulsePhase: Float,
    val style: StarStyle,
)

data class SparkParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val sizeRatio: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
)

data class FloatingPopup(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val life: Float,
    val maxLife: Float,
    val color: Color,
)

data class AmbientStar(
    val x: Float,
    val y: Float,
    val sizeDp: Float,
    val baseAlpha: Float,
    val twinkleSpeed: Float,
    val twinkleOffset: Float,
    val driftSpeed: Float,
    val tintColor: Color,
)

data class ShootingStar(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val length: Float,
)

data class GameUiState(
    val phase: GamePhase = GamePhase.START,
    val score: Int = 0,
    val bestScore: Int = 0,
    val lives: Int = MAX_LIVES,
    val level: Int = 1,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isNewBest: Boolean = false,
    val isMuted: Boolean = false,
    val basketX: Float = 0.5f,          // Normalized center X
    val basketVelocity: Float = 0f,     // For subtle tilt
    val basketBounce: Float = 0f,       // 0f..1f squash/stretch pulse on catch
    val missFlash: Float = 0f,          // 0f..1f coral flash on miss
    val screenShake: Float = 0f,        // 0f..1f micro shake intensity
    val newBestPulse: Float = 0f,       // 0f..1f brief celebration flash
    val stars: List<FallingStar> = emptyList(),
    val particles: List<SparkParticle> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val shootingStars: List<ShootingStar> = emptyList(),
    val elapsedTime: Float = 0f,
    val lastLostLifeTick: Long = 0L,
) {
    companion object {
        const val MAX_LIVES = 3
        const val BASKET_WIDTH_RATIO = 0.23f
        const val BASKET_Y_RATIO = 0.80f
    }
}
