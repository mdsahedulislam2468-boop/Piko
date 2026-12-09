package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiPostSuggestion
import com.example.ai.PikoAiService
import com.example.data.PikoPreferences
import com.example.data.PikoRepository
import com.example.model.Announcement
import com.example.model.AnnouncementSeverity
import com.example.model.AppNotification
import com.example.model.ConnectionMode
import com.example.model.LogStatus
import com.example.model.MediaType
import com.example.model.NotificationType
import com.example.model.PikoLanguage
import com.example.model.PostStatus
import com.example.model.PublishingLog
import com.example.model.RecurrenceType
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.model.SubscriptionPlan
import com.example.model.SystemErrorEvent
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.notifications.PikoNotificationHelper
import com.example.platform.PlatformRegistry
import com.example.platform.PlatformValidationIssue
import com.example.platform.PikoAutoPublishWorker
import com.example.platform.PostContentValidator
import com.example.platform.PublishOutcome
import com.example.platform.ScheduleEngine
import com.example.security.TokenVault
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Ready(val suggestion: AiPostSuggestion) : AiGenState
    data class Error(val message: String) : AiGenState
}

class AppPrefsViewModel(
    private val preferences: PikoPreferences
) : ViewModel() {
    val language: StateFlow<PikoLanguage> = preferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PikoLanguage.EN)

    val themeMode: StateFlow<ThemeMode> = preferences.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val remindersEnabled: StateFlow<Boolean> = preferences.remindersEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val guideCompleted: StateFlow<Boolean> = preferences.guideCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    fun setLanguage(lang: PikoLanguage) {
        viewModelScope.launch { preferences.setLanguage(lang) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setRemindersEnabled(enabled) }
    }

    fun setGuideCompleted(completed: Boolean) {
        viewModelScope.launch { preferences.setGuideCompleted(completed) }
    }
}

