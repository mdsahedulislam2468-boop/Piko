package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Announcement
import com.example.model.AnnouncementSeverity
import com.example.model.PostStatus
import com.example.model.ScheduledPost
import com.example.model.SocialPlatform
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InstagramRose
import com.example.ui.theme.PikoCoral
import com.example.ui.theme.PikoCyan
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TikTokTeal
import com.example.ui.theme.YouTubeRed

fun platformColor(platform: SocialPlatform): Color = when (platform) {
    SocialPlatform.FACEBOOK -> FacebookBlue
    SocialPlatform.INSTAGRAM -> InstagramRose
    SocialPlatform.TIKTOK -> TikTokTeal
    SocialPlatform.YOUTUBE -> YouTubeRed
}

fun platformIcon(platform: SocialPlatform): ImageVector = when (platform) {
    SocialPlatform.FACEBOOK -> Icons.Filled.Public
    SocialPlatform.INSTAGRAM -> Icons.Filled.CameraAlt
    SocialPlatform.TIKTOK -> Icons.Filled.MusicNote
    SocialPlatform.YOUTUBE -> Icons.Filled.PlayCircleFilled
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBrush: Brush = Brush.linearGradient(
        listOf(
            PikoIndigo.copy(alpha = 0.50f),
            PikoCyan.copy(alpha = 0.40f),
            PikoCoral.copy(alpha = 0.35f)
        )
    ),
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        tonalElevation = 3.dp,
        border = BorderStroke(1.2.dp, accentBrush)
    ) {
        content()
    }
}

@Composable
fun LiveEngineBadge(label: String, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "piko_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = PikoMint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, PikoMint.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(PikoMint)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PikoMint,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun QuickActionPill(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlatformBadge(
    platform: SocialPlatform,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val color = platformColor(platform)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SocialBrandMark(
                platform = platform,
                size = if (compact) 16.dp else 18.dp
            )
            if (!compact) {
                Text(
                    text = platform.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: PostStatus, modifier: Modifier = Modifier) {
    val (color, icon) = when (status) {
        PostStatus.PUBLISHED -> StatusSuccess to Icons.Filled.CheckCircle
        PostStatus.SCHEDULED -> PikoIndigo to Icons.Filled.Schedule
        PostStatus.PUBLISHING -> StatusWarning to Icons.Filled.Schedule
        PostStatus.FAILED -> StatusError to Icons.Filled.ErrorOutline
        PostStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Filled.Schedule
        PostStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Filled.Warning
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = status.name,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        accentBrush = Brush.linearGradient(
            listOf(accent.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlatformStatusBarChart(
    posts: List<ScheduledPost>,
    modifier: Modifier = Modifier
) {
    val rows = SocialPlatform.entries.map { platform ->
        val matching = posts.filter { platform in it.platformEnums() }
        Triple(
            platform,
            matching.count { it.statusEnum() == PostStatus.PUBLISHED },
            matching.count { it.statusEnum() == PostStatus.SCHEDULED } to
                matching.count { it.statusEnum() == PostStatus.FAILED }
        )
    }
    val maxTotal = rows.maxOfOrNull { it.second + it.third.first + it.third.second }?.coerceAtLeast(1) ?: 1

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { (platform, published, scheduledAndFailed) ->
                val (scheduled, failed) = scheduledAndFailed
                val total = published + scheduled + failed
                val pColor = platformColor(platform)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlatformBadge(platform = platform, compact = true)
                    Text(
                        text = platform.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(74.dp)
                    )
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                    ) {
                        val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        drawRoundRect(
                            color = pColor.copy(alpha = 0.14f),
                            size = size,
                            cornerRadius = radius
                        )
                        if (total > 0) {
                            var startX = 0f
                            val pubW = size.width * (published.toFloat() / maxTotal.toFloat())
                            val schW = size.width * (scheduled.toFloat() / maxTotal.toFloat())
                            val failW = size.width * (failed.toFloat() / maxTotal.toFloat())

                            if (pubW > 0f) {
                                drawRoundRect(
                                    color = StatusSuccess,
                                    topLeft = Offset(startX, 0f),
                                    size = Size(pubW, size.height),
                                    cornerRadius = radius
                                )
                                startX += pubW
                            }
                            if (schW > 0f) {
                                drawRoundRect(
                                    color = PikoIndigo,
                                    topLeft = Offset(startX, 0f),
                                    size = Size(schW, size.height),
                                    cornerRadius = radius
                                )
                                startX += schW
                            }
                            if (failW > 0f) {
                                drawRoundRect(
                                    color = StatusError,
                                    topLeft = Offset(startX, 0f),
                                    size = Size(failW, size.height),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                    Text(
                        text = "$published/$scheduled/$failed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = StatusSuccess, label = "Published")
                LegendDot(color = PikoIndigo, label = "Queued")
                LegendDot(color = StatusError, label = "Failed")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AnnouncementBanner(announcement: Announcement, modifier: Modifier = Modifier) {
    val accent = when (announcement.severityEnum()) {
        AnnouncementSeverity.INFO -> MaterialTheme.colorScheme.primary
        AnnouncementSeverity.WARNING -> StatusWarning
        AnnouncementSeverity.MAINTENANCE -> StatusError
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(
                Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.04f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.40f), MaterialTheme.shapes.medium)
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = announcement.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
