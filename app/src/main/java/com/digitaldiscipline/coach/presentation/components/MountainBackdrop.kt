package com.digitaldiscipline.coach.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.digitaldiscipline.coach.presentation.theme.CoachTheme

/**
 * Calm, vector-drawn layered mountain range and warm rising sun backdrop.
 *
 * Used across the Splash screen, Home hero card, and future full-screen
 * Intervention experiences without relying on heavy raster bitmaps.
 */
@Composable
fun MountainBackdrop(
    modifier: Modifier = Modifier,
    showSun: Boolean = true,
    sunColor: Color = CoachTheme.extendedColors.sunlightAccent,
    farRidgeColor: Color = CoachTheme.extendedColors.mountainFar,
    midRidgeColor: Color = CoachTheme.extendedColors.mountainMid,
    nearRidgeColor: Color = CoachTheme.extendedColors.mountainNear,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (showSun) {
            val sunCenter = Offset(x = w * 0.78f, y = h * 0.28f)
            drawCircle(
                color = sunColor.copy(alpha = 0.16f),
                radius = minOf(w, h) * 0.22f,
                center = sunCenter,
            )
            drawCircle(
                color = sunColor.copy(alpha = 0.34f),
                radius = minOf(w, h) * 0.13f,
                center = sunCenter,
            )
            drawCircle(
                color = sunColor.copy(alpha = 0.85f),
                radius = minOf(w, h) * 0.07f,
                center = sunCenter,
            )
        }

        // Distant sunlit ridge
        val farPath = Path().apply {
            moveTo(0f, h * 0.74f)
            lineTo(w * 0.22f, h * 0.46f)
            lineTo(w * 0.45f, h * 0.64f)
            lineTo(w * 0.72f, h * 0.38f)
            lineTo(w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = farPath, color = farRidgeColor)

        // Mid-ground mountain silhouette
        val midPath = Path().apply {
            moveTo(0f, h * 0.82f)
            lineTo(w * 0.30f, h * 0.56f)
            lineTo(w * 0.54f, h * 0.76f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w, h * 0.70f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = midPath, color = midRidgeColor)

        // Foreground calm slope
        val nearPath = Path().apply {
            moveTo(0f, h * 0.90f)
            lineTo(w * 0.18f, h * 0.76f)
            lineTo(w * 0.48f, h * 0.88f)
            lineTo(w * 0.76f, h * 0.72f)
            lineTo(w, h * 0.86f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = nearPath, color = nearRidgeColor)
    }
}
