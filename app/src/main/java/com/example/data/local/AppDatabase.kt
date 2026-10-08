package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Post::class], version = 4, exportSchema = false)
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
                    "linkedin_posts_db"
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
                // Prepopulate initial sample post
                val initialPost = Post(
                    topic = "How I Delivered an AI Web App for a Client in 12 Days",
                    draftText = "Clients don't care how many hours you code. They care about velocity and business outcomes.",
                    approvedText = """
                        Clients don't care how many hours you code. They care about velocity and business outcomes.

                        Last week, I shipped a full-stack Web & AI MVP for a SaaS founder in just 12 days. Here is the exact delivery flowchart I used to cut project timelines in half:

                        1️⃣ Scope Lockdown — Narrowing down to the ONE core problem that generates customer revenue.
                        2️⃣ Architecture Pipeline — Pre-built Next.js frontend + FastAPI + Supabase backend.
                        3️⃣ AI Model Integration — Integrating Gemini 2.5 Flash for sub-second responses and low token cost.
                        4️⃣ Production Polish & CI/CD — Automated deployment on Vercel.

                        The result? The client launched 3 weeks ahead of schedule and signed up their first 12 paying users on day one.

                        If you're building a web platform or integrating AI into your workflow, drop a comment or DM me! 🚀

                        #Freelancing #WebDevelopment #AI #ClientSuccess #TechConsulting
                    """.trimIndent(),
                    status = "SAVED_LIBRARY",
                    postToLinkedIn = true,
                    profileType = "FREELANCING",
                    visualType = "flowchart",
                    watermarkText = "@FreelanceDev.Studio"
                )
                dao.insertPost(initialPost)
            }
        }
    }
}
