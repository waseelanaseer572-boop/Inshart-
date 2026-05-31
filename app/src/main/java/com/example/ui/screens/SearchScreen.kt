package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: AppViewModel,
    onNavigateToUserProfile: (String) -> Unit,
    onVideoSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResultUsers by viewModel.searchUsers.collectAsState()
    val searchResultVideos by viewModel.searchVideos.collectAsState()

    // Standalone trending tag items list
    val trendingHashtags = listOf("mrtiktok", "dance", "cooking", "tech", "viral", "future", "how-to")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Search bar input
        SearchBar(
            query = searchQuery,
            onQueryChange = { viewModel.updateSearchQuery(it) },
            onSearch = {},
            active = false,
            onActiveChange = {},
            placeholder = { Text("Search users or hashtags...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    TextButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Text("Clear", color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            colors = SearchBarDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) { }

        // Recommended pills if search is empty
        if (searchQuery.isEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Trending Hashtags",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trendingHashtags) { tag ->
                        SuggestionChip(
                            onClick = { viewModel.updateSearchQuery("#$tag") },
                            label = { Text("#$tag") },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                labelColor = Color(0xFF25F4EE),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF25F4EE).copy(alpha = 0.5f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                // General feed index representation
                Text(
                    text = "Explore Popular Content",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                )

                val defaultAllVideos by viewModel.allVideos.collectAsState()
                
                if (defaultAllVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Empty library.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(defaultAllVideos, key = { it.id }) { video ->
                            VideoPreviewCard(video = video, onClick = { onVideoSelected(video.id) })
                        }
                    }
                }
            }
        } else {
            // Search query populated results
            if (searchQuery.startsWith("#")) {
                // Hashtag Video Result Screen
                if (searchResultVideos.isEmpty()) {
                    EmptyStatePlaceholder(text = "No videos match hashtag '$searchQuery'")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchResultVideos, key = { it.id }) { video ->
                            VideoPreviewCard(video = video, onClick = { onVideoSelected(video.id) })
                        }
                    }
                }
            } else {
                // Dual View list: matching users or matching video titles
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Search Results", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Result Users
                    if (searchResultUsers.isNotEmpty()) {
                        item {
                            Text("Creators", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                        }
                        items(searchResultUsers) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToUserProfile(user.username) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarView(avatarId = user.profilePicPath, size = 48.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = user.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = "@${user.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.45f))
                                    Text(text = user.bio, fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                                }
                            }
                        }
                    }

                    // 2. Result Videos Title Space
                    item {
                        Text("Clips Match", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                    }

                    if (searchResultVideos.isEmpty() && searchResultUsers.isEmpty()) {
                        item {
                            EmptyStatePlaceholder(text = "Nothing matching target: '$searchQuery'")
                        }
                    } else {
                        items(searchResultVideos) { video ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onVideoSelected(video.id) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val matchColor = when (video.videoThemeColorIndex) {
                                    0 -> Color(0xFFFE2C55)
                                    1 -> Color(0xFFFF9100)
                                    2 -> Color(0xFF00E676)
                                    3 -> Color(0xFFD500F9)
                                    else -> Color.Gray
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp, 56.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(matchColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                }
                                Column {
                                    Text(text = video.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(text = "@${video.creatorUsername} • ${video.likesCount} likes", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoPreviewCard(
    video: Video,
    onClick: () -> Unit
) {
    val cardColor = when (video.videoThemeColorIndex) {
        0 -> Color(0xFFFE2C55)
        1 -> Color(0xFFFF9100)
        2 -> Color(0xFF00E676)
        3 -> Color(0xFFD500F9)
        else -> Color.DarkGray
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Subtle play badge at center
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Bottom details overlay inside grid
            Column(
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "@${video.creatorUsername}",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyStatePlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔍", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                fontSize = 14.sp
            )
        }
    }
}
