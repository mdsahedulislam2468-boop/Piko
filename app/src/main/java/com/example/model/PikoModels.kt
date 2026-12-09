package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PikoLanguage(val label: String, val nativeLabel: String) {
    EN("English", "English"),
    BN("Bengali", "বাংলা");

    companion object {
        fun fromRaw(raw: String?): PikoLanguage =
            entries.firstOrNull { it.name == raw } ?: EN
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class UserRole {
    USER, ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class SubscriptionPlan(
    val maxConnectedAccounts: Int,
    val maxMonthlyScheduledPosts: Int,
    val supportsRecurring: Boolean,
    val supportsTeamRoles: Boolean,
    val supportsAdvancedAnalytics: Boolean,
    val monthlyPriceLabel: String
) {
    FREE(
        maxConnectedAccounts = 3,
        maxMonthlyScheduledPosts = 15,
        supportsRecurring = false,
        supportsTeamRoles = false,
        supportsAdvancedAnalytics = false,
        monthlyPriceLabel = "$0 / mo"
    ),
    PRO(
        maxConnectedAccounts = 10,
        maxMonthlyScheduledPosts = 200,
        supportsRecurring = true,
        supportsTeamRoles = false,
        supportsAdvancedAnalytics = true,
        monthlyPriceLabel = "$19 / mo"
    ),
    BUSINESS(
        maxConnectedAccounts = 50,
        maxMonthlyScheduledPosts = 2000,
        supportsRecurring = true,
        supportsTeamRoles = true,
        supportsAdvancedAnalytics = true,
        monthlyPriceLabel = "$49 / mo"
    );

    companion object {
        fun fromRaw(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class SocialPlatform(
    val displayName: String,
    val maxCaptionLength: Int,
    val maxHashtags: Int,
    val requiresMedia: Boolean,
    val requiresVideo: Boolean,
    val requiresTitle: Boolean,
    val officialScopes: List<String>
) {
    FACEBOOK(
        displayName = "Facebook",
        maxCaptionLength = 63206,
        maxHashtags = 30,
        requiresMedia = false,
        requiresVideo = false,
        requiresTitle = false,
        officialScopes = listOf("pages_show_list", "pages_manage_posts", "pages_read_engagement")
    ),
    INSTAGRAM(
        displayName = "Instagram",
        maxCaptionLength = 2200,
        maxHashtags = 30,
        requiresMedia = true,
        requiresVideo = false,
        requiresTitle = false,
        officialScopes = listOf("instagram_basic", "instagram_content_publish", "pages_show_list")
    ),
    TIKTOK(
        displayName = "TikTok",
        maxCaptionLength = 2200,
        maxHashtags = 30,
        requiresMedia = true,
        requiresVideo = true,
        requiresTitle = false,
        officialScopes = listOf("user.info.basic", "video.publish", "video.upload")
    ),
    YOUTUBE(
        displayName = "YouTube",
        maxCaptionLength = 5000,
        maxHashtags = 15,
        requiresMedia = true,
        requiresVideo = true,
        requiresTitle = true,
        officialScopes = listOf("https://www.googleapis.com/auth/youtube.upload", "https://www.googleapis.com/auth/youtube.readonly")
    );

    companion object {
        fun fromRaw(raw: String?): SocialPlatform? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class ConnectionMode {
    OAUTH_PENDING_REVIEW, OAUTH_CONFIGURED, EXPIRED, DISCONNECTED;

    companion object {
        fun fromRaw(raw: String?): ConnectionMode =
            entries.firstOrNull { it.name == raw } ?: OAUTH_PENDING_REVIEW
    }
}

enum class MediaType {
    NONE, IMAGE, VIDEO;

    companion object {
        fun fromRaw(raw: String?): MediaType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class PostStatus {
    DRAFT, SCHEDULED, PUBLISHING, PUBLISHED, FAILED, CANCELLED;

    companion object {
        fun fromRaw(raw: String?): PostStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class RecurrenceType {
    NONE, DAILY, WEEKLY, MONTHLY;

    companion object {
        fun fromRaw(raw: String?): RecurrenceType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class LogStatus {
    SUCCESS, FAILED, PENDING, CANCELLED;

    companion object {
        fun fromRaw(raw: String?): LogStatus =
            entries.firstOrNull { it.name == raw } ?: FAILED
    }
}

enum class NotificationType {
    PUBLISH_SUCCESS, PUBLISH_FAILED, SCHEDULE_REMINDER, TOKEN_EXPIRY, SYSTEM;

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AnnouncementSeverity {
    INFO, WARNING, MAINTENANCE;

    companion object {
        fun fromRaw(raw: String?): AnnouncementSeverity =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.USER.name,
    val plan: String = SubscriptionPlan.FREE.name,
    val suspended: Boolean = false,
    val preferredLanguage: String = PikoLanguage.EN.name,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val timezone: String = "UTC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
    fun planEnum(): SubscriptionPlan = SubscriptionPlan.fromRaw(plan)
    fun languageEnum(): PikoLanguage = PikoLanguage.fromRaw(preferredLanguage)
    fun themeModeEnum(): ThemeMode = ThemeMode.fromRaw(themeMode)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(80),
        "email" to email.take(160),
        "photoUrl" to photoUrl?.take(500),
        "role" to role,
        "plan" to plan,
        "suspended" to suspended,
        "preferredLanguage" to preferredLanguage,
        "themeMode" to themeMode,
        "timezone" to timezone.take(64),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class SocialAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.FACEBOOK.name,
    val accountHandle: String = "",
    val displayName: String = "",
    val connectionMode: String = ConnectionMode.OAUTH_PENDING_REVIEW.name,
    val grantedScopes: List<String> = emptyList(),
    val tokenExpiresAtMillis: Long = 0L,
    val credentialNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.fromRaw(platform) ?: SocialPlatform.FACEBOOK
    fun connectionModeEnum(): ConnectionMode = ConnectionMode.fromRaw(connectionMode)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "platform" to platform,
        "accountHandle" to accountHandle.take(100),
        "displayName" to displayName.take(100),
        "connectionMode" to connectionMode,
        "grantedScopes" to grantedScopes.take(10),
        "tokenExpiresAtMillis" to tokenExpiresAtMillis.coerceAtLeast(0L),
        "credentialNote" to credentialNote?.take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class ScheduledPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val description: String = "",
    val hashtags: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val mediaUri: String? = null,
    val mediaType: String = MediaType.NONE.name,
    val status: String = PostStatus.DRAFT.name,
    val recurrence: String = RecurrenceType.NONE.name,
    val timezone: String = "UTC",
    val scheduledAtMillis: Long = 0L,
    val retryCount: Long = 0L,
    val lastError: String? = null,
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnums(): List<SocialPlatform> = platforms.mapNotNull { SocialPlatform.fromRaw(it) }
    fun mediaTypeEnum(): MediaType = MediaType.fromRaw(mediaType)
    fun statusEnum(): PostStatus = PostStatus.fromRaw(status)
    fun recurrenceEnum(): RecurrenceType = RecurrenceType.fromRaw(recurrence)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.take(120),
        "caption" to caption.take(5000),
        "description" to description.take(5000),
        "hashtags" to hashtags.take(30),
        "platforms" to platforms.take(4),
        "mediaUri" to mediaUri?.take(500),
        "mediaType" to mediaType,
        "status" to status,
        "recurrence" to recurrence,
        "timezone" to timezone.take(64),
        "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
        "retryCount" to retryCount.coerceIn(0L, 10L),
        "lastError" to lastError?.take(500),
        "aiGenerated" to aiGenerated,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class PublishingLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val platform: String = SocialPlatform.FACEBOOK.name,
    val status: String = LogStatus.FAILED.name,
    val mediaType: String = MediaType.NONE.name,
    val mediaUri: String? = null,
    val timezone: String = "UTC",
    val attemptedAtMillis: Long = 0L,
    val errorMessage: String? = null,
    val httpStatus: Long = 0L,
    val retryable: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.fromRaw(platform) ?: SocialPlatform.FACEBOOK
    fun statusEnum(): LogStatus = LogStatus.fromRaw(status)
    fun mediaTypeEnum(): MediaType = MediaType.fromRaw(mediaType)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "postId" to postId.take(128),
        "postTitle" to postTitle.take(120),
        "platform" to platform,
        "status" to status,
        "mediaType" to mediaType,
        "mediaUri" to mediaUri?.take(500),
        "timezone" to timezone.take(64),
        "attemptedAtMillis" to attemptedAtMillis.coerceAtLeast(0L),
        "errorMessage" to errorMessage?.take(500),
        "httpStatus" to httpStatus.coerceIn(0L, 999L),
        "retryable" to retryable,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = NotificationType.SYSTEM.name,
    val title: String = "",
    val message: String = "",
    val platform: String? = null,
    val relatedPostId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): NotificationType = NotificationType.fromRaw(type)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "type" to type,
        "title" to title.take(140),
        "message" to message.take(500),
        "platform" to platform?.take(32),
        "relatedPostId" to relatedPostId?.take(128),
        "read" to read,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class SystemErrorEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "",
    val code: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "platform" to platform.take(32),
        "code" to code.take(64),
        "message" to message.take(500),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val title: String = "",
    val body: String = "",
    val severity: String = AnnouncementSeverity.INFO.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun severityEnum(): AnnouncementSeverity = AnnouncementSeverity.fromRaw(severity)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorId" to authorId,
        "title" to title.take(120),
        "body" to body.take(1000),
        "severity" to severity,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
