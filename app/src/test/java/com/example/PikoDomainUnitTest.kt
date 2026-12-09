package com.example

import com.example.localization.BengaliStrings
import com.example.localization.EnglishStrings
import com.example.model.MediaType
import com.example.model.PostStatus
import com.example.model.RecurrenceType
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.model.SubscriptionPlan
import com.example.platform.PlatformRegistry
import com.example.platform.PostContentValidator
import com.example.platform.PublishOutcome
import com.example.platform.ScheduleEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PikoDomainUnitTest {

    @Test
    fun `platform validator enforces media and title constraints`() {
        val igIssues = PostContentValidator.validateForPlatforms(
            title = "",
            caption = "Check out our launch!",
            description = "",
            hashtags = listOf("#PIKO"),
            platforms = listOf(SocialPlatform.INSTAGRAM),
            mediaType = MediaType.NONE
        )
        assertTrue(igIssues.any { it.platform == SocialPlatform.INSTAGRAM })

        val ytIssues = PostContentValidator.validateForPlatforms(
            title = "",
            caption = "Clip",
            description = "Desc",
            hashtags = emptyList(),
            platforms = listOf(SocialPlatform.YOUTUBE),
            mediaType = MediaType.IMAGE
        )
        assertEquals(2, ytIssues.size)

        val validFb = PostContentValidator.validateForPlatforms(
            title = "Hello",
            caption = "Status update",
            description = "",
            hashtags = listOf("#Launch"),
            platforms = listOf(SocialPlatform.FACEBOOK),
            mediaType = MediaType.NONE
        )
        assertTrue(validFb.isEmpty())
    }

    @Test
    fun `subscription quotas enforce account and post limits`() {
        assertTrue(PostContentValidator.checkAccountQuota(SubscriptionPlan.FREE, 2))
        assertFalse(PostContentValidator.checkAccountQuota(SubscriptionPlan.FREE, 3))
        assertTrue(PostContentValidator.checkAccountQuota(SubscriptionPlan.PRO, 9))
        assertFalse(PostContentValidator.checkMonthlyPostQuota(SubscriptionPlan.FREE, 15))
        assertTrue(PostContentValidator.checkMonthlyPostQuota(SubscriptionPlan.BUSINESS, 150))
    }

    @Test
    fun `schedule engine handles timezone formatting and recurrence`() {
        val baseMillis = ScheduleEngine.buildScheduledMillis(
            year = 2026,
            monthZeroBased = 11,
            dayOfMonth = 10,
            hourOfDay = 14,
            minute = 30,
            timezoneId = "Asia/Dhaka"
        )
        val formatted = ScheduleEngine.formatMillisInTimezone(baseMillis, "Asia/Dhaka")
        assertTrue(formatted.contains("Asia/Dhaka"))

        val nextDaily = ScheduleEngine.calculateNextRecurrenceMillis(baseMillis, RecurrenceType.DAILY, "Asia/Dhaka")
        assertNotNull(nextDaily)
        assertEquals(86_400_000L, nextDaily!! - baseMillis)

        val nextWeekly = ScheduleEngine.calculateNextRecurrenceMillis(baseMillis, RecurrenceType.WEEKLY, "Asia/Dhaka")
        assertNotNull(nextWeekly)
        assertEquals(7L * 86_400_000L, nextWeekly!! - baseMillis)

        val nextMonthly = ScheduleEngine.calculateNextRecurrenceMillis(baseMillis, RecurrenceType.MONTHLY, "Asia/Dhaka")
        assertNotNull(nextMonthly)
        assertTrue(nextMonthly!! > nextWeekly)
    }

    @Test
    fun `official adapters honestly fail without authorized OAuth token`() = runTest {
        val post = ScheduledPost(
            id = "p1",
            userId = "u1",
            title = "Test Video",
            caption = "Caption",
            description = "Description",
            platforms = listOf(SocialPlatform.YOUTUBE.name, SocialPlatform.TIKTOK.name, SocialPlatform.FACEBOOK.name),
            mediaType = MediaType.VIDEO.name,
            status = PostStatus.SCHEDULED.name
        )
        val ytAccount = SocialAccount(
            id = "acc_youtube",
            userId = "u1",
            platform = SocialPlatform.YOUTUBE.name,
            accountHandle = "@creator",
            displayName = "Creator YT"
        )
        val ytOutcome = PlatformRegistry.adapterFor(SocialPlatform.YOUTUBE).publish(post, ytAccount, null)
        assertTrue(ytOutcome is PublishOutcome.Failed)
        val failed = ytOutcome as PublishOutcome.Failed
        assertEquals(401, failed.httpStatus)
        assertTrue(failed.retryable)

        val fbOutcome = PlatformRegistry.adapterFor(SocialPlatform.FACEBOOK).publish(post, null, null)
        assertTrue(fbOutcome is PublishOutcome.Failed)
        assertEquals("ACCOUNT_NOT_CONNECTED", (fbOutcome as PublishOutcome.Failed).errorCode)
    }

    @Test
    fun `schedule engine 24-hour slots always resolve to future timestamps`() {
        val now = System.currentTimeMillis()
        for (hour in listOf(0, 2, 6, 12, 18, 22, 23)) {
            val next = ScheduleEngine.buildNextOccurrenceForHour(hour, 0, "Asia/Dhaka")
            assertTrue("Hour $hour should resolve in future", next > now)
        }
    }

    @Test
    fun `bilingual strings provide non-blank English and Bengali copy`() {
        assertTrue(EnglishStrings.signInWithGoogle.isNotBlank())
        assertTrue(BengaliStrings.signInWithGoogle.isNotBlank())
        assertTrue(EnglishStrings.tagline != BengaliStrings.tagline)
        assertTrue(EnglishStrings.guideButtonLabel.isNotBlank())
        assertTrue(BengaliStrings.guideButtonLabel.isNotBlank())
        assertTrue(BengaliStrings.autoPilot24hBadge.contains("২৪"))
    }
}
