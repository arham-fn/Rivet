package com.future.life.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.LocalFutureReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Springy press scale read strictly inside graphicsLayer {} to avoid per-frame recomposition.
 */
fun Modifier.springPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val reducedMotion = LocalFutureReducedMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val target = if (enabled && pressed && !reducedMotion) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = FutureMotion.snappy(),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * One-shot staggered entrance for first screen visit only; read inside graphicsLayer {}.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    played: Boolean
): Modifier = composed {
    val reducedMotion = LocalFutureReducedMotion.current
    val cappedIndex = index.coerceAtMost(6)
    val alpha = remember { Animatable(if (played || reducedMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (played || reducedMotion) 0f else 24f) }

    LaunchedEffect(played, reducedMotion) {
        if (played || reducedMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        delay(cappedIndex * 40L)
        launch {
            alpha.animateTo(1f, tween(FutureMotion.Standard, easing = FutureMotion.Enter))
        }
        launch {
            offsetY.animateTo(0f, FutureMotion.settle())
        }
    }

    graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
    }
}

/**
 * Shared element modifier when SharedTransitionLayout + AnimatedVisibilityScope are available.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.futureSharedElement(key: Any): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    val reducedMotion = LocalFutureReducedMotion.current
    if (sharedScope != null && animScope != null && !reducedMotion) {
        with(sharedScope) {
            this@composed.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = animScope,
                boundsTransform = { _, _ -> FutureMotion.settle() }
            )
        }
    } else {
        this
    }
}

/**
 * Velocity-aware spring swipe row with haptic tick at 35% threshold and TalkBack custom actions.
 */
@Composable
fun SwipeActionRow(
    onSwipeRight: (() -> Unit)? = null,
    swipeRightLabel: String = "Complete",
    onSwipeLeft: (() -> Unit)? = null,
    swipeLeftLabel: String = "Snooze to tomorrow",
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.(offsetPx: Float, committed: Boolean) -> Unit = { _, _ -> },
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var widthPx by remember { mutableStateOf(1f) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    val threshold = widthPx * 0.35f
    val customA11yActions = remember(onSwipeRight, onSwipeLeft, swipeRightLabel, swipeLeftLabel) {
        buildList {
            onSwipeRight?.let { action ->
                add(CustomAccessibilityAction(swipeRightLabel) { action(); true })
            }
            onSwipeLeft?.let { action ->
                add(CustomAccessibilityAction(swipeLeftLabel) { action(); true })
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1).toFloat() }
            .semantics {
                if (customA11yActions.isNotEmpty()) {
                    customActions = customA11yActions
                }
            }
            .then(
                if (reducedMotion || (onSwipeRight == null && onSwipeLeft == null)) Modifier
                else Modifier.pointerInput(onSwipeRight, onSwipeLeft) {
                    detectHorizontalDragGestures(
                        onDragStart = { thresholdCrossed = false },
                        onHorizontalDrag = { _, dragAmount ->
                            val next = (offsetX.value + dragAmount).let { raw ->
                                val maxRight = if (onSwipeRight != null) widthPx * 0.55f else 0f
                                val maxLeft = if (onSwipeLeft != null) -widthPx * 0.55f else 0f
                                raw.coerceIn(maxLeft, maxRight)
                            }
                            val crossed = abs(next) >= threshold
                            if (crossed && !thresholdCrossed) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            thresholdCrossed = crossed
                            scope.launch { offsetX.snapTo(next) }
                        },
                        onDragEnd = {
                            val current = offsetX.value
                            when {
                                current >= threshold && onSwipeRight != null -> onSwipeRight()
                                current <= -threshold && onSwipeLeft != null -> onSwipeLeft()
                            }
                            thresholdCrossed = false
                            scope.launch {
                                offsetX.animateTo(0f, FutureMotion.snappy())
                            }
                        },
                        onDragCancel = {
                            thresholdCrossed = false
                            scope.launch { offsetX.animateTo(0f, FutureMotion.snappy()) }
                        }
                    )
                }
            )
    ) {
        if (abs(offsetX.value) > 2f) {
            background(offsetX.value, abs(offsetX.value) >= threshold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
        ) {
            content()
        }
    }
}
