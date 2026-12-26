package com.future.life.ui.aliya

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.future.life.domain.AliyaEmotion
import com.future.life.ui.theme.FutureMotion
import kotlinx.coroutines.launch

/**
 * Aliya — RIVET's signature robotic companion.
 * Compact graphite & brushed-metal casing, dark visor display, cyan LED eyes,
 * mechanical antenna, and 24 distinguishable facial expressions.
 * Mood is communicated strictly through her face — never written labels.
 */
@Composable
fun AliyaAvatar(
    emotion: AliyaEmotion,
    accent: Color = Color(0xFF12D9E8),
    casing: Color = Color(0xFF19222C),
    visor: Color = Color(0xFF090C10),
    border: Color = Color(0xFF303B47),
    alertColor: Color = Color(0xFFE56C72),
    size: Dp = 64.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            scope.launch {
                pop.snapTo(0.86f)
                pop.animateTo(1.1f, FutureMotion.snappy())
                pop.animateTo(1f, FutureMotion.expressive())
            }
            onClick()
        }
    } else Modifier

    Canvas(
        modifier = modifier
            .size(size)
            .then(clickMod)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val antennaTilt = when (emotion) {
            AliyaEmotion.CURIOUS, AliyaEmotion.CONFUSED -> w * 0.14f
            AliyaEmotion.ANNOYED, AliyaEmotion.IRRITATED, AliyaEmotion.POUTING -> -w * 0.10f
            AliyaEmotion.SLEEPY, AliyaEmotion.DISAPPOINTED, AliyaEmotion.WORRIED -> -w * 0.14f
            AliyaEmotion.EXCITED, AliyaEmotion.PROUD, AliyaEmotion.DETERMINED -> w * 0.06f
            else -> 0f
        }
        val tipColor = when (emotion) {
            AliyaEmotion.FLUSTERED, AliyaEmotion.EMBARRASSED, AliyaEmotion.IRRITATED -> alertColor
            AliyaEmotion.PLAYFULLY_AFFECTIONATE, AliyaEmotion.GENTLE -> Color(0xFFB5DF69)
            else -> accent
        }

        // Dual industrial antenna mast
        val antBase = Offset(w * 0.64f, h * 0.22f)
        val antTip = Offset(w * 0.64f + antennaTilt, h * 0.06f)
        drawLine(border, antBase, antTip, strokeWidth = w * 0.045f, cap = StrokeCap.Square)
        drawCircle(tipColor, radius = w * 0.055f, center = antTip)
        drawLine(border, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.36f, h * 0.14f), strokeWidth = w * 0.035f, cap = StrokeCap.Square)

        // Heavy side actuator pods (industrial robot ears)
        drawRoundRect(
            color = border,
            topLeft = Offset(w * 0.03f, h * 0.34f),
            size = Size(w * 0.10f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.02f)
        )
        drawRoundRect(
            color = border,
            topLeft = Offset(w * 0.87f, h * 0.34f),
            size = Size(w * 0.10f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.02f)
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.75f),
            topLeft = Offset(w * 0.89f, h * 0.42f),
            size = Size(w * 0.06f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.01f)
        )

        // Brushed-metal robotic head chassis (crisp angular industrial corners)
        drawRoundRect(
            color = casing,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.08f)
        )
        drawRoundRect(
            color = border,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(width = w * 0.04f)
        )

        // Subtle chassis corner rivets
        val rivetR = w * 0.018f
        drawCircle(border, rivetR, Offset(w * 0.18f, h * 0.28f))
        drawCircle(border, rivetR, Offset(w * 0.82f, h * 0.28f))
        drawCircle(border, rivetR, Offset(w * 0.18f, h * 0.82f))
        drawCircle(border, rivetR, Offset(w * 0.82f, h * 0.82f))

        // Recessed dark optic visor display
        drawRoundRect(
            color = visor,
            topLeft = Offset(w * 0.19f, h * 0.33f),
            size = Size(w * 0.62f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.05f)
        )

        // Expressive LED eyes + mouth
        val eyeColor = when (emotion) {
            AliyaEmotion.FLUSTERED, AliyaEmotion.EMBARRASSED -> alertColor
            AliyaEmotion.PLAYFULLY_AFFECTIONATE -> Color(0xFFB5DF69)
            AliyaEmotion.SLEEPY, AliyaEmotion.BORED -> accent.copy(alpha = 0.5f)
            else -> accent
        }
        drawAliyaFace(emotion, w, h, eyeColor, alertColor)
    }
}

