package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.LocalPikoStrings
import com.example.model.MediaType
import com.example.model.PikoLanguage
import com.example.model.PostStatus
import com.example.model.RecurrenceType
import com.example.model.ScheduledPost
import com.example.model.SocialAccount
import com.example.model.SocialPlatform
import com.example.platform.PlatformValidationIssue
import com.example.platform.PostContentValidator
import com.example.platform.ScheduleEngine
import com.example.ui.components.AuthenticPlatformPreviewCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveEngineBadge
import com.example.ui.components.SocialBrandMark
import com.example.ui.theme.PikoCoral
import com.example.ui.theme.PikoCyan
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.AiGenState
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    editingPost: ScheduledPost?,
    accounts: List<SocialAccount> = emptyList(),
    defaultTimezone: String,
    language: PikoLanguage,
    aiState: AiGenState,
    onResetAiState: () -> Unit,
    onGenerateAi: (topic: String, platforms: List<SocialPlatform>, mediaUri: String?, mediaType: MediaType) -> Unit,
    onSaveOrSchedule: (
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
        publishImmediately: Boolean
    ) -> Unit,
    onDeletePost: (String) -> Unit,
    onCancelEdit: () -> Unit
) {
    val strings = LocalPikoStrings.current
    val context = LocalContext.current
    val isBn = language == PikoLanguage.BN

    var aiPrompt by remember(editingPost?.id) { mutableStateOf("") }
    var title by remember(editingPost?.id) { mutableStateOf(editingPost?.title.orEmpty()) }
    var caption by remember(editingPost?.id) { mutableStateOf(editingPost?.caption.orEmpty()) }
    var description by remember(editingPost?.id) { mutableStateOf(editingPost?.description.orEmpty()) }
    var hashtagsRaw by remember(editingPost?.id) {
        mutableStateOf(editingPost?.hashtags?.joinToString(" ").orEmpty())
    }
    var selectedPlatforms by remember(editingPost?.id) {
        mutableStateOf(
            editingPost?.platformEnums()?.takeIf { it.isNotEmpty() }
                ?: listOf(SocialPlatform.FACEBOOK)
        )
    }
    var mediaUri by remember(editingPost?.id) { mutableStateOf(editingPost?.mediaUri) }
    var mediaType by remember(editingPost?.id) {
        mutableStateOf(editingPost?.mediaTypeEnum() ?: MediaType.NONE)
    }
    var recurrence by remember(editingPost?.id) {
        mutableStateOf(editingPost?.recurrenceEnum() ?: RecurrenceType.NONE)
    }
    var timezone by remember(editingPost?.id) {
        mutableStateOf(editingPost?.timezone?.ifBlank { null } ?: defaultTimezone.ifBlank { "UTC" })
    }
    var scheduledMillis by remember(editingPost?.id) {
        mutableLongStateOf(
            editingPost?.scheduledAtMillis?.takeIf { it > 0L }
                ?: (System.currentTimeMillis() + 3_600_000L)
        )
    }
    var aiUsed by remember(editingPost?.id) { mutableStateOf(editingPost?.aiGenerated ?: false) }
    var aiBestTimeHint by remember { mutableStateOf<String?>(null) }
    var previewTabIndex by remember { mutableIntStateOf(0) }
    var timezoneMenuExpanded by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember(editingPost?.id) {
        mutableStateOf(
            editingPost != null && (editingPost.title.isNotBlank() || editingPost.description.isNotBlank() || editingPost.recurrence != "NONE")
        )
    }

    LaunchedEffect(selectedPlatforms) {
        if (SocialPlatform.YOUTUBE in selectedPlatforms) {
            showAdvancedOptions = true
        }
    }

    LaunchedEffect(aiState) {
        if (aiState is AiGenState.Ready) {
            val s = aiState.suggestion
            if (s.title.isNotBlank()) title = s.title
            if (s.caption.isNotBlank()) caption = s.caption
            if (s.description.isNotBlank()) description = s.description
            if (s.hashtags.isNotEmpty()) hashtagsRaw = s.hashtags.joinToString(" ")
            aiBestTimeHint = s.bestTimeHint.takeIf { it.isNotBlank() }
            aiUsed = true
            onResetAiState()
        }
    }

    val parsedHashtags = remember(hashtagsRaw) {
        hashtagsRaw.split(',', ' ', '\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
            .take(30)
    }

    val validationIssues: List<PlatformValidationIssue> = remember(
        title, caption, description, parsedHashtags, selectedPlatforms, mediaType
    ) {
        PostContentValidator.validateForPlatforms(
            title = title,
            caption = caption,
            description = description,
            hashtags = parsedHashtags,
            platforms = selectedPlatforms,
            mediaType = mediaType
        )
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri.toString()
            mediaType = MediaType.IMAGE
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri.toString()
            mediaType = MediaType.VIDEO
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Interactive Self-Teaching Workflow Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (editingPost != null) strings.editPost else strings.createPost,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        LiveEngineBadge(label = strings.engineLiveLabel)
                    }
                    if (editingPost != null) {
                        TextButton(onClick = onCancelEdit) {
                            Text(strings.createPost)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PikoIndigo.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, PikoCyan.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (isBn) "সহজ ধাপ: ১. চ্যানেল বাছাই -> ২. AI দিয়ে ক্যাপশন -> ৩. অরিজিনাল প্রিভিউ -> ৪. ২৪ ঘন্টা শিডিউল"
                        else "Quick Flow: 1. Pick Channels -> 2. AI Craft -> 3. Original Preview -> 4. Schedule 24H",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Sleek AI Magic Prompt Bar
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBrush = Brush.linearGradient(listOf(PikoIndigo, PikoCyan, PikoCoral))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PikoIndigo)
                        Text(
                            text = "PIKO AI Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = aiPrompt,
                        onValueChange = { aiPrompt = it },
                        placeholder = {
                            Text(
                                if (isBn) "যেকোনো টপিক লিখুন, AI পোস্ট তৈরি করবে..."
                                else "Describe your idea or tone, AI writes the rest..."
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_topic_input"),
                        maxLines = 3
                    )

                    Button(
                        onClick = { onGenerateAi(aiPrompt, selectedPlatforms, mediaUri, mediaType) },
                        enabled = aiState !is AiGenState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_generate_button")
                    ) {
                        if (aiState is AiGenState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.aiGenerating, maxLines = 1)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (mediaType == MediaType.IMAGE) strings.aiAnalyzeImageBtn else strings.aiOptimizeBtn,
                                maxLines = 1
                            )
                        }
                    }

                    if (aiState is AiGenState.Error) {
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (!aiBestTimeHint.isNullOrBlank()) {
                        Text("AI Tip: $aiBestTimeHint", style = MaterialTheme.typography.bodySmall, color = PikoMint)
                    }
                }
            }
        }

        // Authentic Channel Selector + Media Picker
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.selectPlatforms, style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SocialPlatform.entries.forEach { platform ->
                            val isSelected = platform in selectedPlatforms
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedPlatforms = if (isSelected) {
                                        if (selectedPlatforms.size > 1) selectedPlatforms - platform else selectedPlatforms
                                    } else {
                                        selectedPlatforms + platform
                                    }
                                },
                                label = { Text(platform.displayName) },
                                leadingIcon = { SocialBrandMark(platform = platform, size = 18.dp) },
                                modifier = Modifier.testTag("platform_chip_${platform.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickImage)
                        }
                        OutlinedButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_video_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickVideo)
                        }
                    }

                    AnimatedVisibility(visible = mediaType != MediaType.NONE && !mediaUri.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (mediaType == MediaType.IMAGE) {
                                AsyncImage(
                                    model = mediaUri,
                                    contentDescription = "Selected post image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Videocam, contentDescription = null)
                                    Text(
                                        text = "Video: ${mediaUri?.substringAfterLast('/') ?: "attached"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    mediaUri = null
                                    mediaType = MediaType.NONE
                                },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = strings.clearMedia)
                            }
                        }
                    }
                }
            }
        }

        // Caption & Hashtags
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(5000) },
                        label = { Text("${strings.captionLabel} (${caption.length})") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_caption_input")
                    )
                    OutlinedTextField(
                        value = hashtagsRaw,
                        onValueChange = { hashtagsRaw = it },
                        label = { Text("${strings.hashtagsLabel} (${parsedHashtags.size})") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_hashtags_input")
                    )
                }
            }
        }

        // Expandable More Options (Title, Description, Timezone, Repeat)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAdvancedOptions = !showAdvancedOptions }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = PikoIndigo, modifier = Modifier.size(18.dp))
                            Text(strings.advancedOptions, style = MaterialTheme.typography.titleSmall)
                        }
                        Icon(
                            imageVector = if (showAdvancedOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedOptions) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it.take(120) },
                                label = { Text(strings.postTitleLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_title_input")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it.take(5000) },
                                label = { Text(strings.descriptionLabel) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_description_input")
                            )
                            ExposedDropdownMenuBox(
                                expanded = timezoneMenuExpanded,
                                onExpandedChange = { timezoneMenuExpanded = !timezoneMenuExpanded }
                            ) {
                                OutlinedTextField(
                                    value = timezone,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.timezoneLabel) },
                                    leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = timezoneMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = timezoneMenuExpanded,
                                    onDismissRequest = { timezoneMenuExpanded = false }
                                ) {
                                    ScheduleEngine.commonTimezones.forEach { tz ->
                                        DropdownMenuItem(
                                            text = { Text(tz) },
                                            onClick = {
                                                timezone = tz
                                                timezoneMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Text(strings.recurrenceLabel, style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RecurrenceType.entries.forEach { rec ->
                                    FilterChip(
                                        selected = recurrence == rec,
                                        onClick = { recurrence = rec },
                                        label = { Text(rec.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Validation Warnings
        if (validationIssues.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Warning, null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                            Text(strings.validationPrefix, style = MaterialTheme.typography.titleSmall, color = StatusWarning)
                        }
                        validationIssues.forEach { issue ->
                            Text(
                                text = "• ${issue.message}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("validation_issue_${issue.platform.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 24-Hour Smart Time Grid & 24-Hour Clock Picker
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBrush = Brush.linearGradient(listOf(PikoCyan.copy(alpha = 0.65f), PikoIndigo.copy(alpha = 0.5f)))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, null, tint = PikoCyan, modifier = Modifier.size(18.dp))
                        Text(strings.schedule24hTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = ScheduleEngine.formatMillisInTimezone(scheduledMillis, timezone),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "+1h" to { System.currentTimeMillis() + 3_600_000L },
                            "+3h" to { System.currentTimeMillis() + 10_800_000L },
                            "06:00" to { ScheduleEngine.buildNextOccurrenceForHour(6, 0, timezone) },
                            "12:00" to { ScheduleEngine.buildNextOccurrenceForHour(12, 0, timezone) },
                            "18:00" to { ScheduleEngine.buildNextOccurrenceForHour(18, 0, timezone) },
                            "22:00" to { ScheduleEngine.buildNextOccurrenceForHour(22, 0, timezone) },
                            "02:00" to { ScheduleEngine.buildNextOccurrenceForHour(2, 0, timezone) }
                        ).forEach { (label, compute) ->
                            FilterChip(
                                selected = false,
                                onClick = { scheduledMillis = compute() },
                                label = { Text(label) },
                                modifier = Modifier.testTag("quick_24h_${label.replace(":", "")}")
                            )
                        }

                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance(TimeZone.getTimeZone(timezone)).apply {
                                    timeInMillis = scheduledMillis
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        TimePickerDialog(
                                            context,
                                            { _, h, min ->
                                                scheduledMillis = ScheduleEngine.buildScheduledMillis(
                                                    y, m, d, h, min, timezone
                                                )
                                            },
                                            cal.get(Calendar.HOUR_OF_DAY),
                                            cal.get(Calendar.MINUTE),
                                            true
                                        ).show()
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            leadingIcon = { Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp)) },
                            label = { Text(strings.quickCustomTime) },
                            modifier = Modifier.testTag("quick_schedule_custom")
                        )
                    }
                }
            }
        }

        // Authentic Native Social Platform Preview (Facebook, Instagram, TikTok, YouTube)
        item {
            val previewPlatforms = selectedPlatforms.ifEmpty { listOf(SocialPlatform.FACEBOOK) }
            val safeIndex = previewTabIndex.coerceIn(0, previewPlatforms.lastIndex)
            val activePreviewPlatform = previewPlatforms[safeIndex]
            val channelName = accounts.firstOrNull { it.platformEnum() == activePreviewPlatform }?.displayName.orEmpty()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.previewPost, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (previewPlatforms.size > 1) {
                    TabRow(selectedTabIndex = safeIndex) {
                        previewPlatforms.forEachIndexed { idx, p ->
                            Tab(
                                selected = idx == safeIndex,
                                onClick = { previewTabIndex = idx },
                                icon = { SocialBrandMark(platform = p, size = 18.dp) },
                                text = { Text(p.displayName, maxLines = 1) }
                            )
                        }
                    }
                }
                AuthenticPlatformPreviewCard(
                    platform = activePreviewPlatform,
                    channelName = channelName,
                    title = title,
                    caption = caption,
                    description = description,
                    hashtags = parsedHashtags,
                    mediaUri = mediaUri,
                    mediaType = mediaType
                )
            }
        }

        // Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveOrSchedule(
                                editingPost?.id.orEmpty(),
                                title, caption, description, parsedHashtags,
                                selectedPlatforms, mediaUri, mediaType, recurrence,
                                timezone, 0L, PostStatus.DRAFT, aiUsed, false
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.saveDraft)
                    }

                    Button(
                        onClick = {
                            onSaveOrSchedule(
                                editingPost?.id.orEmpty(),
                                title, caption, description, parsedHashtags,
                                selectedPlatforms, mediaUri, mediaType, recurrence,
                                timezone, scheduledMillis, PostStatus.SCHEDULED, aiUsed, false
                            )
                        },
                        enabled = validationIssues.isEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("schedule_post_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.schedulePost)
                    }
                }

                Button(
                    onClick = {
                        onSaveOrSchedule(
                            editingPost?.id.orEmpty(),
                            title, caption, description, parsedHashtags,
                            selectedPlatforms, mediaUri, mediaType, recurrence,
                            timezone, System.currentTimeMillis(), PostStatus.PUBLISHING, aiUsed, true
                        )
                    },
                    enabled = validationIssues.isEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("publish_now_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.publishNow)
                }

                if (editingPost != null) {
                    OutlinedButton(
                        onClick = { onDeletePost(editingPost.id) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_draft_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.deleteDraft)
                    }
                }
            }
        }
    }
}
