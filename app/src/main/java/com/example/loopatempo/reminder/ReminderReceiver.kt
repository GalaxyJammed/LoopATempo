package com.example.loopatempo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.loopatempo.LoopATempoApplication
import com.example.loopatempo.data.SettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        val app = appContext as LoopATempoApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderCheck.run(appContext, app.database)
                val settings = app.database.settingsDao().observe().first() ?: SettingsEntity()
                ReminderPlanner.reschedule(appContext, app.database.habitDao().getAll(), settings)
            } finally {
                pending.finish()
            }
        }
    }
}