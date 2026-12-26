package com.future.life.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * 4dp-based spacing rhythm. Compact mode scales internal padding & gaps down
 * without shrinking touch targets below 48dp.
 */
object FutureSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val gutter: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val bottomClearance: Dp = 112.dp

    @Composable
    fun cardPadding(): Dp = if (LocalFutureCompact.current) md else gutter

    @Composable
    fun sectionGap(): Dp = if (LocalFutureCompact.current) md else lg

    @Composable
    fun itemGap(): Dp = if (LocalFutureCompact.current) sm else md
}

/**
 * Unified Ink & Cardboard corner radii. Replaces ad-hoc 16..30dp pills.
 */
object FutureRadii {
    val cell: Dp = 2.dp
    val control: Dp = 4.dp
    val card: Dp = 8.dp
    val dock: Dp = 12.dp
}

/**
 * Single MotionSpec: 3 springs + 3 durations + 3 easings.
 */
object FutureMotion {
    // 3 Springs
    fun <T> snappy(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 700f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> settle(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 380f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> expressive(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.62f,
        stiffness = 320f,
        visibilityThreshold = visibilityThreshold
    )

    // 3 Durations (ms)
    const val Fast = 140
    const val Standard = 260
    const val Slow = 420

    // 3 Easings
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val Enter = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

@Immutable
data class GrainTexture(val brush: ShaderBrush)

private val cachedGrainBitmap: ImageBitmap by lazy {
    val size = 64
    val pixels = IntArray(size * size)
    val rng = Random(1337)
    for (i in pixels.indices) {
        val v = rng.nextInt(256)
        val alpha = rng.nextInt(18, 48)
        pixels[i] = (alpha shl 24) or (v shl 16) or (v shl 8) or v
    }
    android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}

@Composable
fun rememberPaperGrainBrush(): ShaderBrush {
    return remember {
        ShaderBrush(
            ImageShader(
                image = cachedGrainBitmap,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        )
    }
}

/**
 * Subtle tiled paper grain rendered in drawBehind (zero shaders, zero recomposition).
 */
fun Modifier.paperGrain(alpha: Float = 0.045f): Modifier = composed {
    val brush = rememberPaperGrainBrush()
    drawBehind {
        drawRect(brush = brush, alpha = alpha)
    }
}

/**
 * Crisp hard-offset shadow in the draw phase — no extra Box wrapper required.
 */
fun Modifier.hardOffsetShadow(
    color: Color,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp,
    cornerRadius: Dp = FutureRadii.card
): Modifier = drawBehind {
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(offsetX.toPx(), offsetY.toPx()),
        size = size,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}
