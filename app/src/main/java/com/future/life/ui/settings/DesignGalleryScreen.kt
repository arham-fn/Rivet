package com.future.life.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureDivider
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.ProgressRing
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.SegmentedControl
import com.future.life.ui.components.StatTile
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.FutureSpacing
import com.future.life.ui.theme.LocalFutureCompact
import com.future.life.ui.theme.LocalFutureIsDark
import com.future.life.ui.theme.LocalFutureReducedMotion
import com.future.life.ui.theme.contrastRatio
import com.future.life.ui.theme.hardOffsetShadow
import java.util.Locale

@Composable
fun DesignGalleryScreen(onBack: () -> Unit) {
    var checkA by remember { mutableStateOf(true) }
    var checkB by remember { mutableStateOf(false) }
    var segIndex by remember { mutableIntStateOf(0) }
    var chipSelected by remember { mutableStateOf(true) }
    var textInput by remember { mutableStateOf("Ship Phase 2 tokens") }
    var errorInput by remember { mutableStateOf("") }

    val scheme = MaterialTheme.colorScheme
    val isDark = LocalFutureIsDark.current
    val isCompact = LocalFutureCompact.current
    val reducedMotion = LocalFutureReducedMotion.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FutureSpacing.gutter,
            end = FutureSpacing.gutter,
            top = 6.dp,
            bottom = 40.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FutureSpacing.lg)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Design Gallery",
                subtitle = "Dark=$isDark · Compact=$isCompact · ReducedMotion=$reducedMotion",
                onBack = onBack
            )
        }

        item(key = "type") {
            SectionHeader(title = "Typography", subtitle = "ArchivoDisplay + IBM Plex Sans · tabular numerals")
            Spacer(Modifier.height(8.dp))
            FutureCard {
                Text("42", style = MaterialTheme.typography.displaySmall, color = scheme.primary)
                Text("Display Small (34sp) · Hero numerals", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                FutureDivider()
                Text("Headline Medium (24sp)", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text("Title Medium (16sp) · Card titles & actions", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Body Medium (14sp) · Secondary descriptions and readable prose.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text("LABEL SMALL (11SP) · MICRO EYEBROWS", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
            }
        }

        item(key = "colors") {
            SectionHeader(title = "Color Roles & Contrast", subtitle = "WCAG ratios verified against current canvas")
            Spacer(Modifier.height(8.dp))
            FutureCard {
                ColorRoleRow("Background", scheme.background, scheme.onBackground)
                Spacer(Modifier.height(8.dp))
                ColorRoleRow("Surface", scheme.surface, scheme.onSurface)
                Spacer(Modifier.height(8.dp))
                ColorRoleRow("Primary (Pop)", scheme.primary, scheme.onPrimary)
                Spacer(Modifier.height(8.dp))
                ColorRoleRow("Secondary (Accent)", scheme.secondary, scheme.onSecondary)
                Spacer(Modifier.height(8.dp))
                ColorRoleRow("Error", scheme.error, scheme.onError)
            }
        }

        item(key = "depth") {
            SectionHeader(title = "Depth, Radii & Borders", subtitle = "Hard offset ink shadows · 2/4/8/12dp")
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .hardOffsetShadow(color = scheme.primary, offsetX = 4.dp, offsetY = 4.dp, cornerRadius = FutureRadii.card),
                shape = RoundedCornerShape(FutureRadii.card),
                color = scheme.surface,
                border = BorderStroke(2.dp, scheme.onBackground)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Hero / Primary Surface", style = MaterialTheme.typography.titleMedium)
                    Text("2dp ink border + 4dp hard offset shadow + 8dp radius", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        item(key = "buttons") {
            SectionHeader(title = "Buttons & Chips", subtitle = "Unified 4dp control radius · 48dp+ touch targets")
            Spacer(Modifier.height(8.dp))
            FutureCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(text = "Primary", onClick = {}, icon = Icons.Rounded.Add, modifier = Modifier.weight(1f))
                    PrimaryButton(text = "Disabled", onClick = {}, enabled = false, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(text = "Secondary", onClick = {}, icon = Icons.Rounded.Check, modifier = Modifier.weight(1f))
                    SecondaryButton(text = "Disabled", onClick = {}, enabled = false, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillChip(text = "Selected", selected = chipSelected, onClick = { chipSelected = !chipSelected }, leadingIcon = Icons.Rounded.Star)
                    PillChip(text = "With dot", selected = false, onClick = {}, dotColor = scheme.secondary)
                    CategoryChip(text = "Work", color = scheme.primary)
                }
            }
        }

        item(key = "controls") {
            SectionHeader(title = "Checkboxes, Segmented & Inputs")
            Spacer(Modifier.height(8.dp))
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FutureCheckbox(checked = checkA, onCheckedChange = { checkA = it }, shapeCircle = true)
                    Text("Rounded (48dp target)", style = MaterialTheme.typography.bodyMedium)
                    FutureCheckbox(checked = checkB, onCheckedChange = { checkB = it }, shapeCircle = false)
                    Text("Square", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                SegmentedControl(
                    options = listOf("Today", "Week", "All"),
                    selectedIndex = segIndex,
                    onSelect = { segIndex = it }
                )
                Spacer(Modifier.height(12.dp))
                FutureTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = "Task title",
                    placeholder = "Type something..."
                )
                Spacer(Modifier.height(8.dp))
                FutureTextField(
                    value = errorInput,
                    onValueChange = { errorInput = it },
                    label = "Required field",
                    isError = errorInput.isBlank(),
                    supportingText = if (errorInput.isBlank()) "Cannot be blank" else "Looks good"
                )
            }
        }

        item(key = "data") {
            SectionHeader(title = "Stats, Badges & Progress")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(label = "Streak", value = "14d", caption = "Best: 21d", modifier = Modifier.weight(1f))
                StatTile(label = "Focus", value = "90m", caption = "Today", tint = scheme.secondary, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ProgressRing(progress = 0.72f, modifier = Modifier.size(64.dp), strokeWidth = 7.dp) {
                        Text("72%", style = MaterialTheme.typography.labelLarge)
                    }
                    IconBadge(icon = Icons.Rounded.Palette, size = 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Progress & IconBadge", style = MaterialTheme.typography.titleSmall)
                        Text("Consistent stroke & contrast-checked tints", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }

        item(key = "empty") {
            SectionHeader(title = "Empty State")
            Spacer(Modifier.height(8.dp))
            FutureCard {
                EmptyState(
                    icon = Icons.Rounded.Inbox,
                    title = "Nothing queued",
                    message = "Add a task or habit to start the day with clear intent.",
                    actionLabel = "Create item",
                    onAction = {}
                )
            }
        }
    }
}

@Composable
private fun ColorRoleRow(name: String, bg: Color, fg: Color) {
    val ratio = contrastRatio(bg, fg)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .background(bg, RoundedCornerShape(FutureRadii.control))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Aa", style = MaterialTheme.typography.labelSmall, color = fg)
            }
            Spacer(Modifier.width(10.dp))
            Text(name, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            String.format(Locale.US, "%.1f:1", ratio),
            style = MaterialTheme.typography.labelMedium,
            color = if (ratio >= 4.5f) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
        )
    }
}
