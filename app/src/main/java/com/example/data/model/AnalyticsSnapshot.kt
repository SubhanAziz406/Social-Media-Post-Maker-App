package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "analytics_snapshots")
data class AnalyticsSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val platformId: String, // "linkedin", "facebook", "instagram"
    val dateLabel: String,  // e.g. "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    val views: Int,
    val likes: Int,
    val comments: Int,
    val shares: Int,
    val timestamp: Long = System.currentTimeMillis()
)
