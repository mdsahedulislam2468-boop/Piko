package com.example.platform

import com.example.model.MediaType
import com.example.model.RecurrenceType
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.model.SubscriptionPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class PlatformValidationIssue(
    val platform: SocialPlatform,
    val message: String
)

object PostContentValidator {

    fun validateForPlatforms(
        title: String,
        caption: String,
        description: String,
        hashtags: List<String>,
        platforms: List<SocialPlatform>,
        mediaType: MediaType
    ): List<PlatformValidationIssue> {
        val issues = mutableListOf<PlatformValidationIssue>()
        if (platforms.isEmpty()) {
            issues += PlatformValidationIssue(SocialPlatform.FACEBOOK, "Select at least one target platform.")
            return issues
        }

        for (platform in platforms) {
            if (platform.requiresTitle && title.isBlank()) {
                issues += PlatformValidationIssue(
                    platform,
                    "${platform.displayName} requires a video title."
                )
            }
            if (platform.requiresVideo && mediaType != MediaType.VIDEO) {
                issues += PlatformValidationIssue(
                    platform,
                    "${platform.displayName} requires a video file (images/text-only are not supported by this API)."
                )
            } else if (platform.requiresMedia && mediaType == MediaType.NONE) {
                issues += PlatformValidationIssue(
                    platform,
                    "${platform.displayName} Content Publishing API requires an image or video."
                )
            }

            val textToCheck = if (platform == SocialPlatform.YOUTUBE) description else caption
            if (textToCheck.length > platform.maxCaptionLength) {
                issues += PlatformValidationIssue(
                    platform,
                    "${platform.displayName} text exceeds ${platform.maxCaptionLength} characters."
                )
            }
            if (platform == SocialPlatform.FACEBOOK && caption.isBlank() && mediaType == MediaType.NONE) {
                issues += PlatformValidationIssue(
                    platform,
                    "Facebook post needs a caption or attached media."
                )
            }
            if (hashtags.size > platform.maxHashtags) {
                issues += PlatformValidationIssue(
                    platform,
                    "${platform.displayName} allows at most ${platform.maxHashtags} hashtags."
                )
            }
        }
        return issues
    }

    fun checkAccountQuota(plan: SubscriptionPlan, currentCount: Int): Boolean =
        currentCount < plan.maxConnectedAccounts

    fun checkMonthlyPostQuota(plan: SubscriptionPlan, currentScheduledOrPublishedCount: Int): Boolean =
        currentScheduledOrPublishedCount < plan.maxMonthlyScheduledPosts
}

object ScheduleEngine {

    val commonTimezones: List<String> = listOf(
        "Asia/Dhaka",
        "UTC",
        "America/New_York",
        "America/Los_Angeles",
        "Europe/London",
        "Asia/Tokyo",
        "Asia/Singapore",
        "Asia/Dubai"
    )

    fun calculateNextRecurrenceMillis(
        currentMillis: Long,
        recurrence: RecurrenceType,
        timezoneId: String
    ): Long? {
        if (recurrence == RecurrenceType.NONE || currentMillis <= 0L) return null
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = currentMillis
        }
        when (recurrence) {
            RecurrenceType.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurrenceType.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RecurrenceType.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RecurrenceType.NONE -> return null
        }
        return cal.timeInMillis
    }

    fun formatMillisInTimezone(millis: Long, timezoneId: String): String {
        if (millis <= 0L) return "Unscheduled"
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
        val formatter = SimpleDateFormat("MMM dd, yyyy • HH:mm (hh:mm a)", Locale.US).apply {
            timeZone = tz
        }
        return "${formatter.format(Date(millis))} • ${tz.id}"
    }

    fun buildNextOccurrenceForHour(hour24: Int, minute: Int = 0, timezoneId: String): Long {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
        val now = Calendar.getInstance(tz)
        val target = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun buildScheduledMillis(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        hourOfDay: Int,
        minute: Int,
        timezoneId: String
    ): Long {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

sealed interface PublishOutcome {
    data class Success(
        val platform: SocialPlatform,
        val remotePostId: String,
        val httpStatus: Int
    ) : PublishOutcome

    data class Failed(
        val platform: SocialPlatform,
        val httpStatus: Int,
        val errorCode: String,
        val errorMessage: String,
        val retryable: Boolean
    ) : PublishOutcome
}

interface SocialPlatformAdapter {
    val platform: SocialPlatform
    val apiEndpoint: String
    val appReviewRequirement: String

    suspend fun publish(
        post: ScheduledPost,
        account: SocialAccount?,
        bearerToken: String?
    ): PublishOutcome
}

class FacebookPublisherService(
    private val client: OkHttpClient = defaultHttpClient()
) : SocialPlatformAdapter {
    override val platform = SocialPlatform.FACEBOOK
    override val apiEndpoint = "https://graph.facebook.com/v21.0/me/feed"
    override val appReviewRequirement =
        "Requires Meta App Review approval for pages_manage_posts & pages_read_engagement."

    override suspend fun publish(
        post: ScheduledPost,
        account: SocialAccount?,
        bearerToken: String?
    ): PublishOutcome = withContext(Dispatchers.IO) {
        if (account == null) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 400,
                errorCode = "ACCOUNT_NOT_CONNECTED",
                errorMessage = "No Facebook Page connected via Meta OAuth.",
                retryable = false
            )
        }
        if (bearerToken.isNullOrBlank()) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 401,
                errorCode = "META_OAUTH_TOKEN_REQUIRED",
                errorMessage = "Official Meta Graph API requires an authorized Page OAuth access token. $appReviewRequirement",
                retryable = true
            )
        }

        val combinedCaption = buildString {
            append(post.caption)
            if (post.hashtags.isNotEmpty()) {
                append("\n\n")
                append(post.hashtags.joinToString(" "))
            }
        }
        val bodyJson = JSONObject().apply {
            put("message", combinedCaption)
            put("access_token", bearerToken)
        }
        executeJsonPost(apiEndpoint, bodyJson.toString(), null, platform)
    }
}

