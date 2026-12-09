package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.MediaType
import com.example.model.SocialPlatform
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InstagramAmber
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.InstagramPurple
import com.example.ui.theme.InstagramRose
import com.example.ui.theme.PikoCoral
import com.example.ui.theme.PikoCyan
import com.example.ui.theme.PikoIndigo
import com.example.ui.theme.PikoMint
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokDark
import com.example.ui.theme.TikTokMagenta
import com.example.ui.theme.YouTubeRed

@Composable
fun PikoBrandLogo(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(
                Brush.linearGradient(
                    listOf(PikoIndigo, PikoCyan, PikoCoral)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = w * 0.16f
            // Crisp 'P' & forward spark
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.14f),
                size = Size(w * 0.56f, h * 0.44f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.28f, h * 0.14f),
                end = Offset(w * 0.28f, h * 0.88f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = TikTokCyan,
                radius = w * 0.11f,
                center = Offset(w * 0.78f, h * 0.78f)
            )
        }
    }
}

@Composable
fun SocialBrandMark(platform: SocialPlatform, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    when (platform) {
        SocialPlatform.FACEBOOK -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(FacebookBlue),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.65f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val stroke = w * 0.19f
                    val path = Path().apply {
                        moveTo(w * 0.52f, h * 0.96f)
                        lineTo(w * 0.52f, h * 0.26f)
                        quadraticTo(w * 0.52f, h * 0.08f, w * 0.76f, h * 0.08f)
                    }
                    drawPath(path, Color.White, style = Stroke(width = stroke, cap = StrokeCap.Round))
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.30f, h * 0.48f),
                        end = Offset(w * 0.74f, h * 0.48f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        SocialPlatform.INSTAGRAM -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(
                        Brush.linearGradient(
                            listOf(InstagramAmber, InstagramRose, InstagramPurple, InstagramBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val stroke = this.size.width * 0.13f
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(this.size.width * 0.28f, this.size.width * 0.28f),
                        style = Stroke(width = stroke)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = this.size.width * 0.21f,
                        style = Stroke(width = stroke)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = this.size.width * 0.07f,
                        center = Offset(this.size.width * 0.76f, this.size.height * 0.24f)
                    )
                }
            }
        }

        SocialPlatform.TIKTOK -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(TikTokDark)
                    .border(0.75.dp, TikTokCyan.copy(alpha = 0.5f), RoundedCornerShape(size * 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.66f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val stroke = w * 0.16f
                    val dx = w * 0.07f
                    // Cyan left offset glyph
                    drawLine(TikTokCyan, Offset(w * 0.54f - dx, h * 0.14f), Offset(w * 0.54f - dx, h * 0.72f), stroke, StrokeCap.Round)
                    drawArc(TikTokCyan, 0f, 250f, false, Offset(w * 0.18f - dx, h * 0.50f), Size(w * 0.36f, h * 0.36f), style = Stroke(stroke, cap = StrokeCap.Round))
                    // Magenta right offset glyph
                    drawLine(TikTokMagenta, Offset(w * 0.54f + dx, h * 0.16f), Offset(w * 0.54f + dx, h * 0.72f), stroke, StrokeCap.Round)
                    drawArc(TikTokMagenta, 0f, 250f, false, Offset(w * 0.18f + dx, h * 0.50f), Size(w * 0.36f, h * 0.36f), style = Stroke(stroke, cap = StrokeCap.Round))
                    // Crisp white center core + flag
                    drawLine(Color.White, Offset(w * 0.54f, h * 0.15f), Offset(w * 0.54f, h * 0.72f), stroke, StrokeCap.Round)
                    drawArc(Color.White, 180f, -100f, false, Offset(w * 0.54f, h * 0.02f), Size(w * 0.34f, h * 0.30f), style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color.White, 0f, 240f, false, Offset(w * 0.18f, h * 0.50f), Size(w * 0.36f, h * 0.36f), style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }

        SocialPlatform.YOUTUBE -> {
            Box(
                modifier = modifier
                    .size(width = size * 1.18f, height = size * 0.85f)
                    .clip(RoundedCornerShape(size * 0.25f))
                    .background(YouTubeRed),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.42f)) {
                    val path = Path().apply {
                        moveTo(this@Canvas.size.width * 0.22f, this@Canvas.size.height * 0.12f)
                        lineTo(this@Canvas.size.width * 0.88f, this@Canvas.size.height * 0.50f)
                        lineTo(this@Canvas.size.width * 0.22f, this@Canvas.size.height * 0.88f)
                        close()
                    }
                    drawPath(path, Color.White)
                }
            }
        }
    }
}

