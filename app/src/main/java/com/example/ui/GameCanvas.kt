package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.AmbientStar
import com.example.game.FallingStar
import com.example.game.FloatingPopup
import com.example.game.GameUiState
import com.example.game.ShootingStar
import com.example.game.SparkParticle
import com.example.ui.theme.CosmicAbyss
import com.example.ui.theme.CosmicMidnight
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LifeCoral
import com.example.ui.theme.NebulaBlue
import com.example.ui.theme.NebulaCyan
import com.example.ui.theme.NebulaMagenta
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StarCatcherWorldCanvas(
    state: GameUiState,
    ambientStars: List<AmbientStar>,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val starPath = remember { buildFivePointStarPath() }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cosmic_backdrop)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Atmospheric generated purple & blue cosmic backdrop
        AsyncImage(
            model = R.drawable.img_cosmic_backdrop,
            contentDescription = stringResource(R.string.cd_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Interactive 2D game world rendered at 60-120fps on Compose Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = min(w, h)

            // Deep cosmic tint veil so golden stars & basket pop sharply
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CosmicMidnight.copy(alpha = 0.72f),
                        CosmicAbyss.copy(alpha = 0.48f),
                        CosmicViolet.copy(alpha = 0.50f),
                        CosmicMidnight.copy(alpha = 0.78f),
                    ),
                ),
                size = size,
            )

            // Subtle micro screen shake when a star is missed
            val shakeOffset = if (state.screenShake > 0.01f) {
                val mag = state.screenShake * minDim * 0.018f
                Offset(
                    x = sin(state.elapsedTime * 72f) * mag,
                    y = cos(state.elapsedTime * 59f) * mag * 0.55f,
                )
            } else {
                Offset.Zero
            }

            translate(left = shakeOffset.x, top = shakeOffset.y) {
                // 1. Twinkling parallax background starfield
                drawAmbientStars(ambientStars, state.elapsedTime, w, h)

                // 2. Occasional shooting stars across upper night sky
                drawShootingStars(state.shootingStars, w, h)

                // 3. Soft horizon glow band beneath the basket track
                val basketCenterY = h * GameUiState.BASKET_Y_RATIO
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NebulaBlue.copy(alpha = 0.14f),
                            NebulaMagenta.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        startY = basketCenterY - h * 0.07f,
                        endY = basketCenterY + h * 0.12f,
                    ),
                    topLeft = Offset(0f, basketCenterY - h * 0.07f),
                    size = Size(w, h * 0.19f),
                )

                // Subtle dashed track arc/line so basket lane reads clearly
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NebulaCyan.copy(alpha = 0.28f),
                            NebulaMagenta.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(w * 0.06f, basketCenterY + minDim * 0.065f),
                    end = Offset(w * 0.94f, basketCenterY + minDim * 0.065f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )

                // 4. Falling stars with comet trails and radial glows
                for (star in state.stars) {
                    drawFallingStar(star, starPath, state.elapsedTime, w, h, minDim)
                }

                // 5. Celestial woven basket at bottom
                drawCelestialBasket(
                    centerX = state.basketX * w,
                    centerY = basketCenterY,
                    width = w * GameUiState.BASKET_WIDTH_RATIO,
                    height = minDim * 0.115f,
                    velocity = state.basketVelocity,
                    bounce = state.basketBounce,
                    elapsedTime = state.elapsedTime,
                )

                // 6. Spark burst particles
                drawParticles(state.particles, w, h, minDim)

                // 7. Floating "+1" popups
                drawPopups(state.popups, textMeasurer, w, h)
            }

            // 8. Miss vignette coral flash
            if (state.missFlash > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            LifeCoral.copy(alpha = state.missFlash * 0.16f),
                            LifeCoral.copy(alpha = state.missFlash * 0.42f),
                        ),
                        startY = h * 0.55f,
                        endY = h,
                    ),
                    size = size,
                )
            }

            // 9. New best celebratory golden shimmer flash
            if (state.newBestPulse > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            StarGold.copy(alpha = state.newBestPulse * 0.28f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = h * 0.4f,
                    ),
                    size = size,
                )
            }
        }
    }
}

private fun DrawScope.drawAmbientStars(
    ambientStars: List<AmbientStar>,
    elapsed: Float,
    w: Float,
    h: Float,
) {
    for (s in ambientStars) {
        val yWrapped = ((s.y + elapsed * s.driftSpeed) % 1f) * h
        val twinkle = 0.55f + 0.45f * sin(elapsed * s.twinkleSpeed + s.twinkleOffset)
        val alpha = (s.baseAlpha * twinkle).coerceIn(0.08f, 0.95f)
        val radius = s.sizeDp.dp.toPx()
        val cx = s.x * w
        if (radius > 2.1.dp.toPx()) {
            drawCircle(
                color = s.tintColor.copy(alpha = alpha * 0.28f),
                radius = radius * 2.4f,
                center = Offset(cx, yWrapped),
            )
        }
        drawCircle(
            color = s.tintColor.copy(alpha = alpha),
            radius = radius,
            center = Offset(cx, yWrapped),
        )
    }
}

