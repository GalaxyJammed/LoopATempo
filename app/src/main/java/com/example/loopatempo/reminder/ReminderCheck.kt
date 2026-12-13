package com.example.loopatempo.reminder

import android.content.Context
import com.example.loopatempo.data.AppDatabase
import com.example.loopatempo.data.PrefEntity
import com.example.loopatempo.data.SettingsEntity
import com.example.loopatempo.notify.ReminderNotifier
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

object ReminderCheck {
    private const val SENT_KEY = "reminder.sent"

    suspend fun run(context: Context, db: AppDatabase) {
        val now = LocalDateTime.now()
        val settings = db.settingsDao().observe().first() ?: SettingsEntity()
        if (!settings.reminderEnabled) return
        val habits = db.habitDao().getAll()
        if (habits.isEmpty()) return

        val today = now.toLocalDate().toEpochDay()
        val nowMinutes = now.hour * 60 + now.minute
        val done = db.checkInDao().observeForDay(today).first().map { it.habitId }.toSet()
        val sent = readSent(db, today)
        var changed = false

        habits.groupBy { ReminderPlanner.effectiveMinutes(it, settings) / 60 }.forEach { (hour, group) ->
            val earliest = group.minOf { ReminderPlanner.effectiveMinutes(it, settings) }
            val key = "$today:$hour"
            if (nowMinutes >= earliest && key !in sent) {
                sent += key
                changed = true
                val due = group.filter { it.id !in done }
                if (due.isNotEmpty()) ReminderNotifier.notify(context, hour, due)
            }
        }

        if (changed) writeSent(db, today, sent)
    }

    private suspend fun readSent(db: AppDatabase, today: Long): MutableSet<String> {
        val raw = db.prefDao().getAll().firstOrNull { it.prefKey == SENT_KEY }?.prefValue.orEmpty()
        return raw.split(';').filter { it.startsWith("$today:") }.toMutableSet()
    }

    private suspend fun writeSent(db: AppDatabase, today: Long, sent: Set<String>) {
        val value = sent.filter { it.startsWith("$today:") }.joinToString(";")
        db.prefDao().save(PrefEntity(prefKey = SENT_KEY, prefValue = value))
    }
}