class InstagramPublisherService(
    private val client: OkHttpClient = defaultHttpClient()
) : SocialPlatformAdapter {
    override val platform = SocialPlatform.INSTAGRAM
    override val apiEndpoint = "https://graph.facebook.com/v21.0/me/media"
    override val appReviewRequirement =
        "Requires Instagram Professional account + Meta App Review for instagram_content_publish and a publicly hosted media URL."

    override suspend fun publish(
        post: ScheduledPost,
        account: SocialAccount?,
        bearerToken: String?
    ): PublishOutcome = withContext(Dispatchers.IO) {
        if (account == null) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 400,
                errorCode = "ACCOUNT_NOT_CONNECTED",
                errorMessage = "No Instagram Professional account connected via Meta OAuth.",
                retryable = false
            )
        }
        if (post.mediaTypeEnum() == MediaType.NONE) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 422,
                errorCode = "MEDIA_REQUIRED",
                errorMessage = "Instagram Content Publishing API requires an image or Reels video.",
                retryable = false
            )
        }
        if (bearerToken.isNullOrBlank()) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 401,
                errorCode = "IG_OAUTH_TOKEN_REQUIRED",
                errorMessage = "Official Instagram Graph API requires an authorized OAuth access token. $appReviewRequirement",
                retryable = true
            )
        }

        val uri = post.mediaUri.orEmpty()
        if (!uri.startsWith("https://")) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 422,
                errorCode = "PUBLIC_HTTPS_MEDIA_URL_REQUIRED",
                errorMessage = "Instagram Graph API requires a publicly reachable HTTPS media URL from cloud object storage (local device URI cannot be fetched by Meta servers).",
                retryable = false
            )
        }

        val bodyJson = JSONObject().apply {
            if (post.mediaTypeEnum() == MediaType.VIDEO) {
                put("media_type", "REELS")
                put("video_url", uri)
            } else {
                put("image_url", uri)
            }
            put("caption", "${post.caption}\n${post.hashtags.joinToString(" ")}".trim())
            put("access_token", bearerToken)
        }
        executeJsonPost(apiEndpoint, bodyJson.toString(), null, platform)
    }
}

class TikTokPublisherService(
    private val client: OkHttpClient = defaultHttpClient()
) : SocialPlatformAdapter {
    override val platform = SocialPlatform.TIKTOK
    override val apiEndpoint = "https://open.tiktokapis.com/v2/post/publish/video/init/"
    override val appReviewRequirement =
        "Requires TikTok Developer App Audit for Content Posting API (video.publish scope)."

    override suspend fun publish(
        post: ScheduledPost,
        account: SocialAccount?,
        bearerToken: String?
    ): PublishOutcome = withContext(Dispatchers.IO) {
        if (account == null) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 400,
                errorCode = "ACCOUNT_NOT_CONNECTED",
                errorMessage = "No TikTok account connected via TikTok OAuth.",
                retryable = false
            )
        }
        if (post.mediaTypeEnum() != MediaType.VIDEO) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 422,
                errorCode = "VIDEO_REQUIRED",
                errorMessage = "TikTok Content Posting API supports video uploads only.",
                retryable = false
            )
        }
        if (bearerToken.isNullOrBlank()) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 401,
                errorCode = "TIKTOK_OAUTH_TOKEN_REQUIRED",
                errorMessage = "Official TikTok Content Posting API requires an approved OAuth token. $appReviewRequirement",
                retryable = true
            )
        }

        val bodyJson = JSONObject().apply {
            put("post_info", JSONObject().apply {
                put("title", "${post.title} ${post.hashtags.joinToString(" ")}".trim().take(150))
                put("privacy_level", "SELF_ONLY")
            })
            put("source_info", JSONObject().apply {
                put("source", "PULL_FROM_URL")
                put("video_url", post.mediaUri.orEmpty())
            })
        }
        executeJsonPost(apiEndpoint, bodyJson.toString(), bearerToken, platform)
    }
}

