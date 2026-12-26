package com.future.life.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.future.life.data.prefs.UserPreferences
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.theme.FutureTheme
import com.future.life.ui.theme.buildColorScheme
import com.future.life.ui.theme.contrastRatio
import java.util.Locale
import kotlin.math.roundToInt

enum class CustomColorRole(val label: String, val description: String) {
    ACCENT("Accent", "Buttons, highlights, progress rings and focus cues"),
    BACKGROUND("Background", "The main canvas behind every screen"),
    SURFACE("Surface", "Cards, sheets, text fields and panels")
}

private val PickerSwatches: List<Int> = listOf(
    0xFF66E4F5, 0xFFB7F36B, 0xFF8B9DFF, 0xFF4C8DFF, 0xFFE0A23C, 0xFFE06C9F,
    0xFFF28B82, 0xFF5EEAD4, 0xFFA78BFA, 0xFF2F5D50, 0xFFB86B3D, 0xFF7B568A,
    0xFF3F6C8E, 0xFFB18A2E, 0xFF111E2A, 0xFF1A201D, 0xFFF2EEE6, 0xFFFBF9F4,
    0xFF080D13
).map { it.toInt() }

private fun colorFromHsv(h: Float, s: Float, v: Float): Color {
    val safeHue = ((h % 360f) + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(safeHue, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))
}

private fun hsvOf(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    if (hsv[0] >= 360f) hsv[0] = 0f
    return hsv
}

fun colorToHex(color: Color): String = String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