private fun DrawScope.drawAliyaFace(
    emotion: AliyaEmotion,
    w: Float,
    h: Float,
    eye: Color,
    blush: Color
) {
    val ly = h * 0.52f
    val lx = w * 0.37f
    val rx = w * 0.63f
    val sw = w * 0.05f
    val r = w * 0.055f

    // Subtle blush bars for flustered / embarrassed / playfully affectionate
    if (emotion == AliyaEmotion.FLUSTERED || emotion == AliyaEmotion.EMBARRASSED || emotion == AliyaEmotion.PLAYFULLY_AFFECTIONATE) {
        drawLine(blush.copy(alpha = 0.7f), Offset(w * 0.24f, h * 0.62f), Offset(w * 0.31f, h * 0.62f), sw * 0.7f, StrokeCap.Round)
        drawLine(blush.copy(alpha = 0.7f), Offset(w * 0.69f, h * 0.62f), Offset(w * 0.76f, h * 0.62f), sw * 0.7f, StrokeCap.Round)
    }

    when (emotion) {
        AliyaEmotion.NEUTRAL, AliyaEmotion.FOCUSED -> {
            val hScale = if (emotion == AliyaEmotion.FOCUSED) 0.7f else 1f
            drawRoundRect(eye, Offset(lx - r, ly - r * hScale), Size(r * 2, r * 2 * hScale), CornerRadius(r * 0.5f))
            drawRoundRect(eye, Offset(rx - r, ly - r * hScale), Size(r * 2, r * 2 * hScale), CornerRadius(r * 0.5f))
        }
        AliyaEmotion.HAPPY, AliyaEmotion.QUIETLY_SATISFIED, AliyaEmotion.RELIEVED -> {
            drawArc(eye, 180f, 180f, false, Offset(lx - r, ly - r * 0.6f), Size(r * 2, r * 1.8f), style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(eye, 180f, 180f, false, Offset(rx - r, ly - r * 0.6f), Size(r * 2, r * 1.8f), style = Stroke(sw, cap = StrokeCap.Round))
        }
        AliyaEmotion.PROUD, AliyaEmotion.SMUG, AliyaEmotion.MISCHIEVOUS -> {
            drawLine(eye, Offset(lx - r, ly - r * 0.2f), Offset(lx + r, ly + r * 0.3f), sw, StrokeCap.Square)
            drawLine(eye, Offset(rx - r, ly + r * 0.1f), Offset(rx + r, ly - r * 0.3f), sw, StrokeCap.Square)
        }
        AliyaEmotion.ANNOYED, AliyaEmotion.IRRITATED, AliyaEmotion.DETERMINED -> {
            drawLine(eye, Offset(lx - r, ly - r * 0.5f), Offset(lx + r, ly + r * 0.3f), sw, StrokeCap.Square)
            drawLine(eye, Offset(rx - r, ly + r * 0.3f), Offset(rx + r, ly - r * 0.5f), sw, StrokeCap.Square)
        }
        AliyaEmotion.FLUSTERED, AliyaEmotion.EMBARRASSED -> {
            drawLine(eye, Offset(lx - r, ly - r * 0.4f), Offset(lx + r, ly + r * 0.4f), sw, StrokeCap.Round)
            drawLine(eye, Offset(lx + r, ly - r * 0.4f), Offset(lx - r, ly + r * 0.4f), sw, StrokeCap.Round)
            drawLine(eye, Offset(rx - r, ly - r * 0.4f), Offset(rx + r, ly + r * 0.4f), sw, StrokeCap.Round)
            drawLine(eye, Offset(rx + r, ly - r * 0.4f), Offset(rx - r, ly + r * 0.4f), sw, StrokeCap.Round)
        }
        AliyaEmotion.SUSPICIOUS -> {
            drawLine(eye, Offset(lx - r, ly), Offset(lx + r, ly), sw, StrokeCap.Square)
            drawCircle(eye, r * 0.85f, Offset(rx, ly))
        }
        AliyaEmotion.DISAPPOINTED, AliyaEmotion.WORRIED -> {
            drawLine(eye, Offset(lx - r, ly + r * 0.3f), Offset(lx + r, ly - r * 0.3f), sw, StrokeCap.Round)
            drawLine(eye, Offset(rx - r, ly - r * 0.3f), Offset(rx + r, ly + r * 0.3f), sw, StrokeCap.Round)
        }
        AliyaEmotion.POUTING -> {
            drawCircle(eye, r * 0.9f, Offset(lx + r * 0.25f, ly))
            drawCircle(eye, r * 0.9f, Offset(rx + r * 0.25f, ly))
        }
        AliyaEmotion.SLEEPY, AliyaEmotion.BORED -> {
            drawLine(eye, Offset(lx - r, ly + r * 0.2f), Offset(lx + r, ly + r * 0.2f), sw, StrokeCap.Round)
            drawLine(eye, Offset(rx - r, ly + r * 0.2f), Offset(rx + r, ly + r * 0.2f), sw, StrokeCap.Round)
        }
        AliyaEmotion.CURIOUS, AliyaEmotion.CONFUSED -> {
            drawCircle(eye, r * 1.1f, Offset(lx, ly - r * 0.1f))
            drawCircle(eye, r * 0.7f, Offset(rx, ly + r * 0.1f))
        }
        AliyaEmotion.EXCITED -> {
            val pathL = Path().apply {
                moveTo(lx, ly - r * 1.1f); lineTo(lx + r * 0.9f, ly); lineTo(lx, ly + r * 1.1f); lineTo(lx - r * 0.9f, ly); close()
            }
            val pathR = Path().apply {
                moveTo(rx, ly - r * 1.1f); lineTo(rx + r * 0.9f, ly); lineTo(rx, ly + r * 1.1f); lineTo(rx - r * 0.9f, ly); close()
            }
            drawPath(pathL, eye)
            drawPath(pathR, eye)
        }
        AliyaEmotion.GENTLE, AliyaEmotion.PLAYFULLY_AFFECTIONATE -> {
            drawArc(eye, 180f, 180f, false, Offset(lx - r, ly - r * 0.5f), Size(r * 2, r * 1.5f), style = Stroke(sw, cap = StrokeCap.Round))
            drawCircle(eye, r * 0.85f, Offset(rx, ly))
        }
    }

    // Minimal geometric mouth
    val my = h * 0.68f
    when (emotion) {
        AliyaEmotion.HAPPY, AliyaEmotion.EXCITED, AliyaEmotion.PLAYFULLY_AFFECTIONATE ->
            drawArc(eye, 0f, 180f, false, Offset(w * 0.43f, my - h * 0.04f), Size(w * 0.14f, h * 0.08f), style = Stroke(sw * 0.75f, cap = StrokeCap.Round))
        AliyaEmotion.SMUG, AliyaEmotion.MISCHIEVOUS, AliyaEmotion.PROUD ->
            drawLine(eye, Offset(w * 0.43f, my + h * 0.01f), Offset(w * 0.57f, my - h * 0.02f), sw * 0.75f, StrokeCap.Square)
        AliyaEmotion.POUTING, AliyaEmotion.DISAPPOINTED, AliyaEmotion.WORRIED ->
            drawArc(eye, 180f, 180f, false, Offset(w * 0.44f, my), Size(w * 0.12f, h * 0.06f), style = Stroke(sw * 0.75f, cap = StrokeCap.Round))
        else ->
            drawLine(eye.copy(alpha = 0.75f), Offset(w * 0.44f, my), Offset(w * 0.56f, my), sw * 0.7f, StrokeCap.Square)
    }
}
