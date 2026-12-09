package com.example.data

import com.example.model.Announcement
import com.example.model.AnnouncementSeverity
import com.example.model.AppNotification
import com.example.model.ConnectionMode
import com.example.model.LogStatus
import com.example.model.NotificationType
import com.example.model.PikoLanguage
import com.example.model.PostStatus
import com.example.model.PublishingLog
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.model.SubscriptionPlan
import com.example.model.SystemErrorEvent
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.TimeZone

class PikoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val isBootstrapAdmin = user.isEmailVerified &&
                user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

            val newProfile = UserProfile(
                userId = user.uid,
                displayName = user.displayName?.take(80)?.ifBlank { null }
                    ?: user.email?.substringBefore("@")?.take(80)
                    ?: "Creator",
                email = user.email.orEmpty().take(160),
                photoUrl = user.photoUrl?.toString()?.take(500),
                role = if (isBootstrapAdmin) UserRole.ADMIN.name else UserRole.USER.name,
                plan = SubscriptionPlan.FREE.name,
                suspended = false,
                preferredLanguage = PikoLanguage.EN.name,
                themeMode = ThemeMode.SYSTEM.name,
                timezone = TimeZone.getDefault().id.ifBlank { "UTC" }.take(64)
            )
            docRef.set(newProfile.toCreateMap()).await()
            Result.success(newProfile.copy(id = user.uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeSocialAccounts(userId: String): Flow<List<SocialAccount>> = flow {
        val path = "users/$userId/social_accounts"
        emitAll(
            db.collection("users").document(userId).collection("social_accounts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SocialAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePosts(userId: String): Flow<List<ScheduledPost>> = flow {
        val path = "users/$userId/posts"
        emitAll(
            db.collection("users").document(userId).collection("posts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScheduledPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePublishingLogs(userId: String): Flow<List<PublishingLog>> = flow {
        val path = "users/$userId/publishing_logs"
        emitAll(
            db.collection("users").document(userId).collection("publishing_logs")
                .orderBy("attemptedAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublishingLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeSystemErrors(userId: String, isAdmin: Boolean): Flow<List<SystemErrorEvent>> = flow {
        val path = "system_errors"
        val query = if (isAdmin) {
            db.collection("system_errors").orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
        } else {
            db.collection("system_errors").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SystemErrorEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun updateUserPreferences(
        language: PikoLanguage? = null,
        themeMode: ThemeMode? = null,
        timezone: String? = null,
        plan: SubscriptionPlan? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            language?.let { updates["preferredLanguage"] = it.name }
            themeMode?.let { updates["themeMode"] = it.name }
            timezone?.let { updates["timezone"] = it.take(64) }
            plan?.let { updates["plan"] = it.name }

            db.collection("users").document(activeUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSocialAccount(account: SocialAccount): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docId = account.id.ifBlank { "acc_${account.platform.lowercase()}" }
        val path = "users/$uid/social_accounts/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
                .collection("social_accounts").document(docId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updates = mapOf(
                    "accountHandle" to account.accountHandle.take(100),
                    "displayName" to account.displayName.take(100),
                    "connectionMode" to account.connectionMode,
                    "grantedScopes" to account.grantedScopes.take(10),
                    "tokenExpiresAtMillis" to account.tokenExpiresAtMillis.coerceAtLeast(0L),
                    "credentialNote" to account.credentialNote?.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                docRef.update(updates).await()
            } else {
                docRef.set(account.copy(userId = activeUid).toCreateMap()).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSocialAccount(accountId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/social_accounts/$accountId"
        return try {
            val activeUid = requireUserId()
            require(accountId.isNotBlank())
            db.collection("users").document(activeUid)
                .collection("social_accounts").document(accountId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePost(post: ScheduledPost): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val isNew = post.id.isBlank()
        val colRef = db.collection("users").document(uid).collection("posts")
        val docRef = if (isNew) colRef.document() else colRef.document(post.id)
        val path = "users/$uid/posts/${docRef.id}"
        return try {
            val activeUid = requireUserId()
            val finalRef = db.collection("users").document(activeUid)
                .collection("posts").document(docRef.id)
            if (isNew) {
                finalRef.set(post.copy(userId = activeUid).toCreateMap()).await()
            } else {
                val updates = mapOf(
                    "title" to post.title.take(120),
                    "caption" to post.caption.take(5000),
                    "description" to post.description.take(5000),
                    "hashtags" to post.hashtags.take(30),
                    "platforms" to post.platforms.take(4),
                    "mediaUri" to post.mediaUri?.take(500),
                    "mediaType" to post.mediaType,
                    "status" to post.status,
                    "recurrence" to post.recurrence,
                    "timezone" to post.timezone.take(64),
                    "scheduledAtMillis" to post.scheduledAtMillis.coerceAtLeast(0L),
                    "retryCount" to post.retryCount.coerceIn(0L, 10L),
                    "lastError" to post.lastError?.take(500),
                    "aiGenerated" to post.aiGenerated,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                finalRef.update(updates).await()
            }
            Result.success(finalRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostStatus(
        postId: String,
        status: PostStatus,
        lastError: String? = null,
        incrementRetry: Boolean = false,
        nextScheduledMillis: Long? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/posts/$postId"
        return try {
            val activeUid = requireUserId()
            require(postId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastError != null) {
                updates["lastError"] = lastError.take(500)
            }
            if (incrementRetry) {
                updates["retryCount"] = FieldValue.increment(1L)
            }
            if (nextScheduledMillis != null) {
                updates["scheduledAtMillis"] = nextScheduledMillis.coerceAtLeast(0L)
            }
            db.collection("users").document(activeUid)
                .collection("posts").document(postId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/posts/$postId"
        return try {
            val activeUid = requireUserId()
            require(postId.isNotBlank())
            db.collection("users").document(activeUid)
                .collection("posts").document(postId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPublishingLog(log: PublishingLog): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/publishing_logs"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
                .collection("publishing_logs").document()
            docRef.set(log.copy(userId = activeUid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSystemError(platform: SocialPlatform, code: String, message: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "system_errors"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("system_errors").document()
            val event = SystemErrorEvent(
                userId = activeUid,
                platform = platform.name,
                code = code,
                message = message
            )
            docRef.set(event.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        type: NotificationType,
        title: String,
        message: String,
        platform: SocialPlatform? = null,
        relatedPostId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/notifications"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
                .collection("notifications").document()
            val notification = AppNotification(
                userId = activeUid,
                type = type.name,
                title = title,
                message = message,
                platform = platform?.name,
                relatedPostId = relatedPostId,
                read = false
            )
            docRef.set(notification.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/notifications/$notificationId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Admin actions
    suspend fun adminUpdateUser(
        targetUserId: String,
        suspended: Boolean? = null,
        plan: SubscriptionPlan? = null,
        role: UserRole? = null
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            suspended?.let { updates["suspended"] = it }
            plan?.let { updates["plan"] = it.name }
            role?.let { updates["role"] = it.name }
            db.collection("users").document(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(
        title: String,
        body: String,
        severity: AnnouncementSeverity
    ): Result<Unit> {
        val path = "announcements"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("announcements").document()
            val announcement = Announcement(
                authorId = activeUid,
                title = title,
                body = body,
                severity = severity.name,
                active = true
            )
            docRef.set(announcement.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logScopedFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "mdsahedulislam.2468@gmail.com"
    }
}
