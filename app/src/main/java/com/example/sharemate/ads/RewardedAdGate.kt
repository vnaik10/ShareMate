package com.example.sharemate.ads

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.sharemate.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Palette (matches Settlement Screen's Obsidian & Gold) ────────────────────
private val GoldPrimary = Color(0xFFD4873A)
private val GoldLight   = Color(0xFFE8A84C)
private val GoldDim     = Color(0xFF8B5A1F)
private val TextHigh    = Color(0xFFF2EDE8)
private val TextMid     = Color(0xFF9E9690)
private val TextLow     = Color(0xFF5C5753)
private val Surface1    = Color(0xFF161514)
private val Surface2    = Color(0xFF1C1B19)
private val Divider     = Color(0xFF252320)

/**
 * A premium "locked" overlay that sits on top of gated content.
 *
 * Shows:
 * - A lock icon with pulsing gold glow
 * - Explanation text
 * - "Watch Ad to Unlock" CTA button with shimmer
 * - Unlock duration info ("Unlocks for 2 hours")
 *
 * @param onWatchAdClick  Called when the user taps the CTA button.
 * @param isAdLoading     True while the ad is being loaded/shown.
 * @param modifier        Standard Compose modifier.
 */
@Composable
fun RewardedAdGate(
    onWatchAdClick: () -> Unit,
    isAdLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "adGate")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f, targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ), label = "glow"
    )
    val lockScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ), label = "lockScale"
    )
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -400f, targetValue = 800f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "shimmer"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ), label = "pulse"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(100), label = "press"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Surface2, Surface1.copy(0.95f), Surface2)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(GoldPrimary.copy(0.35f), GoldPrimary.copy(0.08f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 250f)
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Lock icon with animated glow ────────────────────────────────
            Box(contentAlignment = Alignment.Center) {
                // Outer glow ring
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(GoldPrimary.copy(glowAlpha), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                // Lock container
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(GoldDim.copy(0.2f), GoldPrimary.copy(0.12f))
                            )
                        )
                        .border(1.dp, GoldPrimary.copy(0.3f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = stringResource(R.string.locked_desc),
                        tint = GoldLight,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ── Title ───────────────────────────────────────────────────────
            Text(
                stringResource(R.string.settlement_report_locked),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextHigh,
                letterSpacing = (-0.3).sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ── Description ─────────────────────────────────────────────────
            Text(
                stringResource(R.string.watch_ad_unlock_desc),
                fontSize = 13.sp,
                color = TextMid,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            // ── Watch Ad CTA Button ─────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(52.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = GoldPrimary.copy(pulse * 0.35f),
                        spotColor = GoldPrimary.copy(pulse * 0.35f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(GoldDim, GoldPrimary, GoldLight, GoldPrimary),
                            start = Offset(0f, 0f), end = Offset(700f, 0f)
                        )
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !isAdLoading,
                        onClick = onWatchAdClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Shimmer sweep on button
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(0.18f),
                                    Color.Transparent
                                ),
                                start = Offset(shimmerX * 0.5f, 0f),
                                end = Offset(shimmerX * 0.5f + 200f, 52f)
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        if (isAdLoading) stringResource(R.string.loading_ad) else stringResource(R.string.watch_ad_to_unlock),
                        color = Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ── Duration badge ──────────────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    tint = TextLow,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    stringResource(R.string.unlocks_for_2_hours),
                    fontSize = 11.sp,
                    color = TextLow,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * A small "Unlocked" badge shown when the settlement is currently accessible.
 * Displays remaining time and a verified icon.
 */
@Composable
fun UnlockedBadge(
    remainingMinutes: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(
                Brush.linearGradient(
                    listOf(GoldDim.copy(0.18f), GoldPrimary.copy(0.12f))
                )
            )
            .border(1.dp, GoldPrimary.copy(0.3f), RoundedCornerShape(50.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.Default.Verified,
            contentDescription = null,
            tint = GoldLight,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = if (remainingMinutes > 60) {
                val hours = remainingMinutes / 60
                val mins = remainingMinutes % 60
                stringResource(R.string.unlocked_h_m_left, hours, mins)
            } else {
                stringResource(R.string.unlocked_m_left, remainingMinutes)
            },
            fontSize = 11.sp,
            color = GoldLight,
            fontWeight = FontWeight.SemiBold
        )
    }
}
