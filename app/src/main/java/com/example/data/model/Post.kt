package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "posts")
data class Post(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val draftText: String,
    val approvedText: String,
    val isProfessional: Boolean = true,
    val status: String = "SAVED_LIBRARY", // "DRAFT", "SCHEDULED", "PUBLISHED", "SAVED_LIBRARY"
    val scheduledTime: Long = 0L,
    val publishedTime: Long = 0L,
    val postToLinkedIn: Boolean = true,
    val postToFacebook: Boolean = false,
    val postToInstagram: Boolean = false,
    val createdTime: Long = System.currentTimeMillis(),
    val visualTemplateId: String? = null,
    val watermarkText: String? = null,
    val profileType: String = "FREELANCING", // "FREELANCING" or "LEARNING"
    val visualType: String = "flowchart", // "flowchart", "graph", "roadmap", "infographic", "cheatsheet"
    val expiresAt: Long = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000L) // 30-day retention
) {
    fun daysUntilExpiration(): Int {
        val remainingMs = expiresAt - System.currentTimeMillis()
        return if (remainingMs <= 0) 0 else ((remainingMs / (24 * 60 * 60 * 1000L)) + 1).toInt()
    }
}
