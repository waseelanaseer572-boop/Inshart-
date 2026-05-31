package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.Video
import com.example.ui.components.AvatarView
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun LiveScreen(
    viewModel: AppViewModel,
    onBackToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBroadcasting by viewModel.isBroadcasting.collectAsState()
    val liveComments by viewModel.liveComments.collectAsState()
    val viewerCount by viewModel.liveViewerCount.collectAsState()
    val liveStreams by viewModel.liveStreams.collectAsState()

    var streamTitle by remember { mutableStateOf("") }
    var userChatText by remember { mutableStateOf("") }
    var activeWatchingStream by remember { mutableStateOf<Video?>(null) }

    // Floating heart count for visual reaction bursts
    var heartCount by remember { mutableStateOf(0) }

    val scope = rememberCoroutineScope()

    // Stop live simulation when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopLiveSimulation()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        if (!isBroadcasting && activeWatchingStream == null) {
            // SETUP / DIRECTORY MODE: Select a stream to join, or setup your own stream!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MR TikTok LIVE",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "Go Live to connect with fans, or watch active creators now!",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                // GO LIVE setup card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🔴 Start Your Broadcast",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = streamTitle,
                            onValueChange = { streamTitle = it },
                            placeholder = { Text("Describe your stream...", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFE2C55),
                                unfocusedBorderColor = Color.DarkGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (streamTitle.isNotBlank()) {
                                    viewModel.startBroadcasting(streamTitle)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFE2C55)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            enabled = streamTitle.isNotBlank()
                        ) {
                            Text("Go LIVE Now", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // DISCOVERY LIST OF OTHER CHANNELS ACTIVE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Live Streams",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFE2C55))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("LIVE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (liveStreams.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = Color.DarkGray,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No other creators are broadcasting right now.",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(liveStreams) { stream ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeWatchingStream = stream
                                        viewModel.watchLiveStream(stream.id)
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161616))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AvatarView(avatarId = stream.creatorAvatar, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = stream.title, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(text = "Hosted by @${stream.creatorUsername}", color = Color.Gray, fontSize = 12.sp)
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = "Watch stream",
                                        tint = Color(0xFF25F4EE)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ACTIVE LIVE MODE: Shows full-bleed simulated broadcast
            val hostName = if (isBroadcasting) "You" else activeWatchingStream?.creatorFullName ?: "Creator"
            val hostUsername = if (isBroadcasting) (viewModel.currentUser.collectAsState().value?.username ?: "me") else activeWatchingStream?.creatorUsername ?: "creator"
            val hostAvatar = if (isBroadcasting) (viewModel.currentUser.collectAsState().value?.profilePicPath ?: "avatar_creator") else activeWatchingStream?.creatorAvatar ?: "avatar_creator"
            val liveTitleText = if (isBroadcasting) streamTitle else activeWatchingStream?.title ?: "Live Broadcast"

            // Full Bleed animated aura background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFE2C55).copy(alpha = 0.4f),
                                Color(0xFF0F0F0F),
                                Color(0xFF25F4EE).copy(alpha = 0.25f)
                            )
                        )
                    )
            )

            // Header info layer overlay over stream feed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    AvatarView(avatarId = hostAvatar, size = 32.dp, borderWidth = 1.dp)
                    Column {
                        Text(text = hostName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(text = "${viewerCount} watching", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFFE2C55))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("LIVE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                }

                // Stop or Exit Stream action
                IconButton(
                    onClick = {
                        if (isBroadcasting) {
                            viewModel.stopBroadcasting()
                        } else {
                            activeWatchingStream = null
                            viewModel.stopLiveSimulation()
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Exit broadcast",
                        tint = Color.White
                    )
                }
            }

            // Central broadcast title bubble
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFFE2C55).copy(alpha = 0.2f))
                    .border(1.dp, Color(0xFFFE2C55).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Topic: \"$liveTitleText\"",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Floating Hearts reaction bursting animation overlays
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 120.dp, end = 20.dp)
                    .size(100.dp, 250.dp)
            ) {
                // When heartCount increments, render floating hearts
                for (i in 0 until heartCount.coerceAtMost(8)) {
                    val floatY = remember { Animatable(0f) }
                    val floatX = remember { Animatable(0f) }
                    val opacity = remember { Animatable(1f) }

                    LaunchedEffect(heartCount) {
                        launch {
                            floatY.animateTo(
                                targetValue = -400f,
                                animationSpec = tween(1200, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            floatX.animateTo(
                                targetValue = (-60..60).random().toFloat(),
                                animationSpec = tween(1200)
                            )
                        }
                        launch {
                            opacity.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(1200)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = when (i % 3) {
                            0 -> Color(0xFFFE2C55)
                            1 -> Color(0xFF25F4EE)
                            else -> Color(0xFFFFEB3B)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(x = floatX.value.dp, y = floatY.value.dp)
                            .size(24.dp)
                            .background(Color.Transparent)
                    )
                }
            }

            // BOTTOM FEED WITH REALTIME CHAT ROLLING
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                // Live Chat Scrolling
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    reverseLayout = false
                ) {
                    items(liveComments) { (sender, comment) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$sender: ",
                                fontWeight = FontWeight.Black,
                                color = if (sender == "System") Color(0xFF25F4EE) else Color(0xFFFE2C55),
                                fontSize = 12.sp
                            )
                            Text(
                                text = comment,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Interactive control panel row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Chat text box
                    TextField(
                        value = userChatText,
                        onValueChange = { userChatText = it },
                        placeholder = { Text("Comment live...", color = Color.Gray, fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Black.copy(alpha = 0.5f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.5f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp),
                        singleLine = true
                    )

                    // Send Chat message button
                    IconButton(
                        onClick = {
                            if (userChatText.isNotBlank()) {
                                val myName = viewModel.currentUser.value?.fullName ?: "Guest User"
                                viewModel.sendLiveChatMessage(myName, userChatText)
                                userChatText = ""
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFE2C55))
                            .size(40.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }

                    // Floating hearts reaction trigger button
                    IconButton(
                        onClick = {
                            heartCount++
                            // reset list if too large
                            if (heartCount > 10) heartCount = 1
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF25F4EE))
                            .size(40.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Favorite, contentDescription = "Heart React", tint = Color.Black)
                    }
                }
            }
        }
    }
}
