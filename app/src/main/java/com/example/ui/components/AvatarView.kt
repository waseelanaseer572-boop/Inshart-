package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AvatarView(
    avatarId: String,
    size: Dp = 48.dp,
    borderWidth: Dp = 1.dp,
    borderColor: Color = Color(0xFFFE2C55)
) {
    // Elegant color palettes mapped to visual avatar identifiers
    val gradient = when (avatarId) {
        "avatar_admin" -> Brush.linearGradient(listOf(Color(0xFF304FFE), Color(0xFF00B0FF)))
        "avatar_alex" -> Brush.linearGradient(listOf(Color(0xFFFF1744), Color(0xFFD500F9)))
        "avatar_mina" -> Brush.linearGradient(listOf(Color(0xFFFF9100), Color(0xFFFF3D00)))
        "avatar_tech" -> Brush.linearGradient(listOf(Color(0xFF00E676), Color(0xFF00B0FF)))
        "avatar_creator" -> Brush.linearGradient(listOf(Color(0xFF1DE9B6), Color(0xFF00E5FF)))
        "avatar_cassie" -> Brush.linearGradient(listOf(Color(0xFFF50057), Color(0xFFFF8A80)))
        else -> Brush.linearGradient(listOf(Color(0xFF757575), Color(0xFF9E9E9E)))
    }

    val initials = when (avatarId) {
        "avatar_admin" -> "AD"
        "avatar_alex" -> "AX"
        "avatar_mina" -> "MN"
        "avatar_tech" -> "TG"
        "avatar_creator" -> "AM"
        "avatar_cassie" -> "CS"
        else -> avatarId.take(2).uppercase().ifEmpty { "G" }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(gradient)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.38).sp,
            fontWeight = FontWeight.Bold
        )
    }
}