@Composable
fun AuthenticPlatformPreviewCard(
    platform: SocialPlatform,
    channelName: String,
    title: String,
    caption: String,
    description: String,
    hashtags: List<String>,
    mediaUri: String?,
    mediaType: MediaType,
    modifier: Modifier = Modifier
) {
    val cleanTags = hashtags.joinToString(" ")
    when (platform) {
        SocialPlatform.FACEBOOK -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, FacebookBlue.copy(alpha = 0.45f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SocialBrandMark(SocialPlatform.FACEBOOK, size = 34.dp)
                            Column {
                                Text(
                                    text = channelName.ifBlank { "Your Facebook Page" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Just now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Icon(Icons.Filled.Public, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Icon(Icons.Filled.MoreHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text(
                        text = caption.ifBlank { "Your Facebook status update appears right here..." },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    if (cleanTags.isNotBlank()) {
                        Text(
                            text = cleanTags,
                            style = MaterialTheme.typography.bodySmall,
                            color = FacebookBlue,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }

                    PreviewMediaSlot(mediaUri = mediaUri, mediaType = mediaType, height = 170.dp)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp, start = 14.dp, end = 14.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        PreviewActionPill(Icons.Filled.ThumbUpOffAlt, "Like")
                        PreviewActionPill(Icons.Filled.ChatBubbleOutline, "Comment")
                        PreviewActionPill(Icons.Filled.Share, "Share")
                    }
                }
            }
        }

        SocialPlatform.INSTAGRAM -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(InstagramAmber, InstagramRose, InstagramPurple))
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(
                                        2.dp,
                                        Brush.linearGradient(listOf(InstagramAmber, InstagramRose, InstagramPurple)),
                                        CircleShape
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SocialBrandMark(SocialPlatform.INSTAGRAM, size = 24.dp)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = channelName.ifBlank { "instagram_creator" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(Icons.Filled.Verified, null, tint = FacebookBlue, modifier = Modifier.size(14.dp))
                            }
                        }
                        Icon(Icons.Filled.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (mediaType != MediaType.NONE && !mediaUri.isNullOrBlank()) {
                        PreviewMediaSlot(mediaUri = mediaUri, mediaType = mediaType, height = 210.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(InstagramAmber.copy(alpha = 0.25f), InstagramRose.copy(alpha = 0.25f), InstagramPurple.copy(alpha = 0.25f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Instagram Photo / Reel Frame",
                                style = MaterialTheme.typography.labelLarge,
                                color = InstagramRose,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Filled.FavoriteBorder, contentDescription = null)
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null)
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        }
                        Icon(Icons.Filled.BookmarkBorder, contentDescription = null)
                    }

                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${channelName.ifBlank { "instagram_creator" }}  ${caption.ifBlank { "Write your Instagram caption..." }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (cleanTags.isNotBlank()) {
                            Text(cleanTags, style = MaterialTheme.typography.bodySmall, color = InstagramBlue)
                        }
                    }
                }
            }
        }

        SocialPlatform.TIKTOK -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = TikTokDark,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(TikTokCyan, TikTokMagenta))
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                ) {
                    if (mediaType == MediaType.IMAGE && !mediaUri.isNullOrBlank()) {
                        AsyncImage(
                            model = mediaUri,
                            contentDescription = "TikTok video stage",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(TikTokDark.copy(alpha = 0.25f), TikTokDark.copy(alpha = 0.88f))
                                )
                            )
                    )
                    // Top live header
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Following", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
                        Text("For You", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    // Center play badge
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(28.dp)
                        )
                    }

                    // Right action rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SocialBrandMark(SocialPlatform.TIKTOK, size = 30.dp)
                        Icon(Icons.Filled.Favorite, null, tint = TikTokMagenta, modifier = Modifier.size(22.dp))
                        Icon(Icons.Filled.ChatBubbleOutline, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    // Bottom caption overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, end = 56.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "@${channelName.ifBlank { "tiktok_creator" }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = caption.ifBlank { "Your TikTok video caption..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cleanTags.isNotBlank()) {
                            Text(
                                text = cleanTags,
                                style = MaterialTheme.typography.labelSmall,
                                color = TikTokCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.MusicNote, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Original Sound • PIKO Studio", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }

        SocialPlatform.YOUTUBE -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.5f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(TikTokDark),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mediaType == MediaType.IMAGE && !mediaUri.isNullOrBlank()) {
                            AsyncImage(
                                model = mediaUri,
                                contentDescription = "YouTube video thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        SocialBrandMark(SocialPlatform.YOUTUBE, size = 44.dp)
                        // Bottom scrub bar
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(4.dp)
                                    .background(YouTubeRed)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.78f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "0:59",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title.ifBlank { "Add your YouTube Video Title..." },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SocialBrandMark(SocialPlatform.YOUTUBE, size = 24.dp)
                                Text(
                                    text = channelName.ifBlank { "Your YouTube Channel" },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Surface(shape = CircleShape, color = YouTubeRed) {
                                Text(
                                    text = "Subscribe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        val ytDesc = description.ifBlank { caption }
                        if (ytDesc.isNotBlank()) {
                            Text(
                                text = ytDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (cleanTags.isNotBlank()) {
                            Text(cleanTags, style = MaterialTheme.typography.labelSmall, color = FacebookBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMediaSlot(mediaUri: String?, mediaType: MediaType, height: Dp) {
    if (mediaType == MediaType.IMAGE && !mediaUri.isNullOrBlank()) {
        AsyncImage(
            model = mediaUri,
            contentDescription = "Post media preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        )
    } else if (mediaType == MediaType.VIDEO && !mediaUri.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(TikTokDark),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Videocam, null, tint = PikoMint)
                Text("Video Ready for Publishing", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PreviewActionPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
