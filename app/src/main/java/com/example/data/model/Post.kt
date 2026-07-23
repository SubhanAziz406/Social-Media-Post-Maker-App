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
    val status: String = "DRAFT", // "DRAFT", "SCHEDULED", "PUBLISHED"
    val scheduledTime: Long = 0L, // 0 means not scheduled (deploy now)
    val publishedTime: Long = 0L,
    val postToLinkedIn: Boolean = true,
    val postToFacebook: Boolean = false,
    val postToInstagram: Boolean = false,
    val createdTime: Long = System.currentTimeMillis(),
    val visualTemplateId: String? = null, // "none", "oceanic", "sunset", "cosmic", "forest", "slate"
    val watermarkText: String? = null
)
