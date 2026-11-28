package com.digitaldiscipline.coach.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.digitaldiscipline.coach.presentation.theme.CoachTheme

/**
 * Serene, nature-inspired animated mountain & breathing-sun backdrop crafted
 * specifically for the full-screen calm intervention experience.
 *
 * A slow 6-second warm sunlight halo gently expands and settles like a deep breath
 * over layered alpine ridges — calming, uplifting, and lightweight without bitmaps.
 */
@Composable
fun NatureInterventionBackdrop(
    modifier: Modifier = Modifier,
) {
    val extendedColors = CoachTheme.extendedColors
    val transition = rememberInfiniteTransition(label = "intervention_breath_sun")
    val breathScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sun_halo_scale",
    )

    val sunColor = extendedColors.sunlightAccent
    val farRidgeColor = extendedColors.mountainFar
    val midRidgeColor = extendedColors.mountainMid
    val nearRidgeColor = extendedColors.mountainNear
    val gradientStart = extendedColors.heroGradientStart
    val gradientMiddle = extendedColors.heroGradientMiddle
    val gradientEnd = extendedColors.heroGradientEnd

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Full-bleed sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(gradientStart, gradientMiddle, gradientEnd),
            ),
        )

        // Breathing warm sunlight halo above the alpine horizon
        val sunCenter = Offset(x = w * 0.78f, y = h * 0.20f)
        val baseRadius = minOf(w, h)

        drawCircle(
            color = sunColor.copy(alpha = 0.10f),
            radius = baseRadius * 0.34f * breathScale,
            center = sunCenter,
        )
        drawCircle(
            color = sunColor.copy(alpha = 0.18f),
            radius = baseRadius * 0.22f * breathScale,
            center = sunCenter,
        )
        drawCircle(
            color = sunColor.copy(alpha = 0.36f),
            radius = baseRadius * 0.12f * breathScale,
            center = sunCenter,
        )
        drawCircle(
            color = sunColor.copy(alpha = 0.88f),
            radius = baseRadius * 0.055f,
            center = sunCenter,
        )

        // Distant mountain silhouette
        val farPath = Path().apply {
            moveTo(0f, h * 0.70f)
            lineTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.64f)
            lineTo(w * 0.72f, h * 0.46f)
            lineTo(w, h * 0.60f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = farPath, color = farRidgeColor)

        // Mid-ground calm alpine ridge
        val midPath = Path().apply {
            moveTo(0f, h * 0.80f)
            lineTo(w * 0.28f, h * 0.62f)
            lineTo(w * 0.54f, h * 0.75f)
            lineTo(w * 0.82f, h * 0.58f)
            lineTo(w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = midPath, color = midRidgeColor)

        // Foreground forest valley slope
        val nearPath = Path().apply {
            moveTo(0f, h * 0.89f)
            lineTo(w * 0.22f, h * 0.79f)
            lineTo(w * 0.52f, h * 0.88f)
            lineTo(w * 0.78f, h * 0.76f)
            lineTo(w, h * 0.86f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = nearPath, color = nearRidgeColor)

        // Soft top vignette ensuring crisp text contrast in both Light and Dark themes
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.22f),
                ),
            ),
        )
    }
}
