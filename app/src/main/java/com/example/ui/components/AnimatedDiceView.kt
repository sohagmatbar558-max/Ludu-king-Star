package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.DiceSkinId

@Composable
fun AnimatedDiceView(
    value: Int,
    skin: DiceSkinId,
    isRolling: Boolean,
    isEnabled: Boolean,
    accentColor: Color,
    size: Dp = 66.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isEnabled && !isRolling) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(260)
        ),
        label = "spin_angle"
    )

    val rollScale by animateFloatAsState(
        targetValue = if (isRolling) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "roll_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size + 12.dp)
            .testTag("dice_roll_button")
            .semantics {
                contentDescription = if (isEnabled) "Roll dice, current face $value" else "Dice face $value"
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isEnabled && !isRolling) {
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .border(3.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            )
        }

        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = rollScale * (if (isEnabled && !isRolling) pulseScale else 1f)
                    scaleY = rollScale * (if (isEnabled && !isRolling) pulseScale else 1f)
                    rotationZ = if (isRolling) spinAngle else 0f
                }
                .shadow(10.dp, RoundedCornerShape(16.dp))
                .background(
                    brush = Brush.linearGradient(
                        listOf(skin.bodyColor, skin.bodyColor.copy(alpha = 0.88f))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            val w = this.size.width
            val h = this.size.height
            val corner = w * 0.24f

            drawRoundRect(
                color = skin.borderColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = w * 0.06f)
            )

            // Subtle inner highlight bevel
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.84f, h * 0.35f),
                cornerRadius = CornerRadius(corner * 0.7f, corner * 0.7f)
            )

            val pipRadius = w * 0.095f
            val c1 = 0.26f
            val c2 = 0.50f
            val c3 = 0.74f

            val pips: List<Pair<Float, Float>> = when (value.coerceIn(1, 6)) {
                1 -> listOf(c2 to c2)
                2 -> listOf(c1 to c1, c3 to c3)
                3 -> listOf(c1 to c1, c2 to c2, c3 to c3)
                4 -> listOf(c1 to c1, c3 to c1, c1 to c3, c3 to c3)
                5 -> listOf(c1 to c1, c3 to c1, c2 to c2, c1 to c3, c3 to c3)
                else -> listOf(c1 to c1, c3 to c1, c1 to c2, c3 to c2, c1 to c3, c3 to c3)
            }

            pips.forEach { (px, py) ->
                drawCircle(
                    color = skin.pipColor,
                    radius = pipRadius,
                    center = Offset(w * px, h * py)
                )
            }
        }
    }
}
