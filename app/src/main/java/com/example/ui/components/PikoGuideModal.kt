package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.PikoLanguage
import com.example.model.SocialPlatform
import com.example.ui.theme.PikoAmber
import com.example.ui.theme.PikoCoral
import com.example.ui.theme.PikoCyan
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint

private data class GuideStepInfo(
    val number: String,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val ctaEn: String?,
    val ctaBn: String?,
    val icon: ImageVector,
    val accent: Color,
    val actionTarget: String?
)

private val PikoGuideSteps = listOf(
    GuideStepInfo(
        number = "1",
        titleEn = "Connect Your Official Channels",
        titleBn = "ধাপ ১: অফিশিয়াল চ্যানেল যুক্ত করুন",
        bodyEn = "Open Hub -> Channels to connect Facebook, Instagram Pro, TikTok, or YouTube using official OAuth 2.0 tokens. PIKO never asks for passwords and encrypts tokens in Android Keystore.",
        bodyBn = "হাব -> চ্যানেল ট্যাবে গিয়ে Facebook, Instagram, TikTok ও YouTube অফিশিয়াল OAuth 2.0 দিয়ে যুক্ত করুন। PIKO কখনো পাসওয়ার্ড চায় না এবং টোকেন AES-256 এনক্রিপ্টেড রাখে।",
        ctaEn = "Go to Channels",
        ctaBn = "চ্যানেল যুক্ত করুন",
        icon = Icons.Filled.Hub,
        accent = PikoCyan,
        actionTarget = "CHANNELS"
    ),
    GuideStepInfo(
        number = "2",
        titleEn = "Craft Posts Automatically with AI",
        titleBn = "ধাপ ২: Gemini AI দিয়ে পোস্ট বানান",
        bodyEn = "Open Studio, type any short idea or pick a photo/video, and tap Magic Craft. PIKO writes engaging Bengali or English captions, titles, and hashtags in seconds.",
        bodyBn = "স্টুডিওতে গিয়ে শুধু আপনার বিষয় লিখুন বা ছবি/ভিডিও দিন, তারপর 'AI ম্যাজিক' চাপুন। Gemini AI সাথে সাথে বাংলা বা ইংরেজিতে আকর্ষণীয় ক্যাপশন ও হ্যাশট্যাগ লিখে দেবে।",
        ctaEn = "Open Studio",
        ctaBn = "স্টুডিও খুলুন",
        icon = Icons.Filled.AutoAwesome,
        accent = PikoIndigo,
        actionTarget = "STUDIO"
    ),
    GuideStepInfo(
        number = "3",
        titleEn = "Check Authentic Platform Previews",
        titleBn = "ধাপ ৩: আসল প্ল্যাটফর্ম প্রিভিউ ও নিয়ম দেখুন",
        bodyEn = "Preview how your post actually looks inside Facebook, Instagram, TikTok, and YouTube before posting. PIKO checks video, title, and caption rules automatically.",
        bodyBn = "পোস্ট করার আগেই আসল Facebook, Instagram, TikTok ও YouTube ফিডে কেমন দেখাবে তা দেখে নিন। YouTube/TikTok-এর ভিডিও বা শিরোনাম শর্ত অ্যাপ নিজেই যাচাই করে।",
        ctaEn = null,
        ctaBn = null,
        icon = Icons.Filled.Verified,
        accent = PikoCoral,
        actionTarget = null
    ),
    GuideStepInfo(
        number = "4",
        titleEn = "24-Hour Auto-Pilot Scheduling",
        titleBn = "ধাপ ৪: ২৪ ঘন্টা অটো-পোস্ট শিডিউল",
        bodyEn = "Pick any hour across the 24-hour clock (00:00–23:59), select your timezone and repeat cycle (Daily/Weekly), and PIKO's 24H background engine publishes automatically.",
        bodyBn = "দিন-রাত ২৪ ঘন্টার (০০:০০–২৩:৫৯) যেকোনো সময় ও টাইমজোন বেছে নিন, অথবা দৈনিক/সাপ্তাহিক রিপিট দিন। PIKO-র ২৪ ঘন্টা ব্যাকগ্রাউন্ড ইঞ্জিন নিজেই পোস্ট করে দেবে।",
        ctaEn = "Open Timeline",
        ctaBn = "টাইমলাইন দেখুন",
        icon = Icons.Filled.Schedule,
        accent = PikoMint,
        actionTarget = "TIMELINE"
    ),
    GuideStepInfo(
        number = "5",
        titleEn = "Track Live Logs & Retry Anytime",
        titleBn = "ধাপ ৫: লাইভ হিস্ট্রি ও রিট্রাই",
        bodyEn = "Every publish attempt records genuine API success or error feedback in Timeline -> History along with push alerts, so you can fix and retry in one tap.",
        bodyBn = "টাইমলাইন -> ইতিহাস অংশে প্রতিটি পোস্টের আসল API সফলতা বা ত্রুটি দেখতে পারবেন এবং প্রয়োজন হলে এক ট্যাপে আবার চেষ্টা করতে পারবেন।",
        ctaEn = null,
        ctaBn = null,
        icon = Icons.Filled.History,
        accent = PikoAmber,
        actionTarget = null
    )
)

