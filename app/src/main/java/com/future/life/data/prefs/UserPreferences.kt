package com.future.life.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.future.life.domain.FocusMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.futureDataStore: DataStore<Preferences> by preferencesDataStore(name = "future_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserPreferences(
    val onboardingComplete: Boolean = false,
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val paletteId: String = "graphite_cyan",
    val customAccent: Int? = null,
    val customBackground: Int? = null,
    val customSurface: Int? = null,
    val compactMode: Boolean = false,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite",
    val aliyaName: String = "Aliya",
    val aliyaFace: String = "ORIGINAL",
    val aliyaPersonality: String = "TSUNDERE",
    val aliyaMood: String = "NEUTRAL",
    val aliyaProactiveEnabled: Boolean = true,
    val calmMode: Boolean = false,
    val oneHandedMode: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val focusDurationMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
    val focusCategory: String = "Study",
    val focusLabel: String = "Deep focus",
    val timerState: String = TimerState.IDLE,
    val timerMode: FocusMode = FocusMode.FOCUS,
    val timerEndAt: Long = 0L,
    val timerRemainingSec: Int = 0,
    val timerPlannedSec: Int = 0,
    val timerStartedAt: Long = 0L,
    val timerLabel: String = "",
    val timerCategory: String = "Study",
    val timerTaskId: Long? = null
)

