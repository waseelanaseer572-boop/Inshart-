package com.example.data.repo

import android.content.Context
import com.example.data.db.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val userDao = db.userDao()
    private val videoDao = db.videoDao()
    private val commentDao = db.commentDao()
    private val followDao = db.followDao()
    private val likeDao = db.likeDao()
    private val saveDao = db.saveDao()
    private val notificationDao = db.notificationDao()

    // Keep track of currently logged in user
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        // Automatically seed some beautiful default mock data if database is empty
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            seedDatabaseIfEmpty()
        }
    }

    // --- Authentication ---
    suspend fun registerUser(username: String, password: String, fullName: String, bio: String, avatar: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = username.trim().lowercase()
        if (userDao.getUserSync(trimmed) != null) {
            return@withContext false // User already exists
        }
        val newUser = User(
            username = trimmed,
            password = password,
            fullName = fullName,
            bio = bio,
            profilePicPath = avatar,
            followersCount = 0,
            followingCount = 0,
            isAdmin = trimmed == "admin" // Automatically grant admin to user "admin"
        )
        userDao.insertUser(newUser)
        _currentUser.value = newUser
        return@withContext true
    }

    suspend fun loginUser(username: String, password: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = username.trim().lowercase()
        val user = userDao.getUserSync(trimmed)
        if (user != null && user.password == password) {
            _currentUser.value = user
            return@withContext true
        }
        return@withContext false
    }

    fun logout() {
        _currentUser.value = null
    }

    suspend fun updateProfile(fullName: String, bio: String, avatar: String) = withContext(Dispatchers.IO) {
        val current = _currentUser.value ?: return@withContext
        val updated = current.copy(fullName = fullName, bio = bio, profilePicPath = avatar)
        userDao.updateUser(updated)
        _currentUser.value = updated
    }

    // --- User Management ---
    fun getUserFlow(username: String): Flow<User?> = userDao.getUser(username)
    fun searchUsers(query: String): Flow<List<User>> = userDao.searchUsers(query)
    fun getAllUsers(): Flow<List<User>> = userDao.getAllUsers()
    
    suspend fun deleteUser(user: User) = withContext(Dispatchers.IO) {
        userDao.deleteUser(user)
    }

    // --- Follow System ---
    fun getFollowers(username: String): Flow<List<Follow>> = followDao.getFollowers(username)
    fun getFollowing(username: String): Flow<List<Follow>> = followDao.getFollowing(username)
    fun isFollowing(follower: String, following: String): Flow<Follow?> = followDao.getFollowRelationship(follower, following)

    suspend fun toggleFollow(followingUsername: String) = withContext(Dispatchers.IO) {
        val follower = _currentUser.value ?: return@withContext
        if (follower.username == followingUsername) return@withContext // Can't follow self

        val existingFollow = followDao.getFollowSync(follower.username, followingUsername)
        if (existingFollow != null) {
            // Unfollow
            followDao.deleteFollow(existingFollow)

            // Decrement counts
            val targetUser = userDao.getUserSync(followingUsername)
            if (targetUser != null) {
                userDao.updateUser(targetUser.copy(followersCount = (targetUser.followersCount - 1).coerceAtLeast(0)))
            }
            userDao.updateUser(follower.copy(followingCount = (follower.followingCount - 1).coerceAtLeast(0)))
            
            // Refresh local session user state
            _currentUser.value = userDao.getUserSync(follower.username)
        } else {
            // Follow
            followDao.insertFollow(Follow(followerUsername = follower.username, followingUsername = followingUsername))

            // Increment counts
            val targetUser = userDao.getUserSync(followingUsername)
            if (targetUser != null) {
                userDao.updateUser(targetUser.copy(followersCount = targetUser.followersCount + 1))
                
                // Trigger Follow Notification
                notificationDao.insertNotification(Notification(
                    recipientUsername = followingUsername,
                    senderUsername = follower.username,
                    senderFullName = follower.fullName,
                    senderAvatar = follower.profilePicPath,
                    type = "follow",
                    message = "started following you."
                ))
            }
            userDao.updateUser(follower.copy(followingCount = follower.followingCount + 1))

            // Refresh local session user state
            _currentUser.value = userDao.getUserSync(follower.username)
        }
    }

    // --- Video Feed ---
    val allVideos: Flow<List<Video>> = videoDao.getAllVideos()
    val liveStreams: Flow<List<Video>> = videoDao.getLiveStreams()

    fun getVideosByCreator(username: String): Flow<List<Video>> = videoDao.getVideosByCreator(username)
    fun searchVideosByHashtag(hashtag: String): Flow<List<Video>> = videoDao.searchVideosByHashtag(hashtag)
    fun searchVideosByTitle(query: String): Flow<List<Video>> = videoDao.searchVideosByTitle(query)

    suspend fun uploadVideo(title: String, description: String, hashtags: String, themeIndex: Int, speed: Float) = withContext(Dispatchers.IO) {
        val loggedIn = _currentUser.value ?: return@withContext
        val cleanTags = hashtags.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .joinToString(",")

        val newVideo = Video(
            creatorUsername = loggedIn.username,
            creatorFullName = loggedIn.fullName,
            creatorAvatar = loggedIn.profilePicPath,
            title = title,
            description = description,
            hashtags = cleanTags,
            videoThemeColorIndex = themeIndex,
            videoSpeed = speed
        )
        videoDao.insertVideo(newVideo)
    }

    suspend fun deleteVideo(video: Video) = withContext(Dispatchers.IO) {
        videoDao.deleteVideo(video)
    }

    // --- Interaction Systems (Likes & Saves) ---
    fun isVideoLiked(videoId: Int): Flow<Like?> {
        val username = _currentUser.value?.username ?: ""
        return likeDao.getLike(username, videoId)
    }

    fun isVideoSaved(videoId: Int): Flow<Save?> {
        val username = _currentUser.value?.username ?: ""
        return saveDao.getSave(username, videoId)
    }

    fun getLikedVideoIdsFlow(): Flow<List<Int>> {
        val username = _currentUser.value?.username ?: ""
        return likeDao.getLikedVideoIds(username)
    }

    fun getSavedVideoIdsFlow(): Flow<List<Int>> {
        val username = _currentUser.value?.username ?: ""
        return saveDao.getSavedVideoIds(username)
    }

    suspend fun toggleLike(videoId: Int) = withContext(Dispatchers.IO) {
        val user = _currentUser.value ?: return@withContext
        val video = videoDao.getVideoSync(videoId) ?: return@withContext

        val existingLike = likeDao.getLikeSync(user.username, videoId)
        if (existingLike != null) {
            // Unlike
            likeDao.deleteLike(existingLike)
            videoDao.updateVideo(video.copy(likesCount = (video.likesCount - 1).coerceAtLeast(0)))
        } else {
            // Like
            likeDao.insertLike(Like(username = user.username, videoId = videoId))
            videoDao.updateVideo(video.copy(likesCount = video.likesCount + 1))

            // Trigger Notification (only if not liking own video)
            if (video.creatorUsername != user.username) {
                notificationDao.insertNotification(Notification(
                    recipientUsername = video.creatorUsername,
                    senderUsername = user.username,
                    senderFullName = user.fullName,
                    senderAvatar = user.profilePicPath,
                    type = "like",
                    message = "liked your video: \"${video.title}\""
                ))
            }
        }
    }

    suspend fun toggleSave(videoId: Int) = withContext(Dispatchers.IO) {
        val user = _currentUser.value ?: return@withContext
        val video = videoDao.getVideoSync(videoId) ?: return@withContext

        val existingSave = saveDao.getSaveSync(user.username, videoId)
        if (existingSave != null) {
            // Unsave
            saveDao.deleteSave(existingSave)
            videoDao.updateVideo(video.copy(savesCount = (video.savesCount - 1).coerceAtLeast(0)))
        } else {
            // Save
            saveDao.insertSave(Save(username = user.username, videoId = videoId))
            videoDao.updateVideo(video.copy(savesCount = video.savesCount + 1))
        }
    }

    // --- Comments System ---
    fun getCommentsForVideo(videoId: Int): Flow<List<Comment>> = commentDao.getCommentsForVideo(videoId)

    suspend fun addComment(videoId: Int, text: String) = withContext(Dispatchers.IO) {
        val user = _currentUser.value ?: return@withContext
        val video = videoDao.getVideoSync(videoId) ?: return@withContext

        val comment = Comment(
            videoId = videoId,
            userName = user.username,
            userFullName = user.fullName,
            userAvatar = user.profilePicPath,
            text = text
        )

        commentDao.insertComment(comment)
        videoDao.updateVideo(video.copy(commentsCount = video.commentsCount + 1))

        // Trigger Notification
        if (video.creatorUsername != user.username) {
            notificationDao.insertNotification(Notification(
                recipientUsername = video.creatorUsername,
                senderUsername = user.username,
                senderFullName = user.fullName,
                senderAvatar = user.profilePicPath,
                type = "comment",
                message = "commented on \"${video.title}\": \"$text\""
            ))
        }
    }

    // --- Notifications ---
    fun getNotificationsFlow(): Flow<List<Notification>> {
        val username = _currentUser.value?.username ?: ""
        return notificationDao.getNotificationsForUser(username)
    }

    suspend fun markNotificationsRead() = withContext(Dispatchers.IO) {
        val username = _currentUser.value?.username ?: return@withContext
        notificationDao.markNotificationsRead(username)
    }

    // --- Live Streams ---
    suspend fun startLiveStream(title: String): Int = withContext(Dispatchers.IO) {
        val host = _currentUser.value ?: return@withContext -1
        val mockLive = Video(
            creatorUsername = host.username,
            creatorFullName = host.fullName,
            creatorAvatar = host.profilePicPath,
            title = title,
            description = "Broadcasting live to MR TikTok fans! Join and interactive with chat.",
            hashtags = "live,streaming,mrtiktok,chat",
            isLive = true
        )
        val streamId = videoDao.insertVideo(mockLive)

        // Simulate notification to followers
        val followers = followDao.getFollowers(host.username).firstOrNull() ?: emptyList()
        followers.forEach { follower ->
            notificationDao.insertNotification(Notification(
                recipientUsername = follower.followerUsername,
                senderUsername = host.username,
                senderFullName = host.fullName,
                senderAvatar = host.profilePicPath,
                type = "live",
                message = "is live now: \"$title\"! Join the stream."
            ))
        }
        return@withContext streamId.toInt()
    }

    suspend fun endLiveStream(streamId: Int) = withContext(Dispatchers.IO) {
        val stream = videoDao.getVideoSync(streamId)
        if (stream != null && stream.isLive) {
            videoDao.deleteVideo(stream)
        }
    }

    // --- Database Initialization and Seeding ---
    private suspend fun seedDatabaseIfEmpty() {
        val existingUsers = userDao.searchUsers("").firstOrNull()
        if (existingUsers.isNullOrEmpty()) {
            // Seed default users
            val users = listOf(
                User("admin", "admin", "System Mod Admin", "MR TikTok moderation supervisor account 🛡️", "avatar_admin", 4321, 99, true),
                User("alex_dances", "password", "Alex Rivera", "Epic neo-futurist dancer! Keeping the rhythm alive. 🕺🏻💫", "avatar_alex", 12500, 243, false),
                User("chef_mina", "password", "Chef Mina Lin", "Express recipes for foodies! Fast, easy & delicious. 🍳🍣🔥", "avatar_mina", 42000, 112, false),
                User("tech_guru", "password", "Tyler Tech", "Deep dives into quantum computing, holographic tech & AI. 💡⚙️🤖", "avatar_tech", 8500, 560, false),
                User("mr_creator", "password", "Aiden Mathews", "Creating short cinematic travel diaries. Let's explore the world! 📸🌅🌎", "avatar_creator", 3400, 680, false),
                User("mrtiktok_star", "password", "Cassie Spark", "MR TikTok Official Ambassador. Dance & fun challenges coming! ✨🎬🎶", "avatar_cassie", 99500, 310, false)
            )
            users.forEach { userDao.insertUser(it) }

            // Log in a default guest user so the user does not land on an empty dead state
            _currentUser.value = users.first { it.username == "mr_creator" }

            // Seed default videos
            val videos = listOf(
                Video(
                    id = 1,
                    creatorUsername = "alex_dances",
                    creatorFullName = "Alex Rivera",
                    creatorAvatar = "avatar_alex",
                    title = "Retro Cyber Dance Battle!",
                    description = "Throwback vibe with a neon aesthetic! Who wants a tutorial on the electric sync steps? Let me know 👇",
                    hashtags = "dance,retro,cyber,neon,fit",
                    likesCount = 2845,
                    commentsCount = 3,
                    sharesCount = 520,
                    savesCount = 980,
                    videoThemeColorIndex = 0 // Cyan/Magenta gradient
                ),
                Video(
                    id = 2,
                    creatorUsername = "chef_mina",
                    creatorFullName = "Chef Mina Lin",
                    creatorAvatar = "avatar_mina",
                    title = "60sec Lava Cake in a Airfryer!",
                    description = "Yes, you can actually bake this gooey chocolate dessert in exactly 60 seconds. Best hack ever, bookmark this!",
                    hashtags = "food,cooking,chocolate,lifehacks",
                    likesCount = 14500,
                    commentsCount = 2,
                    sharesCount = 3890,
                    savesCount = 8240,
                    videoThemeColorIndex = 1 // Amber/Yellow gradient
                ),
                Video(
                    id = 3,
                    creatorUsername = "tech_guru",
                    creatorFullName = "Tyler Tech",
                    creatorAvatar = "avatar_tech",
                    title = "Unboxing standard Hologram Screen!",
                    description = "This device projects fully transparent 3D models straight in mid air! Future is here. What should we display next?",
                    hashtags = "tech,gadget,ai,future,awesome",
                    likesCount = 9200,
                    commentsCount = 2,
                    sharesCount = 1100,
                    savesCount = 3100,
                    videoThemeColorIndex = 2 // Sapphire/Sky gradient
                ),
                Video(
                    id = 4,
                    creatorUsername = "mrtiktok_star",
                    creatorFullName = "Cassie Spark",
                    creatorAvatar = "avatar_cassie",
                    title = "MR TikTok Global Reveal! 🎬🌟",
                    description = "We are officially online! Experience extreme UI reactivity, live streams, adaptive light modes and creator controls now!",
                    hashtags = "mrtiktok,launch,reels,vibe,viral",
                    likesCount = 54100,
                    commentsCount = 3,
                    sharesCount = 8990,
                    savesCount = 15400,
                    videoThemeColorIndex = 3 // Emerald/Violet gradient
                )
            )
            videos.forEach { videoDao.insertVideo(it) }

            // Seed some comments
            val comments = listOf(
                Comment(videoId = 1, userName = "mrtiktok_star", userFullName = "Cassie Spark", userAvatar = "avatar_cassie", text = "Those leg patterns are literally matching the background music perfectly! Amazing 👏👏"),
                Comment(videoId = 1, userName = "tech_guru", userFullName = "Tyler Tech", userAvatar = "avatar_tech", text = "That matching filter effect looks absolutely stunning. Keep up the high FPS energy!"),
                Comment(videoId = 1, userName = "mr_creator", userFullName = "Aiden Mathews", userAvatar = "avatar_creator", text = "I tried the routine, tripped twice, but totally worth it! 🕺😂"),
                
                Comment(videoId = 2, userName = "mr_creator", userFullName = "Aiden Mathews", userAvatar = "avatar_creator", text = "OMG just tried this inside mine and it actually worked! Soft core is incredible 🤤🍫"),
                Comment(videoId = 2, userName = "alex_dances", userFullName = "Alex Rivera", userAvatar = "avatar_alex", text = "Perfect snack for post-rehearsal refueling. Saving this immediately!"),
                
                Comment(videoId = 3, userName = "admin", userFullName = "System Mod Admin", userAvatar = "avatar_admin", text = "This post aligns with MR TikTok high quality tech criteria. Pin approved! 🛡️"),
                Comment(videoId = 3, userName = "chef_mina", userFullName = "Chef Mina Lin", userAvatar = "avatar_mina", text = "Can we load recipes in 3D projection on it? Cooking inside a hologram is next level!"),
                
                Comment(videoId = 4, userName = "admin", userFullName = "System Mod Admin", userAvatar = "avatar_admin", text = "Welcome all global beta testers to MR TikTok! Admin mode is open to everyone using user 'admin'."),
                Comment(videoId = 4, userName = "alex_dances", userFullName = "Alex Rivera", userAvatar = "avatar_alex", text = "Let's goooo! Setting up my streaming cameras right now. Love the fluid scroll speed!"),
                Comment(videoId = 4, userName = "mr_creator", userFullName = "Aiden Mathews", userAvatar = "avatar_creator", text = "UI looks extremely clean. Thrilled to be an early creator.")
            )
            comments.forEach { commentDao.insertComment(it) }

            // Seed default notifications
            val notifications = listOf(
                Notification(
                    recipientUsername = "mr_creator",
                    senderUsername = "mrtiktok_star",
                    senderFullName = "Cassie Spark",
                    senderAvatar = "avatar_cassie",
                    type = "follow",
                    message = "began following your visual channel."
                ),
                Notification(
                    recipientUsername = "mr_creator",
                    senderUsername = "alex_dances",
                    senderFullName = "Alex Rivera",
                    senderAvatar = "avatar_alex",
                    type = "like",
                    message = "liked your profile introduction!"
                ),
                Notification(
                    recipientUsername = "mr_creator",
                    senderUsername = "chef_mina",
                    senderFullName = "Chef Mina Lin",
                    senderAvatar = "avatar_mina",
                    type = "comment",
                    message = "commented: \"Love to review your next food vlog!\""
                )
            )
            notifications.forEach { notificationDao.insertNotification(it) }

            // Seed default following/follower bonds
            val follows = listOf(
                Follow(followerUsername = "mr_creator", followingUsername = "mrtiktok_star"),
                Follow(followerUsername = "mr_creator", followingUsername = "chef_mina"),
                Follow(followerUsername = "alex_dances", followingUsername = "mr_creator"),
                Follow(followerUsername = "mrtiktok_star", followingUsername = "mr_creator")
            )
            follows.forEach { followDao.insertFollow(it) }
        }
    }
}
