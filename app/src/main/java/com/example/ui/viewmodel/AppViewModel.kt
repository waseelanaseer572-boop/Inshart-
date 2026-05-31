package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.repo.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application)

    // Theme state (Dark Theme toggled either in profile, settings, or system)
    private val _themeIsDark = MutableStateFlow(true) // Default to true for premium dark tiktok vibe
    val themeIsDark: StateFlow<Boolean> = _themeIsDark.asStateFlow()

    fun toggleTheme() {
        _themeIsDark.value = !_themeIsDark.value
    }

    // Auth State
    val currentUser: StateFlow<User?> = repository.currentUser

    // All active feed videos
    val allVideos: StateFlow<List<Video>> = repository.allVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All active live-streams
    val liveStreams: StateFlow<List<Video>> = repository.liveStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notifications
    val notifications: StateFlow<List<Notification>> = repository.getNotificationsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query and results
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val searchUsers: StateFlow<List<User>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isEmpty()) flowOf(emptyList())
            else repository.searchUsers(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchVideos: StateFlow<List<Video>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isEmpty()) flowOf(emptyList())
            else if (query.startsWith("#")) {
                repository.searchVideosByHashtag(query.removePrefix("#"))
            } else {
                repository.searchVideosByTitle(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Live Streaming Simulation State
    private val _liveComments = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val liveComments = _liveComments.asStateFlow()

    private val _liveViewerCount = MutableStateFlow(12)
    val liveViewerCount = _liveViewerCount.asStateFlow()

    private val _isBroadcasting = MutableStateFlow(false)
    val isBroadcasting = _isBroadcasting.asStateFlow()

    private var liveSimJob: Job? = null
    private var broadcasterId: Int? = null

    // Register & Login State feedback messages
    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _authSuccess = MutableStateFlow(false)
    val authSuccess = _authSuccess.asStateFlow()

    fun clearAuthFlags() {
        _authError.value = null
        _authSuccess.value = false
    }

    fun register(username: String, psw: String, fullName: String, bio: String, avatar: String) {
        viewModelScope.launch {
            if (username.isBlank() || psw.isBlank() || fullName.isBlank()) {
                _authError.value = "Please fill in all primary fields."
                return@launch
            }
            val success = repository.registerUser(username, psw, fullName, bio, avatar)
            if (success) {
                _authSuccess.value = true
                _authError.value = null
            } else {
                _authError.value = "Username already taken."
            }
        }
    }

    fun login(username: String, psw: String) {
        viewModelScope.launch {
            if (username.isBlank() || psw.isBlank()) {
                _authError.value = "Credentials cannot be blank."
                return@launch
            }
            val success = repository.loginUser(username, psw)
            if (success) {
                _authSuccess.value = true
                _authError.value = null
            } else {
                _authError.value = "Invalid username or password."
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            clearAuthFlags()
        }
    }

    fun updateProfile(fullName: String, bio: String, avatar: String) {
        viewModelScope.launch {
            repository.updateProfile(fullName, bio, avatar)
        }
    }

    // Follow System
    fun toggleFollow(creatorUsername: String) {
        viewModelScope.launch {
            repository.toggleFollow(creatorUsername)
        }
    }

    fun isFollowing(creatorUsername: String): Flow<Boolean> {
        val current = currentUser.value?.username ?: return flowOf(false)
        return repository.isFollowing(current, creatorUsername).map { it != null }
    }

    // Video Feed Actions
    fun toggleLike(videoId: Int) {
        viewModelScope.launch {
            repository.toggleLike(videoId)
        }
    }

    fun toggleSave(videoId: Int) {
        viewModelScope.launch {
            repository.toggleSave(videoId)
        }
    }

    fun isVideoLiked(videoId: Int): Flow<Boolean> {
        return repository.isVideoLiked(videoId).map { it != null }
    }

    fun isVideoSaved(videoId: Int): Flow<Boolean> {
        return repository.isVideoSaved(videoId).map { it != null }
    }

    fun getCommentsForVideo(videoId: Int): Flow<List<Comment>> {
        return repository.getCommentsForVideo(videoId)
    }

    fun postComment(videoId: Int, text: String) {
        viewModelScope.launch {
            if (text.isNotBlank()) {
                repository.addComment(videoId, text)
            }
        }
    }

    fun uploadVideo(title: String, description: String, hashtags: String, themeIndex: Int, speed: Float, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.uploadVideo(title, description, hashtags, themeIndex, speed)
            onDone()
        }
    }

    fun deleteVideo(video: Video) {
        viewModelScope.launch {
            repository.deleteVideo(video)
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            repository.markNotificationsRead()
        }
    }

    // --- Active Live Stream Broadcast Simulation ---
    fun startBroadcasting(title: String) {
        viewModelScope.launch {
            _liveComments.value = listOf("System" to "Broadcast started! Users are getting notifications.")
            _liveViewerCount.value = 0
            _isBroadcasting.value = true
            broadcasterId = repository.startLiveStream(title)

            // Start simulation of people arriving and commenting
            startLiveSimulation()
        }
    }

    fun stopBroadcasting() {
        viewModelScope.launch {
            _isBroadcasting.value = false
            liveSimJob?.cancel()
            broadcasterId?.let {
                repository.endLiveStream(it)
            }
            broadcasterId = null
        }
    }

    fun watchLiveStream(streamId: Int) {
        _isBroadcasting.value = false
        _liveComments.value = listOf("Moderator" to "Welcome to the stream channel! Stay respectful.")
        _liveViewerCount.value = 45
        startLiveSimulation()
    }

    fun sendLiveChatMessage(sender: String, message: String) {
        _liveComments.value = _liveComments.value + (sender to message)
    }

    private fun startLiveSimulation() {
        liveSimJob?.cancel()
        liveSimJob = viewModelScope.launch {
            val names = listOf(
                "Cassie", "Alex_R", "Mina_Chef", "Tyler88", "CryptoKid", "DanceQueen", "Aria_vlog",
                "Sam_C", "TechTitan", "PixelArt", "VibeMaster", "ZenScribe", "QuantumCoder"
            )
            val commentsList = listOf(
                "Wow!! Epic stream!", "MR TikTok is looking extremely clean 🔥", "Can you show that effect again?", "This UI is absolute gold!",
                "Hello from Berlin!", "Love the colors!", "Best app launch ever!", "Crazy fast response speed!", "Is this fully backed by SQLite Room?",
                "Super smooth scrolling!", "Representing the creators!", "Drop the hack pleaseee!", "Subscribing right now! ✨✨"
            )
            while (true) {
                delay((1500..3500).random().toLong())
                _liveViewerCount.value = (_liveViewerCount.value + (-2..5).random()).coerceAtLeast(1)
                val randomUser = names.random()
                val randomComment = commentsList.random()
                _liveComments.value = (_liveComments.value + (randomUser to randomComment)).takeLast(25) // limit to 25 items for memory efficiency
            }
        }
    }

    fun stopLiveSimulation() {
        liveSimJob?.cancel()
    }

    // --- Admin Dashboard Info ---
    val allDbUsers: StateFlow<List<User>> = repository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleUserAdmin(user: User) {
        viewModelScope.launch {
            val updated = user.copy(isAdmin = !user.isAdmin)
            withContext(Dispatchers.IO) {
                val db = AppDatabase.getDatabase(getApplication())
                db.userDao().updateUser(updated)
            }
        }
    }

    fun blockUser(user: User) {
        viewModelScope.launch {
            repository.deleteUser(user)
        }
    }

    // --- Dynamic Profile Query Helpers ---
    fun getUserFlow(username: String): Flow<User?> {
        return repository.getUserFlow(username)
    }

    fun getLikedVideoIdsFlow(): Flow<List<Int>> {
        return repository.getLikedVideoIdsFlow()
    }

    fun getSavedVideoIdsFlow(): Flow<List<Int>> {
        return repository.getSavedVideoIdsFlow()
    }

    override fun onCleared() {
        super.onCleared()
        liveSimJob?.cancel()
    }
}
