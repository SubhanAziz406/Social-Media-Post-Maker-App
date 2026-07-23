package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Post
import com.example.data.model.Profile
import com.example.data.model.AnalyticsSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Post::class, Profile::class, AnalyticsSnapshot::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "social_publisher_db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDatabase(database.postDao())
                    }
                }
            }

            suspend fun populateDatabase(dao: PostDao) {
                // Prepopulate Profiles
                val initialProfiles = listOf(
                    Profile(
                        platformId = "linkedin",
                        displayName = "Alex Reed (LinkedIn)",
                        handle = "in/alex-reed-dev",
                        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                        isConnected = true, // LinkedIn starts connected by default as requested!
                        followersCount = 4850,
                        postsCount = 42,
                        engagementRate = 5.8
                    ),
                    Profile(
                        platformId = "facebook",
                        displayName = "Alex Reed (Facebook)",
                        handle = "fb.com/alexreed.biz",
                        avatarUrl = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?auto=format&fit=crop&w=150&q=80",
                        isConnected = false, // Instantly connectable via UI
                        followersCount = 1820,
                        postsCount = 15,
                        engagementRate = 2.4
                    ),
                    Profile(
                        platformId = "instagram",
                        displayName = "Alex Reed (Instagram)",
                        handle = "@alex_creates",
                        avatarUrl = "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?auto=format&fit=crop&w=150&q=80",
                        isConnected = false, // Instantly connectable via UI
                        followersCount = 3280,
                        postsCount = 28,
                        engagementRate = 7.1
                    )
                )
                dao.insertProfiles(initialProfiles)

                // Prepopulate Analytics Snapshots (Past 5 days for rendering visual stats)
                val platformIds = listOf("linkedin", "facebook", "instagram")
                val dateLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
                val baseLikes = mapOf("linkedin" to 40, "facebook" to 15, "instagram" to 80)
                val baseViews = mapOf("linkedin" to 300, "facebook" to 110, "instagram" to 420)

                val list = mutableListOf<AnalyticsSnapshot>()
                for (pId in platformIds) {
                    val viewsBase = baseViews[pId] ?: 200
                    val likesBase = baseLikes[pId] ?: 20
                    for (i in dateLabels.indices) {
                        val day = dateLabels[i]
                        val viewsModifier = (i * 15) - (if (i % 2 == 0) 10 else 0)
                        val likesModifier = (i * 4) + (if (i == 4) 8 else 0)
                        list.add(
                            AnalyticsSnapshot(
                                platformId = pId,
                                dateLabel = day,
                                views = viewsBase + viewsModifier,
                                likes = likesBase + likesModifier,
                                comments = (likesBase / 5) + (i / 2),
                                shares = (likesBase / 8)
                            )
                        )
                    }
                }
                dao.insertAnalyticsSnapshots(list)

                // Prepopulate a sample post
                val initialPost = Post(
                    topic = "Jetpack Compose Ecosystem growth",
                    draftText = "Draft: Let's discuss why Jetpack Compose is transforming modern Android development.",
                    approvedText = "🚀 Jetpack Compose has completely revolutionized Android UI development! Over 80% of top 1000 apps are now using it.\n\nConsistency, declarative reactivity, and seamless integration make Kotlin-based UI absolute bliss. What is your favorite modifier?\n\n#AndroidDev #Kotlin #JetpackCompose",
                    isProfessional = true,
                    status = "PUBLISHED",
                    publishedTime = System.currentTimeMillis() - 3600000,
                    postToLinkedIn = true,
                    postToFacebook = true,
                    postToInstagram = false
                )
                dao.insertPost(initialPost)
            }
        }
    }
}
