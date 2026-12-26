package com.future.life.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import com.future.life.ui.theme.LocalFutureReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure geometric precision-instrument boot sequence for RIVET (no mascot).
 * Hex emblem assembly, counter-rotating reticle rings, cyan laser sweep, wordmark lock-in.
 */
@Composable
fun RivetBootOverlay(
    @Suppress("UNUSED_PARAMETER") aliyaFace: AliyaFace = AliyaFace.ORIGINAL,
    @Suppress("UNUSED_PARAMETER") aliyaMood: AliyaEmotion = AliyaEmotion.NEUTRAL,
    accent: Color = Color(0xFF12D9E8),
    onFinished: () -> Unit
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val ringProgress = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val coreScale = remember { Animatable(0.3f) }
    val scanY = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textTracking = remember { Animatable(18f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            ringProgress.snapTo(1f)
            coreScale.snapTo(1f)
            textAlpha.snapTo(1f)
            textTracking.snapTo(10f)
            delay(220L)
            overlayAlpha.animateTo(0f, tween(160))
            onFinished()
            return@LaunchedEffect
        }

        launch {
            ringProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            spin.animateTo(180f, tween(1100, easing = LinearEasing))
        }
        launch {
            coreScale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180L)
            scanY.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
        }
        delay(540L)
        launch {
            textAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            textTracking.animateTo(10f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(680L)
        overlayAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF070A0F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = ringProgress.value
            val cx = center.x
            val cy = center.y - 28.dp.toPx()

            // Subtle architectural grid
            val step = 48.dp.toPx()
            val gridColor = accent.copy(alpha = 0.045f * p)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }

            // Counter-rotating reticle arcs
            val outerR = 96.dp.toPx()
            val innerR = 72.dp.toPx()
            rotate(degrees = spin.value, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accent.copy(alpha = 0.55f * p),
                    startAngle = 0f,
                    sweepAngle = 110f * p,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2, outerR * 2),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Square)
                )
                drawArc(
                    color = accent.copy(alpha = 0.55f * p),
                    startAngle = 180f,
                    sweepAngle = 110f * p,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2, outerR * 2),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Square)
                )
            }
            rotate(degrees = -spin.value * 1.4f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = Color(0xFFB5DF69).copy(alpha = 0.45f * p),
                    startAngle = 90f,
                    sweepAngle = 80f * p,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2, innerR * 2),
                    style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Square)
                )
                drawArc(
                    color = Color(0xFFB5DF69).copy(alpha = 0.45f * p),
                    startAngle = 270f,
                    sweepAngle = 80f * p,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2, innerR * 2),
                    style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Square)
                )
            }

            // Geometric RIVET hex core emblem
            val hexR = 46.dp.toPx() * coreScale.value
            val hex = Path().apply {
                for (i in 0..5) {
                    val ang = Math.toRadians((-90 + i * 60).toDouble())
                    val px = cx + (cos(ang) * hexR).toFloat()
                    val py = cy + (sin(ang) * hexR).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(hex, Color(0xFF101722))
            drawPath(hex, accent.copy(alpha = p), style = Stroke(3.dp.toPx(), join = StrokeJoin.Miter))

            // Inner glowing precision core diamond
            val d = 16.dp.toPx() * coreScale.value
            val diamond = Path().apply {
                moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
            }
            drawPath(diamond, accent.copy(alpha = 0.9f * p))

            // Laser scan sweep
            val sy = scanY.value
            if (sy > 0f && sy < 1f) {
                val scanPos = size.height * sy
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.28f), Color.Transparent),
                        startY = scanPos - 26.dp.toPx(),
                        endY = scanPos + 26.dp.toPx()
                    ),
                    topLeft = Offset(0f, scanPos - 26.dp.toPx()),
                    size = Size(size.width, 52.dp.toPx())
                )
                drawLine(accent.copy(alpha = 0.95f), Offset(0f, scanPos), Offset(size.width, scanPos), 1.5.dp.toPx())
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = textAlpha.value
                translationY = 104.dp.toPx()
            }
        ) {
            Text(
                "RIVET",
                style = MaterialTheme.typography.headlineLarge.copy(
                    letterSpacing = textTracking.value.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color(0xFFEDF3F5)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "PLAN. FOCUS. EXECUTE.",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.2.sp),
                color = accent
            )
        }
    }
}