private fun DrawScope.drawShootingStars(
    list: List<ShootingStar>,
    w: Float,
    h: Float,
) {
    for (s in list) {
        val t = (s.life / s.maxLife).coerceIn(0f, 1f)
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
        val head = Offset(s.x * w, s.y * h)
        val tailDirX = if (s.vx >= 0f) -1f else 1f
        val tail = Offset(
            x = head.x + tailDirX * s.length * w,
            y = head.y - s.length * 0.35f * h,
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = alpha), NebulaCyan.copy(alpha = alpha * 0.4f), Color.Transparent),
                start = head,
                end = tail,
            ),
            start = head,
            end = tail,
            strokeWidth = 3.2f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 3.5f,
            center = head,
        )
    }
}

private fun DrawScope.drawFallingStar(
    star: FallingStar,
    unitStarPath: Path,
    elapsed: Float,
    w: Float,
    h: Float,
    minDim: Float,
) {
    val cx = star.x * w
    val cy = star.y * h
    val baseRadius = star.radiusRatio * minDim
    val pulse = 1f + 0.09f * sin(elapsed * 5.6f + star.pulsePhase)
    val radius = baseRadius * pulse

    // Soft vertical comet trail
    val trailLength = baseRadius * 3.4f
    drawLine(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                star.style.glowColor.copy(alpha = 0.18f),
                star.style.glowColor.copy(alpha = 0.45f),
            ),
            startY = cy - trailLength,
            endY = cy,
        ),
        start = Offset(cx, cy - trailLength),
        end = Offset(cx, cy),
        strokeWidth = baseRadius * 0.52f,
        cap = StrokeCap.Round,
    )

    // Outer ambient glow halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                star.style.glowColor.copy(alpha = 0.55f),
                star.style.rimColor.copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = radius * 2.15f,
        ),
        radius = radius * 2.15f,
        center = Offset(cx, cy),
    )

    // Spinning star body
    translate(left = cx, top = cy) {
        rotate(degrees = star.rotationDeg, pivot = Offset.Zero) {
            scale(scale = radius, pivot = Offset.Zero) {
                // Soft rim stroke
                drawPath(
                    path = unitStarPath,
                    color = star.style.rimColor,
                    style = Stroke(width = 0.18f),
                )
                // Main glowing fill
                drawPath(
                    path = unitStarPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            star.style.coreColor,
                            star.style.glowColor,
                            star.style.rimColor,
                        ),
                        center = Offset(-0.15f, -0.15f),
                        radius = 1.1f,
                    ),
                )
            }
        }
    }

    // Crisp bright center twinkle
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.24f,
        center = Offset(cx - radius * 0.10f, cy - radius * 0.12f),
    )
}

