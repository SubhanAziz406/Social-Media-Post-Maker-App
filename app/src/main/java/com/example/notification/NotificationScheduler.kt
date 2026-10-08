package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object NotificationScheduler {

    private const val PREFS_NAME = "linkedin_post_notification_prefs"
    const val KEY_FREELANCE_ENABLED = "freelance_notif_enabled"
    const val KEY_FREELANCE_HOUR = "freelance_notif_hour"
    const val KEY_FREELANCE_MINUTE = "freelance_notif_minute"

    const val KEY_LEARNING_ENABLED = "learning_notif_enabled"
    const val KEY_LEARNING_HOUR = "learning_notif_hour"
    const val KEY_LEARNING_MINUTE = "learning_notif_minute"

    const val REQUEST_CODE_FREELANCE = 2001
    const val REQUEST_CODE_LEARNING = 2002

    fun scheduleDailyReminders(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Freelancing Reminder (Default: 9:00 AM)
        val freelanceEnabled = prefs.getBoolean(KEY_FREELANCE_ENABLED, true)
        val freelanceHour = prefs.getInt(KEY_FREELANCE_HOUR, 9)
        val freelanceMinute = prefs.getInt(KEY_FREELANCE_MINUTE, 0)

        val freelanceIntent = Intent(context, DailyNotificationReceiver::class.java).apply {
            putExtra("TARGET_PROFILE_TYPE", "FREELANCING")
        }
        val freelancePending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FREELANCE,
            freelanceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (freelanceEnabled) {
            val triggerTime = computeNextTriggerTime(freelanceHour, freelanceMinute)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, freelancePending)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, freelancePending)
                }
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, freelancePending)
            }
        } else {
            alarmManager.cancel(freelancePending)
        }

        // 2. Learning Reminder (Default: 6:00 PM / 18:00)
        val learningEnabled = prefs.getBoolean(KEY_LEARNING_ENABLED, true)
        val learningHour = prefs.getInt(KEY_LEARNING_HOUR, 18)
        val learningMinute = prefs.getInt(KEY_LEARNING_MINUTE, 0)

        val learningIntent = Intent(context, DailyNotificationReceiver::class.java).apply {
            putExtra("TARGET_PROFILE_TYPE", "LEARNING")
        }
        val learningPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_LEARNING,
            learningIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (learningEnabled) {
            val triggerTime = computeNextTriggerTime(learningHour, learningMinute)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, learningPending)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, learningPending)
                }
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, learningPending)
            }
        } else {
            alarmManager.cancel(learningPending)
        }
    }

    private fun computeNextTriggerTime(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1) // Next day if time has already passed
            }
        }
        return calendar.timeInMillis
    }

    fun triggerTestNotification(context: Context, profileType: String) {
        NotificationHelper.createNotificationChannels(context)
        if (profileType == "FREELANCING") {
            NotificationHelper.showFreelancePostSuggestion(context)
        } else {
            NotificationHelper.showLearningPostSuggestion(context)
        }
    }
}
