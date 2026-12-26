package com.future.life

import android.app.Application
import android.content.Context
import com.future.life.data.db.AppDatabase
import com.future.life.data.prefs.UserPreferencesRepository
import com.future.life.data.repository.DashboardRepository
import com.future.life.data.repository.FocusController
import com.future.life.data.repository.LifeRepository
import com.future.life.notify.NotificationHelper
import com.future.life.notify.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context, appScope: CoroutineScope) {
    val database: AppDatabase = AppDatabase.get(context)
    val preferences: UserPreferencesRepository = UserPreferencesRepository(context)
    val repository: LifeRepository = LifeRepository(database)
    val dashboardRepository: DashboardRepository = DashboardRepository(database, appScope)
    val notifications: NotificationHelper = NotificationHelper(context)
    val reminders: ReminderScheduler = ReminderScheduler(context, database)
    val focusController: FocusController = FocusController(
        context = context,
        prefs = preferences,
        repository = repository,
        notifications = notifications,
        scheduler = reminders
    )
}

class FutureApp : Application() {
    lateinit var container: AppContainer
        private set

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, applicationScope)
    }
}
