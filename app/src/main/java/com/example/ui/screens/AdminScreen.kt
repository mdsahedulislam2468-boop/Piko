package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalPikoStrings
import com.example.model.Announcement
import com.example.model.AnnouncementSeverity
import com.example.model.SubscriptionPlan
import com.example.model.SystemErrorEvent
import com.example.model.UserProfile
import com.example.ui.components.AnnouncementBanner
import com.example.ui.components.MetricStatCard
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.StatusError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    users: List<UserProfile>,
    systemErrors: List<SystemErrorEvent>,
    announcements: List<Announcement>,
    onToggleSuspension: (UserProfile) -> Unit,
    onSetUserPlan: (UserProfile, SubscriptionPlan) -> Unit,
    onBroadcastAnnouncement: (String, String, AnnouncementSeverity) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalPikoStrings.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annSeverity by remember { mutableStateOf(AnnouncementSeverity.INFO) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminPanelTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "Total Users",
                    value = users.size.toString(),
                    accent = PikoIndigo,
                    icon = Icons.Filled.People,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = "System Errors",
                    value = systemErrors.size.toString(),
                    accent = StatusError,
                    icon = Icons.Filled.BugReport,
                    modifier = Modifier.weight(1f)
                )
            }

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(strings.usersTab) })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(strings.errorsTab) })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(strings.announcementsTab) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        items(users, key = { it.userId }) { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                user.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (user.suspended) "SUSPENDED" else user.role,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.suspended) StatusError else MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SubscriptionPlan.entries.forEach { p ->
                                            FilterChip(
                                                selected = user.planEnum() == p,
                                                onClick = { onSetUserPlan(user, p) },
                                                label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        OutlinedButton(onClick = { onToggleSuspension(user) }) {
                                            Text(if (user.suspended) strings.unsuspendUser else strings.suspendUser)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(systemErrors, key = { it.id }) { err ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${err.platform} • ${err.code}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StatusError
                                    )
                                    Text(err.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "User: ${err.userId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = annTitle,
                                        onValueChange = { annTitle = it.take(120) },
                                        label = { Text("Title") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = annBody,
                                        onValueChange = { annBody = it.take(1000) },
                                        label = { Text("Announcement Message") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AnnouncementSeverity.entries.forEach { sev ->
                                            FilterChip(
                                                selected = annSeverity == sev,
                                                onClick = { annSeverity = sev },
                                                label = { Text(sev.name) }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (annTitle.isNotBlank() && annBody.isNotBlank()) {
                                                onBroadcastAnnouncement(annTitle, annBody, annSeverity)
                                                annTitle = ""
                                                annBody = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.Campaign, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.postAnnouncement)
                                    }
                                }
                            }
                        }
                        items(announcements, key = { it.id }) { ann ->
                            AnnouncementBanner(announcement = ann)
                        }
                    }
                }
            }
        }
    }
}
