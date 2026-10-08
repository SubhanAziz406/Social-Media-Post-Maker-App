package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Post
import com.example.data.model.TrendingPostItem
import com.example.data.model.VisualPostType
import com.example.data.repository.SocialRepository
import com.example.notification.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VisualRecommendation(
    val visualType: VisualPostType,
    val headline: String,
    val reason: String,
    val engagementTip: String
)

class SocialViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SocialRepository
    private val prefs = application.getSharedPreferences("syncpost_prefs", Context.MODE_PRIVATE)
    private val notifPrefs = application.getSharedPreferences("linkedin_post_notification_prefs", Context.MODE_PRIVATE)

    val posts: StateFlow<List<Post>>

    // Current Profile Mode: "FREELANCING" vs "LEARNING"
    private val _currentProfileType = MutableStateFlow(prefs.getString("current_profile_type", "FREELANCING") ?: "FREELANCING")
    val currentProfileType: StateFlow<String> = _currentProfileType.asStateFlow()

    // Dual Independent Watermarks
    private val _freelanceWatermark = MutableStateFlow(
        prefs.getString("watermark_freelance", "@SubhanDev.Studio") ?: "@SubhanDev.Studio"
    )
    val freelanceWatermark: StateFlow<String> = _freelanceWatermark.asStateFlow()

    private val _learningWatermark = MutableStateFlow(
        prefs.getString("watermark_learning", "@CodeWithSubhan") ?: "@CodeWithSubhan"
    )
    val learningWatermark: StateFlow<String> = _learningWatermark.asStateFlow()

    // Current Visual Diagram Type
    private val _visualType = MutableStateFlow(VisualPostType.FLOWCHART)
    val visualType: StateFlow<VisualPostType> = _visualType.asStateFlow()

    // Multi-selection state for batch deleting posts
    private val _isBatchSelectMode = MutableStateFlow(false)
    val isBatchSelectMode: StateFlow<Boolean> = _isBatchSelectMode.asStateFlow()

    private val _selectedPostIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedPostIds: StateFlow<Set<Int>> = _selectedPostIds.asStateFlow()

    // Notification Scheduling Settings
    private val _freelanceNotifHour = MutableStateFlow(notifPrefs.getInt(NotificationScheduler.KEY_FREELANCE_HOUR, 9))
    val freelanceNotifHour: StateFlow<Int> = _freelanceNotifHour.asStateFlow()

    private val _freelanceNotifMinute = MutableStateFlow(notifPrefs.getInt(NotificationScheduler.KEY_FREELANCE_MINUTE, 0))
    val freelanceNotifMinute: StateFlow<Int> = _freelanceNotifMinute.asStateFlow()

    private val _freelanceNotifEnabled = MutableStateFlow(notifPrefs.getBoolean(NotificationScheduler.KEY_FREELANCE_ENABLED, true))
    val freelanceNotifEnabled: StateFlow<Boolean> = _freelanceNotifEnabled.asStateFlow()

    private val _learningNotifHour = MutableStateFlow(notifPrefs.getInt(NotificationScheduler.KEY_LEARNING_HOUR, 18))
    val learningNotifHour: StateFlow<Int> = _learningNotifHour.asStateFlow()

    private val _learningNotifMinute = MutableStateFlow(notifPrefs.getInt(NotificationScheduler.KEY_LEARNING_MINUTE, 0))
    val learningNotifMinute: StateFlow<Int> = _learningNotifMinute.asStateFlow()

    private val _learningNotifEnabled = MutableStateFlow(notifPrefs.getBoolean(NotificationScheduler.KEY_LEARNING_ENABLED, true))
    val learningNotifEnabled: StateFlow<Boolean> = _learningNotifEnabled.asStateFlow()

    // Post Composer State
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generatedText = MutableStateFlow("")
    val generatedText: StateFlow<String> = _generatedText.asStateFlow()

    private val _selectedTopic = MutableStateFlow("Delivering Next.js & AI Web app for client in 12 days")
    val selectedTopic: StateFlow<String> = _selectedTopic.asStateFlow()

    private val _customGeminiKey = MutableStateFlow(prefs.getString("gemini_key", "") ?: "")
    val customGeminiKey: StateFlow<String> = _customGeminiKey.asStateFlow()

    private val _postResultEvent = MutableStateFlow<String?>(null)
    val postResultEvent: StateFlow<String?> = _postResultEvent.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = SocialRepository(database.postDao())

        // Purge expired 30-day posts automatically on startup
        viewModelScope.launch(Dispatchers.IO) {
            repository.purgeExpiredPosts()
        }

        posts = repository.allPosts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initialize Notification Reminders
        NotificationScheduler.scheduleDailyReminders(application)
    }

    fun setProfileType(type: String) {
        _currentProfileType.value = type
        prefs.edit().putString("current_profile_type", type).apply()
        // Suggest a relevant topic
        if (type == "FREELANCING") {
            _selectedTopic.value = "Delivering Next.js & AI Web MVP for client in 12 days"
            _visualType.value = VisualPostType.FLOWCHART
        } else {
            _selectedTopic.value = "Full-Stack Web Dev & AI Engineer 2025 Roadmap"
            _visualType.value = VisualPostType.ROADMAP
        }
    }

    fun saveFreelanceWatermark(watermark: String) {
        val clean = watermark.trim().ifBlank { "@SubhanDev.Studio" }
        prefs.edit().putString("watermark_freelance", clean).apply()
        _freelanceWatermark.value = clean
    }

    fun saveLearningWatermark(watermark: String) {
        val clean = watermark.trim().ifBlank { "@CodeWithSubhan" }
        prefs.edit().putString("watermark_learning", clean).apply()
        _learningWatermark.value = clean
    }

    fun getActiveWatermark(): String {
        return if (_currentProfileType.value == "FREELANCING") {
            _freelanceWatermark.value
        } else {
            _learningWatermark.value
        }
    }

    fun getRecommendation(
        topic: String = _selectedTopic.value,
        profile: String = _currentProfileType.value
    ): VisualRecommendation {
        val t = topic.lowercase()
        return if (profile == "FREELANCING") {
            when {
                t.contains("price") || t.contains("pricing") || t.contains("hourly") || t.contains("retainer") ||
                t.contains("vs") || t.contains("benchmark") || t.contains("speed") || t.contains("roi") ||
                t.contains("metric") || t.contains("revenue") || t.contains("cost") || t.contains("bill") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.GRAPH,
                        headline = "Benchmark Comparison Graph",
                        reason = "Visual comparison graphs prove ROI and value-based outcomes, helping clients justify paying higher retainers.",
                        engagementTip = "Clients convert 2.8x faster when they see visual ROI data vs hourly claims."
                    )
                }
                t.contains("roadmap") || t.contains("phase") || t.contains("milestone") || t.contains("timeline") ||
                t.contains("launch") || t.contains("plan") || t.contains("stages") || t.contains("deliver") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.ROADMAP,
                        headline = "Client Delivery Milestone Roadmap",
                        reason = "Milestone roadmaps eliminate client anxiety by demonstrating predictable sprint deliverables.",
                        engagementTip = "Top founders save delivery roadmaps to benchmark their own project timelines."
                    )
                }
                t.contains("stack") || t.contains("tools") || t.contains("next") || t.contains("react") ||
                t.contains("ai") || t.contains("cheatsheet") || t.contains("tips") || t.contains("mistakes") ||
                t.contains("do") || t.contains("avoid") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.CHEATSHEET,
                        headline = "Tech Architecture Cheat Sheet",
                        reason = "Production DOs vs AVOIDs rules get the highest organic reposts from non-technical founders and CTOs on LinkedIn.",
                        engagementTip = "Has 3.4x higher share rate on LinkedIn engineering feeds."
                    )
                }
                t.contains("stat") || t.contains("insight") || t.contains("takeaway") || t.contains("lesson") ||
                (t.contains("mvp") && t.contains("day")) -> {
                    VisualRecommendation(
                        visualType = VisualPostType.INFOGRAPHIC,
                        headline = "Velocity & Outcome Infographic",
                        reason = "Highlights 3 key metrics that prove your freelance velocity and business impact.",
                        engagementTip = "Quick-scanning infographic cards grab immediate attention in LinkedIn feeds."
                    )
                }
                else -> {
                    VisualRecommendation(
                        visualType = VisualPostType.FLOWCHART,
                        headline = "Step-by-Step Architecture Flowchart",
                        reason = "Flowcharts are the #1 trending visual on LinkedIn right now for tech consultants and web developers.",
                        engagementTip = "Clients immediately understand execution logic without getting lost in code."
                    )
                }
            }
        } else {
            // INSTAGRAM & FACEBOOK: AUDIENCE EDUCATION & DAILY PROJECTS
            when {
                t.contains("roadmap") || t.contains("learn") || t.contains("path") || t.contains("guide") ||
                t.contains("beginner") || t.contains("2025") || t.contains("2026") || t.contains("fullstack") ||
                t.contains("developer") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.ROADMAP,
                        headline = "Step-by-Step Learning Roadmap",
                        reason = "Roadmaps are the #1 saved visual format on Instagram & Facebook. Tech followers save them to study.",
                        engagementTip = "Gets up to 4.8x more bookmarks & saves on Instagram and Facebook tech groups."
                    )
                }
                t.contains("how") || t.contains("agent") || t.contains("workflow") || t.contains("under the hood") ||
                t.contains("loop") || t.contains("architecture") || t.contains("system") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.FLOWCHART,
                        headline = "Visual Execution Flowchart",
                        reason = "Flowcharts are the best format to teach followers complex logic (e.g. AI agent loops, auth flows).",
                        engagementTip = "Followers grasp the entire mental model in seconds, boosting shares and comments."
                    )
                }
                t.contains("vs") || t.contains("compare") || t.contains("comparison") || t.contains("benchmark") ||
                t.contains("rust") || t.contains("performance") || t.contains("speed") || t.contains("python") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.GRAPH,
                        headline = "Side-by-Side Performance Graph",
                        reason = "Clear visual charts stop the feed scroll on Instagram & Facebook and spark high-engagement debates in comments.",
                        engagementTip = "Triggers discussion and comments, pushing your post onto the Explore algorithm."
                    )
                }
                t.contains("cheatsheet") || t.contains("clean code") || t.contains("tips") || t.contains("rules") ||
                t.contains("syntax") || t.contains("do") || t.contains("avoid") || t.contains("practice") -> {
                    VisualRecommendation(
                        visualType = VisualPostType.CHEATSHEET,
                        headline = "Clean Code & Best Practices Cheat Sheet",
                        reason = "Cheat sheets are viral magnets on Instagram: followers save them for reference during hackathons or coding.",
                        engagementTip = "Consistently achieves the highest save-to-reach ratio across all tech visual types."
                    )
                }
                else -> {
                    VisualRecommendation(
                        visualType = VisualPostType.INFOGRAPHIC,
                        headline = "Bite-Sized Key Takeaways Infographic",
                        reason = "3 simple visual takeaways make it effortless for followers to learn a new concept from your daily projects.",
                        engagementTip = "Perfect for single posts and carousel slides on Instagram and Facebook."
                    )
                }
            }
        }
    }

    fun setVisualType(type: VisualPostType) {
        _visualType.value = type
    }

    fun generatePostWithSelectedType(chosenType: VisualPostType) {
        _visualType.value = chosenType
        generatePost()
    }

    fun updateSelectedTopic(topic: String) {
        _selectedTopic.value = topic
    }

    fun updateGeneratedText(text: String) {
        _generatedText.value = text
    }

    fun saveGeminiKey(key: String) {
        prefs.edit().putString("gemini_key", key).apply()
        _customGeminiKey.value = key
    }

    fun clearPostResultEvent() {
        _postResultEvent.value = null
    }

    // --- AI Post Generation & Visual Card Builder ---
    fun generatePost() {
        val topic = _selectedTopic.value.ifBlank { "Modern Web Development & AI Architecture" }
        viewModelScope.launch(Dispatchers.IO) {
            _isGenerating.value = true
            try {
                val output = repository.generatePost(
                    topic = topic,
                    profileType = _currentProfileType.value,
                    visualType = _visualType.value,
                    customKey = _customGeminiKey.value
                )
                _generatedText.value = output

                // Automatically save generated post into 30-day persistent storage
                val newPost = Post(
                    topic = topic,
                    draftText = topic,
                    approvedText = output,
                    status = "SAVED_LIBRARY",
                    postToLinkedIn = true,
                    profileType = _currentProfileType.value,
                    visualType = _visualType.value.key,
                    watermarkText = getActiveWatermark()
                )
                repository.insertPost(newPost)
                _postResultEvent.value = "✨ Post generated with ${_visualType.value.displayName} and saved to 30-day library!"
            } catch (e: Exception) {
                _generatedText.value = "Failed to generate post: ${e.message}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun useTrendingTemplate(item: TrendingPostItem) {
        setProfileType(item.profileType)
        _selectedTopic.value = item.suggestedTopic
        _visualType.value = item.recommendedVisualType
        _generatedText.value = item.postContent

        // Automatically save to 30-day library
        viewModelScope.launch(Dispatchers.IO) {
            val newPost = Post(
                topic = item.suggestedTopic,
                draftText = item.hookText,
                approvedText = item.postContent,
                status = "SAVED_LIBRARY",
                postToLinkedIn = true,
                profileType = item.profileType,
                visualType = item.recommendedVisualType.key,
                watermarkText = getActiveWatermark()
            )
            repository.insertPost(newPost)
        }

        _postResultEvent.value = "🚀 Loaded '${item.title}' with ${item.recommendedVisualType.displayName}!"
    }

    // --- Single and Multi-Select Batch Deletion ---
    fun toggleBatchSelectMode() {
        _isBatchSelectMode.value = !_isBatchSelectMode.value
        _selectedPostIds.value = emptySet()
    }

    fun togglePostSelection(postId: Int) {
        val current = _selectedPostIds.value.toMutableSet()
        if (current.contains(postId)) {
            current.remove(postId)
        } else {
            current.add(postId)
        }
        _selectedPostIds.value = current
    }

    fun selectAllPosts(ids: List<Int>) {
        _selectedPostIds.value = ids.toSet()
    }

    fun clearPostSelection() {
        _selectedPostIds.value = emptySet()
        _isBatchSelectMode.value = false
    }

    fun deletePost(postId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePost(postId)
            _postResultEvent.value = "🗑️ Post deleted successfully."
        }
    }

    fun deleteSelectedPosts() {
        val idsToDelete = _selectedPostIds.value.toList()
        if (idsToDelete.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePostsByIds(idsToDelete)
            _selectedPostIds.value = emptySet()
            _isBatchSelectMode.value = false
            _postResultEvent.value = "🗑️ Deleted ${idsToDelete.size} post(s)."
        }
    }

    // --- Daily Notification Settings ---
    fun updateFreelanceNotificationSettings(enabled: Boolean, hour: Int, minute: Int) {
        notifPrefs.edit()
            .putBoolean(NotificationScheduler.KEY_FREELANCE_ENABLED, enabled)
            .putInt(NotificationScheduler.KEY_FREELANCE_HOUR, hour)
            .putInt(NotificationScheduler.KEY_FREELANCE_MINUTE, minute)
            .apply()
        _freelanceNotifEnabled.value = enabled
        _freelanceNotifHour.value = hour
        _freelanceNotifMinute.value = minute

        NotificationScheduler.scheduleDailyReminders(getApplication())
        _postResultEvent.value = "🔔 Freelance daily suggestion scheduled for %02d:%02d".format(hour, minute)
    }

    fun updateLearningNotificationSettings(enabled: Boolean, hour: Int, minute: Int) {
        notifPrefs.edit()
            .putBoolean(NotificationScheduler.KEY_LEARNING_ENABLED, enabled)
            .putInt(NotificationScheduler.KEY_LEARNING_HOUR, hour)
            .putInt(NotificationScheduler.KEY_LEARNING_MINUTE, minute)
            .apply()
        _learningNotifEnabled.value = enabled
        _learningNotifHour.value = hour
        _learningNotifMinute.value = minute

        NotificationScheduler.scheduleDailyReminders(getApplication())
        _postResultEvent.value = "🔔 Learning daily roadmap suggestion scheduled for %02d:%02d".format(hour, minute)
    }

    fun testNotification(profileType: String) {
        NotificationScheduler.triggerTestNotification(getApplication(), profileType)
        _postResultEvent.value = "📲 Test notification sent for ${if (profileType == "FREELANCING") "Freelancing" else "Learning"}!"
    }
}
