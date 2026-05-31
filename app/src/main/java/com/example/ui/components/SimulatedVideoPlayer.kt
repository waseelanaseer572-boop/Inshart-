package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.Video
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SimulatedVideoPlayer(
    video: Video,
    viewModel: AppViewModel,
    onShowComments: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(true) }
    var showPlayFlash by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val isLiked by viewModel.isVideoLiked(video.id).collectAsState(initial = false)
    val isSaved by viewModel.isVideoSaved(video.id).collectAsState(initial = false)

    // Double-tap Floating heart overlay animation state
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var heartOffset by remember { mutableStateOf(Offset(0f, 0f)) }

    // Vinyl record rotation
    val infiniteTransition = rememberInfiniteTransition(label = "player_transition")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Flowing neon wave parameter for atmospheric render
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    // Seek track timeline progress simulation
    var timelineProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, video.videoSpeed) {
        if (isPlaying) {
            val speedFactor = video.videoSpeed
            while (true) {
                delay(33) // ~30 fps update
                val increment = (0.01f / 3f) * speedFactor
                timelineProgress = (timelineProgress + increment) % 1f
            }
        }
    }

    // Colors gradient mapped to design selection index
    val gradientColors = when (video.videoThemeColorIndex) {
        0 -> listOf(Color(0xFFFE2C55), Color(0xFF1A0B2E), Color(0xFF25F4EE)) // Pink/Purple/Cyan
        1 -> listOf(Color(0xFFFF9100), Color(0xFF2E1B00), Color(0xFFFF3D00)) // Sunset Gold/Red
        2 -> listOf(Color(0xFF00E676), Color(0xFF0D2418), Color(0xFF00B0FF)) // Forest Jade/Sky
        3 -> listOf(Color(0xFFD500F9), Color(0xFF250033), Color(0xFFFF1744)) // Violet/Crimson
        else -> listOf(Color(0xFF111111), Color(0xFF222222), Color(0xFF000000))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .combinedClickable(
                onClick = {
                    isPlaying = !isPlaying
                    showPlayFlash = true
                    scope.launch {
                        delay(400)
                        showPlayFlash = false
                    }
                },
                onDoubleClick = {
                    heartOffset = Offset(250f, 600f)
                    showDoubleTapHeart = true
                    scope.launch {
                        if (!isLiked) {
                            viewModel.toggleLike(video.id)
                        }
                        delay(650)
                        showDoubleTapHeart = false
                    }
                }
            )
    ) {
        // High fidelity visual rendering canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Render dynamic background aura
            val backdrop = Brush.radialGradient(
                colors = gradientColors,
                center = Offset(width / 2f, height / 2f),
                radius = width * 1.5f
            )
            drawRect(brush = backdrop)

            // Draw audio sound wave ripples responding to animated progression
            val primaryColor = gradientColors.first()
            val cyanColor = Color(0xFF25F4EE)
            val centerY = height * 0.52f
            val count = 28
            val padding = width / (count + 1)

            for (i in 0 until count) {
                val x = padding * (i + 1)
                // Generate simulated oscillating sine spectrum bar heights
                val normalizedIdx = i.toFloat() / count
                val amplitude = height * 0.12f * if (isPlaying) 1f else 0.1f
                val waveHeight = sin(normalizedIdx * 4f + waveOffset) * amplitude + amplitude
                val strokeWidth = 8f

                drawLine(
                    color = primaryColor.copy(alpha = 0.65f),
                    start = Offset(x, centerY - waveHeight / 2f),
                    end = Offset(x, centerY + waveHeight / 2f),
                    strokeWidth = strokeWidth
                )
                
                // Overlay inner bright layer
                drawLine(
                    color = cyanColor.copy(alpha = 0.85f),
                    start = Offset(x, centerY - waveHeight * 0.35f),
                    end = Offset(x, centerY + waveHeight * 0.35f),
                    strokeWidth = strokeWidth * 0.5f
                )
            }
        }

        // Overlay Dark subtle Vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        // Floating Double Tap Heart Particle Overlay
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = fadeIn() + scaleIn(initialScale = 0.4f),
            exit = fadeOut() + scaleOut(targetScale = 1.3f)
        ) {
            Box(
                modifier = Modifier
                    .offset(
                        x = (heartOffset.x / 3f).dp.coerceIn(20.dp, 300.dp),
                        y = (heartOffset.y / 3f).dp.coerceIn(60.dp, 600.dp)
                    )
                    .size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFFE2C55),
                    modifier = Modifier.size(72.dp)
                )
            }
        }

        // Action Play/Pause indicators
        AnimatedVisibility(
            visible = showPlayFlash,
            enter = fadeIn(animationSpec = tween(100)),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.PlayArrow else Icons.Filled.PlayArrow, // Rotate or pause representation
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .rotate(if (isPlaying) 0f else 90f)
                )
            }
        }

        // RIGHT ACTION OVERLAY (Follow, Like, Comment, Share, Save, Vinyl)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Creator profile avatar with follow button
            Box(
                modifier = Modifier.padding(bottom = 8.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                AvatarView(
                    avatarId = video.creatorAvatar,
                    size = 46.dp,
                    borderColor = Color.White
                )
                
                // Simulated check or plus follow button
                var isFollowingCreator by remember { mutableStateOf(false) }
                LaunchedEffect(video.creatorUsername) {
                    viewModel.isFollowing(video.creatorUsername).collectLatest { isFollowingCreator = it }
                }

                if (!isFollowingCreator && viewModel.currentUser.value?.username != video.creatorUsername) {
                    Box(
                        modifier = Modifier
                            .offset(y = 6.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFE2C55))
                            .clickable { viewModel.toggleFollow(video.creatorUsername) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Like action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { viewModel.toggleLike(video.id) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFE2C55) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${video.likesCount + if (isLiked) 1 else 0}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Comment action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onShowComments,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${video.commentsCount}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Save action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { viewModel.toggleSave(video.id) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (isSaved) Color(0xFFFFC107) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${video.savesCount + if (isSaved) 1 else 0}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Share action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${video.sharesCount}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Animated Rotating Vinyl Disc representing soundtrack
            Box(
                modifier = Modifier
                    .rotate(if (isPlaying) rotationAngle else 0f)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black)
                    .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                Color.DarkGray, Color.Black, Color.DarkGray, Color.Black
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Spinning mini record center
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFE2C55))
                )
            }
        }

        // BOTTOM TEXT DETAILS OVERLAY (Creator, Caption, Tag, Speed scale, Music stream name)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 14.dp, end = 80.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Username badge
            Text(
                text = "@${video.creatorUsername}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            // Dynamic video descriptions
            Text(
                text = video.description,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 13.5.sp,
                maxLines = 3
            )

            // Hashtags rendered in color highlights
            if (video.hashtags.isNotEmpty()) {
                val tags = video.hashtags.split(",").map { "#$it" }.joinToString(" ")
                Text(
                    text = tags,
                    color = Color(0xFF25F4EE),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Video Speed multiplier notice if custom scale applied
            if (video.videoSpeed != 1.0f) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFE2C55).copy(alpha = 0.35f))
                        .border(1.dp, Color(0xFFFE2C55).copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "FX Speed: ${video.videoSpeed}x",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            // Soundtrack scrolling animation
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow, // Simulates note
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Original Audio - @${video.creatorUsername}",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        // Seek timeline tracker line
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(timelineProgress)
                    .background(Color(0xFFFE2C55))
            )
        }
    }
}
