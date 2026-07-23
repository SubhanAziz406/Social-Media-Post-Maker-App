package com.example.data.api

import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object RealSocialClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val TAG = "RealSocialClient"

    /**
     * Publishes text content to Facebook Graph API.
     * Uses custom Access Token and Page ID. If Page ID is empty, posts to "me/feed".
     */
    fun publishToFacebook(accessToken: String, customPageId: String?, text: String): String {
        val pageId = if (!customPageId.isNullOrBlank()) customPageId.trim() else "me"
        val url = "https://graph.facebook.com/v18.0/$pageId/feed"

        val formBody = okhttp3.FormBody.Builder()
            .add("message", text)
            .add("access_token", accessToken)
            .build()

        val request = Request.Builder()
            .url(url)
            .post(formBody)
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val id = json.optString("id", "unknown")
                    "Success: Published to Facebook! Post ID: $id"
                } else {
                    Log.e(TAG, "Facebook API failure: $bodyStr")
                    val errorMsg = try {
                        JSONObject(bodyStr).getJSONObject("error").getString("message")
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    "Facebook Error: $errorMsg"
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Network error posting to Facebook", e)
            "Facebook Network Error: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    /**
     * Publishes text content to LinkedIn.
     * First resolves user's URN id from v2/me, then does ugcPosts to publish.
     */
    fun publishToLinkedIn(accessToken: String, text: String): String {
        // Step 1: Resolve URN
        val meRequest = Request.Builder()
            .url("https://api.linkedin.com/v2/me")
            .header("Authorization", "Bearer $accessToken")
            .header("X-Restli-Protocol-Version", "2.0.0")
            .get()
            .build()

        val userUrn: String
        try {
            client.newCall(meRequest).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val id = json.optString("id", "")
                    if (id.isEmpty()) {
                        return "LinkedIn Error: Could not resolve profile ID."
                    }
                    userUrn = "urn:li:person:$id"
                } else {
                    Log.e(TAG, "LinkedIn Me API failed: $bodyStr")
                    val errorMsg = try {
                        JSONObject(bodyStr).getString("message")
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    return "LinkedIn Auth Error: $errorMsg"
                }
            }
        } catch (e: IOException) {
            return "LinkedIn Network Error: ${e.localizedMessage ?: "Unknown error"}"
        }

        // Step 2: Post share using Resolved URN
        val shareUrl = "https://api.linkedin.com/v2/ugcPosts"
        val mediaType = "application/json; charset=utf-8".toMediaType()

        // Create the standard LinkedIn UGC post payload
        val payload = JSONObject().apply {
            put("author", userUrn)
            put("lifecycleState", "PUBLISHED")
            
            val shareContent = JSONObject().apply {
                val shareCommentary = JSONObject().apply {
                    put("text", text)
                }
                put("shareCommentary", shareCommentary)
                put("shareMediaCategory", "NONE")
            }
            
            val specificContent = JSONObject().apply {
                put("com.linkedin.ugc.ShareContent", shareContent)
            }
            put("specificContent", specificContent)

            val visibility = JSONObject().apply {
                put("com.linkedin.ugc.MemberNetworkVisibility", "PUBLIC")
            }
            put("visibility", visibility)
        }

        val body = payload.toString().toRequestBody(mediaType)
        val postRequest = Request.Builder()
            .url(shareUrl)
            .header("Authorization", "Bearer $accessToken")
            .header("X-Restli-Protocol-Version", "2.0.0")
            .post(body)
            .build()

        return try {
            client.newCall(postRequest).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val id = json.optString("id", "unknown")
                    "Success: Published to LinkedIn! Post ID: $id"
                } else {
                    Log.e(TAG, "LinkedIn Share API failed: $bodyStr")
                    val errorMsg = try {
                        JSONObject(bodyStr).getString("message")
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    "LinkedIn Share Error: $errorMsg"
                }
            }
        } catch (e: IOException) {
            "LinkedIn Share Network Error: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    /**
     * Publishes to Instagram Graph API.
     * Requires Instagram Business Account page ID and access token.
     * Since Instagram posts require an image/video URL, in real mode if no image is supplied,
     * we will notify the user that Instagram posts require visual template cards, or we can use a placeholder image.
     */
    fun publishToInstagram(accessToken: String, customPageId: String?, text: String): String {
        if (customPageId.isNullOrBlank()) {
            return "Instagram Error: Real Instagram Graph posting requires your Facebook/Instagram Page ID."
        }
        
        // Step 1: Create media container. Instagram requires an image. We will use a premium template card mockup URL!
        val containerUrl = "https://graph.facebook.com/v18.0/$customPageId/media"
        val fallbackImageUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=1000" // premium aesthetic default canvas

        val formBody = okhttp3.FormBody.Builder()
            .add("image_url", fallbackImageUrl)
            .add("caption", text)
            .add("access_token", accessToken)
            .build()

        val request = Request.Builder()
            .url(containerUrl)
            .post(formBody)
            .build()

        val containerId: String
        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    containerId = JSONObject(bodyStr).optString("id", "")
                } else {
                    Log.e(TAG, "Instagram Media creation failed: $bodyStr")
                    val errorMsg = try {
                        JSONObject(bodyStr).getJSONObject("error").getString("message")
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    return "Instagram Media Error: $errorMsg"
                }
            }
        } catch (e: IOException) {
            return "Instagram Network Error: ${e.localizedMessage ?: "Unknown error"}"
        }

        if (containerId.isEmpty()) {
            return "Instagram Error: Failed to generate media container ID."
        }

        // Step 2: Publish media container
        val publishUrl = "https://graph.facebook.com/v18.0/$customPageId/media_publish"
        val publishBody = okhttp3.FormBody.Builder()
            .add("creation_id", containerId)
            .add("access_token", accessToken)
            .build()

        val publishRequest = Request.Builder()
            .url(publishUrl)
            .post(publishBody)
            .build()

        return try {
            client.newCall(publishRequest).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val id = JSONObject(bodyStr).optString("id", "unknown")
                    "Success: Published to Instagram Business feed! Media ID: $id"
                } else {
                    val errorMsg = try {
                        JSONObject(bodyStr).getJSONObject("error").getString("message")
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    "Instagram Publish Error: $errorMsg"
                }
            }
        } catch (e: IOException) {
            "Instagram Publish Network Error: ${e.localizedMessage ?: "Unknown error"}"
        }
    }
}
