package com.future.life.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.BuildConfig
import com.future.life.data.prefs.ThemeMode
import com.future.life.data.prefs.UserPreferences
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import com.future.life.domain.AliyaPersonality
import com.future.life.domain.DateUtils
import com.future.life.domain.Presets
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.aliya.AliyaAvatar
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.FeedbackEngine
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SegmentedControl
import com.future.life.ui.components.StepperRow
import com.future.life.ui.theme.FuturePalette
import com.future.life.ui.theme.FuturePalettes
import com.future.life.ui.theme.buildColorScheme
import com.future.life.ui.theme.paletteById

@Composable
fun SettingsScreen(vm: FutureViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val p = prefs
    val context = LocalContext.current

    if (p == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Settings", onBack = onBack)
        }
        return
    }

    var name by remember { mutableStateOf(p.userName) }
    var nameSeeded by remember { mutableStateOf(false) }
    var focusMin by remember { mutableStateOf(p.focusDurationMin) }
    var shortMin by remember { mutableStateOf(p.shortBreakMin) }
    var longMin by remember { mutableStateOf(p.longBreakMin) }
    var focusLabel by remember { mutableStateOf(p.focusLabel) }
    var focusCategory by remember { mutableStateOf(p.focusCategory) }
    var defaultsSeeded by remember { mutableStateOf(false) }
    var notificationsAllowed by remember { mutableStateOf(true) }
    var exactAllowed by remember { mutableStateOf(true) }
    var pickerRole by remember { mutableStateOf<CustomColorRole?>(null) }

    LaunchedEffect(p.onboardingComplete) {
        if (!nameSeeded) {
            name = p.userName
            nameSeeded = true
        }
        if (!defaultsSeeded) {
            focusMin = p.focusDurationMin
            shortMin = p.shortBreakMin
            longMin = p.longBreakMin
            focusLabel = p.focusLabel
            focusCategory = p.focusCategory
            defaultsSeeded = true
        }
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        exactAllowed = vm.canScheduleExactAlarms()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top") {
            FutureTopBar(title = "Settings", subtitle = "Make RIVET feel like yours", onBack = onBack)
        }

        item(key = "name") {
            FutureCard {
                FutureTextField(value = name, onValueChange = { name = it }, label = "Your name", placeholder = "How should Home greet you?")
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = "Save name",
                    enabled = name.trim() != p.userName,
                    onClick = { vm.setUserName(name.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "appearance") {
            val systemDark = isSystemInDarkTheme()
            val activePalette = paletteById(p.paletteId)
            FutureCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Mode, palette and custom colours update instantly across the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SegmentedControl(
                    options = listOf("System", "Light", "Dark"),
                    selectedIndex = ThemeMode.entries.indexOf(p.themeMode),
                    onSelect = { vm.setThemeMode(ThemeMode.entries[it]) }
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Palette", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(activePalette.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(FuturePalettes, key = { it.id }) { palette ->
                        PalettePreviewCard(
                            palette = palette,
                            selected = p.paletteId == palette.id,
                            systemDark = systemDark,
                            themeMode = p.themeMode,
                            onClick = { vm.setPalette(palette.id) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(activePalette.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Text("Custom colours", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Tap a role to fine-tune it. Contrast is checked live so text stays readable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                CustomColorRow(
                    role = CustomColorRole.ACCENT,
                    resolved = MaterialTheme.colorScheme.primary,
                    customHex = p.customAccent?.let { colorToHex(Color(it)) },
                    paletteName = activePalette.name,
                    onClick = { pickerRole = CustomColorRole.ACCENT }
                )
                Spacer(Modifier.height(8.dp))
                CustomColorRow(
                    role = CustomColorRole.BACKGROUND,
                    resolved = MaterialTheme.colorScheme.background,
                    customHex = p.customBackground?.let { colorToHex(Color(it)) },
                    paletteName = activePalette.name,
                    onClick = { pickerRole = CustomColorRole.BACKGROUND }
                )
                Spacer(Modifier.height(8.dp))
                CustomColorRow(
                    role = CustomColorRole.SURFACE,
                    resolved = MaterialTheme.colorScheme.surface,
                    customHex = p.customSurface?.let { colorToHex(Color(it)) },
                    paletteName = activePalette.name,
                    onClick = { pickerRole = CustomColorRole.SURFACE }
                )
                if (p.customAccent != null || p.customBackground != null || p.customSurface != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { vm.resetCustomColors() }) { Text("Reset custom colours") }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Compact density", style = MaterialTheme.typography.titleSmall)
                        Text("Slightly tighter spacing so more fits on screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.compactMode, onCheckedChange = { vm.setCompactMode(it) })
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { vm.resetAppearanceDefaults() }) {
                    Text("Reset appearance to defaults")
                }
            }
        }

        item(key = "comfort") {
            FutureCard {
                Text("Comfort & motion", style = MaterialTheme.typography.titleMedium)
                Text("Tune motion, reachability, and tactile feedback.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Calm mode", style = MaterialTheme.typography.titleSmall)
                        Text("Reduces animation, warmth shifts, and haptics in one tap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.calmMode, onCheckedChange = { vm.setCalmMode(it) })
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("One-handed mode", style = MaterialTheme.typography.titleSmall)
                        Text("Shifts top content down into thumb reach", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.oneHandedMode, onCheckedChange = { vm.setOneHandedMode(it) })
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Haptic feedback", style = MaterialTheme.typography.titleSmall)
                        Text("Tactile tick on task completion and swipe commits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.hapticsEnabled, onCheckedChange = { vm.setHapticsEnabled(it) })
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sound cues", style = MaterialTheme.typography.titleSmall)
                        Text("Subtle completion chimes (off by default)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.soundsEnabled, onCheckedChange = { vm.setSoundsEnabled(it) })
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = "Test haptic",
                        onClick = { FeedbackEngine.vibrate(context, FeedbackEngine.Cue.COMPLETE) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "Test sound",
                        onClick = { FeedbackEngine.tone(FeedbackEngine.Cue.COMPLETE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { vm.resetComfortDefaults() }) {
                    Text("Reset comfort to defaults")
                }
            }
        }

        item(key = "aliya_ai") {
            var apiKeyDraft by remember(p.geminiApiKey) { mutableStateOf(p.geminiApiKey) }
            var modelDraft by remember(p.geminiModel) { mutableStateOf(p.geminiModel) }
            var aliyaNameDraft by remember(p.aliyaName) { mutableStateOf(p.aliyaName) }
            val currentFace = runCatching { AliyaFace.valueOf(p.aliyaFace) }.getOrDefault(AliyaFace.ORIGINAL)
            val currentPersonality = runCatching { AliyaPersonality.valueOf(p.aliyaPersonality) }.getOrDefault(AliyaPersonality.TSUNDERE)
            val currentMood = runCatching { AliyaEmotion.valueOf(p.aliyaMood) }.getOrDefault(AliyaEmotion.NEUTRAL)

            FutureCard {
                Text("Aliya Companion", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Customize her name, android face skin, personality preset, and proactive messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FutureTextField(
                        value = aliyaNameDraft,
                        onValueChange = { aliyaNameDraft = it },
                        label = "Character name",
                        placeholder = "Aliya",
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "Save",
                        onClick = { vm.setAliyaName(aliyaNameDraft) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AliyaAvatar(
                        emotion = currentMood,
                        size = 86.dp,
                        animateIdle = true
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Live companion preview",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Her expression reacts automatically to your chats, tasks, and habits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Personality (${currentPersonality.label})", style = MaterialTheme.typography.titleSmall)
                Text(
                    "\"${currentPersonality.sampleLine}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    AliyaPersonality.entries.forEach { preset ->
                        PillChip(
                            text = preset.label,
                            selected = preset == currentPersonality,
                            onClick = { vm.setAliyaPersonality(preset.name) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Proactive chat bubbles", style = MaterialTheme.typography.titleSmall)
                        Text("Show contextual bubbles beside her on Home", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = p.aliyaProactiveEnabled, onCheckedChange = { vm.setAliyaProactiveEnabled(it) })
                }
                Spacer(Modifier.height(14.dp))
                Text("Gemini AI Connection", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FutureTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = "Gemini API key",
                    placeholder = "Paste your key here"
                )
                Spacer(Modifier.height(8.dp))
                FutureTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    label = "Model ID",
                    placeholder = "gemini-3.5-flash-lite"
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Save AI config",
                        onClick = { vm.setGeminiConfig(apiKeyDraft, modelDraft) },
                        modifier = Modifier.weight(1f)
                    )
                    if (p.geminiApiKey.isNotBlank()) {
                        SecondaryButton(
                            text = "Clear",
                            onClick = {
                                apiKeyDraft = ""
                                vm.setGeminiConfig("", modelDraft)
                            }
                        )
                    }
                }
            }
        }

        item(key = "focus") {
            FutureCard {
                Text("Focus mode defaults", style = MaterialTheme.typography.titleMedium)
                Text("Used whenever you start a timer from Focus, a task, or the quick-add sheet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                StepperRow(
                    value = focusMin,
                    onDecrease = {
                        focusMin = (focusMin - 5).coerceAtLeast(5)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    onIncrease = {
                        focusMin = (focusMin + 5).coerceAtMost(120)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    label = "Focus length",
                    valueLabel = { "${DateUtils.humanDuration(it)} (${it}m)" }
                )
                Spacer(Modifier.height(6.dp))
                StepperRow(
                    value = shortMin,
                    onDecrease = {
                        shortMin = (shortMin - 1).coerceAtLeast(1)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    onIncrease = {
                        shortMin = (shortMin + 1).coerceAtMost(30)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    label = "Short break",
                    valueLabel = { "$it min" }
                )
                Spacer(Modifier.height(6.dp))
                StepperRow(
                    value = longMin,
                    onDecrease = {
                        longMin = (longMin - 5).coerceAtLeast(5)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    onIncrease = {
                        longMin = (longMin + 5).coerceAtMost(60)
                        vm.setFocusDurations(focusMin, shortMin, longMin)
                    },
                    label = "Long break",
                    valueLabel = { "$it min" }
                )
                Spacer(Modifier.height(12.dp))
                FutureTextField(value = focusLabel, onValueChange = { focusLabel = it }, label = "Default focus label", placeholder = "Deep focus")
                Spacer(Modifier.height(8.dp))
                Text("DEFAULT CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChipRow {
                    Presets.focusCategories.forEach { option ->
                        PillChip(text = option, selected = focusCategory == option, onClick = { focusCategory = option })
                    }
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = "Save focus defaults",
                    enabled = focusLabel.trim() != p.focusLabel || focusCategory != p.focusCategory,
                    onClick = { vm.setFocusDefaults(focusCategory, focusLabel.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "notifications") {
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Notifications & reminders", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (notificationsAllowed) "Notifications are allowed on this device." else "Notifications are blocked, so reminders cannot appear.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (notificationsAllowed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (exactAllowed) "Exact alarms are allowed, so reminders land on time." else "Exact alarms are off; reminders may be slightly delayed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (exactAllowed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!notificationsAllowed) {
                        SecondaryButton(
                            text = "Open notification settings",
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                    if (!exactAllowed) {
                        SecondaryButton(
                            text = "Open alarm settings",
                            onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                } else {
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Reminders are re-armed whenever RIVET opens, after a reboot, and when the time or timezone changes. They only fire while the device is on, and never claim to be scheduled for a moment the scheduler cannot reach.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "backup") {
            val backupScope = androidx.compose.runtime.rememberCoroutineScope()
            var pendingImportRaw by remember { mutableStateOf<String?>(null) }
            var pendingImportRows by remember { mutableStateOf(0) }
            var backupBusy by remember { mutableStateOf(false) }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                backupBusy = true
                backupScope.launch {
                    runCatching {
                        val json = vm.exportBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open file for writing.")
                    }.onSuccess {
                        vm.showMessage("Backup exported (API key excluded).")
                    }.onFailure { err ->
                        vm.showMessage("Export failed: ${err.message ?: "unknown error"}")
                    }
                    backupBusy = false
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                backupBusy = true
                backupScope.launch {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Could not open file for reading.")
                        val validated = com.future.life.data.backup.BackupCodec.decodeAndValidate(raw)
                            .getOrThrow()
                        val totalRows = validated.tables.values.sumOf { it.size }
                        raw to totalRows
                    }.onSuccess { (raw, totalRows) ->
                        pendingImportRaw = raw
                        pendingImportRows = totalRows
                    }.onFailure { err ->
                        vm.showMessage("Invalid backup: ${err.message ?: "unrecognized format"}")
                    }
                    backupBusy = false
                }
            }

            if (pendingImportRaw != null) {
                AlertDialog(
                    onDismissRequest = { pendingImportRaw = null },
                    title = { Text("Replace current data?") },
                    text = {
                        Text(
                            "This backup contains $pendingImportRows records. Importing will replace your current tasks, habits, events, goals, notes, routines, trackers, focus history, and preferences. Your Gemini API key will be kept."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val raw = pendingImportRaw ?: return@TextButton
                                pendingImportRaw = null
                                backupBusy = true
                                backupScope.launch {
                                    vm.importBackupJson(raw)
                                        .onSuccess { summary ->
                                            vm.showMessage("Imported ${summary.totalRows} records.")
                                        }
                                        .onFailure { err ->
                                            vm.showMessage("Import failed: ${err.message ?: "no changes made"}")
                                        }
                                    backupBusy = false
                                }
                            }
                        ) { Text("Replace data") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingImportRaw = null }) { Text("Cancel") }
                    }
                )
            }

            FutureCard {
                Text("Backup & restore", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Export or import all Room data and preferences as a versioned JSON file. Your Gemini API key is never included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = if (backupBusy) "Working..." else "Export JSON",
                        onClick = {
                            if (!backupBusy) {
                                exportLauncher.launch("rivet-backup-v1.json")
                            }
                        }
                    )
                    SecondaryButton(
                        text = "Import JSON",
                        onClick = {
                            if (!backupBusy) {
                                importLauncher.launch(arrayOf("application/json", "text/*"))
                            }
                        }
                    )
                }
            }
        }

        item(key = "privacy") {
            FutureCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Private by design", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Your data is stored on this phone in local storage, with no account, cloud sync, or analytics. You can export and import a local JSON backup above (the Gemini API key is excluded). If you add your own Gemini API key, Aliya chat sends your message and some app context (including task titles) to Google over the internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item(key = "about") {
            FutureCard {
                Text("About RIVET", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Local-first command deck for tasks, habits, focus, events, goals, and notes, with optional Gemini-powered Aliya chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = "Open Design Gallery",
                    onClick = { onNavigate(Routes.DESIGN_GALLERY) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    pickerRole?.let { role ->
        val palette = paletteById(p.paletteId)
        val modeDark = when (p.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val initialColor = when (role) {
            CustomColorRole.ACCENT -> p.customAccent?.let { Color(it) } ?: palette.primary
            CustomColorRole.BACKGROUND -> p.customBackground?.let { Color(it) }
                ?: if (modeDark) palette.darkBackground else palette.lightBackground
            CustomColorRole.SURFACE -> p.customSurface?.let { Color(it) }
                ?: if (modeDark) palette.darkSurface else palette.lightSurface
        }
        val inherited = when (role) {
            CustomColorRole.ACCENT -> p.customAccent == null
            CustomColorRole.BACKGROUND -> p.customBackground == null
            CustomColorRole.SURFACE -> p.customSurface == null
        }
        ColorPickerDialog(
            role = role,
            initialColor = initialColor,
            inherited = inherited,
            prefs = p,
            systemDark = isSystemInDarkTheme(),
            onDismiss = { pickerRole = null },
            onApply = { color ->
                val argb = color.toArgb()
                when (role) {
                    CustomColorRole.ACCENT -> vm.setCustomAccent(argb)
                    CustomColorRole.BACKGROUND -> vm.setCustomBackground(argb)
                    CustomColorRole.SURFACE -> vm.setCustomSurface(argb)
                }
                pickerRole = null
            },
            onInherit = {
                when (role) {
                    CustomColorRole.ACCENT -> vm.setCustomAccent(null)
                    CustomColorRole.BACKGROUND -> vm.setCustomBackground(null)
                    CustomColorRole.SURFACE -> vm.setCustomSurface(null)
                }
                pickerRole = null
            }
        )
    }
}

@Composable
private fun PalettePreviewCard(
    palette: FuturePalette,
    selected: Boolean,
    systemDark: Boolean,
    themeMode: ThemeMode,
    onClick: () -> Unit
) {
    val (scheme, _) = remember(palette.id, systemDark, themeMode) {
        buildColorScheme(
            UserPreferences(paletteId = palette.id, themeMode = themeMode),
            systemDark
        )
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        tonalElevation = 0.dp
    ) {
        Column(Modifier.width(154.dp).padding(10.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.background)
            ) {
                Column(Modifier.fillMaxSize().padding(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(scheme.primary))
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(scheme.onBackground.copy(alpha = 0.8f))
                        )
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(scheme.secondary))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(scheme.surface)
                    ) {
                        Column(Modifier.padding(7.dp)) {
                            Box(
                                Modifier
                                    .width(48.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = 0.85f))
                            )
                            Spacer(Modifier.height(5.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth(0.72f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurfaceVariant.copy(alpha = 0.7f))
                            )
                            Spacer(Modifier.height(7.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth(0.46f)
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    palette.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                palette.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2
            )
        }
    }
}

@Composable
private fun CustomColorRow(
    role: CustomColorRole,
    resolved: Color,
    customHex: String?,
    paletteName: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 0.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(resolved)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(role.label, style = MaterialTheme.typography.labelLarge)
                Text(
                    if (customHex != null) "Custom $customHex"
                    else "Inherited from $paletteName · ${colorToHex(resolved)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Edit ${role.label.lowercase()}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
