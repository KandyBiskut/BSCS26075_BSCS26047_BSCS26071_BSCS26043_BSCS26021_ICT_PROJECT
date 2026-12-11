package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.IslamicOctagramHalalSeal
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    var fadingOut by remember { mutableStateOf(false) }

    val sealScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "sealScale"
    )
    val sealRotation by animateFloatAsState(
        targetValue = if (started) 0f else -24f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "sealRotation"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = when {
            fadingOut -> 0f
            started -> 1f
            else -> 0f
        },
        animationSpec = tween(durationMillis = if (fadingOut) 280 else 650),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1420L)
        fadingOut = true
        delay(280L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        EmeraldPrimary.copy(alpha = 0.16f),
                        ObsidianBackground,
                        Color(0xFF040B08)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IslamicOctagramHalalSeal(
                modifier = Modifier
                    .size(168.dp)
                    .scale(sealScale),
                outerRotationDegrees = sealRotation,
                glowAlpha = 0.42f,
                arabicTextSize = 34.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = EmeraldBright.copy(alpha = 0.85f)
            )
        }
    }
}
