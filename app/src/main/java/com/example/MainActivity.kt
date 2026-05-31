package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  @OptIn(ExperimentalAnimationApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Enable raw edge-to-edge drawing
    enableEdgeToEdge()

    setContent {
      val appViewModel: AppViewModel = viewModel()
      val isDarkTheme by appViewModel.themeIsDark.collectAsState()
      val currentUser by appViewModel.currentUser.collectAsState()

      // Navigation Route States: "login", "register", "main"
      var screenFlowState by remember { mutableStateOf("login") }
      
      // Admin interface routing override
      var showAdminControls by remember { mutableStateOf(false) }

      // Custom Floating Toast message systems
      var visualToastText by remember { mutableStateOf<String?>(null) }
      val scope = rememberCoroutineScope()

      fun triggerToast(msg: String) {
          visualToastText = msg
          scope.launch {
              delay(2200)
              visualToastText = null
          }
      }

      // Automatically skip login if user successfully logs in
      LaunchedEffect(currentUser) {
          if (currentUser != null) {
              screenFlowState = "main"
          } else {
              screenFlowState = "login"
              showAdminControls = false
          }
      }

      MyApplicationTheme(darkTheme = isDarkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
              // Master Routing controller
              AnimatedContent(
                  targetState = if (currentUser == null) screenFlowState else if (showAdminControls) "admin" else "main",
                  transitionSpec = {
                      fadeIn() with fadeOut()
                  },
                  label = "main_router"
              ) { state ->
                  when (state) {
                      "login" -> {
                          LoginScreen(
                              viewModel = appViewModel,
                              onNavigateToRegister = { screenFlowState = "register" },
                              onLoginSuccess = { triggerToast("Welcome back to MR TikTok!") }
                          )
                      }
                      "register" -> {
                          RegisterScreen(
                              viewModel = appViewModel,
                              onNavigateToLogin = { screenFlowState = "login" },
                              onRegisterSuccess = { triggerToast("Account created! Enjoy creating vids.") }
                          )
                      }
                      "admin" -> {
                          Scaffold(
                              topBar = {
                                  IconButton(
                                      onClick = { showAdminControls = false },
                                      modifier = Modifier
                                          .statusBarsPadding()
                                          .padding(12.dp)
                                          .clip(RoundedCornerShape(8.dp))
                                          .background(MaterialTheme.colorScheme.surfaceVariant)
                                  ) {
                                      Icon(
                                          imageVector = Icons.Default.CheckCircle, // Close status
                                          contentDescription = "Exit admin panel",
                                          tint = MaterialTheme.colorScheme.onSurfaceVariant
                                      )
                                  }
                              }
                          ) { pad ->
                              AdminScreen(
                                  viewModel = appViewModel,
                                  modifier = Modifier.padding(pad)
                              )
                          }
                      }
                      "main" -> {
                          HomeScreen(
                              viewModel = appViewModel,
                              onNavigateToUserProfile = { username ->
                                  // HomeScreen internally handles detail profiles navigation, 
                                  // but we supply fallback triggers
                              },
                              onNavigateToAdmin = { showAdminControls = true },
                              onShareRequested = { video ->
                                  triggerToast("Copied MR TikTok share link for: \"${video.title}\" 🔗")
                              }
                          )
                      }
                  }
              }

              // Custom Floating Design Toast Notification Layer
              AnimatedVisibility(
                  visible = visualToastText != null,
                  enter = slideInVertically(initialOffsetY = { -150 }) + fadeIn(),
                  exit = slideOutVertically(targetOffsetY = { -150 }) + fadeOut(),
                  modifier = Modifier
                      .align(Alignment.TopCenter)
                      .statusBarsPadding()
                      .padding(top = 16.dp, start = 24.dp, end = 24.dp)
              ) {
                  visualToastText?.let { text ->
                      Card(
                          shape = RoundedCornerShape(24.dp),
                          colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F)),
                          elevation = CardDefaults.cardElevation(10.dp)
                      ) {
                          Row(
                              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(8.dp)
                          ) {
                              Icon(
                                  imageVector = Icons.Default.CheckCircle,
                                  contentDescription = null,
                                  tint = Color(0xFF25F4EE),
                                  modifier = Modifier.size(18.dp)
                              )
                              Text(
                                  text = text,
                                  color = Color.White,
                                  fontWeight = FontWeight.Bold,
                                  fontSize = 12.sp
                              )
                          }
                      }
                  }
              }
          }
        }
      }
    }
  }
}
