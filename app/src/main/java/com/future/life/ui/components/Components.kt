package com.future.life.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.future.life.domain.DateUtils
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.FutureSpacing
import com.future.life.ui.theme.LocalFutureHaptics
import com.future.life.ui.theme.LocalFutureIsDark
import com.future.life.ui.theme.LocalFutureReducedMotion
import com.future.life.ui.theme.LocalFutureSounds
import com.future.life.ui.theme.contrastOn
import com.future.life.ui.theme.ensureContrast
import com.future.life.ui.theme.hardOffsetShadow
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FutureCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(FutureSpacing.cardPadding()),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(FutureRadii.card)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.springPressScale(interactionSource),
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun FutureTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun FutureIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    badge: String? = null
) {
    Box(modifier) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDescription, tint = tint)
        }
        if (badge != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.heightIn(min = 50.dp).springPressScale(interactionSource, enabled = enabled),
        shape = RoundedCornerShape(FutureRadii.control),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 0.85f else 0.25f)),
        contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.heightIn(min = 50.dp).springPressScale(interactionSource, enabled = enabled),
        shape = RoundedCornerShape(FutureRadii.control),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 18.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    dotColor: Color? = null
) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        label = "pillBg"
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        label = "pillFg"
    )
    val shape = RoundedCornerShape(FutureRadii.control)
    val darkCanvas = LocalFutureIsDark.current
    val dot = dotColor?.let { raw ->
        val behind = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
        ensureContrast(raw, behind, 3f, darkCanvas)
    }
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dot != null) {
                Box(Modifier.size(8.dp).background(dot, CircleShape))
                Spacer(Modifier.width(6.dp))
            }
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
        }
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.springPressScale(interactionSource),
            shape = shape,
            color = bg,
            contentColor = fg,
            border = BorderStroke(1.dp, if (selected) bg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) { content() }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = bg,
            contentColor = fg,
            border = BorderStroke(1.dp, if (selected) bg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) { content() }
    }
}

