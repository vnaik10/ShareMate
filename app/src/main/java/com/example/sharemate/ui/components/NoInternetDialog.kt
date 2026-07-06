package com.example.sharemate.ui.components

import android.content.Context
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.sharemate.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sharemate.util.NetworkUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ── Palette (matches app-wide Dark-Gold design system) ──────────────────────
private val NiBgDeep      = Color(0xFF0C0B0A)
private val NiSurface     = Color(0xFF161514)
private val NiSurface2    = Color(0xFF1C1B19)
private val NiGoldPrimary = Color(0xFFD4873A)
private val NiGoldLight   = Color(0xFFE8A84C)
private val NiGoldDim     = Color(0xFF8B5A1F)
private val NiTextHigh    = Color(0xFFF2EDE8)
private val NiTextMid     = Color(0xFF9E9690)
private val NiTextLow     = Color(0xFF5C5753)
private val NiBorder      = Color(0xFF2A2825)
private val NiRedAccent   = Color(0xFFFF6B6B)
private val NiRedBg       = Color(0xFF200F0F)

/**
 * A premium "No Internet Connection" dialog with animated WiFi-off icon,
 * pulsing signal rings, and a gold gradient retry button.
 *
 * Designed to work fully offline (no external assets required).
 * The dialog internally checks for connectivity on retry:
 * - If online  → calls [onRetry] (caller should dismiss + execute pending action)
 * - If offline → shows a "Still offline" feedback shake (dialog stays visible)
 *
 * @param onDismiss Called when the user taps outside or presses back.
 * @param onRetry   Called when retry succeeds (network is available).
 */
@Composable
fun NoInternetDialog(
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // "Still offline" shake feedback
    var shakeKey by remember { mutableIntStateOf(0) }
    var stillOfflineText by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    // This handles: rapid retry button mashing firing onRetry() multiple times.
    var isRetrying by remember { mutableStateOf(false) }

    LaunchedEffect(shakeKey) {
        if (shakeKey > 0) {
            // Quick horizontal shake: →  ←  →  ←  center
            val offsets = listOf(12f, -12f, 8f, -8f, 4f, -4f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(
                    target,
                    animationSpec = tween(50, easing = LinearEasing)
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        // ── Animations ─────────────────────────────────────────────────────
        val infiniteTransition = rememberInfiniteTransition(label = "niDialog")

        // Pulsing icon scale
        val iconScale by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "iconPulse"
        )

        // Ring 1 — expanding + fading
        val ring1Scale by infiniteTransition.animateFloat(
            initialValue = 0.9f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring1Scale"
        )
        val ring1Alpha by infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring1Alpha"
        )

        // Ring 2 — offset by 1 second
        val ring2Scale by infiniteTransition.animateFloat(
            initialValue = 0.9f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, delayMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring2Scale"
        )
        val ring2Alpha by infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, delayMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring2Alpha"
        )

        // Shimmer on retry button
        val shimmerX by infiniteTransition.animateFloat(
            initialValue = -400f,
            targetValue = 600f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing)
            ),
            label = "shimmerX"
        )

        // ── Dialog card ────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(horizontal = 32.dp)
                .offset { IntOffset(shakeOffset.value.toInt(), 0) }
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(NiSurface2, NiSurface, NiBgDeep),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 500f)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(NiRedAccent.copy(0.35f), NiRedAccent.copy(0.08f), Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 300f)
                    ),
                    RoundedCornerShape(28.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Animated WiFi-off icon with pulse rings ────────────────
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ring 1
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .scale(ring1Scale)
                            .alpha(ring1Alpha)
                            .border(2.dp, NiRedAccent, CircleShape)
                    )
                    // Ring 2
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .scale(ring2Scale)
                            .alpha(ring2Alpha)
                            .border(2.dp, NiRedAccent.copy(0.6f), CircleShape)
                    )

                    // Icon container
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .scale(iconScale)
                            .clip(CircleShape)
                            .background(NiRedBg)
                            .border(1.5.dp, NiRedAccent.copy(0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.WifiOff,
                            contentDescription = stringResource(R.string.no_internet_desc),
                            tint = NiRedAccent.copy(0.85f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ── Title ──────────────────────────────────────────────────
                Text(
                    text = stringResource(R.string.no_internet_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = NiTextHigh,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ── Subtitle (shows "still offline" feedback) ──────────────
                Text(
                    text = if (stillOfflineText) stringResource(R.string.still_no_connection_msg)
                           else stringResource(R.string.check_network_msg),
                    fontSize = 14.sp,
                    color = if (stillOfflineText) NiRedAccent.copy(0.9f) else NiTextMid,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                // ── Retry button (gold gradient + shimmer) ─────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(NiGoldDim, NiGoldPrimary, NiGoldLight))
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                // This handles: user mashing retry 5+ times rapidly.
                                if (isRetrying) return@clickable

                                if (NetworkUtils.isNetworkAvailable(context)) {
                                    // Network is back — lock button & let caller dismiss + execute
                                    isRetrying = true
                                    onRetry()
                                } else {
                                    // Still offline — shake dialog + update subtitle
                                    stillOfflineText = true
                                    shakeKey++
                                    scope.launch {
                                        delay(4000)
                                        stillOfflineText = false
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Shimmer sweep
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(0.16f),
                                        Color.Transparent
                                    ),
                                    start = Offset(shimmerX, 0f),
                                    end = Offset(shimmerX + 200f, 50f)
                                )
                            )
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF1A0E04),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            stringResource(R.string.retry_btn),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A0E04)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Dismiss link ───────────────────────────────────────────
                Text(
                    text = stringResource(R.string.dismiss_btn),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = NiTextLow,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                )
            }
        }
    }
}
