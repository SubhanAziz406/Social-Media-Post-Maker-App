package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Post
import com.example.data.model.Profile
import com.example.data.model.AnalyticsSnapshot
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {

    // --- Posts ---
    @Query("SELECT * FROM posts ORDER BY createdTime DESC")
    fun getAllPosts(): Flow<List<Post>>

    @Query("SELECT * FROM posts WHERE id = :postId")
    suspend fun getPostById(postId: Int): Post?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: Post): Long

    @Update
    suspend fun updatePost(post: Post)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePostById(postId: Int)

    // --- Profiles ---
    @Query("SELECT * FROM profiles")
    fun getAllProfiles(): Flow<List<Profile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<Profile>)

    @Update
    suspend fun updateProfile(profile: Profile)

    @Query("UPDATE profiles SET isConnected = :connected WHERE platformId = :platformId")
    suspend fun updateConnectionState(platformId: String, connected: Boolean)

    // --- Analytics ---
    @Query("SELECT * FROM analytics_snapshots ORDER BY timestamp ASC")
    fun getAllAnalyticsSnapshots(): Flow<List<AnalyticsSnapshot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalyticsSnapshots(snapshots: List<AnalyticsSnapshot>)
}