@Composable
fun FutureCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shapeCircle: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 24.dp,
    milestone: Boolean = false
) {
    val context = LocalContext.current
    val reducedMotion = LocalFutureReducedMotion.current
    val hapticsEnabled = LocalFutureHaptics.current
    val soundsEnabled = LocalFutureSounds.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val secondaryPop = MaterialTheme.colorScheme.secondary
    var wasChecked by remember { mutableStateOf(checked) }
    val popScale = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(checked) {
        val justCompleted = checked && !wasChecked
        wasChecked = checked
        if (justCompleted && !reducedMotion) {
            launch {
                popScale.snapTo(0.82f)
                popScale.animateTo(1.14f, FutureMotion.snappy())
                popScale.animateTo(1f, FutureMotion.expressive())
            }
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, tween(FutureMotion.Slow, easing = FutureMotion.Enter))
            }
        }
    }

    val bg by animateColorAsState(
        targetValue = if (checked) color else Color.Transparent,
        animationSpec = tween(FutureMotion.Fast),
        label = "checkBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.5f,
        animationSpec = if (reducedMotion) tween(FutureMotion.Fast) else FutureMotion.snappy(),
        label = "checkScale"
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(FutureMotion.Fast),
        label = "checkAlpha"
    )
    val shape = if (shapeCircle) RoundedCornerShape(FutureRadii.card) else RoundedCornerShape(FutureRadii.control)
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Checkbox) {
                val cue = when {
                    !checked && milestone -> FeedbackEngine.Cue.MILESTONE
                    !checked -> FeedbackEngine.Cue.COMPLETE
                    else -> FeedbackEngine.Cue.TICK
                }
                FeedbackEngine.play(context, cue, hapticsEnabled, soundsEnabled)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        if (!reducedMotion) {
            Canvas(Modifier.size(48.dp)) {
                val p = burstProgress.value
                if (p > 0f && p < 1f) {
                    val count = if (milestone) 12 else 10
                    val maxRadius = (if (milestone) 23.dp else 19.dp).toPx()
                    val radius = maxRadius * p
                    val particleSize = (3.4.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f)
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    for (i in 0 until count) {
                        val angle = (2.0 * Math.PI * i) / count - Math.PI / 2.0
                        val px = center.x + (cos(angle) * radius).toFloat()
                        val py = center.y + (sin(angle) * radius).toFloat()
                        val particleColor = if (i % 2 == 0) color else secondaryPop
                        if (i % 3 == 0) {
                            drawRect(
                                color = particleColor.copy(alpha = alpha),
                                topLeft = Offset(px - particleSize, py - particleSize),
                                size = Size(particleSize * 2f, particleSize * 2f)
                            )
                        } else {
                            drawCircle(
                                color = particleColor.copy(alpha = alpha),
                                radius = particleSize,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = shape,
                color = bg,
                border = BorderStroke(1.6.dp, if (checked) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
                modifier = Modifier.size(size)
            ) {}
            Icon(
                Icons.Rounded.Check,
                contentDescription = if (checked) "Completed" else "Not completed",
                tint = contrastOn(color),
                modifier = Modifier
                    .size(size * 0.68f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = iconAlpha
                    }
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    var firstDraw by remember { mutableStateOf(true) }
    val animated = remember { Animatable(if (reducedMotion) clamped else 0f) }

    LaunchedEffect(clamped, reducedMotion) {
        if (reducedMotion) {
            animated.snapTo(clamped)
            firstDraw = false
        } else if (firstDraw) {
            firstDraw = false
            animated.animateTo(clamped, tween(FutureMotion.Slow, easing = FutureMotion.Enter))
        } else {
            animated.animateTo(clamped, FutureMotion.settle())
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val v = animated.value
            if (v > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * v,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(FutureRadii.card),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)),
            modifier = Modifier
                .size(64.dp)
                .hardOffsetShadow(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    offsetX = 3.dp,
                    offsetY = 3.dp,
                    cornerRadius = FutureRadii.card
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(text = actionLabel, onClick = onAction, icon = Icons.Rounded.Add)
        }
    }
}

@Composable
fun RollingCounter(
    value: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalFutureReducedMotion.current
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(FutureMotion.Fast)) togetherWith fadeOut(tween(FutureMotion.Fast))
            } else {
                (slideInVertically(tween(FutureMotion.Standard, easing = FutureMotion.Enter)) { it / 2 } +
                    fadeIn(tween(FutureMotion.Fast))) togetherWith
                    (slideOutVertically(tween(FutureMotion.Fast, easing = FutureMotion.Exit)) { -it / 2 } +
                        fadeOut(tween(FutureMotion.Fast)))
            }.using(SizeTransform(clip = false))
        },
        label = "rollingCounter"
    ) { target ->
        Text(target, style = style, color = color, maxLines = 1)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val valueColor = ensureContrast(
        tint,
        MaterialTheme.colorScheme.surface,
        4.5f,
        LocalFutureIsDark.current
    )
    FutureCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing
        )
        Spacer(Modifier.height(6.dp))
        RollingCounter(value = value, style = MaterialTheme.typography.headlineSmall, color = valueColor)
        if (caption != null) {
            Spacer(Modifier.height(2.dp))
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
fun CategoryChip(text: String, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    val darkCanvas = LocalFutureIsDark.current
    val surface = MaterialTheme.colorScheme.surface
    val bg = lerp(surface, color, 0.14f)
    val dotColor = ensureContrast(color, bg, 3f, darkCanvas)
    val textColor = ensureContrast(MaterialTheme.colorScheme.onSurface, bg, 4.5f, darkCanvas)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FutureRadii.control),
        color = bg,
        contentColor = textColor
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(dotColor, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = textColor, maxLines = 1)
        }
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val base = MaterialTheme.colorScheme.surface
    val bg = lerp(base, tint, 0.14f)
    val iconTint = ensureContrast(tint, bg, 4.5f, LocalFutureIsDark.current)
    Surface(
        shape = RoundedCornerShape(FutureRadii.control),
        color = bg,
        contentColor = iconTint,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(size * 0.5f))
        }
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(FutureRadii.card),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Row(Modifier.padding(4.dp)) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val bg by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "segBg"
                )
                val fg by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "segFg"
                )
                Surface(
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f).sizeIn(minHeight = 40.dp),
                    shape = RoundedCornerShape(FutureRadii.control),
                    color = bg,
                    contentColor = fg,
                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)) else null
                ) {
                    Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun FutureTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    supportingText: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = keyboardOptions,
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailingIcon,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun FutureDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
fun LabelValueRow(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    highlightIndex: Int = -1
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val maxValue = (values.maxOrNull() ?: 0f).coerceAtLeast(0.0001f)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(height),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            values.forEachIndexed { index, value ->
                val targetFraction = if (maxValue <= 0.0001f) 0.04f else (value / maxValue).coerceIn(0.04f, 1f)
                var firstBarDraw by remember { mutableStateOf(true) }
                val barScale = remember { Animatable(if (reducedMotion) targetFraction else 0f) }
                LaunchedEffect(targetFraction, reducedMotion) {
                    if (reducedMotion) {
                        barScale.snapTo(targetFraction)
                        firstBarDraw = false
                    } else if (firstBarDraw) {
                        firstBarDraw = false
                        kotlinx.coroutines.delay(index.coerceAtMost(6) * 30L)
                        barScale.animateTo(targetFraction, tween(FutureMotion.Slow, easing = FutureMotion.Enter))
                    } else {
                        barScale.animateTo(targetFraction, FutureMotion.settle())
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (value > 0f) {
                        Text(
                            if (value >= 100f) value.roundToInt().toString() else if (value == value.toInt().toFloat()) value.toInt().toString() else "%.1f".format(value),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .weight(1f, fill = false)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleY = barScale.value
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .background(
                                if (highlightIndex < 0 || highlightIndex == index) color else color.copy(alpha = 0.35f),
                                RoundedCornerShape(topStart = FutureRadii.control, topEnd = FutureRadii.control, bottomStart = FutureRadii.cell, bottomEnd = FutureRadii.cell)
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEachIndexed { index, label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == highlightIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun WeekStrip(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    firstDayOfWeek: LocalDate = DateUtils.startOfWeek(selectedDate)
) {
    val today = DateUtils.today()
    val days = (0L..6L).map { firstDayOfWeek.plusDays(it) }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        days.forEach { date ->
            val selected = date == selectedDate
            val bg by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                label = "dayBg"
            )
            val fg = when {
                selected -> MaterialTheme.colorScheme.onPrimary
                date == today -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onDateSelected(date) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    DateUtils.formatWeekdayNarrow(date),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(38.dp).background(bg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = fg,
                        fontWeight = if (selected || date == today) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .background(
                            if (date == today) (if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary) else Color.Transparent,
                            CircleShape
                        )
                )
            }
        }
    }
}

@Composable
fun MonthNavigator(
    month: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(DateUtils.formatMonthYear(month), style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = color,
            modifier = Modifier.size(if (selected) 34.dp else 30.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {}
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = contrastOn(color),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
