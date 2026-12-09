package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.PikoAiService
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.PikoPreferences
import com.example.data.PikoRepository
import com.example.localization.LocalPikoStrings
import com.example.localization.stringsFor
import com.example.model.UserRole
import com.example.platform.PikoAutoPublishWorker
import com.example.security.TokenVault
import com.example.ui.components.PikoGuideModal
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.theme.PikoTheme
import com.example.ui.viewmodel.AppPrefsViewModel
import com.example.ui.viewmodel.PikoViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class PikoTab {
    HOME, STUDIO, TIMELINE, HUB
}

private enum class SecondaryRoute {
    NONE, NOTIFICATIONS, ADMIN
}

private data class NavTabItem(
    val tab: PikoTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any Compose UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            PikoRootApp()
        }
    }
}

@Composable
fun PikoRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsVm: AppPrefsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AppPrefsViewModel(PikoPreferences(app))
            }
        }
    )

    val language by prefsVm.language.collectAsStateWithLifecycle()
    val themeMode by prefsVm.themeMode.collectAsStateWithLifecycle()
    val remindersEnabled by prefsVm.remindersEnabled.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            val cm = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    PikoTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalPikoStrings provides stringsFor(language)) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    currentLanguage = language,
                    onLanguageChange = { prefsVm.setLanguage(it) },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    PikoAuthenticatedShell(
                        user = user,
                        prefsVm = prefsVm,
                        remindersEnabled = remindersEnabled
                    )
                }
            }
        }
    }
}