object TimerState {
    const val IDLE = "IDLE"
    const val RUNNING = "RUNNING"
    const val PAUSED = "PAUSED"
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val onboarding = booleanPreferencesKey("onboarding_complete")
        val name = stringPreferencesKey("user_name")
        val themeMode = stringPreferencesKey("theme_mode")
        val palette = stringPreferencesKey("palette_id")
        val customAccent = intPreferencesKey("custom_accent")
        val customBackground = intPreferencesKey("custom_background")
        val customSurface = intPreferencesKey("custom_surface")
        val compact = booleanPreferencesKey("compact_mode")
        val geminiApiKey = stringPreferencesKey("gemini_api_key")
        val geminiModel = stringPreferencesKey("gemini_model")
        val aliyaName = stringPreferencesKey("aliya_name")
        val aliyaFace = stringPreferencesKey("aliya_face")
        val aliyaPersonality = stringPreferencesKey("aliya_personality")
        val aliyaMood = stringPreferencesKey("aliya_mood")
        val aliyaProactive = booleanPreferencesKey("aliya_proactive_enabled")
        val calm = booleanPreferencesKey("calm_mode")
        val oneHanded = booleanPreferencesKey("one_handed_mode")
        val haptics = booleanPreferencesKey("haptics_enabled")
        val sounds = booleanPreferencesKey("sounds_enabled")
        val focusDuration = intPreferencesKey("focus_duration")
        val shortBreak = intPreferencesKey("short_break")
        val longBreak = intPreferencesKey("long_break")
        val focusCategory = stringPreferencesKey("focus_category")
        val focusLabel = stringPreferencesKey("focus_label")
        val timerState = stringPreferencesKey("timer_state")
        val timerMode = stringPreferencesKey("timer_mode")
        val timerEndAt = longPreferencesKey("timer_end_at")
        val timerRemaining = intPreferencesKey("timer_remaining")
        val timerPlanned = intPreferencesKey("timer_planned")
        val timerStartedAt = longPreferencesKey("timer_started_at")
        val timerLabel = stringPreferencesKey("timer_label")
        val timerCategory = stringPreferencesKey("timer_category")
        val timerTaskId = longPreferencesKey("timer_task_id")
    }

    val preferences: Flow<UserPreferences> = context.futureDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p -> p.toUserPreferences() }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val theme = runCatching { ThemeMode.valueOf(this[Keys.themeMode] ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK)
        val mode = runCatching { FocusMode.valueOf(this[Keys.timerMode] ?: FocusMode.FOCUS.name) }.getOrDefault(FocusMode.FOCUS)
        return UserPreferences(
            onboardingComplete = this[Keys.onboarding] ?: false,
            userName = this[Keys.name] ?: "",
            themeMode = theme,
            paletteId = this[Keys.palette] ?: "graphite_cyan",
            customAccent = this[Keys.customAccent],
            customBackground = this[Keys.customBackground],
            customSurface = this[Keys.customSurface],
            compactMode = this[Keys.compact] ?: false,
            geminiApiKey = this[Keys.geminiApiKey] ?: "",
            geminiModel = this[Keys.geminiModel] ?: "gemini-3.5-flash-lite",
            aliyaName = this[Keys.aliyaName] ?: "Aliya",
            aliyaFace = this[Keys.aliyaFace] ?: "ORIGINAL",
            aliyaPersonality = this[Keys.aliyaPersonality] ?: "TSUNDERE",
            aliyaMood = this[Keys.aliyaMood] ?: "NEUTRAL",
            aliyaProactiveEnabled = this[Keys.aliyaProactive] ?: true,
            calmMode = this[Keys.calm] ?: false,
            oneHandedMode = this[Keys.oneHanded] ?: false,
            hapticsEnabled = this[Keys.haptics] ?: true,
            soundsEnabled = this[Keys.sounds] ?: false,
            focusDurationMin = (this[Keys.focusDuration] ?: 25).coerceIn(1, 180),
            shortBreakMin = (this[Keys.shortBreak] ?: 5).coerceIn(1, 60),
            longBreakMin = (this[Keys.longBreak] ?: 15).coerceIn(1, 90),
            focusCategory = this[Keys.focusCategory] ?: "Study",
            focusLabel = this[Keys.focusLabel] ?: "Deep focus",
            timerState = this[Keys.timerState] ?: TimerState.IDLE,
            timerMode = mode,
            timerEndAt = this[Keys.timerEndAt] ?: 0L,
            timerRemainingSec = this[Keys.timerRemaining] ?: 0,
            timerPlannedSec = this[Keys.timerPlanned] ?: 0,
            timerStartedAt = this[Keys.timerStartedAt] ?: 0L,
            timerLabel = this[Keys.timerLabel] ?: "",
            timerCategory = this[Keys.timerCategory] ?: "Study",
            timerTaskId = this[Keys.timerTaskId]
        )
    }

    private suspend fun edit(block: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.futureDataStore.edit { block(it) }
    }

    suspend fun completeOnboarding(name: String) = edit {
        it[Keys.onboarding] = true
        it[Keys.name] = name.trim()
    }

    suspend fun setUserName(name: String) = edit { it[Keys.name] = name.trim() }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.themeMode] = mode.name }

    suspend fun setPalette(paletteId: String) = edit {
        it[Keys.palette] = paletteId
        it.remove(Keys.customAccent)
        it.remove(Keys.customBackground)
        it.remove(Keys.customSurface)
    }

    suspend fun setCustomAccent(argb: Int?) = edit {
        if (argb == null) it.remove(Keys.customAccent) else it[Keys.customAccent] = argb
    }

    suspend fun setCustomBackground(argb: Int?) = edit {
        if (argb == null) it.remove(Keys.customBackground) else it[Keys.customBackground] = argb
    }

    suspend fun setCustomSurface(argb: Int?) = edit {
        if (argb == null) it.remove(Keys.customSurface) else it[Keys.customSurface] = argb
    }

    suspend fun setCompactMode(compact: Boolean) = edit { it[Keys.compact] = compact }
    suspend fun setGeminiConfig(apiKey: String, model: String) = edit {
        it[Keys.geminiApiKey] = apiKey.trim()
        it[Keys.geminiModel] = model.trim().ifEmpty { "gemini-3.5-flash-lite" }
    }
    suspend fun setAliyaName(name: String) = edit {
        it[Keys.aliyaName] = name.trim().ifEmpty { "Aliya" }
    }
    suspend fun setAliyaFace(face: String) = edit { it[Keys.aliyaFace] = face }
    suspend fun setAliyaPersonality(personality: String) = edit { it[Keys.aliyaPersonality] = personality }
    suspend fun setAliyaMood(mood: String) = edit { it[Keys.aliyaMood] = mood }
    suspend fun setAliyaProactiveEnabled(enabled: Boolean) = edit { it[Keys.aliyaProactive] = enabled }
    suspend fun setCalmMode(calm: Boolean) = edit { it[Keys.calm] = calm }
    suspend fun setOneHandedMode(oneHanded: Boolean) = edit { it[Keys.oneHanded] = oneHanded }
    suspend fun setHapticsEnabled(enabled: Boolean) = edit { it[Keys.haptics] = enabled }
    suspend fun setSoundsEnabled(enabled: Boolean) = edit { it[Keys.sounds] = enabled }

    suspend fun resetAppearanceDefaults() = edit {
        it[Keys.themeMode] = ThemeMode.DARK.name
        it[Keys.palette] = "graphite_cyan"
        it.remove(Keys.customAccent)
        it.remove(Keys.customBackground)
        it.remove(Keys.customSurface)
        it[Keys.compact] = false
    }

    suspend fun resetComfortDefaults() = edit {
        it[Keys.calm] = false
        it[Keys.oneHanded] = false
        it[Keys.haptics] = true
        it[Keys.sounds] = false
    }

    suspend fun resetFocusDefaults() = edit {
        it[Keys.focusDuration] = 25
        it[Keys.shortBreak] = 5
        it[Keys.longBreak] = 15
        it[Keys.focusCategory] = "Study"
        it[Keys.focusLabel] = "Deep focus"
    }

    suspend fun setFocusDurations(focusMin: Int, shortBreakMin: Int, longBreakMin: Int) = edit {
        it[Keys.focusDuration] = focusMin.coerceIn(1, 180)
        it[Keys.shortBreak] = shortBreakMin.coerceIn(1, 60)
        it[Keys.longBreak] = longBreakMin.coerceIn(1, 90)
    }

    suspend fun setFocusDefaults(category: String, label: String) = edit {
        it[Keys.focusCategory] = category
        it[Keys.focusLabel] = label
    }

    suspend fun setTimer(
        state: String,
        mode: FocusMode,
        endAt: Long,
        remainingSec: Int,
        plannedSec: Int,
        startedAt: Long,
        label: String,
        category: String,
        taskId: Long?
    ) = edit {
        it[Keys.timerState] = state
        it[Keys.timerMode] = mode.name
        it[Keys.timerEndAt] = endAt
        it[Keys.timerRemaining] = remainingSec
        it[Keys.timerPlanned] = plannedSec
        it[Keys.timerStartedAt] = startedAt
        it[Keys.timerLabel] = label
        it[Keys.timerCategory] = category
        if (taskId == null) it.remove(Keys.timerTaskId) else it[Keys.timerTaskId] = taskId
    }

    suspend fun clearTimer() = edit {
        it[Keys.timerState] = TimerState.IDLE
        it[Keys.timerEndAt] = 0L
        it[Keys.timerRemaining] = 0
        it[Keys.timerPlanned] = 0
        it[Keys.timerStartedAt] = 0L
        it[Keys.timerLabel] = ""
        it.remove(Keys.timerTaskId)
    }

    suspend fun restoreFromBackup(b: com.future.life.data.backup.BackupPrefs) = edit {
        it[Keys.onboarding] = b.onboardingComplete
        it[Keys.name] = b.userName
        it[Keys.themeMode] = b.themeMode
        it[Keys.palette] = b.paletteId
        if (b.customAccent == null) it.remove(Keys.customAccent) else it[Keys.customAccent] = b.customAccent
        if (b.customBackground == null) it.remove(Keys.customBackground) else it[Keys.customBackground] = b.customBackground
        if (b.customSurface == null) it.remove(Keys.customSurface) else it[Keys.customSurface] = b.customSurface
        it[Keys.compact] = b.compactMode
        // Intentionally leave Keys.geminiApiKey untouched.
        it[Keys.geminiModel] = b.geminiModel.trim().ifEmpty { "gemini-3.5-flash-lite" }
        it[Keys.aliyaName] = b.aliyaName.trim().ifEmpty { "Aliya" }
        it[Keys.aliyaFace] = b.aliyaFace
        it[Keys.aliyaPersonality] = b.aliyaPersonality
        it[Keys.aliyaMood] = b.aliyaMood
        it[Keys.aliyaProactive] = b.aliyaProactiveEnabled
        it[Keys.calm] = b.calmMode
        it[Keys.oneHanded] = b.oneHandedMode
        it[Keys.haptics] = b.hapticsEnabled
        it[Keys.sounds] = b.soundsEnabled
        it[Keys.focusDuration] = b.focusDurationMin.coerceIn(1, 180)
        it[Keys.shortBreak] = b.shortBreakMin.coerceIn(1, 60)
        it[Keys.longBreak] = b.longBreakMin.coerceIn(1, 90)
        it[Keys.focusCategory] = b.focusCategory
        it[Keys.focusLabel] = b.focusLabel
        it[Keys.timerState] = b.timerState
        it[Keys.timerMode] = b.timerMode
        it[Keys.timerEndAt] = b.timerEndAt
        it[Keys.timerRemaining] = b.timerRemainingSec
        it[Keys.timerPlanned] = b.timerPlannedSec
        it[Keys.timerStartedAt] = b.timerStartedAt
        it[Keys.timerLabel] = b.timerLabel
        it[Keys.timerCategory] = b.timerCategory
        if (b.timerTaskId == null) it.remove(Keys.timerTaskId) else it[Keys.timerTaskId] = b.timerTaskId
    }
}