private fun DrawScope.drawCelestialBasket(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    velocity: Float,
    bounce: Float,
    elapsedTime: Float,
) {
    val tiltDeg = (velocity * 12f).coerceIn(-13f, 13f)
    val squashX = 1f + bounce * 0.14f
    val squashY = 1f - bounce * 0.12f
    val halfW = width * 0.5f
    val rimY = -height * 0.36f
    val bottomY = height * 0.54f

    // Radial thruster/aura glow beneath the basket
    val glowPulse = 0.34f + bounce * 0.35f + 0.06f * sin(elapsedTime * 3.8f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NebulaCyan.copy(alpha = glowPulse),
                NebulaMagenta.copy(alpha = glowPulse * 0.55f),
                Color.Transparent,
            ),
            center = Offset(centerX, centerY + height * 0.15f),
            radius = width * 0.78f,
        ),
        radius = width * 0.78f,
        center = Offset(centerX, centerY + height * 0.15f),
    )

    translate(left = centerX, top = centerY) {
        rotate(degrees = tiltDeg, pivot = Offset.Zero) {
            scale(scaleX = squashX, scaleY = squashY, pivot = Offset.Zero) {
                // Soft glowing inner catch pocket above the rim
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            StarGoldLight.copy(alpha = 0.28f + bounce * 0.45f),
                            NebulaCyan.copy(alpha = 0.18f + bounce * 0.28f),
                            Color.Transparent,
                        ),
                        center = Offset(0f, rimY),
                        radius = halfW * 0.95f,
                    ),
                    topLeft = Offset(-halfW * 0.92f, rimY - height * 0.28f),
                    size = Size(width * 0.92f, height * 0.56f),
                )

                // Basket bowl body path (curved celestial cradle)
                val bowlPath = Path().apply {
                    moveTo(-halfW * 0.96f, rimY)
                    cubicTo(
                        -halfW * 0.88f, bottomY * 0.92f,
                        -halfW * 0.46f, bottomY,
                        0f, bottomY,
                    )
                    cubicTo(
                        halfW * 0.46f, bottomY,
                        halfW * 0.88f, bottomY * 0.92f,
                        halfW * 0.96f, rimY,
                    )
                    close()
                }

                // Rich violet -> indigo -> royal blue body gradient
                drawPath(
                    path = bowlPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4A34A8),
                            Color(0xFF282068),
                            Color(0xFF17275E),
                        ),
                        startY = rimY,
                        endY = bottomY,
                    ),
                )

                // Subtle woven horizontal bands inside basket
                for (i in 1..2) {
                    val frac = i / 3f
                    val bandY = rimY + (bottomY - rimY) * frac
                    val bandHalfW = halfW * (0.94f - frac * 0.28f)
                    val curvePath = Path().apply {
                        moveTo(-bandHalfW, bandY)
                        quadraticTo(0f, bandY + height * 0.16f, bandHalfW, bandY)
                    }
                    drawPath(
                        path = curvePath,
                        color = NebulaCyan.copy(alpha = 0.26f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round),
                    )
                }

                // Subtle vertical woven ribs
                val ribOffsets = listOf(-0.55f, -0.22f, 0.22f, 0.55f)
                for (rf in ribOffsets) {
                    val topX = halfW * rf * 1.15f
                    val botX = halfW * rf * 0.58f
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(topX, rimY + 4f),
                        end = Offset(botX, bottomY - 5f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }

                // Crisp basket outer border glow
                drawPath(
                    path = bowlPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            NebulaMagenta.copy(alpha = 0.85f),
                            NebulaCyan.copy(alpha = 0.95f),
                            NebulaBlue.copy(alpha = 0.90f),
                        ),
                        startX = -halfW,
                        endX = halfW,
                    ),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round),
                )

                // Glowing upper crescent rim lip
                val rimRect = Rect(
                    left = -halfW * 1.02f,
                    top = rimY - height * 0.15f,
                    right = halfW * 1.02f,
                    bottom = rimY + height * 0.15f,
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            NebulaMagenta,
                            Color(0xFF83B8FF),
                            NebulaCyan,
                            StarGoldLight,
                        ),
                        startX = rimRect.left,
                        endX = rimRect.right,
                    ),
                    topLeft = rimRect.topLeft,
                    size = rimRect.size,
                    cornerRadius = CornerRadius(height * 0.18f, height * 0.18f),
                )

                // Dark glossy inner lip ellipse so basket looks 3D and hollow
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0E0B29),
                            Color(0xFF282068).copy(alpha = 0.9f),
                        ),
                        startY = rimY - height * 0.08f,
                        endY = rimY + height * 0.09f,
                    ),
                    topLeft = Offset(-halfW * 0.84f, rimY - height * 0.075f),
                    size = Size(width * 0.84f, height * 0.15f),
                )

                // Tiny sparkling gold emblem centered on the front of the basket
                drawCircle(
                    color = StarGoldLight.copy(alpha = 0.85f + bounce * 0.15f),
                    radius = height * 0.07f,
                    center = Offset(0f, rimY + (bottomY - rimY) * 0.56f),
                )
                drawCircle(
                    color = StarGold.copy(alpha = 0.35f),
                    radius = height * 0.15f,
                    center = Offset(0f, rimY + (bottomY - rimY) * 0.56f),
                )
            }
        }
    }
}

private fun DrawScope.drawParticles(
    particles: List<SparkParticle>,
    w: Float,
    h: Float,
    minDim: Float,
) {
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val radius = p.sizeRatio * minDim * (0.4f + alpha * 0.85f)
        val center = Offset(p.x * w, p.y * h)
        drawCircle(
            color = p.color.copy(alpha = alpha * 0.32f),
            radius = radius * 2.1f,
            center = center,
        )
        drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = radius,
            center = center,
        )
    }
}

private fun DrawScope.drawPopups(
    popups: List<FloatingPopup>,
    textMeasurer: TextMeasurer,
    w: Float,
    h: Float,
) {
    for (pop in popups) {
        val t = (pop.life / pop.maxLife).coerceIn(0f, 1f)
        val alpha = (t * 1.4f).coerceIn(0f, 1f)
        val style = TextStyle(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = pop.color.copy(alpha = alpha),
        )
        val measured = textMeasurer.measure(pop.text, style = style)
        val drawX = (pop.x * w - measured.size.width * 0.5f)
        val drawY = (pop.y * h - measured.size.height * 0.5f)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(drawX, drawY),
        )
    }
}

private fun buildFivePointStarPath(): Path {
    val path = Path()
    val outerRadius = 1.0f
    val innerRadius = 0.44f
    val totalPoints = 10
    val startAngle = -PI / 2.0
    for (i in 0 until totalPoints) {
        val angle = startAngle + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = (cos(angle) * r).toFloat()
        val y = (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
