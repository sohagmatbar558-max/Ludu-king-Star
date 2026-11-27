package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AvatarId

@Composable
fun AvatarBadge(
    avatar: AvatarId,
    size: Dp = 44.dp,
    ringColor: Color = Color(0xFFFFB800),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        border = BorderStroke(2.dp, ringColor),
        color = Color(0xFF1F195C),
        shadowElevation = 4.dp
    ) {
        when (avatar) {
            AvatarId.KNIGHT -> Image(
                painter = painterResource(id = R.drawable.img_avatar_knight),
                contentDescription = avatar.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            AvatarId.QUEEN -> Image(
                painter = painterResource(id = R.drawable.img_avatar_queen),
                contentDescription = avatar.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            AvatarId.WIZARD -> Image(
                painter = painterResource(id = R.drawable.img_avatar_wizard),
                contentDescription = avatar.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            AvatarId.CROWN -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFFFFB800), Color(0xFFE65100)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = avatar.displayName,
                    tint = Color.White,
                    modifier = Modifier.fillMaxSize().padding(size * 0.22f)
                )
            }
            AvatarId.DICE_STAR -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF1E88E5), Color(0xFF5E35B1)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = avatar.displayName,
                    tint = Color.White,
                    modifier = Modifier.fillMaxSize().padding(size * 0.22f)
                )
            }
            AvatarId.SHIELD -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF00A859), Color(0xFF00695C)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = avatar.displayName,
                    tint = Color.White,
                    modifier = Modifier.fillMaxSize().padding(size * 0.22f)
                )
            }
        }
    }
}
