package com.example.sharemate.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.sharemate.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Palette matches the app-wide Dark-Gold design system
private val EBgDeep     = Color(0xFF0C0B0A)
private val ESurface1   = Color(0xFF161514)
private val ESurface2   = Color(0xFF1C1B19)
private val EGoldPrimary = Color(0xFFD4873A)
private val EGoldLight  = Color(0xFFE8A84C)
private val EGoldDim    = Color(0xFF8B5A1F)
private val ETextHigh   = Color(0xFFF2EDE8)
private val ETextMid    = Color(0xFF9E9690)
private val ETextLow    = Color(0xFF5C5753)
private val EBorder     = Color(0xFF2A2825)
private val ERedV       = Color(0xFFFF6B6B)
private val ERedBg      = Color(0xFF200F0F)

/**
 * A premium error-state composable that replaces blank screens
 * or infinite shimmers when Firestore encounters a transient error.
 *
 * Matches the existing [EmptyState] layout conventions but with
 * an error-appropriate visual treatment (red accent + retry CTA).
 */
@Composable
fun ErrorState(
    title: String = stringResource(R.string.error_default_title),
    message: String = stringResource(R.string.error_default_message),
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "errorPulse")
    val iconScale by pulse.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // ── Icon ─────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(iconScale)
                .clip(CircleShape)
                .background(ERedBg)
                .border(1.5.dp, ERedV.copy(0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.WifiOff,
                contentDescription = null,
                tint = ERedV.copy(0.8f),
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Title ────────────────────────────────────────────────────────
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ETextHigh,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        // ── Message ──────────────────────────────────────────────────────
        Text(
            text = message,
            fontSize = 14.sp,
            color = ETextMid,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── Retry button ─────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(listOf(EGoldDim, EGoldPrimary, EGoldLight))
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRetry
                )
                .padding(horizontal = 28.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = Color(0xFF1A0E04),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.tap_to_retry),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A0E04)
                )
            }
        }
    }
}
