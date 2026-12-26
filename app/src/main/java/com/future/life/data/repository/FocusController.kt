package com.future.life.data.repository

import android.content.Context
import com.future.life.data.db.FocusSessionEntity
import com.future.life.data.prefs.TimerState
import com.future.life.data.prefs.UserPreferences
import com.future.life.data.prefs.UserPreferencesRepository
import com.future.life.domain.FocusMode
import com.future.life.notify.NotificationHelper
import com.future.life.notify.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FocusController(
    @Suppress("unused") private val context: Context,
    private val prefs: UserPreferencesRepository,
    private val repository: LifeRepository,
    private val notifications: NotificationHelper,
    private val scheduler: ReminderScheduler
) {
    private val mutex = Mutex()

    fun remainingSeconds(prefs: UserPreferences, now: Long = System.currentTimeMillis()): Int {
        return when (prefs.timerState) {
            TimerState.RUNNING -> ((prefs.timerEndAt - now + 999L) / 1000L).toInt().coerceAtLeast(0)
            TimerState.PAUSED -> prefs.timerRemainingSec.coerceAtLeast(0)
            else -> 0
        }
    }

    suspend fun start(mode: FocusMode, plannedSeconds: Int, label: String, category: String, taskId: Long?): Boolean {
        return mutex.withLock {
            val current = prefs.preferences.first()
            if (current.timerState != TimerState.IDLE) {
                finalizeIfDueLocked(current, notify = false)
                val after = prefs.preferences.first()
                if (after.timerState != TimerState.IDLE) return@withLock false
            }
            val now = System.currentTimeMillis()
            val safePlanned = plannedSeconds.coerceAtLeast(1)
            notifications.cancelFocusNotification()
            prefs.setTimer(
                state = TimerState.RUNNING,
                mode = mode,
                endAt = now + safePlanned * 1000L,
                remainingSec = safePlanned,
                plannedSec = safePlanned,
                startedAt = now,
                label = label.trim(),
                category = category.trim().ifBlank { "Study" },
                taskId = taskId
            )
            scheduler.scheduleFocusAlarm(now + safePlanned * 1000L)
            true
        }
    }

    suspend fun pause() {
        mutex.withLock {
            val cur = prefs.preferences.first()
            if (cur.timerState != TimerState.RUNNING) return
            val now = System.currentTimeMillis()
            if (now >= cur.timerEndAt) {
                finalizeIfDueLocked(cur, notify = false)
                return
            }
            val remaining = ((cur.timerEndAt - now + 999L) / 1000L).toInt().coerceAtLeast(1)
            prefs.setTimer(
                state = TimerState.PAUSED,
                mode = cur.timerMode,
                endAt = 0L,
                remainingSec = remaining,
                plannedSec = cur.timerPlannedSec,
                startedAt = cur.timerStartedAt,
                label = cur.timerLabel,
                category = cur.timerCategory,
                taskId = cur.timerTaskId
            )
            scheduler.cancelFocusAlarm()
        }
    }

    suspend fun resume() {
        mutex.withLock {
            val cur = prefs.preferences.first()
            if (cur.timerState != TimerState.PAUSED) return
            val now = System.currentTimeMillis()
            val remaining = cur.timerRemainingSec.coerceAtLeast(1)
            prefs.setTimer(
                state = TimerState.RUNNING,
                mode = cur.timerMode,
                endAt = now + remaining * 1000L,
                remainingSec = remaining,
                plannedSec = cur.timerPlannedSec,
                startedAt = cur.timerStartedAt,
                label = cur.timerLabel,
                category = cur.timerCategory,
                taskId = cur.timerTaskId
            )
            scheduler.scheduleFocusAlarm(now + remaining * 1000L)
        }
    }

    /** Ends the current session early, saving it only if at least one minute was focused. */
    suspend fun finishEarly() {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val cur = prefs.preferences.first()
            if (cur.timerState == TimerState.IDLE) return
            if (cur.timerState == TimerState.RUNNING && now >= cur.timerEndAt) {
                finalizeIfDueLocked(cur, notify = false)
                return
            }
            val remaining = remainingSeconds(cur, now)
            val elapsed = (cur.timerPlannedSec - remaining).coerceIn(0, cur.timerPlannedSec)
            if (elapsed >= 60) {
                repository.recordFocusSession(
                    FocusSessionEntity(
                        startedAt = cur.timerStartedAt,
                        endedAt = now,
                        plannedSeconds = cur.timerPlannedSec,
                        focusedSeconds = elapsed,
                        mode = cur.timerMode,
                        label = cur.timerLabel.ifBlank { cur.timerMode.label },
                        category = cur.timerCategory,
                        taskId = cur.timerTaskId,
                        completed = false
                    )
                )
            }
            prefs.clearTimer()
            scheduler.cancelFocusAlarm()
        }
    }

    /** Discards the current timer without saving a session. */
    suspend fun discard() {
        mutex.withLock {
            prefs.clearTimer()
            scheduler.cancelFocusAlarm()
        }
    }

    /** Re-arms the timer alarm after a reboot, or finalizes a session that expired while alarms were lost. */
    suspend fun restoreAfterBoot() {
        mutex.withLock {
            val cur = prefs.preferences.first()
            if (cur.timerState != TimerState.RUNNING) return
            val now = System.currentTimeMillis()
            if (now >= cur.timerEndAt) {
                finalizeIfDueLocked(cur, notify = true)
            } else {
                scheduler.scheduleFocusAlarm(cur.timerEndAt)
            }
        }
    }

    suspend fun finalizeIfDue(notify: Boolean) {
        mutex.withLock {
            val cur = prefs.preferences.first()
            finalizeIfDueLocked(cur, notify)
        }
    }

    private suspend fun finalizeIfDueLocked(cur: UserPreferences, notify: Boolean) {
        if (cur.timerState != TimerState.RUNNING) return
        val now = System.currentTimeMillis()
        if (now < cur.timerEndAt) return
        repository.recordFocusSession(
            FocusSessionEntity(
                startedAt = cur.timerStartedAt,
                endedAt = now,
                plannedSeconds = cur.timerPlannedSec,
                focusedSeconds = cur.timerPlannedSec,
                mode = cur.timerMode,
                label = cur.timerLabel.ifBlank { cur.timerMode.label },
                category = cur.timerCategory,
                taskId = cur.timerTaskId,
                completed = true
            )
        )
        prefs.clearTimer()
        scheduler.cancelFocusAlarm()
        if (notify) notifications.notifyFocusFinished(cur.timerMode, cur.timerLabel)
    }
}
