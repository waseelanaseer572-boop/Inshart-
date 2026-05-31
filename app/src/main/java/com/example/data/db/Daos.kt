package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE username = :username")
    fun getUser(username: String): Flow<User?>

    @Query("SELECT * FROM users WHERE username = :username")
    suspend fun getUserSync(username: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update
    suspend fun updateUser(user: User)

    @Query("SELECT * FROM users WHERE username LIKE '%' || :query || '%' OR fullName LIKE '%' || :query || '%'")
    fun searchUsers(query: String): Flow<List<User>>

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>

    @Delete
    suspend fun deleteUser(user: User)
}

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos WHERE isLive = 0 ORDER BY timestamp DESC")
    fun getAllVideos(): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE id = :id")
    fun getVideo(id: Int): Flow<Video?>

    @Query("SELECT * FROM videos WHERE id = :id")
    suspend fun getVideoSync(id: Int): Video?

    @Query("SELECT * FROM videos WHERE creatorUsername = :username AND isLive = 0 ORDER BY timestamp DESC")
    fun getVideosByCreator(username: String): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE isLive = 1 ORDER BY timestamp DESC")
    fun getLiveStreams(): Flow<List<Video>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: Video): Long

    @Update
    suspend fun updateVideo(video: Video)

    @Delete
    suspend fun deleteVideo(video: Video)

    @Query("SELECT * FROM videos WHERE hashtags LIKE '%' || :hashtag || '%' AND isLive = 0")
    fun searchVideosByHashtag(hashtag: String): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%') AND isLive = 0")
    fun searchVideosByTitle(query: String): Flow<List<Video>>
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM comments WHERE videoId = :videoId ORDER BY timestamp DESC")
    fun getCommentsForVideo(videoId: Int): Flow<List<Comment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: Comment)

    @Delete
    suspend fun deleteComment(comment: Comment)

    @Query("DELETE FROM comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: Int)
}

@Dao
interface FollowDao {
    @Query("SELECT * FROM follows WHERE followerUsername = :follower AND followingUsername = :following LIMIT 1")
    fun getFollowRelationship(follower: String, following: String): Flow<Follow?>

    @Query("SELECT * FROM follows WHERE followerUsername = :follower AND followingUsername = :following LIMIT 1")
    suspend fun getFollowSync(follower: String, following: String): Follow?

    @Query("SELECT * FROM follows WHERE followingUsername = :username")
    fun getFollowers(username: String): Flow<List<Follow>>

    @Query("SELECT * FROM follows WHERE followerUsername = :username")
    fun getFollowing(username: String): Flow<List<Follow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollow(follow: Follow)

    @Delete
    suspend fun deleteFollow(follow: Follow)

    @Query("DELETE FROM follows WHERE followerUsername = :follower AND followingUsername = :following")
    suspend fun deleteFollowRelationship(follower: String, following: String)
}

@Dao
interface LikeDao {
    @Query("SELECT * FROM likes WHERE username = :username AND videoId = :videoId LIMIT 1")
    fun getLike(username: String, videoId: Int): Flow<Like?>

    @Query("SELECT * FROM likes WHERE username = :username AND videoId = :videoId LIMIT 1")
    suspend fun getLikeSync(username: String, videoId: Int): Like?

    @Query("SELECT videoId FROM likes WHERE username = :username")
    fun getLikedVideoIds(username: String): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLike(like: Like)

    @Delete
    suspend fun deleteLike(like: Like)

    @Query("DELETE FROM likes WHERE username = :username AND videoId = :videoId")
    suspend fun deleteLikeByPair(username: String, videoId: Int)
}

@Dao
interface SaveDao {
    @Query("SELECT * FROM saves WHERE username = :username AND videoId = :videoId LIMIT 1")
    fun getSave(username: String, videoId: Int): Flow<Save?>

    @Query("SELECT * FROM saves WHERE username = :username AND videoId = :videoId LIMIT 1")
    suspend fun getSaveSync(username: String, videoId: Int): Save?

    @Query("SELECT videoId FROM saves WHERE username = :username")
    fun getSavedVideoIds(username: String): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSave(save: Save)

    @Delete
    suspend fun deleteSave(save: Save)

    @Query("DELETE FROM saves WHERE username = :username AND videoId = :videoId")
    suspend fun deleteSaveByPair(username: String, videoId: Int)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE recipientUsername = :username ORDER BY timestamp DESC")
    fun getNotificationsForUser(username: String): Flow<List<Notification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: Notification)

    @Query("UPDATE notifications SET isRead = 1 WHERE recipientUsername = :username")
    suspend fun markNotificationsRead(username: String)
}
