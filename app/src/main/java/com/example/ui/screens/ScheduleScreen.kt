package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalPikoStrings
import com.example.model.PostStatus
import com.example.model.PublishingLog
import com.example.model.ScheduledPost
import com.example.platform.ScheduleEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun ScheduleScreen(
    posts: List<ScheduledPost>,
    logs: List<PublishingLog>,
    timezone: String,
    onRunDueQueue: () -> Unit,
    onEditPost: (ScheduledPost) -> Unit,
    onCancelSchedule: (ScheduledPost) -> Unit,
    onRetryOrPublish: (ScheduledPost) -> Unit
) {
    val strings = LocalPikoStrings.current
    // 0 = Calendar, 1 = Queue, 2 = History
    var selectedSegment by remember { mutableIntStateOf(0) }
    var selectedDayOfMonth by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }

    val tz = remember(timezone) { TimeZone.getTimeZone(timezone.ifBlank { "UTC" }) }
    val monthCal = remember(tz) { Calendar.getInstance(tz) }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthTitle = remember(tz) {
        SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = tz }.format(monthCal.time)
    }

    val scheduledByDay = remember(posts, tz) {
        posts.filter { it.scheduledAtMillis > 0L }.groupBy { post ->
            Calendar.getInstance(tz).apply { timeInMillis = post.scheduledAtMillis }
                .get(Calendar.DAY_OF_MONTH)
        }
    }

    val visiblePosts = remember(posts, selectedSegment, selectedDayOfMonth, scheduledByDay) {
        if (selectedSegment == 0) {
            scheduledByDay[selectedDayOfMonth].orEmpty().sortedBy { it.scheduledAtMillis }
        } else {
            posts.sortedByDescending { it.scheduledAtMillis }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navSchedule, style = MaterialTheme.typography.headlineMedium)
                com.example.ui.components.LiveEngineBadge(label = strings.autoPilot24hBadge)
            }
        }

        // Crisp 3-Segment Timeline Switcher
        item {
            val segments = listOf(
                Triple(0, strings.calendarView, Icons.Filled.CalendarMonth) to "schedule_calendar_tab",
                Triple(1, strings.queueView, Icons.Filled.ViewAgenda) to "schedule_queue_tab",
                Triple(2, strings.navHistory, Icons.Filled.History) to "schedule_history_tab"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                segments.forEachIndexed { idx, (spec, tag) ->
                    val (segIdx, label, icon) = spec
                    SegmentedButton(
                        selected = selectedSegment == segIdx,
                        onClick = { selectedSegment = segIdx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = segments.size),
                        icon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag(tag)
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (selectedSegment == 2) {
            if (logs.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No publishing attempts recorded yet. Schedule or trigger a post to inspect official API execution logs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    val matchingPost = posts.firstOrNull { it.id == log.postId }
                    HistoryLogCard(
                        log = log,
                        matchingPost = matchingPost,
                        retryLabel = strings.retryPublish,
                        onRetryPost = onRetryOrPublish
                    )
                }
            }
        } else {
            item {
                Button(
                    onClick = onRunDueQueue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_due_queue_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Process Due Scheduled Posts")
                }
            }

            if (selectedSegment == 0) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "$monthTitle ($timezone)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val rows = (1..daysInMonth).chunked(7)
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    week.forEach { day ->
                                        val count = scheduledByDay[day]?.size ?: 0
                                        val isSelected = day == selectedDayOfMonth
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                )
                                                .border(
                                                    width = if (count > 0 && !isSelected) 1.5.dp else 0.dp,
                                                    color = if (count > 0 && !isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                                    shape = MaterialTheme.shapes.small
                                                )
                                                .clickable { selectedDayOfMonth = day },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = day.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (count > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                else MaterialTheme.colorScheme.secondary
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    repeat(7 - week.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (visiblePosts.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (selectedSegment == 0) "No posts scheduled on day $selectedDayOfMonth." else "No posts queued yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(visiblePosts, key = { it.id }) { post ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                    text = post.title.ifBlank { post.caption.take(40).ifBlank { "Draft" } },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(status = post.statusEnum())
                            }
                            Text(
                                text = ScheduleEngine.formatMillisInTimezone(post.scheduledAtMillis, post.timezone) +
                                    if (post.recurrence != "NONE") " • ${post.recurrence}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                post.platformEnums().forEach { PlatformBadge(platform = it, compact = true) }
                            }
                            if (!post.lastError.isNullOrBlank()) {
                                Text(
                                    text = post.lastError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (post.statusEnum() != PostStatus.PUBLISHED) {
                                    OutlinedButton(onClick = { onEditPost(post) }) {
                                        Icon(Icons.Filled.Edit, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                }
                                if (post.statusEnum() == PostStatus.SCHEDULED) {
                                    TextButton(onClick = { onCancelSchedule(post) }) {
                                        Icon(Icons.Filled.Cancel, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.cancelSchedule)
                                    }
                                }
                                if (post.statusEnum() == PostStatus.FAILED || post.statusEnum() == PostStatus.SCHEDULED) {
                                    TextButton(onClick = { onRetryOrPublish(post) }) {
                                        Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (post.statusEnum() == PostStatus.FAILED) strings.retryPublish else "Run Now")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
