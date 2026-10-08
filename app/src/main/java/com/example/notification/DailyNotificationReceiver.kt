package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.createNotificationChannels(context)

        val targetType = intent?.getStringExtra("TARGET_PROFILE_TYPE") ?: "FREELANCING"

        if (targetType == "FREELANCING") {
            NotificationHelper.showFreelancePostSuggestion(context)
        } else {
            NotificationHelper.showLearningPostSuggestion(context)
        }

        // Re-schedule next trigger in 24 hours
        NotificationScheduler.scheduleDailyReminders(context)
    }
}
