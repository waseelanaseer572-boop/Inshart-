package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.User
import com.example.data.db.Video
import com.example.ui.components.AvatarView
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    username: String?, // If null, displays the logged-in current user's profile
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    onVideoSelected: (Int) -> Unit,
    onNavigateToAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLoggedUser by viewModel.currentUser.collectAsState()
    val isDarkTheme by viewModel.themeIsDark.collectAsState()

    var userProfileState by remember { mutableStateOf<User?>(null) }
    var isCheckingOwnProfile by remember { mutableStateOf(false) }

    // Fetch profile user info
    LaunchedEffect(username, currentLoggedUser) {
        if (username == null || username == currentLoggedUser?.username) {
            userProfileState = currentLoggedUser
            isCheckingOwnProfile = true
        } else {
            isCheckingOwnProfile = false
            viewModel.getUserFlow(username).collectLatest {
                userProfileState = it
            }
        }
    }

    // Grid filter states ("video" or "liked" or "saved")
    var gridTabState by remember { mutableStateOf("video") }
    var userVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var likedVideosList by remember { mutableStateOf<List<Video>>(emptyList()) }
    var savedVideosList by remember { mutableStateOf<List<Video>>(emptyList()) }

    val allVideos by viewModel.allVideos.collectAsState()

    LaunchedEffect(userProfileState, allVideos) {
        userProfileState?.let { user ->
            // Filter videos posted by this creator
            userVideos = allVideos.filter { it.creatorUsername == user.username }

            // Dynamic filter for liked videos
            viewModel.isVideoLiked(1).collectLatest { // dummy reactive trigger
                viewModel.getLikedVideoIdsFlow().collectLatest { likedIds ->
                    likedVideosList = allVideos.filter { it.id in likedIds }
                }
            }

            // Dynamic filter for saved videos
            viewModel.getSavedVideoIdsFlow().collectLatest { savedIds ->
                savedVideosList = allVideos.filter { it.id in savedIds }
            }
        }
    }

    // Edit profile dialog state triggers
    var showEditProfileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isCheckingOwnProfile) {
                IconButton(onClick = onNavigateBack) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }

            Text(
                text = userProfileState?.fullName ?: "Profile",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Dynamic theme controller or admin shield links
            Row {
                if (isCheckingOwnProfile && currentLoggedUser?.isAdmin == true) {
                    IconButton(onClick = onNavigateToAdmin) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = "Admin controls", tint = Color(0xFFFE2C55))
                    }
                }
                
                if (isCheckingOwnProfile) {
                    IconButton(onClick = { viewModel.toggleTheme() }) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Theme selection",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(40.dp))
                }
            }
        }

        userProfileState?.let { user ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar badge
                AvatarView(avatarId = user.profilePicPath, size = 96.dp)

                Spacer(modifier = Modifier.height(12.dp))

                // Username handle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@${user.username}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (user.isAdmin) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified moderator",
                            tint = Color(0xFF25F4EE),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // BIO Counters Grid
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "${user.followingCount}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                        Text(text = "Following", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "${user.followersCount}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                        Text(text = "Followers", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // total likes calculated from uploaded videos
                        val totalLikes = userVideos.sumOf { it.likesCount }
                        Text(text = "$totalLikes", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                        Text(text = "Likes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action controls depending on owner vs observer
                if (isCheckingOwnProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Edit Profile", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Log Out trigger
                        Button(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFE2C55).copy(alpha = 0.15f),
                                contentColor = Color(0xFFFE2C55)
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Logout, contentDescription = "Log out", modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    // Observer follows mechanics
                    var isFollowingThisCreator by remember { mutableStateOf(false) }
                    LaunchedEffect(user.username) {
                        viewModel.isFollowing(user.username).collectLatest { isFollowingThisCreator = it }
                    }

                    Button(
                        onClick = { viewModel.toggleFollow(user.username) },
                        modifier = Modifier.fillMaxWidth(0.6f).height(38.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowingThisCreator) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFE2C55),
                            contentColor = if (isFollowingThisCreator) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                        )
                    ) {
                        Text(
                            text = if (isFollowingThisCreator) "Unfollow" else "Follow",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Short bio description info
                Text(
                    text = user.bio.ifEmpty { "No bio added yet." },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Grid tabs row: My Videos, Saved Videos
            TabRow(
                selectedTabIndex = when (gridTabState) {
                    "video" -> 0
                    "liked" -> 1
                    else -> 2
                },
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = gridTabState == "video",
                    onClick = { gridTabState = "video" },
                    icon = { Icon(Icons.Default.GridView, contentDescription = "Uploads", modifier = Modifier.size(20.dp)) }
                )
                Tab(
                    selected = gridTabState == "liked",
                    onClick = { gridTabState = "liked" },
                    icon = { Icon(Icons.Default.FavoriteBorder, contentDescription = "Liked", modifier = Modifier.size(20.dp)) }
                )
                if (isCheckingOwnProfile) {
                    Tab(
                        selected = gridTabState == "saved",
                        onClick = { gridTabState = "saved" },
                        icon = { Icon(Icons.Default.BookmarkBorder, contentDescription = "Saves", modifier = Modifier.size(20.dp)) }
                    )
                }
            }

            // Render video list grids
            val activeVideoSource = when (gridTabState) {
                "video" -> userVideos
                "liked" -> likedVideosList
                else -> savedVideosList
            }

            if (activeVideoSource.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No clips in this section yet.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    items(activeVideoSource, key = { it.id }) { video ->
                        val clipColor = when (video.videoThemeColorIndex) {
                            0 -> Color(0xFFFE2C55)
                            1 -> Color(0xFFFF9100)
                            2 -> Color(0xFF00E676)
                            3 -> Color(0xFFD500F9)
                            else -> Color.Gray
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .background(clipColor)
                                .clickable { onVideoSelected(video.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${video.likesCount}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }

    // PROFILE VISUAL EDITOR MODAL / DIALOG
    if (showEditProfileDialog) {
        var tempName by remember { mutableStateOf(userProfileState?.fullName ?: "") }
        var tempBio by remember { mutableStateOf(userProfileState?.bio ?: "") }
        val avatarsList = listOf("avatar_creator", "avatar_alex", "avatar_mina", "avatar_tech", "avatar_cassie")
        var tempAvatar by remember { mutableStateOf(userProfileState?.profilePicPath ?: "avatar_creator") }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile Details", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempBio,
                        onValueChange = { tempBio = it },
                        label = { Text("Bio") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Switch Avatar style:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        avatarsList.forEach { av ->
                            val isChosen = tempAvatar == av
                            Box(modifier = Modifier.clickable { tempAvatar = av }) {
                                AvatarView(
                                    avatarId = av,
                                    size = 40.dp,
                                    borderWidth = if (isChosen) 3.dp else 1.dp,
                                    borderColor = if (isChosen) Color(0xFFFE2C55) else Color.Transparent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(tempName, tempBio, tempAvatar)
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFE2C55))
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        )
    }
}
