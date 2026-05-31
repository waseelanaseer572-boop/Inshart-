package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val username: String,
    val password: String,
    val fullName: String,
    val bio: String,
    val profilePicPath: String, // "avatar1", "avatar2" etc. or custom image URL
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val isAdmin: Boolean = false
)

@Entity(tableName = "videos")
data class Video(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val creatorUsername: String,
    val creatorFullName: String,
    val creatorAvatar: String,
    val title: String,
    val description: String,
    val hashtags: String, // Store comma-separated values, e.g. "dance,funny,mrtiktok"
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val savesCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val videoThemeColorIndex: Int = 0, // Visual style color index for the high-fed simulated player
    val videoSpeed: Float = 1.0f, // 0.5f, 1.0f, 2.0f
    val isLive: Boolean = false // If true, this is an active live stream info
)

@Entity(tableName = "comments")
data class Comment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val videoId: Int,
    val userName: String,
    val userFullName: String,
    val userAvatar: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "follows")
data class Follow(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val followerUsername: String,
    val followingUsername: String
)

@Entity(tableName = "likes")
data class Like(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val videoId: Int
)

@Entity(tableName = "saves")
data class Save(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val videoId: Int
)

@Entity(tableName = "notifications")
data class Notification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val recipientUsername: String,
    val senderUsername: String,
    val senderFullName: String,
    val senderAvatar: String,
    val type: String, // "like", "comment", "follow", "live"
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
