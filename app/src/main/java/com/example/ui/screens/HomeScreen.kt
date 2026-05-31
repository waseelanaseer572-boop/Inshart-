package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.SimulatedVideoPlayer
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onNavigateToUserProfile: (String) -> Unit,
    onNavigateToAdmin: () -> Unit,
    onShareRequested: (Video) -> Unit,
    modifier: Modifier = Modifier
) {
    // Determine bottom toolbar tabs: "home", "search", "upload", "live", "inbox", "profile"
    var selectedTab by remember { mutableStateOf("home") }

    // Navigation stack parameter for viewing and zooming into specific user profile
    var selectedUserProfileUsername by remember { mutableStateOf<String?>(null) }
    
    // Comments Sheet state
    var activeCommentsVideoId by remember { mutableStateOf<Int?>(null) }

    val videos by viewModel.allVideos.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    // Count unread notifications for navigation badge
    val unreadNotificationsCount = remember(notifications) {
        notifications.count { !it.isRead }
    }

    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = if (selectedTab == "home") Color.Black else MaterialTheme.colorScheme.surface,
                contentColor = if (selectedTab == "home") Color.White else MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // HOME Tab
                NavigationBarItem(
                    selected = selectedTab == "home",
                    onClick = {
                        selectedTab = "home"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == "home") Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (selectedTab == "home") Color.White else MaterialTheme.colorScheme.primary,
                        unselectedIconColor = if (selectedTab == "home") Color.Gray else MaterialTheme.colorScheme.onSurface.copy(0.4f),
                        indicatorColor = Color.Transparent
                    )
                )

                // DISCOVER Search Tab
                NavigationBarItem(
                    selected = selectedTab == "search",
                    onClick = {
                        selectedTab = "search"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Discover"
                        )
                    },
                    label = { Text("Discover", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (selectedTab == "home") Color.White else MaterialTheme.colorScheme.primary,
                        unselectedIconColor = if (selectedTab == "home") Color.Gray else MaterialTheme.colorScheme.onSurface.copy(0.4f),
                        indicatorColor = Color.Transparent
                    )
                )

                // UPLOAD Capsule Tab (Custom formatted TikTok Plus button!)
                NavigationBarItem(
                    selected = selectedTab == "upload",
                    onClick = {
                        selectedTab = "upload"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        Box(
                            modifier = Modifier
                                .width(45.dp)
                                .height(28.dp)
                        ) {
                            // Magenta background layer slightly left
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(36.dp)
                                    .align(Alignment.CenterStart)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFE2C55))
                            )
                            // Cyan background layer slightly right
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(36.dp)
                                    .align(Alignment.CenterEnd)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF25F4EE))
                            )
                            // White front layer centered
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(36.dp)
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedTab == "home") Color.White else Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Create",
                                    tint = if (selectedTab == "home") Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
                )

                // LIVE Stream Tab
                NavigationBarItem(
                    selected = selectedTab == "live",
                    onClick = {
                        selectedTab = "live"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == "live") Icons.Filled.LiveTv else Icons.Outlined.LiveTv,
                            contentDescription = "Live streams"
                        )
                    },
                    label = { Text("LIVE", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (selectedTab == "home") Color.White else MaterialTheme.colorScheme.primary,
                        unselectedIconColor = if (selectedTab == "home") Color.Gray else MaterialTheme.colorScheme.onSurface.copy(0.4f),
                        indicatorColor = Color.Transparent
                    )
                )

                // INBOX Notifications Tab
                NavigationBarItem(
                    selected = selectedTab == "inbox",
                    onClick = {
                        selectedTab = "inbox"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = Color(0xFFFE2C55)) {
                                        Text("$unreadNotificationsCount", color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selectedTab == "inbox") Icons.Filled.Mail else Icons.Outlined.Mail,
                                contentDescription = "Inbox"
                            )
                        }
                    },
                    label = { Text("Inbox", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (selectedTab == "home") Color.White else MaterialTheme.colorScheme.primary,
                        unselectedIconColor = if (selectedTab == "home") Color.Gray else MaterialTheme.colorScheme.onSurface.copy(0.4f),
                        indicatorColor = Color.Transparent
                    )
                )

                // PROFILE Tab
                NavigationBarItem(
                    selected = selectedTab == "profile",
                    onClick = {
                        selectedTab = "profile"
                        selectedUserProfileUsername = null
                    },
                    icon = {
                        val avatarUrl = viewModel.currentUser.collectAsState().value?.profilePicPath ?: ""
                        AvatarView(
                            avatarId = avatarUrl,
                            size = 24.dp,
                            borderWidth = 1.dp,
                            borderColor = if (selectedTab == "profile") Color(0xFFFE2C55) else Color.Transparent
                        )
                    },
                    label = { Text("Profile", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()) // Custom offset calculation to avoid overlaps
        ) {
            // RENDER ACTIVE SCREEN SECTION
            if (selectedUserProfileUsername != null) {
                // Focus on selected auxiliary creator profile
                ProfileScreen(
                    username = selectedUserProfileUsername,
                    viewModel = viewModel,
                    onNavigateBack = { selectedUserProfileUsername = null },
                    onVideoSelected = { id ->
                        activeCommentsVideoId = null
                        selectedTab = "home"
                        selectedUserProfileUsername = null
                    },
                    onNavigateToAdmin = {}
                )
            } else {
                when (selectedTab) {
                    "home" -> {
                        // SNAPPING VERTICAL VIEWPORT FEED
                        if (videos.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color(0xFFFE2C55))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Pre-seeding default video feed...", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                                }
                            }
                        } else {
                            val pagerState = rememberPagerState(pageCount = { videos.size })

                            // VerticalPager handles perfect snapping and speed scaling!
                            VerticalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val video = videos[page]
                                SimulatedVideoPlayer(
                                    video = video,
                                    viewModel = viewModel,
                                    onShowComments = { activeCommentsVideoId = video.id },
                                    onShare = { onShareRequested(video) }
                                )
                            }

                            // TOP OVERLAY TAB CONTROLLERS ("Following" vs "For You")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(top = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Following",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { }
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "For You",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { }
                                )
                            }
                        }
                    }

                    "search" -> {
                        SearchScreen(
                            viewModel = viewModel,
                            onNavigateToUserProfile = { user -> selectedUserProfileUsername = user },
                            onVideoSelected = { id ->
                                activeCommentsVideoId = null
                                selectedTab = "home"
                                // Scroll or focus would be ideal, snapping automatically loads
                            }
                        )
                    }

                    "upload" -> {
                        UploadScreen(
                            viewModel = viewModel,
                            onUploadSuccess = {
                                selectedTab = "home" // go back to main feed
                            }
                        )
                    }

                    "live" -> {
                        LiveScreen(
                            viewModel = viewModel,
                            onBackToFeed = { selectedTab = "home" }
                        )
                    }

                    "inbox" -> {
                        NotificationsScreen(viewModel = viewModel)
                    }

                    "profile" -> {
                        ProfileScreen(
                            username = null, // null defaults to currently registered/logged in account details
                            viewModel = viewModel,
                            onNavigateBack = {},
                            onVideoSelected = { id ->
                                activeCommentsVideoId = null
                                selectedTab = "home"
                            },
                            onNavigateToAdmin = onNavigateToAdmin
                        )
                    }
                }
            }

            // FLOATING BOTTOM COMMENTS SHEET DRAWER overlay
            if (activeCommentsVideoId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { activeCommentsVideoId = null }
                ) {
                    CommentsBottomSheet(
                        videoId = activeCommentsVideoId!!,
                        viewModel = viewModel,
                        onClose = { activeCommentsVideoId = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clickable(enabled = false, onClick = {}) // prevent bubbling click dismissed action
                    )
                }
            }
        }
    }
}
