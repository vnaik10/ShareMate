package com.example.sharemate.ui.components
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.example.sharemate.R
// ── Toast types ───────────────────────────────────────────────────────────────
enum class ToastType {
    SUCCESS, ERROR, WARNING, INFO
}

// ── Toast state ───────────────────────────────────────────────────────────────
data class ToastData(
    val message: String,
    val type: ToastType = ToastType.INFO,
    val durationMs: Long = 3000L,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

// ── Toast controller ──────────────────────────────────────────────────────────
class ToastController {
    var current by mutableStateOf<ToastData?>(null)
        private set

    fun show(
        message: String, 
        type: ToastType = ToastType.INFO, 
        durationMs: Long = 3000L,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        current = ToastData(message, type, durationMs, actionLabel, onAction)
    }

    fun dismiss() { current = null }
}

@Composable
fun rememberToastController(): ToastController {
    return remember { ToastController() }
}

val LocalToastController = staticCompositionLocalOf<ToastController> {
    error("No ToastController provided")
}

// ─────────────────────────────────────────────────────────────────────────────
//  ShareMateToast  –  host composable (place once at the root of your scaffold)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ShareMateToast(controller: ToastController) {
    val toast = controller.current

    // Auto-dismiss
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(toast.durationMs)
            controller.dismiss()
        }
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(
            initialOffsetY = { -it - 80 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness    = Spring.StiffnessMedium
            )
        ) + fadeIn(tween(250)),
        exit = slideOutVertically(
            targetOffsetY = { -it - 80 },
            animationSpec = tween(300, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(250)),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp)
            .zIndex(999f)
            .wrapContentWidth(Alignment.CenterHorizontally)
    ) {
        toast?.let { ToastPill(it, controller) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  ToastPill  –  the visual pill itself
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ToastPill(toast: ToastData, controller: ToastController) {

    val context = LocalContext.current
    // Per-type visual tokens
    val (accent, iconVec, label) = remember(toast.type, context) {
        when (toast.type) {
            ToastType.SUCCESS -> Triple(Color(0xFF4CAF50), Icons.Default.CheckCircle,  context.getString(R.string.toast_success))
            ToastType.ERROR   -> Triple(Color(0xFFE05C5C), Icons.Default.Error,         context.getString(R.string.toast_error))
            ToastType.WARNING -> Triple(Color(0xFFFFB347), Icons.Default.Warning,       context.getString(R.string.toast_warning))
            ToastType.INFO    -> Triple(Color(0xFFD4873A), Icons.Rounded.Info,           context.getString(R.string.toast_info))
        }
    }

    // Shimmer
    val shimmer = rememberInfiniteTransition(label = "sh")
    val shimmerX by shimmer.animateFloat(
        initialValue = -300f, targetValue = 300f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "sx"
    )

    // Dot pulse
    val pulse = rememberInfiniteTransition(label = "pu")
    val dotScale by pulse.animateFloat(
        initialValue = 0.7f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "ds"
    )

    Box(
        modifier = Modifier
            .wrapContentWidth()
            .widthIn(min = 200.dp, max = 340.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -10f) {
                        controller.dismiss()
                    }
                }
            }
            // Outer glow shadow
            .shadow(
                elevation    = 24.dp,
                shape        = RoundedCornerShape(50.dp),
                ambientColor = accent.copy(alpha = 0.35f),
                spotColor    = accent.copy(alpha = 0.35f)
            )
            // Glass-dark surface
            .clip(RoundedCornerShape(50.dp))
            .background(Color(0xFF1C1A18))
            // Subtle top-border highlight
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.55f),
                        accent.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end   = Offset(320f, 0f)
                ),
                shape = RoundedCornerShape(50.dp)
            )
    ) {
        // Shimmer sweep layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(0.06f), Color.Transparent),
                        start = Offset(shimmerX, 0f),
                        end   = Offset(shimmerX + 180f, 48f)
                    )
                )
        )

        // Content row
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // Icon badge
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector    = iconVec,
                    contentDescription = label,
                    tint           = accent,
                    modifier       = Modifier.size(17.dp)
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            // Message
            Text(
                text       = toast.message,
                color      = Color(0xFFF2EDE8),
                fontSize   = 13.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                maxLines   = 2,
                modifier   = Modifier.weight(1f, fill = false)
            )

            // Optional Action
            if (toast.actionLabel != null && toast.onAction != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                )
                
                Text(
                    text = toast.actionLabel,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            val action = toast.onAction
                            controller.dismiss()
                            action?.invoke()
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            } else {
                // Live dot (only show if no action)
                Box(
                    modifier = Modifier
                        .size(6.dp * dotScale)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.7f))
                )
            }
        }
    }
}