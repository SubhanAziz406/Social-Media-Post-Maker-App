package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.model.TrendingPostsRepository

object NotificationHelper {

    const val CHANNEL_ID_FREELANCE = "channel_freelance_posts"
    const val CHANNEL_ID_LEARNING = "channel_learning_posts"

    const val NOTIFICATION_ID_FREELANCE = 1001
    const val NOTIFICATION_ID_LEARNING = 1002

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val freelanceChannel = NotificationChannel(
                CHANNEL_ID_FREELANCE,
                "Freelancing Daily Post Suggestions",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily 24h recommendations for client acquisition, project milestones, and agency retainers."
            }

            val learningChannel = NotificationChannel(
                CHANNEL_ID_LEARNING,
                "Learning & Roadmap Daily Suggestions",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily 24h recommendations for Web Dev roadmaps, AI agent flows, and tech tutorials."
            }

            notificationManager.createNotificationChannel(freelanceChannel)
            notificationManager.createNotificationChannel(learningChannel)
        }
    }

    fun showFreelancePostSuggestion(context: Context) {
        val freelanceTopics = TrendingPostsRepository.items.filter { it.profileType == "FREELANCING" }
        val randomItem = freelanceTopics.randomOrNull() ?: TrendingPostsRepository.items.first()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAVIGATE_TO", "creator")
            putExtra("EXTRA_PROFILE_TYPE", "FREELANCING")
            putExtra("EXTRA_SUGGESTED_TOPIC", randomItem.suggestedTopic)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_FREELANCE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_FREELANCE)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("💼 Trending for Freelance: Client Attention")
            .setContentText(randomItem.title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${randomItem.title}\n\n💡 Hook: \"${randomItem.hookText}\"\n\nTap to generate this post with an infographic or flowchart!")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID_FREELANCE, builder.build())
    }

    fun showLearningPostSuggestion(context: Context) {
        val learningTopics = TrendingPostsRepository.items.filter { it.profileType == "LEARNING" }
        val randomItem = learningTopics.randomOrNull() ?: TrendingPostsRepository.items.last()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAVIGATE_TO", "creator")
            putExtra("EXTRA_PROFILE_TYPE", "LEARNING")
            putExtra("EXTRA_SUGGESTED_TOPIC", randomItem.suggestedTopic)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_LEARNING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_LEARNING)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📚 Trending for Learning: Web Dev & AI")
            .setContentText(randomItem.title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${randomItem.title}\n\n🗺️ Roadmap & Diagram ready! Tap to create your learning post.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID_LEARNING, builder.build())
    }
}
