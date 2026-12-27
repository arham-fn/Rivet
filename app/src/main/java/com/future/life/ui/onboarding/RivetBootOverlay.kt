package com.future.life.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated cold-start boot screen featuring the RIVET mascot app icon.
 * Pops in with slight overshoot, blinks its cyan eyes, reveals wordmark, and fades into Home.
 */
@Composable
fun RivetBootOverlay(
    @Suppress("UNUSED_PARAMETER") aliyaFace: AliyaFace = AliyaFace.ORIGINAL,
    @Suppress("UNUSED_PARAMETER") aliyaMood: AliyaEmotion = AliyaEmotion.NEUTRAL,
    accent: Color = Color(0xFF00F0FF),
    onFinished: () -> Unit
) {
    val iconScale = remember { Animatable(0.68f) }
    val iconAlpha = remember { Animatable(0f) }
    val eyeScaleY = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0.15f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(16f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. Pop icon in
        launch { iconAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        launch { iconScale.animateTo(1.06f, tween(340, easing = FastOutSlowInEasing)) }
        launch { glowAlpha.animateTo(0.45f, tween(380, easing = FastOutSlowInEasing)) }
        delay(340L)
        iconScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))

        // 2. First natural blink
        eyeScaleY.animateTo(0.10f, tween(95, easing = FastOutSlowInEasing))
        eyeScaleY.animateTo(1f, tween(115, easing = FastOutSlowInEasing))

        // 3. Wordmark reveal
        launch { textAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        launch { textOffsetY.animateTo(0f, tween(280, easing = FastOutSlowInEasing)) }
        delay(220L)

        // 4. Quick second blink before entering app
        eyeScaleY.animateTo(0.10f, tween(85, easing = FastOutSlowInEasing))
        eyeScaleY.animateTo(1f, tween(110, easing = FastOutSlowInEasing))
        delay(360L)

        // 5. Smooth fade into Home
        overlayAlpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF05070B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        alpha = iconAlpha.value
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                    }
            ) {
                val s = size.minDimension / 108f
                withTransform({
                    scale(s, s, Offset.Zero)
                }) {
                    // Subtle outer hex glow ring
                    val bgHex = Path().apply {
                        moveTo(54f, 10f); lineTo(92f, 32f); lineTo(92f, 76f)
                        lineTo(54f, 98f); lineTo(16f, 76f); lineTo(16f, 32f); close()
                    }
                    drawPath(
                        bgHex,
                        color = accent.copy(alpha = glowAlpha.value * 0.55f),
                        style = Stroke(width = 1.4f, join = StrokeJoin.Miter)
                    )

                    // Hex mascot shell (matches ic_launcher_foreground.xml)
                    val shell = Path().apply {
                        moveTo(54f, 23f); lineTo(80f, 38f); lineTo(80f, 70f)
                        lineTo(54f, 85f); lineTo(28f, 70f); lineTo(28f, 38f); close()
                    }
                    drawPath(shell, color = Color(0xFF0D121B))
                    drawPath(
                        shell,
                        color = Color(0xFFF8FBFD),
                        style = Stroke(width = 3.5f, join = StrokeJoin.Miter)
                    )

                    // Neon cyan corner notch
                    val notch = Path().apply {
                        moveTo(54f, 23f); lineTo(80f, 38f); lineTo(66f, 47f); lineTo(49f, 38f); close()
                    }
                    drawPath(notch, color = Color(0xFF00F0FF))

                    // Magenta accent pin
                    drawRect(
                        color = Color(0xFFFF2E88),
                        topLeft = Offset(34f, 63f),
                        size = Size(8f, 4f)
                    )

                    // Blinking cyan eyes
                    withTransform({
                        translate(left = 0f, top = 51f)
                        scale(scaleX = 1f, scaleY = eyeScaleY.value, pivot = Offset(54f, 0f))
                        translate(left = 0f, top = -51f)
                    }) {
                        drawCircle(color = Color(0xFF00F0FF).copy(alpha = 0.28f), radius = 6.2f, center = Offset(41f, 51f))
                        drawCircle(color = Color(0xFF00F0FF), radius = 3.4f, center = Offset(41f, 51f))
                        drawCircle(color = Color(0xFF00F0FF).copy(alpha = 0.28f), radius = 6.2f, center = Offset(67f, 51f))
                        drawCircle(color = Color(0xFF00F0FF), radius = 3.4f, center = Offset(67f, 51f))
                    }

                    // Tactile visor mouth
                    drawLine(
                        color = Color(0xFFF8FBFD),
                        start = Offset(46f, 66f),
                        end = Offset(62f, 62f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Square
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    "RIVET",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        letterSpacing = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color(0xFFEDF3F5)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "PLAN. FOCUS. EXECUTE.",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                    color = accent
                )
            }
        }
    }
}
