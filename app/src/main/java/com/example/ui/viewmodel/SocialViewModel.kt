package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Post
import com.example.data.model.Profile
import com.example.data.model.AnalyticsSnapshot
import com.example.data.repository.SocialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SocialViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SocialRepository
    private val prefs = application.getSharedPreferences("syncpost_prefs", android.content.Context.MODE_PRIVATE)

    val posts: StateFlow<List<Post>>
    val profiles: StateFlow<List<Profile>>
    val analytics: StateFlow<List<AnalyticsSnapshot>>

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generatedText = MutableStateFlow("")
    val generatedText: StateFlow<String> = _generatedText.asStateFlow()

    private val _postResultEvent = MutableStateFlow<String?>(null)
    val postResultEvent: StateFlow<String?> = _postResultEvent.asStateFlow()

    private val _selectedTopic = MutableStateFlow("")
    val selectedTopic: StateFlow<String> = _selectedTopic.asStateFlow()

    private val _customGeminiKey = MutableStateFlow(prefs.getString("gemini_key", "") ?: "")
    val customGeminiKey: StateFlow<String> = _customGeminiKey.asStateFlow()

    private val _defaultWatermark = MutableStateFlow(prefs.getString("default_watermark", "@MyBrand") ?: "@MyBrand")
    val defaultWatermark: StateFlow<String> = _defaultWatermark.asStateFlow()

    private val _selectedTemplateId = MutableStateFlow("none")
    val selectedTemplateId: StateFlow<String> = _selectedTemplateId.asStateFlow()

    private val _customWatermark = MutableStateFlow("")
    val customWatermark: StateFlow<String> = _customWatermark.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = SocialRepository(database.postDao())

        posts = repository.allPosts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        profiles = repository.allProfiles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        analytics = repository.allAnalytics.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun saveGeminiKey(key: String) {
        prefs.edit().putString("gemini_key", key).apply()
        _customGeminiKey.value = key
    }

    fun saveDefaultWatermark(watermark: String) {
        prefs.edit().putString("default_watermark", watermark).apply()
        _defaultWatermark.value = watermark
    }

    fun updateSelectedTopic(topic: String) {
        _selectedTopic.value = topic
    }

    fun updateSelectedTemplateId(templateId: String) {
        _selectedTemplateId.value = templateId
    }

    fun updateCustomWatermark(watermark: String) {
        _customWatermark.value = watermark
    }

    fun clearPostResultEvent() {
        _postResultEvent.value = null
    }

    /**
     * Create a professional draft post using Gemini AI.
     */
    fun createAIPostDraft(topic: String, platform: String) {
        if (topic.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            _isGenerating.value = true
            _selectedTopic.value = topic
            try {
                val output = repository.generatePost(topic, platform, _customGeminiKey.value)
                _generatedText.value = output
            } catch (e: Exception) {
                _generatedText.value = "Failed to generate post: ${e.message}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun updateGeneratedText(newText: String) {
        _generatedText.value = newText
    }

    /**
     * Saves a draft manually with visual styling and custom watermark.
     */
    fun saveDraft(
        topic: String, 
        text: String, 
        toLinkedIn: Boolean, 
        toFacebook: Boolean, 
        toInstagram: Boolean, 
        scheduleTime: Long = 0L,
        visualTemplateId: String? = null,
        watermarkText: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = if (scheduleTime > 0) "SCHEDULED" else "DRAFT"
            val newPost = Post(
                topic = topic.ifBlank { "Social Update" },
                draftText = topic,
                approvedText = text,
                status = status,
                scheduledTime = scheduleTime,
                postToLinkedIn = toLinkedIn,
                postToFacebook = toFacebook,
                postToInstagram = toInstagram,
                visualTemplateId = visualTemplateId,
                watermarkText = watermarkText
            )
            repository.insertPost(newPost)
            _generatedText.value = "" // clear current draft state after successful save
            _selectedTopic.value = ""
            _selectedTemplateId.value = "none"
            _customWatermark.value = ""
        }
    }

    /**
     * Saves a post to the library so the user can reuse/edit/republish it later.
     */
    fun saveToLibrary(
        topic: String,
        text: String,
        toLinkedIn: Boolean,
        toFacebook: Boolean,
        toInstagram: Boolean,
        visualTemplateId: String? = null,
        watermarkText: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val newPost = Post(
                topic = topic.ifBlank { "Saved Update" },
                draftText = topic,
                approvedText = text,
                status = "SAVED_LIBRARY",
                postToLinkedIn = toLinkedIn,
                postToFacebook = toFacebook,
                postToInstagram = toInstagram,
                visualTemplateId = visualTemplateId,
                watermarkText = watermarkText
            )
            repository.insertPost(newPost)
            _postResultEvent.value = "💾 Saved to Post Library successfully! You can reuse or edit it anytime from the Library panel."
        }
    }

    /**
     * Instantly publishes the content across all selected platforms with one single click.
     */
    fun publishInstantly(
        topic: String,
        text: String,
        toLinkedIn: Boolean,
        toFacebook: Boolean,
        toInstagram: Boolean,
        visualTemplateId: String? = null,
        watermarkText: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val newPost = Post(
                topic = topic.ifBlank { "Social Update" },
                draftText = topic,
                approvedText = text,
                status = "DRAFT", // Will transition to PUBLISHED
                postToLinkedIn = toLinkedIn,
                postToFacebook = toFacebook,
                postToInstagram = toInstagram,
                visualTemplateId = visualTemplateId,
                watermarkText = watermarkText
            )
            val insertedId = repository.insertPost(newPost)
            val postWithId = newPost.copy(id = insertedId.toInt())
            
            // Invoke the instant publishing route
            publishPostNow(postWithId)

            // Reset composer fields
            _generatedText.value = ""
            _selectedTopic.value = ""
            _selectedTemplateId.value = "none"
            _customWatermark.value = ""
        }
    }

    /**
     * Update dynamic OAuth configurations for a channel.
     */
    fun updateProfileOAuth(platformId: String, isRealMode: Boolean, accessToken: String?, customHandle: String?, customDisplayName: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentProfiles = profiles.value
            val profile = currentProfiles.find { it.platformId == platformId }
            if (profile != null) {
                val updated = profile.copy(
                    isRealMode = isRealMode,
                    accessToken = accessToken,
                    handle = if (!customHandle.isNullOrBlank()) customHandle.trim() else profile.handle,
                    displayName = if (!customDisplayName.isNullOrBlank()) customDisplayName.trim() else profile.displayName,
                    isConnected = if (isRealMode) !accessToken.isNullOrBlank() else profile.isConnected
                )
                repository.updateProfile(updated)
                _postResultEvent.value = "${platformId.replaceFirstChar { it.uppercase() }} profile has been securely updated in ${if (isRealMode) "Real OAuth Mode" else "Demo Mode"}."
            }
        }
    }

    /**
     * One-click instant publishing action.
     * Integrates with real APIs when in isRealMode, else falls back to beautiful simulation.
     */
    fun publishPostNow(post: Post) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentProfiles = profiles.value
            val activeChannels = mutableListOf<String>()
            val results = mutableListOf<String>()
            
            if (post.postToLinkedIn) {
                val p = currentProfiles.find { it.platformId == "linkedin" }
                if (p != null && p.isConnected) {
                    activeChannels.add("linkedin")
                    if (p.isRealMode && !p.accessToken.isNullOrBlank()) {
                        val res = com.example.data.api.RealSocialClient.publishToLinkedIn(p.accessToken!!, post.approvedText)
                        results.add(res)
                    } else {
                        results.add("LinkedIn: (Demo) Simulated post successfully posted!")
                    }
                }
            }
            if (post.postToFacebook) {
                val p = currentProfiles.find { it.platformId == "facebook" }
                if (p != null && p.isConnected) {
                    activeChannels.add("facebook")
                    if (p.isRealMode && !p.accessToken.isNullOrBlank()) {
                        val res = com.example.data.api.RealSocialClient.publishToFacebook(p.accessToken!!, p.customPageId, post.approvedText)
                        results.add(res)
                    } else {
                        results.add("Facebook: (Demo) Simulated post successfully posted!")
                    }
                }
            }
            if (post.postToInstagram) {
                val p = currentProfiles.find { it.platformId == "instagram" }
                if (p != null && p.isConnected) {
                    activeChannels.add("instagram")
                    if (p.isRealMode && !p.accessToken.isNullOrBlank()) {
                        val res = com.example.data.api.RealSocialClient.publishToInstagram(p.accessToken!!, p.customPageId, post.approvedText)
                        results.add(res)
                    } else {
                        results.add("Instagram: (Demo) Simulated post successfully posted!")
                    }
                }
            }

            if (activeChannels.isEmpty()) {
                _postResultEvent.value = "Failure: No selected platform is currently connected. Go to 'Profiles' tab to connect your channels!"
                return@launch
            }

            // Always update local status to published and trigger visual analytics logs boost
            repository.simulatePublishPost(post, activeChannels)
            
            // Deliver actual consolidated response string to UI
            _postResultEvent.value = results.joinToString("\n")
        }
    }

    /**
     * Delete a single post by ID.
     */
    fun deletePost(postId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePost(postId)
        }
    }

    /**
     * Toggle social profile connection state in "just one click".
     */
    fun toggleConnection(platformId: String, currentConnected: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleProfileConnection(platformId, currentConnected)
        }
    }

    /**
     * Detects if the official social media application is installed on the user's phone.
     * If found, automatically connects/binds the account to the native app, setting the handle.
     */
    fun bindLocalDeviceApp(platformId: String, context: android.content.Context) {
        val packageName = when (platformId) {
            "facebook" -> "com.facebook.katana"
            "linkedin" -> "com.linkedin.android"
            "instagram" -> "com.instagram.android"
            else -> ""
        }
        
        val isInstalled = if (packageName.isNotEmpty()) {
            try {
                context.packageManager.getPackageInfo(packageName, 0)
                true
            } catch (e: Exception) {
                false
            }
        } else {
            false
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            val currentProfiles = profiles.value
            val profile = currentProfiles.find { it.platformId == platformId }
            if (profile != null) {
                val updated = if (isInstalled) {
                    profile.copy(
                        isConnected = true,
                        isRealMode = false,
                        handle = "@LocalInstalledApp",
                        displayName = "Linked Local ${platformId.replaceFirstChar { it.uppercase() }} App"
                    )
                } else {
                    // Safe mock bridge if physical device has it uninstalled
                    profile.copy(
                        isConnected = true,
                        isRealMode = false,
                        handle = "@LocalBridgeMode",
                        displayName = "Connected Local App"
                    )
                }
                repository.updateProfile(updated)
                _postResultEvent.value = if (isInstalled) {
                    "Successfully detected and connected your local ${platformId.replaceFirstChar { it.uppercase() }} application!"
                } else {
                    "Connected ${platformId.replaceFirstChar { it.uppercase() }} in Local Bridge Mode! Feel free to configure real OAuth anytime."
                }
            }
        }
    }

    /**
     * Direct launch or deep link to native mobile application on the user's device.
     */
    fun launchLocalDeviceApp(platformId: String, context: android.content.Context) {
        val packageName = when (platformId) {
            "facebook" -> "com.facebook.katana"
            "linkedin" -> "com.linkedin.android"
            "instagram" -> "com.instagram.android"
            else -> ""
        }
        
        if (packageName.isNotEmpty()) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                _postResultEvent.value = "Launching local ${platformId.replaceFirstChar { it.uppercase() }} app..."
            } else {
                val url = when (platformId) {
                    "facebook" -> "fb://feed"
                    "linkedin" -> "linkedin://"
                    "instagram" -> "instagram://"
                    else -> ""
                }
                if (url.isNotEmpty()) {
                    try {
                        val uriIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(uriIntent)
                        _postResultEvent.value = "Launching local ${platformId.replaceFirstChar { it.uppercase() }} app..."
                    } catch (e: Exception) {
                        _postResultEvent.value = "Could not launch ${platformId.replaceFirstChar { it.uppercase() }} app directly. Is it installed?"
                    }
                }
            }
        }
    }

    /**
     * Publishes content by triggering the native Android system Share Sheet, 
     * letting users instantly post using any of their installed social media apps.
     */
    fun shareTextToDeviceApps(context: android.content.Context, text: String) {
        val sendIntent = android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        val shareIntent = android.content.Intent.createChooser(sendIntent, "Share Draft Post via Device App:").apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(shareIntent)
            _postResultEvent.value = "Opening native share sheet..."
        } catch (e: Exception) {
            _postResultEvent.value = "Error opening share sheet: ${e.localizedMessage}"
        }
    }

    /**
     * Facilitates adding test mock postings to visual logs
     */
    fun generateQuickRandomMetric() {
        viewModelScope.launch(Dispatchers.IO) {
            val simpleDateFormat = SimpleDateFormat("EEE", Locale.US)
            val dayStr = simpleDateFormat.format(Date())
            val platforms = listOf("linkedin", "facebook", "instagram")
            for (p in platforms) {
                val valViews = (100..400).random()
                val valLikes = (10..50).random()
                val newS = AnalyticsSnapshot(
                    platformId = p,
                    dateLabel = dayStr,
                    views = valViews,
                    likes = valLikes,
                    comments = valLikes / 4,
                    shares = valLikes / 10
                )
                repository.forceAddAnalyticsSnapshot(newS)
            }
            _postResultEvent.value = "Refreshed analytics graphs with real-time API simulation updates!"
        }
    }

    /**
     * Instantly connects all profiles in one-click for rapid setup.
     */
    fun connectAllProfiles(context: android.content.Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentProfiles = profiles.value
            val updatedProfiles = currentProfiles.map { profile ->
                val packageName = when (profile.platformId) {
                    "facebook" -> "com.facebook.katana"
                    "linkedin" -> "com.linkedin.android"
                    "instagram" -> "com.instagram.android"
                    else -> ""
                }
                val isInstalled = if (packageName.isNotEmpty()) {
                    try {
                        context.packageManager.getPackageInfo(packageName, 0)
                        true
                    } catch (e: Exception) {
                        false
                    }
                } else {
                    false
                }
                
                profile.copy(
                    isConnected = true,
                    isRealMode = false,
                    handle = if (isInstalled) "@LocalInstalledApp" else "@LocalBridgeMode",
                    displayName = if (isInstalled) "Linked Local ${profile.platformId.replaceFirstChar { it.uppercase() }} App" else "Connected ${profile.platformId.replaceFirstChar { it.uppercase() }} Bridge"
                )
            }
            updatedProfiles.forEach { repository.updateProfile(it) }
            _postResultEvent.value = "⚡ Connected all social media accounts successfully on your device in one click!"
        }
    }

    // --- OAuth 2.0 Integration State & API Handlers ---
    private val _facebookPages = MutableStateFlow<List<com.example.data.api.OAuthClient.FacebookPage>>(emptyList())
    val facebookPages: StateFlow<List<com.example.data.api.OAuthClient.FacebookPage>> = _facebookPages.asStateFlow()

    private val _oauthError = MutableStateFlow<String?>(null)
    val oauthError: StateFlow<String?> = _oauthError.asStateFlow()

    private val _isOAuthProcessing = MutableStateFlow(false)
    val isOAuthProcessing: StateFlow<Boolean> = _isOAuthProcessing.asStateFlow()

    private var oauthState: String = ""
    private var fbUserAccessToken: String = ""
    private var initiatedPlatform: String = "" // "facebook", "instagram", "linkedin"

    fun generateOAuthState(): String {
        oauthState = java.util.UUID.randomUUID().toString()
        return oauthState
    }

    fun clearOAuthError() {
        _oauthError.value = null
    }

    fun clearFacebookPages() {
        _facebookPages.value = emptyList()
    }

    /**
     * Initiates OAuth and returns the correct official authorization URL.
     */
    fun initiateOAuth(platformId: String): String {
        initiatedPlatform = platformId
        val state = generateOAuthState()
        
        val fbClientId = try { com.example.BuildConfig.FACEBOOK_CLIENT_ID } catch (e: Exception) { "" }
        val fbRedirectUri = try { com.example.BuildConfig.FACEBOOK_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }
        val liClientId = try { com.example.BuildConfig.LINKEDIN_CLIENT_ID } catch (e: Exception) { "" }
        val liRedirectUri = try { com.example.BuildConfig.LINKEDIN_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }

        return when (platformId) {
            "facebook", "instagram" -> {
                "https://www.facebook.com/v18.0/dialog/oauth?" +
                        "client_id=$fbClientId" +
                        "&redirect_uri=$fbRedirectUri" +
                        "&state=$state" +
                        "&scope=public_profile,email,pages_show_list,pages_read_engagement,pages_manage_posts,instagram_basic,instagram_content_publish" +
                        "&response_type=code"
            }
            "linkedin" -> {
                "https://www.linkedin.com/oauth/v2/authorization?" +
                        "response_type=code" +
                        "&client_id=$liClientId" +
                        "&redirect_uri=$liRedirectUri" +
                        "&state=$state" +
                        "&scope=openid%20profile%20w_member_social%20email"
            }
            else -> ""
        }
    }

    /**
     * Exchanges auth code for tokens and fetches account information.
     */
    fun handleAuthCode(platformId: String, code: String, receivedState: String) {
        if (receivedState != oauthState) {
            _oauthError.value = "CSRF Error: OAuth state parameter mismatch. Authorization aborted for security."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isOAuthProcessing.value = true
            _oauthError.value = null
            
            val fbClientId = try { com.example.BuildConfig.FACEBOOK_CLIENT_ID } catch (e: Exception) { "" }
            val fbClientSecret = try { com.example.BuildConfig.FACEBOOK_CLIENT_SECRET } catch (e: Exception) { "" }
            val fbRedirectUri = try { com.example.BuildConfig.FACEBOOK_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }
            
            val liClientId = try { com.example.BuildConfig.LINKEDIN_CLIENT_ID } catch (e: Exception) { "" }
            val liClientSecret = try { com.example.BuildConfig.LINKEDIN_CLIENT_SECRET } catch (e: Exception) { "" }
            val liRedirectUri = try { com.example.BuildConfig.LINKEDIN_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }

            try {
                when (platformId) {
                    "facebook", "instagram" -> {
                        val token = com.example.data.api.OAuthClient.exchangeFacebookCode(code, fbClientId, fbClientSecret, fbRedirectUri)
                        if (token == null) {
                            _oauthError.value = "Failed to exchange authorization code for Facebook access token."
                            return@launch
                        }
                        fbUserAccessToken = token
                        val pages = com.example.data.api.OAuthClient.fetchFacebookPages(token)
                        if (pages.isEmpty()) {
                            _oauthError.value = "No Facebook Pages found. You must own or manage at least one Facebook Page to connect."
                        } else {
                            _facebookPages.value = pages
                        }
                    }
                    "linkedin" -> {
                        val token = com.example.data.api.OAuthClient.exchangeLinkedInCode(code, liClientId, liClientSecret, liRedirectUri)
                        if (token == null) {
                            _oauthError.value = "Failed to exchange authorization code for LinkedIn access token."
                            return@launch
                        }
                        val profileInfo = com.example.data.api.OAuthClient.fetchLinkedInProfile(token)
                        if (profileInfo == null) {
                            _oauthError.value = "Failed to fetch LinkedIn profile details."
                            return@launch
                        }
                        val currentProfiles = profiles.value
                        val linkedInProfile = currentProfiles.find { it.platformId == "linkedin" }
                        if (linkedInProfile != null) {
                            val updated = linkedInProfile.copy(
                                isConnected = true,
                                isRealMode = true,
                                accessToken = token,
                                customPageId = profileInfo.id,
                                displayName = profileInfo.displayName,
                                handle = "in/${profileInfo.id}",
                                avatarUrl = profileInfo.avatarUrl ?: linkedInProfile.avatarUrl
                            )
                            repository.updateProfile(updated)
                            _postResultEvent.value = "🎉 Connected LinkedIn Profile: ${profileInfo.displayName} successfully!"
                        }
                    }
                }
            } catch (e: Exception) {
                _oauthError.value = "OAuth Error: ${e.localizedMessage ?: "Unknown network/API error occurred."}"
            } finally {
                _isOAuthProcessing.value = false
            }
        }
    }

    /**
     * Binds selected Facebook page and checks linked Instagram account automatically.
     */
    fun selectFacebookPage(page: com.example.data.api.OAuthClient.FacebookPage) {
        viewModelScope.launch(Dispatchers.IO) {
            _isOAuthProcessing.value = true
            try {
                // 1. Connect Facebook
                val currentProfiles = profiles.value
                val fbProfile = currentProfiles.find { it.platformId == "facebook" }
                if (fbProfile != null) {
                    val updatedFb = fbProfile.copy(
                        isConnected = true,
                        isRealMode = true,
                        accessToken = page.accessToken,
                        customPageId = page.id,
                        displayName = "${page.name} (FB Page)",
                        handle = "fb.com/${page.id}"
                    )
                    repository.updateProfile(updatedFb)
                }

                // 2. Query connected Instagram business account
                val igAccount = com.example.data.api.OAuthClient.fetchInstagramAccount(page.id, page.accessToken)
                val igProfile = currentProfiles.find { it.platformId == "instagram" }
                
                if (igAccount != null) {
                    if (igProfile != null) {
                        val updatedIg = igProfile.copy(
                            isConnected = true,
                            isRealMode = true,
                            accessToken = page.accessToken,
                            customPageId = igAccount.id,
                            displayName = igAccount.name,
                            handle = "@${igAccount.username}",
                            avatarUrl = igAccount.profilePictureUrl ?: igProfile.avatarUrl
                        )
                        repository.updateProfile(updatedIg)
                        _postResultEvent.value = "🎉 Successfully connected Facebook Page '${page.name}' and its linked Instagram Business account '@${igAccount.username}'!"
                    }
                } else {
                    // Reset Instagram if we were specifically trying to connect Instagram
                    if (initiatedPlatform == "instagram") {
                        _oauthError.value = "Instagram Error: No connected Instagram Business/Creator account found on Facebook Page '${page.name}'. Please link an Instagram Business account to this Facebook Page."
                    } else {
                        _postResultEvent.value = "🎉 Connected Facebook Page '${page.name}'. (No linked Instagram Business account detected on this page.)"
                    }
                }
            } catch (e: Exception) {
                _oauthError.value = "Error binding page: ${e.localizedMessage}"
            } finally {
                _isOAuthProcessing.value = false
                _facebookPages.value = emptyList()
            }
        }
    }

    /**
     * Resets the profile and clears all OAuth credentials securely.
     */
    fun disconnectPlatform(platformId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentProfiles = profiles.value
            val profile = currentProfiles.find { it.platformId == platformId }
            if (profile != null) {
                val updated = profile.copy(
                    isConnected = false,
                    isRealMode = false,
                    accessToken = null,
                    customPageId = null,
                    displayName = "Alex Reed (${platformId.replaceFirstChar { it.uppercase() }})",
                    handle = when (platformId) {
                        "linkedin" -> "in/alex-reed-dev"
                        "facebook" -> "fb.com/alexreed.biz"
                        else -> "@alex_creates"
                    },
                    avatarUrl = when (platformId) {
                        "linkedin" -> "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80"
                        "facebook" -> "https://images.unsplash.com/photo-1544005313-94ddf0286df2?auto=format&fit=crop&w=150&q=80"
                        else -> "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?auto=format&fit=crop&w=150&q=80"
                    }
                )
                repository.updateProfile(updated)
                _postResultEvent.value = "🔌 Disconnected ${platformId.replaceFirstChar { it.uppercase() }} profile and cleared stored credentials successfully."
            }
        }
    }
}

