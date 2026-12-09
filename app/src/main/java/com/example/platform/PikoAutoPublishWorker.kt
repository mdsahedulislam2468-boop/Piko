package com.example.platform

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.PikoRepository
import com.example.model.ConnectionMode
import com.example.model.LogStatus
import com.example.model.NotificationType
import com.example.model.PostStatus
import com.example.model.PublishingLog
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.notifications.PikoNotificationHelper
import com.example.security.TokenVault
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class PikoAutoPublishWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser ?: return Result.success()
        val uid = currentUser.uid

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val repository = PikoRepository(db)
            val tokenVault = TokenVault(applicationContext)

            val postsSnap = db.collection("users").document(uid)
                .collection("posts")
                .whereEqualTo("status", PostStatus.SCHEDULED.name)
                .get()
                .await()

            val now = System.currentTimeMillis()
            val duePosts = postsSnap.toObjects(
                ScheduledPost::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.scheduledAtMillis in 1..now }

            if (duePosts.isEmpty()) return Result.success()

            val accountsSnap = db.collection("users").document(uid)
                .collection("social_accounts")
                .get()
                .await()
            val accounts = accountsSnap.toObjects(
                SocialAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            for (post in duePosts) {
                processDuePost(applicationContext, uid, post, accounts, repository, tokenVault)
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "24H auto-publish worker encountered an error; will retry", e)
            Result.retry()
        }
    }

    private suspend fun processDuePost(
        context: Context,
        uid: String,
        post: ScheduledPost,
        accounts: List<SocialAccount>,
        repository: PikoRepository,
        tokenVault: TokenVault
    ) {
        var allSucceeded = true
        val errors = mutableListOf<String>()
        repository.updatePostStatus(post.id, PostStatus.PUBLISHING)

        for (platform in post.platformEnums()) {
            val connectedAccount = accounts.firstOrNull {
                it.platformEnum() == platform && it.connectionModeEnum() != ConnectionMode.DISCONNECTED
            }
            val bearerToken = tokenVault.readDecryptedToken(uid, platform)
            val outcome = PlatformRegistry.adapterFor(platform).publish(post, connectedAccount, bearerToken)

            when (outcome) {
                is PublishOutcome.Success -> {
                    repository.recordPublishingLog(
                        PublishingLog(
                            userId = uid,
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
                        message = "24H Auto-Publish succeeded (${outcome.remotePostId})",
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
                            userId = uid,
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
                        title = "${platform.displayName} 24H Auto-Publish Failed",
                        message = outcome.errorMessage,
                        platform = platform,
                        relatedPostId = post.id
                    )
                    PikoNotificationHelper.showLocalAlert(
                        context,
                        (post.id + platform.name).hashCode(),
                        "${platform.displayName} Auto-Publish Failed",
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
                scheduleExactTargetCheck(context, post.id, nextMillis)
            } else {
                repository.updatePostStatus(post.id, PostStatus.PUBLISHED, lastError = null)
            }
        } else {
            repository.updatePostStatus(
                postId = post.id,
                status = PostStatus.FAILED,
                lastError = errors.joinToString(" | "),
                incrementRetry = true
            )
        }
    }

    companion object {
        private const val TAG = "PikoAutoPublishWorker"
        private const val PERIODIC_WORK_NAME = "piko_24h_auto_publish_periodic"

        fun ensure24HourAutoPilot(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val periodicRequest = PeriodicWorkRequestBuilder<PikoAutoPublishWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        }

        fun scheduleExactTargetCheck(context: Context, postId: String, targetMillis: Long) {
            val delayMillis = (targetMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<PikoAutoPublishWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "piko_post_${postId.ifBlank { targetMillis.toString() }}",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
