package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalPikoStrings
import com.example.model.Announcement
import com.example.model.AppNotification
import com.example.model.ConnectionMode
import com.example.model.PikoLanguage
import com.example.model.PostStatus
import com.example.model.PublishingLog
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.UserProfile
import com.example.platform.ScheduleEngine
import com.example.ui.components.AnnouncementBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveEngineBadge
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PikoBrandLogo
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PlatformStatusBarChart
import com.example.ui.components.QuickActionPill
import com.example.ui.components.SmartCoachTipBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.PikoCoral
import com.example.ui.theme.PikoCyan
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    language: PikoLanguage,
    accounts: List<SocialAccount>,
    posts: List<ScheduledPost>,
    logs: List<PublishingLog>,
    notifications: List<AppNotification>,
    announcements: List<Announcement>,
    onOpenCreate: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenPost: (ScheduledPost) -> Unit
) {
    val strings = LocalPikoStrings.current
    val isBn = language == PikoLanguage.BN
    val connectedCount = accounts.count { it.connectionModeEnum() != ConnectionMode.DISCONNECTED }
    val scheduledPosts = posts.filter { it.statusEnum() == PostStatus.SCHEDULED }
    val publishedCount = posts.count { it.statusEnum() == PostStatus.PUBLISHED }
    val failedCount = posts.count { it.statusEnum() == PostStatus.FAILED }
    val unreadNotifCount = notifications.count { !it.read }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (profile?.suspended == true) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusError)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusError)
                        Text(
                            text = strings.accountSuspendedNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusError
                        )
                    }
                }
            }
        }

        // Digital Glass Command Header with PIKO Logo, 24H Auto-Pilot & Interactive Guide Trigger
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBrush = Brush.linearGradient(
                    listOf(PikoIndigo, PikoCyan, PikoCoral)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_piko_hero_banner_1796755123088),
                        contentDescription = "PIKO Command Center Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PikoBrandLogo(size = 30.dp)
                                    LiveEngineBadge(label = strings.autoPilot24hBadge)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = PikoCyan.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, PikoCyan.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenGuide)
                                            .testTag("dashboard_guide_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.School, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = strings.guideButtonLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onOpenNotifications,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .testTag("dashboard_notifications_btn")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifCount > 0) {
                                                    Badge { Text(unreadNotifCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Notifications,
                                                contentDescription = strings.notificationsTitle,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = profile?.displayName?.takeIf { it.isNotBlank() } ?: strings.appName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.tagline} • ${profile?.planEnum()?.name ?: "FREE"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Self-Teaching Contextual Smart Coach Tip
        item {
            when {
                connectedCount == 0 -> SmartCoachTipBanner(
                    title = if (isBn) "শুরু করার ধাপ ১: আপনার চ্যানেল যুক্ত করুন" else "Step 1: Connect Your Social Channels",
                    subtitle = if (isBn) "Facebook, Instagram, TikTok অথবা YouTube অ্যাকাউন্ট যুক্ত করে ২৪ ঘন্টা অটো-পাবলিশিং শুরু করুন।"
                    else "Connect Facebook, Instagram, TikTok or YouTube with official OAuth to start 24/7 auto-publishing.",
                    actionLabel = if (isBn) "চ্যানেল যুক্ত করুন" else "Connect Channels",
                    accent = PikoCyan,
                    onAction = onOpenChannels,
                    onOpenGuide = onOpenGuide
                )

                posts.isEmpty() -> SmartCoachTipBanner(
                    title = if (isBn) "ধাপ ২: Gemini AI দিয়ে প্রথম পোস্ট বানান" else "Step 2: Craft Your First AI Post",
                    subtitle = if (isBn) "স্টুডিওতে টপিক লিখে AI দিয়ে পোস্ট তৈরি করুন এবং আসল Facebook/TikTok/YouTube প্রিভিউ দেখে ২৪ ঘন্টার যেকোনো সময়ে শিডিউল করুন।"
                    else "Use AI Studio to craft a post, preview its original Facebook/Instagram/TikTok/YouTube card, and schedule across 24 hours.",
                    actionLabel = if (isBn) "স্টুডিও খুলুন" else "Open Studio",
                    accent = PikoIndigo,
                    onAction = onOpenCreate,
                    onOpenGuide = onOpenGuide
                )

                else -> SmartCoachTipBanner(
                    title = if (isBn) "২৪ ঘন্টা অটো-পোস্ট চালু আছে" else "24-Hour Auto-Pilot Running",
                    subtitle = if (isBn) "অ্যাপ বন্ধ থাকলেও ${scheduledPosts.size}টি শিডিউলড পোস্ট নির্ধারিত সময়ে অটো-চেক ও পাবলিশ হবে।"
                    else "${scheduledPosts.size} scheduled posts monitored around the clock across 24 hours.",
                    actionLabel = if (isBn) "টাইমলাইন দেখুন" else "View Timeline",
                    accent = PikoMint,
                    onAction = onOpenSchedule,
                    onOpenGuide = onOpenGuide
                )
            }
        }

        // 1-Tap Multi-Color Digital Quick Launch Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.quickActionsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionPill(
                        title = strings.createPost,
                        icon = Icons.Filled.AutoAwesome,
                        accent = PikoIndigo,
                        onClick = onOpenCreate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_create_btn")
                    )
                    QuickActionPill(
                        title = strings.navSchedule,
                        icon = Icons.Filled.CalendarMonth,
                        accent = PikoCoral,
                        onClick = onOpenSchedule,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_timeline_btn")
                    )
                    QuickActionPill(
                        title = strings.connectedAccounts,
                        icon = Icons.Filled.Hub,
                        accent = PikoCyan,
                        onClick = onOpenChannels,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_channels_btn")
                    )
                }
            }
        }

        // Active Admin Announcements
        items(announcements.filter { it.active }.take(2), key = { it.id }) { ann ->
            AnnouncementBanner(announcement = ann)
        }

        // Multi-Chroma 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        title = strings.connectedAccounts,
                        value = connectedCount.toString(),
                        accent = PikoCyan,
                        icon = Icons.Filled.Hub,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.scheduledPosts,
                        value = scheduledPosts.size.toString(),
                        accent = PikoIndigo,
                        icon = Icons.Filled.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        title = strings.publishedPosts,
                        value = publishedCount.toString(),
                        accent = StatusSuccess,
                        icon = Icons.Filled.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.failedPosts,
                        value = failedCount.toString(),
                        accent = PikoCoral,
                        icon = Icons.Filled.ErrorOutline,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Channel Pulse Visualization
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.platformStatus,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                PlatformStatusBarChart(posts = posts)
            }
        }

        // Upcoming Posts
        item {
            Text(
                text = strings.upcomingPosts,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (scheduledPosts.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenCreate)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_piko_empty_calendar_1796755121331),
                            contentDescription = strings.noUpcomingTitle,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.noUpcomingTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = strings.noUpcomingBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(scheduledPosts.sortedBy { it.scheduledAtMillis }.take(4), key = { it.id }) { post ->
                DashboardPostRow(post = post, onClick = { onOpenPost(post) })
            }
        }

        if (logs.isNotEmpty()) {
            item {
                Text(
                    text = strings.recentActivity,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(logs.take(4), key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformBadge(platform = log.platformEnum(), compact = true)
                            Column {
                                Text(
                                    text = log.postTitle.ifBlank { log.platform },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = log.errorMessage ?: ScheduleEngine.formatMillisInTimezone(
                                        log.attemptedAtMillis,
                                        log.timezone
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = log.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.status == "SUCCESS") StatusSuccess else StatusError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardPostRow(post: ScheduledPost, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.title.ifBlank { post.caption.take(40).ifBlank { "Untitled Post" } },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(status = post.statusEnum())
            }
            Text(
                text = ScheduleEngine.formatMillisInTimezone(post.scheduledAtMillis, post.timezone),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                post.platformEnums().forEach { PlatformBadge(platform = it, compact = true) }
            }
        }
    }
}