@Composable
fun ColorPickerDialog(
    role: CustomColorRole,
    initialColor: Color,
    inherited: Boolean,
    prefs: UserPreferences,
    systemDark: Boolean,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit,
    onInherit: () -> Unit
) {
    val initialHsv = remember { hsvOf(initialColor) }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var sat by remember { mutableStateOf(initialHsv[1]) }
    var brightness by remember { mutableStateOf(initialHsv[2]) }
    var hexText by remember { mutableStateOf(colorToHex(initialColor)) }
    var hexValid by remember { mutableStateOf(true) }

    val current = colorFromHsv(hue, sat, brightness)
    val previewPrefs = when (role) {
        CustomColorRole.ACCENT -> prefs.copy(customAccent = current.toArgb())
        CustomColorRole.BACKGROUND -> prefs.copy(customBackground = current.toArgb())
        CustomColorRole.SURFACE -> prefs.copy(customSurface = current.toArgb())
    }
    val (previewScheme, _) = buildColorScheme(previewPrefs, systemDark)
    val bodyContrast = contrastRatio(previewScheme.onBackground, previewScheme.background)
    val cardContrast = contrastRatio(previewScheme.onSurface, previewScheme.surface)
    val accentContrast = contrastRatio(previewScheme.primary, previewScheme.background)
    val buttonContrast = contrastRatio(previewScheme.onPrimary, previewScheme.primary)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Custom ${role.label.lowercase(Locale.US)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            role.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(10.dp))
                FutureTheme(previewPrefs, animate = false) {
                    ThemePreviewMock()
                }

                Spacer(Modifier.height(10.dp))
                ContrastRow("Body text on background", bodyContrast)
                ContrastRow("Card text on surface", cardContrast)
                ContrastRow("Accent on background", accentContrast)
                ContrastRow("Label on accent button", buttonContrast)

                Spacer(Modifier.height(12.dp))
                Text(
                    "SATURATION & BRIGHTNESS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                val height = size.height.toFloat().coerceAtLeast(1f)
                                fun update(pos: Offset) {
                                    sat = (pos.x / width).coerceIn(0f, 1f)
                                    brightness = (1f - pos.y / height).coerceIn(0f, 1f)
                                    hexText = colorToHex(colorFromHsv(hue, sat, brightness))
                                    hexValid = true
                                }
                                val down = awaitFirstDown(requireUnconsumed = false)
                                update(down.position)
                                down.consume()
                                drag(down.id) { change ->
                                    update(change.position)
                                    change.consume()
                                }
                            }
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val hueColor = colorFromHsv(hue, 1f, 1f)
                        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val thumbCenter = Offset(sat * size.width, (1f - brightness) * size.height)
                        val ring = 10.dp.toPx()
                        drawCircle(Color.Black.copy(alpha = 0.45f), radius = ring + 1.5.dp.toPx(), center = thumbCenter, style = Stroke(width = 1.5.dp.toPx()))
                        drawCircle(Color.White, radius = ring, center = thumbCenter, style = Stroke(width = 3.dp.toPx()))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "HUE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                fun update(pos: Offset) {
                                    hue = ((pos.x / width) * 360f).coerceIn(0f, 359.9f)
                                    hexText = colorToHex(colorFromHsv(hue, sat, brightness))
                                    hexValid = true
                                }
                                val down = awaitFirstDown(requireUnconsumed = false)
                                update(down.position)
                                down.consume()
                                drag(down.id) { change ->
                                    update(change.position)
                                    change.consume()
                                }
                            }
                        }
                ) {
                    val trackHeight = 14.dp.toPx()
                    val top = (size.height - trackHeight) / 2f
                    val radius = size.height / 2f
                    val thumbRadius = 11.dp.toPx()
                    val hueStops = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(hueStops, startX = radius, endX = size.width - radius),
                        topLeft = Offset(radius, top),
                        size = androidx.compose.ui.geometry.Size(size.width - radius * 2f, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                    )
                    val x = radius + (hue / 360f) * (size.width - radius * 2f)
                    val center = Offset(x.coerceIn(radius, size.width - radius), size.height / 2f)
                    drawCircle(Color.Black.copy(alpha = 0.35f), radius = thumbRadius + 2.dp.toPx(), center = center)
                    drawCircle(Color.White, radius = thumbRadius, center = center)
                    drawCircle(colorFromHsv(hue, 1f, 1f), radius = thumbRadius - 3.5.dp.toPx(), center = center)
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(current)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val filtered = raw.uppercase(Locale.US)
                                .filter { it in "0123456789ABCDEF#" }
                                .take(7)
                            hexText = filtered
                            val digits = filtered.removePrefix("#")
                            val parsed = if (digits.length == 6) digits.toLongOrNull(16) else null
                            if (parsed != null) {
                                val hsv = hsvOf(Color(0xFF000000L or parsed))
                                hue = hsv[0]
                                sat = hsv[1]
                                brightness = hsv[2]
                                hexValid = true
                            } else {
                                hexValid = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Hex colour") },
                        singleLine = true,
                        isError = !hexValid,
                        supportingText = if (!hexValid) {
                            { Text("Enter 6 hex digits, e.g. #66E4F5") }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            capitalization = KeyboardCapitalization.Characters
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "QUICK PICKS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PickerSwatches.forEach { argb ->
                        val swatch = Color(argb)
                        ColorSwatch(
                            color = swatch,
                            selected = swatch.toArgb() == current.toArgb(),
                            onClick = {
                                val hsv = hsvOf(swatch)
                                hue = hsv[0]
                                sat = hsv[1]
                                brightness = hsv[2]
                                hexText = colorToHex(swatch)
                                hexValid = true
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onInherit,
                        enabled = !inherited,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(if (inherited) "Inherited" else "Use palette", maxLines = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = { onApply(current) },
                        enabled = hexValid,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Apply", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (inherited) "Following the selected palette. Pick a colour and apply to override it."
                    else "Overriding the palette. Choose \"Use palette\" to return to ${role.label.lowercase(Locale.US)} defaults.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewMock() {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cs.background)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "TODAY  /  PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Good evening.",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onBackground
                )
            }
            Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary, modifier = Modifier.size(30.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
            contentColor = cs.onSurface
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily progress", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(1.dp))
                        Text("6 of 9 items complete", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    }
                    Text("68%", style = MaterialTheme.typography.titleMedium, color = cs.primary)
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceVariant)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.68f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(cs.primary)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                        Text(
                            "Start focus",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = cs.secondaryContainer, contentColor = cs.onSecondaryContainer) {
                        Text(
                            "Habit",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = cs.surfaceVariant, contentColor = cs.onSurfaceVariant) {
                        Text(
                            "Note",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContrastRow(label: String, ratio: Float) {
    val grade = when {
        ratio >= 7f -> "AAA"
        ratio >= 4.5f -> "AA"
        ratio >= 3f -> "AA Large"
        else -> "Low"
    }
    val pass = ratio >= 4.5f
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            String.format(Locale.US, "%.1f:1", ratio),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            grade,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (pass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}