class PikoViewModel(
    private val repository: PikoRepository,
    private val aiService: PikoAiService,
    private val tokenVault: TokenVault,
    private val preferences: PikoPreferences,
    private val currentUserId: String,
    private val currentUser: FirebaseUser
) : ViewModel() {

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val socialAccounts: StateFlow<UiState<List<SocialAccount>>> = repository.observeSocialAccounts(currentUserId)
        .map<List<SocialAccount>, UiState<List<SocialAccount>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing social accounts", root)
            emit(UiState.Error(root.message ?: "Failed to load connected accounts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val posts: StateFlow<UiState<List<ScheduledPost>>> = repository.observePosts(currentUserId)
        .map<List<ScheduledPost>, UiState<List<ScheduledPost>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing posts", root)
            emit(UiState.Error(root.message ?: "Failed to load posts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publishingLogs: StateFlow<UiState<List<PublishingLog>>> = repository.observePublishingLogs(currentUserId)
        .map<List<PublishingLog>, UiState<List<PublishingLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing publishing logs", root)
            emit(UiState.Error(root.message ?: "Failed to load publishing history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notifications: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing notifications", root)
            emit(UiState.Error(root.message ?: "Failed to load notifications"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val announcements: StateFlow<List<Announcement>> = repository.observeAnnouncements()
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: error
            if (root is CancellationException) throw root
            Log.w(TAG, "Error observing announcements", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _systemErrors = MutableStateFlow<List<SystemErrorEvent>>(emptyList())
    val systemErrors: StateFlow<List<SystemErrorEvent>> = _systemErrors.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiState: StateFlow<AiGenState> = _aiState.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _editingPost = MutableStateFlow<ScheduledPost?>(null)
    val editingPost: StateFlow<ScheduledPost?> = _editingPost.asStateFlow()

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(currentUser)
            result.onSuccess { profile ->
                preferences.setLanguage(profile.languageEnum())
                preferences.setThemeMode(profile.themeModeEnum())
                val isAdminUser = profile.roleEnum() == UserRole.ADMIN ||
                    (currentUser.isEmailVerified && currentUser.email.equals(PikoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true))
                observeErrors(isAdminUser)
                if (isAdminUser) {
                    observeAdminUsers()
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to sync user profile"
            }
        }
    }

    private fun observeAdminUsers() {
        viewModelScope.launch {
            repository.observeAllUsersForAdmin()
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: error
                    if (root is CancellationException) throw root
                    Log.w(TAG, "Admin users stream error", root)
                }
                .collect { _adminUsers.value = it }
        }
    }

    private fun observeErrors(isAdmin: Boolean) {
        viewModelScope.launch {
            repository.observeSystemErrors(currentUserId, isAdmin)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: error
                    if (root is CancellationException) throw root
                    Log.w(TAG, "System errors stream error", root)
                }
                .collect { _systemErrors.value = it }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiGenState.Idle
    }

    fun startEditingPost(post: ScheduledPost?) {
        _editingPost.value = post
    }

    fun updateLanguage(language: PikoLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
            repository.updateUserPreferences(language = language)
        }
    }

    fun updateTheme(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(themeMode)
            repository.updateUserPreferences(themeMode = themeMode)
        }
    }

    fun updateTimezone(timezone: String) {
        viewModelScope.launch {
            repository.updateUserPreferences(timezone = timezone)
                .onSuccess { _bannerMessage.value = "Timezone updated to $timezone" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun updateSubscriptionPlan(plan: SubscriptionPlan) {
        viewModelScope.launch {
            repository.updateUserPreferences(plan = plan)
                .onSuccess { _bannerMessage.value = "Plan updated to ${plan.name}" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun generateAiPost(
        context: Context,
        topic: String,
        platforms: List<SocialPlatform>,
        language: PikoLanguage,
        mediaUri: String?,
        mediaType: MediaType
    ) {
        viewModelScope.launch {
            _aiState.value = AiGenState.Loading
            val bitmap: Bitmap? = if (mediaType == MediaType.IMAGE && !mediaUri.isNullOrBlank()) {
                loadScaledBitmap(context, Uri.parse(mediaUri))
            } else null

            val result = aiService.generatePostSuggestion(
                topic = topic,
                platforms = platforms,
                language = language,
                imageBitmap = bitmap
            )
            result.onSuccess { suggestion ->
                _aiState.value = AiGenState.Ready(suggestion)
            }.onFailure { err ->
                _aiState.value = AiGenState.Error(err.localizedMessage ?: "AI generation failed")
            }
        }
    }

    fun validateDraftOrSchedule(
        title: String,
        caption: String,
        description: String,
        hashtags: List<String>,
        platforms: List<SocialPlatform>,
        mediaType: MediaType
    ): List<PlatformValidationIssue> =
        PostContentValidator.validateForPlatforms(
            title = title,
            caption = caption,
            description = description,
            hashtags = hashtags,
            platforms = platforms,
            mediaType = mediaType
        )

    fun saveOrSchedulePost(
        context: Context,
        existingId: String,
        title: String,
        caption: String,
        description: String,
        hashtags: List<String>,
        platforms: List<SocialPlatform>,
        mediaUri: String?,
        mediaType: MediaType,
        recurrence: RecurrenceType,
        timezone: String,
        scheduledAtMillis: Long,
        targetStatus: PostStatus,
        aiGenerated: Boolean,
        publishImmediately: Boolean = false
    ) {
        viewModelScope.launch {
            val profile = (userProfile.value as? UiState.Success)?.data
            if (profile?.suspended == true) {
                _bannerMessage.value = "Account is suspended. Cannot create or schedule posts."
                return@launch
            }

            val plan = profile?.planEnum() ?: SubscriptionPlan.FREE
            val currentPosts = (posts.value as? UiState.Success)?.data.orEmpty()
            if (existingId.isBlank() && targetStatus == PostStatus.SCHEDULED) {
                val activeCount = currentPosts.count {
                    it.statusEnum() == PostStatus.SCHEDULED || it.statusEnum() == PostStatus.PUBLISHED
                }
                if (!PostContentValidator.checkMonthlyPostQuota(plan, activeCount)) {
                    _bannerMessage.value = "Monthly quota reached for ${plan.name} plan (${plan.maxMonthlyScheduledPosts} posts). Upgrade plan to schedule more."
                    return@launch
                }
                if (recurrence != RecurrenceType.NONE && !plan.supportsRecurring) {
                    _bannerMessage.value = "Recurring scheduling requires Pro or Business plan."
                    return@launch
                }
            }

            val post = ScheduledPost(
                id = existingId,
                userId = currentUserId,
                title = title.trim(),
                caption = caption.trim(),
                description = description.trim(),
                hashtags = hashtags,
                platforms = platforms.map { it.name },
                mediaUri = mediaUri,
                mediaType = mediaType.name,
                status = targetStatus.name,
                recurrence = recurrence.name,
                timezone = timezone,
                scheduledAtMillis = scheduledAtMillis,
                aiGenerated = aiGenerated
            )

            repository.savePost(post).onSuccess { savedId ->
                _editingPost.value = null
                val finalPost = post.copy(id = savedId)
                if (publishImmediately) {
                    executeOfficialPublish(context, finalPost)
                } else if (targetStatus == PostStatus.SCHEDULED) {
                    PikoAutoPublishWorker.ensure24HourAutoPilot(context)
                    PikoAutoPublishWorker.scheduleExactTargetCheck(context, savedId, scheduledAtMillis)
                    val formattedTime = ScheduleEngine.formatMillisInTimezone(scheduledAtMillis, timezone)
                    repository.createNotification(
                        type = NotificationType.SCHEDULE_REMINDER,
                        title = "Post Scheduled (24H Auto-Pilot)",
                        message = "\"${finalPost.title.ifBlank { finalPost.caption.take(40) }}\" scheduled for $formattedTime",
                        relatedPostId = savedId
                    )
                    PikoNotificationHelper.showLocalAlert(
                        context,
                        savedId.hashCode(),
                        "PIKO 24H Schedule Confirmed",
                        "Scheduled for $formattedTime"
                    )
                    _bannerMessage.value = "Post scheduled for $formattedTime"
                } else {
                    _bannerMessage.value = "Draft saved"
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save post"
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _bannerMessage.value = "Post deleted" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun cancelScheduledPost(post: ScheduledPost) {
        viewModelScope.launch {
            repository.updatePostStatus(post.id, PostStatus.CANCELLED)
                .onSuccess { _bannerMessage.value = "Schedule cancelled" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun publishOrRetryPost(context: Context, post: ScheduledPost) {
        viewModelScope.launch {
            executeOfficialPublish(context, post)
        }
    }

    fun runDueQueueCheck(context: Context) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val allPosts = (posts.value as? UiState.Success)?.data.orEmpty()
            val due = allPosts.filter {
                it.statusEnum() == PostStatus.SCHEDULED &&
                    it.scheduledAtMillis in 1..now
            }
            if (due.isEmpty()) {
                _bannerMessage.value = "No scheduled posts are currently due."
                return@launch
            }
            due.forEach { post ->
                executeOfficialPublish(context, post)
            }
        }
    }

    private suspend fun executeOfficialPublish(context: Context, post: ScheduledPost) {
        val accounts = (socialAccounts.value as? UiState.Success)?.data.orEmpty()
        var allSucceeded = true
        val errors = mutableListOf<String>()

        repository.updatePostStatus(post.id, PostStatus.PUBLISHING)

        for (platform in post.platformEnums()) {
            val connectedAccount = accounts.firstOrNull {
                it.platformEnum() == platform && it.connectionModeEnum() != ConnectionMode.DISCONNECTED
            }
            val bearerToken = tokenVault.readDecryptedToken(currentUserId, platform)
            val outcome = PlatformRegistry.adapterFor(platform).publish(post, connectedAccount, bearerToken)

            when (outcome) {
                is PublishOutcome.Success -> {
                    repository.recordPublishingLog(
                        PublishingLog(
                            userId = currentUserId,
                            postId = post.id,
                            postTitle = post.title.ifBlank { post.caption.take(60) },
                            platform = platform.name,
                            status = LogStatus.SUCCESS.name,
                            mediaType = post.mediaType,
                            mediaUri = post.mediaUri,
                            timezone = post.timezone,
                            attemptedAtMillis = System.currentTimeMillis(),
                            httpStatus = outcome.httpStatus.toLong(),
                            retryable = false
                        )
                    )
                    repository.createNotification(
                        type = NotificationType.PUBLISH_SUCCESS,
                        title = "Published to ${platform.displayName}",
                        message = "Remote ID: ${outcome.remotePostId}",
                        platform = platform,
                        relatedPostId = post.id
                    )
                    PikoNotificationHelper.showLocalAlert(
                        context,
                        (post.id + platform.name).hashCode(),
                        "Published to ${platform.displayName}",
                        post.title.ifBlank { post.caption.take(80) }
                    )
                }

                is PublishOutcome.Failed -> {
                    allSucceeded = false
                    errors += "${platform.displayName}: ${outcome.errorMessage}"
                    repository.recordPublishingLog(
                        PublishingLog(
                            userId = currentUserId,
                            postId = post.id,
                            postTitle = post.title.ifBlank { post.caption.take(60) },
                            platform = platform.name,
                            status = LogStatus.FAILED.name,
                            mediaType = post.mediaType,
                            mediaUri = post.mediaUri,
                            timezone = post.timezone,
                            attemptedAtMillis = System.currentTimeMillis(),
                            errorMessage = outcome.errorMessage,
                            httpStatus = outcome.httpStatus.toLong(),
                            retryable = outcome.retryable
                        )
                    )
                    repository.recordSystemError(
                        platform = platform,
                        code = outcome.errorCode,
                        message = outcome.errorMessage
                    )
                    repository.createNotification(
                        type = NotificationType.PUBLISH_FAILED,
                        title = "${platform.displayName} Publish Failed",
                        message = outcome.errorMessage,
                        platform = platform,
                        relatedPostId = post.id
                    )
                    PikoNotificationHelper.showLocalAlert(
                        context,
                        (post.id + platform.name).hashCode(),
                        "${platform.displayName} Failed",
                        outcome.errorMessage
                    )
                }
            }
        }

        if (allSucceeded) {
            val nextMillis = ScheduleEngine.calculateNextRecurrenceMillis(
                currentMillis = post.scheduledAtMillis,
                recurrence = post.recurrenceEnum(),
                timezoneId = post.timezone
            )
            if (nextMillis != null) {
                repository.updatePostStatus(
                    postId = post.id,
                    status = PostStatus.SCHEDULED,
                    lastError = null,
                    nextScheduledMillis = nextMillis
                )
            } else {
                repository.updatePostStatus(post.id, PostStatus.PUBLISHED, lastError = null)
            }
            _bannerMessage.value = "Published via official APIs!"
        } else {
            val combinedError = errors.joinToString(" | ")
            repository.updatePostStatus(
                postId = post.id,
                status = PostStatus.FAILED,
                lastError = combinedError,
                incrementRetry = true
            )
            _bannerMessage.value = combinedError
        }
    }

    fun connectSocialAccount(
        platform: SocialPlatform,
        accountHandle: String,
        displayName: String,
        oauthBearerToken: String
    ) {
        viewModelScope.launch {
            val profile = (userProfile.value as? UiState.Success)?.data
            val plan = profile?.planEnum() ?: SubscriptionPlan.FREE
            val existing = (socialAccounts.value as? UiState.Success)?.data.orEmpty()
            val alreadyExists = existing.any { it.platformEnum() == platform }
            if (!alreadyExists && !PostContentValidator.checkAccountQuota(plan, existing.size)) {
                _bannerMessage.value = "Connected account limit reached for ${plan.name} plan (${plan.maxConnectedAccounts})."
                return@launch
            }

            // Generate and verify PKCE OAuth session state
            val stateSession = tokenVault.createOAuthState(platform)
            val stateVerified = tokenVault.validateOAuthState(stateSession.state, platform)
            if (!stateVerified) {
                _bannerMessage.value = "OAuth state validation failed."
                return@launch
            }

            val hasToken = oauthBearerToken.isNotBlank()
            if (hasToken) {
                tokenVault.saveEncryptedToken(currentUserId, platform, oauthBearerToken)
            } else {
                tokenVault.clearToken(currentUserId, platform)
            }

            val mode = if (hasToken) ConnectionMode.OAUTH_CONFIGURED else ConnectionMode.OAUTH_PENDING_REVIEW
            val expiry = if (hasToken) System.currentTimeMillis() + 60L * 24L * 3600L * 1000L else 0L
            val note = if (hasToken) {
                "Bearer token encrypted locally in Android Keystore."
            } else {
                PlatformRegistry.adapterFor(platform).appReviewRequirement
            }

            val account = SocialAccount(
                id = "acc_${platform.name.lowercase()}",
                userId = currentUserId,
                platform = platform.name,
                accountHandle = accountHandle.trim().ifBlank { "@${platform.name.lowercase()}_creator" },
                displayName = displayName.trim().ifBlank { "${platform.displayName} Page" },
                connectionMode = mode.name,
                grantedScopes = platform.officialScopes,
                tokenExpiresAtMillis = expiry,
                credentialNote = note
            )

            repository.upsertSocialAccount(account)
                .onSuccess {
                    if (!hasToken) {
                        repository.createNotification(
                            type = NotificationType.TOKEN_EXPIRY,
                            title = "${platform.displayName} OAuth Pending Review",
                            message = note,
                            platform = platform
                        )
                    }
                    _bannerMessage.value = "${platform.displayName} connection saved (${mode.name})"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun disconnectAndRevokeAccount(account: SocialAccount) {
        viewModelScope.launch {
            tokenVault.clearToken(currentUserId, account.platformEnum())
            repository.deleteSocialAccount(account.id)
                .onSuccess { _bannerMessage.value = "${account.platformEnum().displayName} disconnected & local token revoked." }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun hasEncryptedToken(platform: SocialPlatform): Boolean =
        tokenVault.hasToken(currentUserId, platform)

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val items = (notifications.value as? UiState.Success)?.data.orEmpty()
            items.filter { !it.read }.forEach { repository.markNotificationRead(it.id) }
        }
    }

    // Admin actions
    fun adminToggleSuspension(user: UserProfile) {
        viewModelScope.launch {
            repository.adminUpdateUser(targetUserId = user.userId, suspended = !user.suspended)
                .onSuccess { _bannerMessage.value = "Updated ${user.displayName} status" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun adminSetUserPlan(user: UserProfile, plan: SubscriptionPlan) {
        viewModelScope.launch {
            repository.adminUpdateUser(targetUserId = user.userId, plan = plan)
                .onSuccess { _bannerMessage.value = "Updated ${user.displayName} to ${plan.name}" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun adminBroadcastAnnouncement(title: String, body: String, severity: AnnouncementSeverity) {
        viewModelScope.launch {
            repository.adminPublishAnnouncement(title, body, severity)
                .onSuccess { _bannerMessage.value = "Announcement broadcasted" }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    private suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = 1024
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDim || h > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                        decoder.setTargetSize((w * scale).toInt(), (h * scale).toInt())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            raw
        }.getOrNull()
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "PikoViewModel"
    }
}