@Composable
fun PikoGuideModal(
    language: PikoLanguage,
    onDismiss: () -> Unit,
    onNavigateTarget: (String) -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = PikoGuideSteps[stepIndex]
    val isBn = language == PikoLanguage.BN

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("piko_guide_modal"),
            accentBrush = Brush.linearGradient(
                listOf(step.accent, PikoIndigo, PikoCyan)
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Text(
                            text = if (isBn) "PIKO গাইড (${stepIndex + 1}/5)" else "PIKO Academy (${stepIndex + 1}/5)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("guide_close_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Guide")
                    }
                }

                // Interactive step selector pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PikoGuideSteps.forEachIndexed { idx, item ->
                        val active = idx == stepIndex
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { stepIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) item.accent else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (active) item.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.number,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Active step showcase
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = step.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, step.accent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(step.accent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(step.icon, contentDescription = null, tint = step.accent)
                            }
                            Text(
                                text = if (isBn) step.titleBn else step.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (isBn) step.bodyBn else step.bodyEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (stepIndex == 0 || stepIndex == 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SocialPlatform.entries.forEach { p ->
                                    SocialBrandMark(platform = p, size = 24.dp)
                                }
                            }
                        }

                        val cta = if (isBn) step.ctaBn else step.ctaEn
                        val target = step.actionTarget
                        if (cta != null && target != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onNavigateTarget(target)
                                },
                                border = BorderStroke(1.dp, step.accent)
                            ) {
                                Text(cta, color = step.accent, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = step.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { if (stepIndex > 0) stepIndex-- else onDismiss() }
                    ) {
                        Text(
                            if (stepIndex > 0) (if (isBn) "আগের ধাপ" else "Back")
                            else (if (isBn) "পরে দেখব" else "Skip")
                        )
                    }

                    Button(
                        onClick = {
                            if (stepIndex < PikoGuideSteps.lastIndex) stepIndex++ else onDismiss()
                        },
                        modifier = Modifier.testTag("guide_next_btn")
                    ) {
                        Text(
                            if (stepIndex < PikoGuideSteps.lastIndex) (if (isBn) "পরবর্তী ধাপ" else "Next Step")
                            else (if (isBn) "সব বুঝেছি!" else "Start Creating!")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartCoachTipBanner(
    title: String,
    subtitle: String,
    actionLabel: String,
    accent: Color,
    onAction: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        accentBrush = Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), PikoIndigo.copy(alpha = 0.5f))),
        containerColor = accent.copy(alpha = 0.10f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.School, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("coach_primary_action_btn")
                ) {
                    Text(actionLabel)
                }
                TextButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("coach_open_guide_btn")
                ) {
                    Text("?")
                }
            }
        }
    }
}
