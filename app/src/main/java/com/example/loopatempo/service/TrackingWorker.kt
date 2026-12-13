package com.example.loopatempo.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.loopatempo.LoopATempoApplication
import com.example.loopatempo.data.AppStreakSync
import com.example.loopatempo.data.SettingsEntity
import com.example.loopatempo.reminder.ReminderCheck
import com.example.loopatempo.reminder.ReminderPlanner
import kotlinx.coroutines.flow.first

class TrackingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as LoopATempoApplication
        AppStreakSync(applicationContext, app.database).run()
        ReminderCheck.run(applicationContext, app.database)
        val settings = app.database.settingsDao().observe().first() ?: SettingsEntity()
        ReminderPlanner.reschedule(applicationContext, app.database.habitDao().getAll(), settings)
        return Result.success()
    }
}