@Composable
private fun PikoAuthenticatedShell(
    user: FirebaseUser,
    prefsVm: AppPrefsViewModel,
    remindersEnabled: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalPikoStrings.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(user.uid) {
        PikoAutoPublishWorker.ensure24HourAutoPilot(context)
    }

    val vm: PikoViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                PikoViewModel(
                    repository = PikoRepository(db),
                    aiService = PikoAiService(),
                    tokenVault = TokenVault(app),
                    preferences = PikoPreferences(app),
                    currentUserId = user.uid,
                    currentUser = user
                )
            }
        }
    )

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val accountsState by vm.socialAccounts.collectAsStateWithLifecycle()
    val postsState by vm.posts.collectAsStateWithLifecycle()
    val logsState by vm.publishingLogs.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val systemErrors by vm.systemErrors.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val editingPost by vm.editingPost.collectAsStateWithLifecycle()

    val language by prefsVm.language.collectAsStateWithLifecycle()
    val themeMode by prefsVm.themeMode.collectAsStateWithLifecycle()
    val guideCompleted by prefsVm.guideCompleted.collectAsStateWithLifecycle()

    var showGuideModal by rememberSaveable { mutableStateOf(false) }
    var autoTriggeredGuide by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(guideCompleted) {
        if (!guideCompleted && !autoTriggeredGuide) {
            autoTriggeredGuide = true
            showGuideModal = true
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val accounts = (accountsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notifsState as? UiState.Success)?.data.orEmpty()

    val isAdmin = profile?.roleEnum() == UserRole.ADMIN ||
        (user.isEmailVerified && user.email.equals(PikoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true))

    var selectedTab by rememberSaveable { mutableStateOf(PikoTab.HOME) }
    var hubInitialSection by rememberSaveable { mutableIntStateOf(0) }
    var secondaryRoute by rememberSaveable { mutableStateOf(SecondaryRoute.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    if (secondaryRoute != SecondaryRoute.NONE) {
        BackHandler { secondaryRoute = SecondaryRoute.NONE }
    } else if (selectedTab != PikoTab.HOME) {
        BackHandler { selectedTab = PikoTab.HOME }
    }

    if (showGuideModal) {
        PikoGuideModal(
            language = language,
            onDismiss = {
                showGuideModal = false
                prefsVm.setGuideCompleted(true)
            },
            onNavigateTarget = { target ->
                prefsVm.setGuideCompleted(true)
                when (target) {
                    "CHANNELS" -> {
                        hubInitialSection = 0
                        selectedTab = PikoTab.HUB
                    }
                    "STUDIO" -> {
                        vm.startEditingPost(null)
                        selectedTab = PikoTab.STUDIO
                    }
                    "TIMELINE" -> selectedTab = PikoTab.TIMELINE
                }
            }
        )
    }

    when (secondaryRoute) {
        SecondaryRoute.NOTIFICATIONS -> {
            NotificationsScreen(
                notifications = notifications,
                onBack = { secondaryRoute = SecondaryRoute.NONE },
                onMarkRead = { vm.markNotificationRead(it) },
                onMarkAllRead = { vm.markAllNotificationsRead() }
            )
            return
        }

        SecondaryRoute.ADMIN -> {
            AdminScreen(
                users = adminUsers,
                systemErrors = systemErrors,
                announcements = announcements,
                onToggleSuspension = { vm.adminToggleSuspension(it) },
                onSetUserPlan = { u, p -> vm.adminSetUserPlan(u, p) },
                onBroadcastAnnouncement = { title, body, sev -> vm.adminBroadcastAnnouncement(title, body, sev) },
                onBack = { secondaryRoute = SecondaryRoute.NONE }
            )
            return
        }

        SecondaryRoute.NONE -> Unit
    }

    val navItems = listOf(
        NavTabItem(PikoTab.HOME, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        NavTabItem(PikoTab.STUDIO, strings.navCreate, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
        NavTabItem(PikoTab.TIMELINE, strings.navSchedule, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        NavTabItem(PikoTab.HUB, strings.navHub, Icons.Filled.Hub, Icons.Outlined.Hub)
    )

    val useRail = LocalConfiguration.current.screenWidthDp >= 720

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!useRail) {
                NavigationBar {
                    navItems.forEach { item ->
                        NavigationBarItem(
                            selected = selectedTab == item.tab,
                            onClick = { selectedTab = item.tab },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == item.tab) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useRail) {
                NavigationRail {
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = selectedTab == item.tab,
                            onClick = { selectedTab = item.tab },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == item.tab) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label, maxLines = 1) }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 860.dp)) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                        },
                        label = "piko_tab_transition"
                    ) { tab ->
                        when (tab) {
                            PikoTab.HOME -> DashboardScreen(
                                profile = profile,
                                language = language,
                                accounts = accounts,
                                posts = posts,
                                logs = logs,
                                notifications = notifications,
                                announcements = announcements,
                                onOpenCreate = {
                                    vm.startEditingPost(null)
                                    selectedTab = PikoTab.STUDIO
                                },
                                onOpenSchedule = { selectedTab = PikoTab.TIMELINE },
                                onOpenChannels = {
                                    hubInitialSection = 0
                                    selectedTab = PikoTab.HUB
                                },
                                onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                onOpenGuide = { showGuideModal = true },
                                onOpenPost = { post ->
                                    vm.startEditingPost(post)
                                    selectedTab = PikoTab.STUDIO
                                }
                            )

                            PikoTab.STUDIO -> CreatePostScreen(
                                editingPost = editingPost,
                                accounts = accounts,
                                defaultTimezone = profile?.timezone ?: "UTC",
                                language = language,
                                aiState = aiState,
                                onResetAiState = { vm.resetAiState() },
                                onGenerateAi = { topic, platforms, mediaUri, mediaType ->
                                    vm.generateAiPost(context, topic, platforms, language, mediaUri, mediaType)
                                },
                                onSaveOrSchedule = { existingId, title, caption, desc, hashtags, platforms, mediaUri, mediaType, recurrence, tz, scheduledAt, status, aiGen, publishNow ->
                                    vm.saveOrSchedulePost(
                                        context = context,
                                        existingId = existingId,
                                        title = title,
                                        caption = caption,
                                        description = desc,
                                        hashtags = hashtags,
                                        platforms = platforms,
                                        mediaUri = mediaUri,
                                        mediaType = mediaType,
                                        recurrence = recurrence,
                                        timezone = tz,
                                        scheduledAtMillis = scheduledAt,
                                        targetStatus = status,
                                        aiGenerated = aiGen,
                                        publishImmediately = publishNow
                                    )
                                },
                                onDeletePost = { id ->
                                    vm.deletePost(id)
                                    vm.startEditingPost(null)
                                },
                                onCancelEdit = { vm.startEditingPost(null) }
                            )

                            PikoTab.TIMELINE -> ScheduleScreen(
                                posts = posts,
                                logs = logs,
                                timezone = profile?.timezone ?: "UTC",
                                onRunDueQueue = { vm.runDueQueueCheck(context) },
                                onEditPost = { post ->
                                    vm.startEditingPost(post)
                                    selectedTab = PikoTab.STUDIO
                                },
                                onCancelSchedule = { vm.cancelScheduledPost(it) },
                                onRetryOrPublish = { vm.publishOrRetryPost(context, it) }
                            )

                            PikoTab.HUB -> HubScreen(
                                initialSection = hubInitialSection,
                                profile = profile,
                                accounts = accounts,
                                language = language,
                                themeMode = themeMode,
                                remindersEnabled = remindersEnabled,
                                isAdmin = isAdmin,
                                hasLocalToken = { vm.hasEncryptedToken(it) },
                                onConnectAccount = { p, handle, name, token ->
                                    vm.connectSocialAccount(p, handle, name, token)
                                },
                                onDisconnectAccount = { vm.disconnectAndRevokeAccount(it) },
                                onLanguageChange = { vm.updateLanguage(it) },
                                onThemeChange = { vm.updateTheme(it) },
                                onTimezoneChange = { vm.updateTimezone(it) },
                                onRemindersToggle = { prefsVm.setRemindersEnabled(it) },
                                onPlanSelect = { vm.updateSubscriptionPlan(it) },
                                onOpenAdmin = { secondaryRoute = SecondaryRoute.ADMIN },
                                onSignOut = { signOutUser(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }
}
