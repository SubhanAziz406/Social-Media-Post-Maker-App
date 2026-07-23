package com.example.data.api

import android.util.Log
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object OAuthClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private const val TAG = "OAuthClient"

    data class FacebookPage(
        val id: String,
        val name: String,
        val accessToken: String
    )

    data class InstagramAccount(
        val id: String,
        val username: String,
        val name: String,
        val profilePictureUrl: String?
    )

    data class LinkedInProfile(
        val id: String,
        val displayName: String,
        val avatarUrl: String?
    )

    fun exchangeFacebookCode(code: String, clientId: String, clientSecret: String, redirectUri: String): String? {
        val url = "https://graph.facebook.com/v18.0/oauth/access_token?" +
                "client_id=$clientId" +
                "&redirect_uri=$redirectUri" +
                "&client_secret=$clientSecret" +
                "&code=$code"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    json.optString("access_token", null)
                } else {
                    Log.e(TAG, "Facebook token exchange failed: $bodyStr")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Facebook token exchange network error", e)
            null
        }
    }

    fun fetchFacebookPages(userAccessToken: String): List<FacebookPage> {
        val url = "https://graph.facebook.com/v18.0/me/accounts?access_token=$userAccessToken"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        val pages = mutableListOf<FacebookPage>()
        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val data = json.optJSONArray("data")
                    if (data != null) {
                        for (i in 0 until data.length()) {
                            val obj = data.getJSONObject(i)
                            pages.add(
                                FacebookPage(
                                    id = obj.getString("id"),
                                    name = obj.getString("name"),
                                    accessToken = obj.getString("access_token")
                                )
                            )
                        }
                    }
                } else {
                    Log.e(TAG, "Failed to fetch Facebook pages: $bodyStr")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Facebook pages network error", e)
        }
        return pages
    }

    fun fetchInstagramAccount(pageId: String, pageAccessToken: String): InstagramAccount? {
        val url = "https://graph.facebook.com/v18.0/$pageId?fields=instagram_business_account&access_token=$pageAccessToken"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val igBusinessObj = json.optJSONObject("instagram_business_account")
                    if (igBusinessObj != null) {
                        val igId = igBusinessObj.getString("id")
                        // Fetch IG details
                        return fetchInstagramDetails(igId, pageAccessToken)
                    }
                } else {
                    Log.e(TAG, "Failed to fetch Instagram account field: $bodyStr")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Instagram query network error", e)
        }
        return null
    }

    private fun fetchInstagramDetails(instagramAccountId: String, pageAccessToken: String): InstagramAccount? {
        val url = "https://graph.facebook.com/v18.0/$instagramAccountId?fields=username,name,profile_picture_url&access_token=$pageAccessToken"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    InstagramAccount(
                        id = instagramAccountId,
                        username = json.optString("username", "instagram_user"),
                        name = json.optString("name", "Instagram Business"),
                        profilePictureUrl = json.optString("profile_picture_url", null)
                    )
                } else {
                    Log.e(TAG, "Failed to fetch Instagram details: $bodyStr")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Instagram details network error", e)
            null
        }
    }

    fun exchangeLinkedInCode(code: String, clientId: String, clientSecret: String, redirectUri: String): String? {
        val url = "https://www.linkedin.com/oauth/v2/accessToken"
        val formBody = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", redirectUri)
            .add("client_id", clientId)
            .add("client_secret", clientSecret)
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
                    json.optString("access_token", null)
                } else {
                    Log.e(TAG, "LinkedIn token exchange failed: $bodyStr")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "LinkedIn token exchange network error", e)
            null
        }
    }

    fun fetchLinkedInProfile(accessToken: String): LinkedInProfile? {
        // Try OpenID Connect /userinfo endpoint first as it's the modern standard
        val url = "https://api.linkedin.com/v2/userinfo"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val sub = json.getString("sub")
                    val name = json.optString("name", "LinkedIn User")
                    val picture = json.optString("picture", null)
                    return LinkedInProfile(id = sub, displayName = name, avatarUrl = picture)
                } else {
                    Log.e(TAG, "OIDC /userinfo failed, trying fallback: $bodyStr")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "OIDC /userinfo error, trying fallback", e)
        }

        // Fallback to legacy v2/me if openid scope was not available or fails
        val legacyUrl = "https://api.linkedin.com/v2/me"
        val legacyRequest = Request.Builder()
            .url(legacyUrl)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(legacyRequest).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val id = json.getString("id")
                    val firstNameObj = json.optJSONObject("localizedFirstName")
                    val lastNameObj = json.optJSONObject("localizedLastName")
                    val firstName = firstNameObj?.optString("localized") ?: ""
                    val lastName = lastNameObj?.optString("localized") ?: ""
                    val fullName = "$firstName $lastName".trim().ifEmpty { "LinkedIn User" }
                    return LinkedInProfile(id = id, displayName = fullName, avatarUrl = null)
                } else {
                    Log.e(TAG, "Legacy /me failed: $bodyStr")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Legacy /me network error", e)
        }

        return null
    }
}
