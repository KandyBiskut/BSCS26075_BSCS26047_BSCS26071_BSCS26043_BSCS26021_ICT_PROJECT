package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSealSoft
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary

@Composable
fun IslamicOctagramHalalSeal(
    modifier: Modifier = Modifier,
    outerRotationDegrees: Float = 0f,
    glowAlpha: Float = 0.35f,
    arabicTextSize: TextUnit = 34.sp,
    showArabicLabel: Boolean = true
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minSide = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)

            // Subtle radial emerald glow behind the octagram
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldPrimary.copy(alpha = glowAlpha),
                        EmeraldPrimary.copy(alpha = glowAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minSide * 0.54f
                ),
                radius = minSide * 0.54f,
                center = center
            )

            val squareSide = minSide * 0.56f
            val topLeft = Offset(center.x - squareSide / 2f, center.y - squareSide / 2f)
            val squareSize = Size(squareSide, squareSide)

            // First square (0 deg + animated rotation)
            rotate(degrees = outerRotationDegrees, pivot = center) {
                drawRect(
                    color = ObsidianSurface.copy(alpha = 0.92f),
                    topLeft = topLeft,
                    size = squareSize
                )
                drawRect(
                    color = EmeraldPrimary,
                    topLeft = topLeft,
                    size = squareSize,
                    style = Stroke(width = minSide * 0.032f)
                )
            }

            // Second square (45 deg offset -> Rub el Hizb Islamic octagram)
            rotate(degrees = outerRotationDegrees + 45f, pivot = center) {
                drawRect(
                    color = ObsidianSurface.copy(alpha = 0.92f),
                    topLeft = topLeft,
                    size = squareSize
                )
                drawRect(
                    color = EmeraldBright,
                    topLeft = topLeft,
                    size = squareSize,
                    style = Stroke(width = minSide * 0.032f)
                )
            }

            // Inner sacred seal ring with gold accent trim
            val innerRingRadius = minSide * 0.23f
            drawCircle(
                color = ObsidianSurface,
                radius = innerRingRadius,
                center = center
            )
            drawCircle(
                color = GoldSealSoft,
                radius = innerRingRadius,
                center = center,
                style = Stroke(width = 2.2.dp.toPx())
            )
            drawCircle(
                color = EmeraldPrimary.copy(alpha = 0.45f),
                radius = innerRingRadius * 0.84f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        if (showArabicLabel) {
            Text(
                text = stringResource(R.string.arabic_halal),
                color = TextPrimary,
                fontSize = arabicTextSize,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
