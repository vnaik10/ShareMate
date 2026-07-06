package com.example.sharemate.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.sharemate.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ── Premium palette tokens (matching app theme) ─────────────────────────────
private val GoldAccent = Color(0xFFD4873A)
private val GoldLight = Color(0xFFE8A84C)
private val TextMuted = Color(0xFF5C5753)

/**
 * A notification bell icon with an animated badge counter.
 *
 * Features:
 *  - Subtle wobble animation when [unreadCount] changes from 0 → >0
 *  - Pulsing unread badge with gold gradient
 *  - Badge capped at "9+" for large counts
 */
@Composable
fun NotificationBell(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // ── Wobble animation on new notifications ────────────────────────────────
    var previousCount by remember { mutableIntStateOf(unreadCount) }
    var shouldWobble by remember { mutableStateOf(false) }

    LaunchedEffect(unreadCount) {
        if (unreadCount > previousCount) {
            shouldWobble = true
            delay(600)
            shouldWobble = false
        }
        previousCount = unreadCount
    }

    val wobbleAngle by animateFloatAsState(
        targetValue = if (shouldWobble) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioHighBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "wobble"
    )

    // Continuous subtle pulse on badge when there are unread
    val pulse = rememberInfiniteTransition(label = "badge_pulse")
    val badgeScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bs"
    )

    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Bell icon with wobble rotation
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = stringResource(R.string.notifications_title),
            tint = if (unreadCount > 0) GoldAccent else TextMuted,
            modifier = Modifier
                .size(24.dp)
                .rotate(wobbleAngle * 15f)
        )

        // Badge
        if (unreadCount > 0) {
            val displayCount = if (unreadCount > 9) "9+" else unreadCount.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size((if (unreadCount > 9) 20.dp else 17.dp) * badgeScale)
                    .background(
                        Brush.linearGradient(listOf(GoldAccent, GoldLight)),
                        CircleShape
                    )
                    .border(
                        1.5.dp,
                        Color(0xFF0F0E0D), // match background dark
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayCount,
                    fontSize = if (unreadCount > 9) 8.sp else 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A0E04),
                    letterSpacing = (-0.3).sp
                )
            }
        }
    }
}
