package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class Profile(
    @PrimaryKey val platformId: String, // "linkedin", "facebook", "instagram"
    val displayName: String,
    val handle: String,
    val avatarUrl: String,
    val isConnected: Boolean = false,
    val followersCount: Int = 1250,
    val postsCount: Int = 12,
    val engagementRate: Double = 4.2,
    val isRealMode: Boolean = false,
    val accessToken: String? = null,
    val customPageId: String? = null
)