class YouTubePublisherService(
    private val client: OkHttpClient = defaultHttpClient()
) : SocialPlatformAdapter {
    override val platform = SocialPlatform.YOUTUBE
    override val apiEndpoint = "https://www.googleapis.com/upload/youtube/v3/videos?part=snippet,status"
    override val appReviewRequirement =
        "Requires Google Cloud OAuth verification for youtube.upload scope and YouTube Data API quota."

    override suspend fun publish(
        post: ScheduledPost,
        account: SocialAccount?,
        bearerToken: String?
    ): PublishOutcome = withContext(Dispatchers.IO) {
        if (account == null) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 400,
                errorCode = "ACCOUNT_NOT_CONNECTED",
                errorMessage = "No YouTube channel connected via Google OAuth.",
                retryable = false
            )
        }
        if (post.mediaTypeEnum() != MediaType.VIDEO) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 422,
                errorCode = "VIDEO_REQUIRED",
                errorMessage = "YouTube Data API v3 requires a video upload.",
                retryable = false
            )
        }
        if (bearerToken.isNullOrBlank()) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 401,
                errorCode = "YOUTUBE_OAUTH_TOKEN_REQUIRED",
                errorMessage = "Official YouTube Data API v3 requires an authorized Google OAuth token with youtube.upload scope. $appReviewRequirement",
                retryable = true
            )
        }

        // Validate metadata against YouTube snippet schema; binary resumable upload requires valid video bytes
        if (post.title.isBlank()) {
            return@withContext PublishOutcome.Failed(
                platform = platform,
                httpStatus = 400,
                errorCode = "TITLE_REQUIRED",
                errorMessage = "YouTube Data API requires a non-empty video title.",
                retryable = false
            )
        }

        val snippetMetadata = JSONObject().apply {
            put("snippet", JSONObject().apply {
                put("title", post.title.take(100))
                put("description", "${post.description}\n\n${post.hashtags.joinToString(" ")}".trim())
                put("tags", post.hashtags.map { it.removePrefix("#") })
            })
            put("status", JSONObject().apply {
                put("privacyStatus", "private")
            })
        }

        // Initiate resumable upload session against official YouTube Data API
        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
            .addHeader("Authorization", "Bearer $bearerToken")
            .addHeader("X-Upload-Content-Type", "video/*")
            .post(snippetMetadata.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val uploadLocation = response.header("Location")
                    PublishOutcome.Failed(
                        platform = platform,
                        httpStatus = response.code,
                        errorCode = "UPLOAD_SESSION_CREATED_AWAITING_MEDIA_STREAM",
                        errorMessage = "YouTube resumable upload session initialized (${uploadLocation?.take(48) ?: "OK"}), awaiting multipart media stream from cloud storage.",
                        retryable = true
                    )
                } else {
                    PublishOutcome.Failed(
                        platform = platform,
                        httpStatus = response.code,
                        errorCode = "YOUTUBE_API_HTTP_${response.code}",
                        errorMessage = rawBody.take(300).ifBlank { "YouTube API returned HTTP ${response.code}" },
                        retryable = response.code >= 500 || response.code == 429 || response.code == 401
                    )
                }
            }
        } catch (e: Exception) {
            PublishOutcome.Failed(
                platform = platform,
                httpStatus = 0,
                errorCode = "NETWORK_ERROR",
                errorMessage = e.localizedMessage ?: "Network failure contacting YouTube API.",
                retryable = true
            )
        }
    }
}

private fun executeJsonPost(
    endpoint: String,
    jsonPayload: String,
    bearerToken: String?,
    platform: SocialPlatform
): PublishOutcome {
    val client = defaultHttpClient()
    val reqBuilder = Request.Builder()
        .url(endpoint)
        .post(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
    if (!bearerToken.isNullOrBlank()) {
        reqBuilder.addHeader("Authorization", "Bearer $bearerToken")
    }
    return try {
        client.newCall(reqBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (response.isSuccessful) {
                val id = runCatching { JSONObject(raw).optString("id", "published") }.getOrDefault("published")
                PublishOutcome.Success(platform = platform, remotePostId = id, httpStatus = response.code)
            } else {
                PublishOutcome.Failed(
                    platform = platform,
                    httpStatus = response.code,
                    errorCode = "${platform.name}_HTTP_${response.code}",
                    errorMessage = raw.take(300).ifBlank { "${platform.displayName} API rejected request with HTTP ${response.code}" },
                    retryable = response.code >= 500 || response.code == 429 || response.code == 401
                )
            }
        }
    } catch (e: Exception) {
        PublishOutcome.Failed(
            platform = platform,
            httpStatus = 0,
            errorCode = "NETWORK_ERROR",
            errorMessage = e.localizedMessage ?: "Network failure contacting ${platform.displayName} API.",
            retryable = true
        )
    }
}

private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .writeTimeout(25, TimeUnit.SECONDS)
    .build()

object PlatformRegistry {
    private val adapters: Map<SocialPlatform, SocialPlatformAdapter> = mapOf(
        SocialPlatform.FACEBOOK to FacebookPublisherService(),
        SocialPlatform.INSTAGRAM to InstagramPublisherService(),
        SocialPlatform.TIKTOK to TikTokPublisherService(),
        SocialPlatform.YOUTUBE to YouTubePublisherService()
    )

    fun adapterFor(platform: SocialPlatform): SocialPlatformAdapter =
        adapters.getValue(platform)
}
