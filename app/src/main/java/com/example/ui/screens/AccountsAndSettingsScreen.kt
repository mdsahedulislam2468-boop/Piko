package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalPikoStrings
import com.example.model.ConnectionMode
import com.example.model.PikoLanguage
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.model.SubscriptionPlan
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.platform.PlatformRegistry
import com.example.platform.ScheduleEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun HubScreen(
    initialSection: Int = 0,
    profile: UserProfile?,
    accounts: List<SocialAccount>,
    language: PikoLanguage,
    themeMode: ThemeMode,
    remindersEnabled: Boolean,
    isAdmin: Boolean,
    hasLocalToken: (SocialPlatform) -> Boolean,
    onConnectAccount: (SocialPlatform, handle: String, displayName: String, token: String) -> Unit,
    onDisconnectAccount: (SocialAccount) -> Unit,
    onLanguageChange: (PikoLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onTimezoneChange: (String) -> Unit,
    onRemindersToggle: (Boolean) -> Unit,
    onPlanSelect: (SubscriptionPlan) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalPikoStrings.current
    var sectionIndex by remember { mutableIntStateOf(initialSection.coerceIn(0, 1)) }

    LaunchedEffect(initialSection) {
        sectionIndex = initialSection.coerceIn(0, 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.navHub, style = MaterialTheme.typography.headlineMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = sectionIndex == 0,
                    onClick = { sectionIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Filled.Hub, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("hub_channels_tab")
                ) {
                    Text(strings.navAccounts, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = sectionIndex == 1,
                    onClick = { sectionIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Filled.Settings, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("hub_settings_tab")
                ) {
                    Text(strings.navSettings, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (sectionIndex == 0) {
            AccountsContent(
                accounts = accounts,
                hasLocalToken = hasLocalToken,
                onConnectAccount = onConnectAccount,
                onDisconnectAccount = onDisconnectAccount
            )
        } else {
            SettingsContent(
                profile = profile,
                language = language,
                themeMode = themeMode,
                remindersEnabled = remindersEnabled,
                isAdmin = isAdmin,
                onLanguageChange = onLanguageChange,
                onThemeChange = onThemeChange,
                onTimezoneChange = onTimezoneChange,
                onRemindersToggle = onRemindersToggle,
                onPlanSelect = onPlanSelect,
                onOpenAdmin = onOpenAdmin,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun AccountsContent(
    accounts: List<SocialAccount>,
    hasLocalToken: (SocialPlatform) -> Boolean,
    onConnectAccount: (SocialPlatform, handle: String, displayName: String, token: String) -> Unit,
    onDisconnectAccount: (SocialAccount) -> Unit
) {
    val strings = LocalPikoStrings.current
    var dialogPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBrush = Brush.linearGradient(
                    listOf(PikoIndigo.copy(alpha = 0.6f), PikoMint.copy(alpha = 0.45f))
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Security, null, tint = PikoIndigo)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.officialApiNoticeTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${strings.officialApiNoticeBody}\n\n1) Tap Connect below  2) Enter Page/Channel name  3) Paste authorized OAuth token (or save as Pending Review).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(SocialPlatform.entries, key = { it.name }) { platform ->
            val connected = accounts.firstOrNull { it.platformEnum() == platform }
            val adapter = PlatformRegistry.adapterFor(platform)
            val hasToken = hasLocalToken(platform)

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = platform)
                        if (connected != null) {
                            val isConfigured = connected.connectionModeEnum() == ConnectionMode.OAUTH_CONFIGURED && hasToken
                            Text(
                                text = if (isConfigured) "OAUTH CONFIGURED" else "PENDING APP REVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isConfigured) StatusSuccess else StatusWarning,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "NOT CONNECTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (connected != null) {
                        Text(
                            text = "${connected.displayName} (${connected.accountHandle})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Text(
                        text = adapter.appReviewRequirement,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Scopes: ${platform.officialScopes.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { dialogPlatform = platform },
                            modifier = Modifier.testTag("connect_${platform.name.lowercase()}_btn")
                        ) {
                            Icon(Icons.Filled.Key, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (connected != null) "Update OAuth" else strings.connectOAuth)
                        }
                        if (connected != null) {
                            OutlinedButton(
                                onClick = { onDisconnectAccount(connected) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.testTag("disconnect_${platform.name.lowercase()}_btn")
                            ) {
                                Icon(Icons.Filled.LinkOff, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.revokeToken)
                            }
                        }
                    }
                }
            }
        }
    }

    dialogPlatform?.let { platform ->
        val existing = accounts.firstOrNull { it.platformEnum() == platform }
        var handle by remember(platform) { mutableStateOf(existing?.accountHandle.orEmpty()) }
        var displayName by remember(platform) { mutableStateOf(existing?.displayName.orEmpty()) }
        var token by remember(platform) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { dialogPlatform = null },
            title = { Text("${platform.displayName} OAuth 2.0") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${strings.oauthScopesTitle}: ${platform.officialScopes.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Never enter a social account password. Provide only an authorized OAuth 2.0 access token (AES-256 encrypted in Android Keystore) or leave blank for Pending App Review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Page / Channel Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Handle (@username)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text(strings.developerTokenLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onConnectAccount(platform, handle, displayName, token)
                    dialogPlatform = null
                }) {
                    Text(strings.saveOAuthConnection)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogPlatform = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    profile: UserProfile?,
    language: PikoLanguage,
    themeMode: ThemeMode,
    remindersEnabled: Boolean,
    isAdmin: Boolean,
    onLanguageChange: (PikoLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onTimezoneChange: (String) -> Unit,
    onRemindersToggle: (Boolean) -> Unit,
    onPlanSelect: (SubscriptionPlan) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalPikoStrings.current
    var tzExpanded by remember { mutableStateOf(false) }
    val currentTimezone = profile?.timezone?.ifBlank { "UTC" } ?: "UTC"
    val currentPlan = profile?.planEnum() ?: SubscriptionPlan.FREE

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile?.displayName ?: "PIKO Creator",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = profile?.email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Role: ${profile?.role ?: "USER"} • Plan: ${currentPlan.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("open_admin_console_btn")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminPanelTitle)
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PikoLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("settings_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to strings.themeSystem,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                            )
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = tzExpanded,
                        onExpandedChange = { tzExpanded = !tzExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentTimezone,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.timezoneLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = tzExpanded,
                            onDismissRequest = { tzExpanded = false }
                        ) {
                            ScheduleEngine.commonTimezones.forEach { tz ->
                                DropdownMenuItem(
                                    text = { Text(tz) },
                                    onClick = {
                                        onTimezoneChange(tz)
                                        tzExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.enableReminders, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = remindersEnabled, onCheckedChange = onRemindersToggle)
                    }
                }
            }
        }

        item {
            Text(strings.subscriptionPlans, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(SubscriptionPlan.entries, key = { it.name }) { plan ->
            val isCurrent = currentPlan == plan
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${plan.name} • ${plan.monthlyPriceLabel}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${plan.maxConnectedAccounts} accounts • ${plan.maxMonthlyScheduledPosts} posts/mo" +
                                (if (plan.supportsRecurring) " • Recurring" else "") +
                                (if (plan.supportsTeamRoles) " • Team" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isCurrent) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = strings.currentPlan, tint = MaterialTheme.colorScheme.primary)
                    } else {
                        OutlinedButton(onClick = { onPlanSelect(plan) }) {
                            Text(strings.upgradePlan)
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }
}
