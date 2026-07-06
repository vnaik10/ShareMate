package com.example.sharemate.screens.profile.notification

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.data.entity.NotificationEntity
import com.example.sharemate.data.entity.NotificationType
import com.example.sharemate.data.entity.SpaceInvitationEntity
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import kotlin.math.roundToInt
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.sharemate.R
import com.example.sharemate.data.entity.FriendRequestEntity
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType

// ── Premium palette ─────────────────────────────────────────────────────────
private val BgDark         = Color(0xFF0F0E0D)
private val SurfaceCard    = Color(0xFF1C1A18)
private val SurfaceUnread  = Color(0xFF221F1B)
private val CardBorder     = Color(0xFF2A2825)
private val GoldAccent     = Color(0xFFD4873A)
private val GoldLight      = Color(0xFFE8A84C)
private val GoldMuted      = Color(0xFF8B5A1F)
private val TextPrimary    = Color(0xFFF2EDE8)
private val TextSecondary  = Color(0xFF9E9690)
private val TextMuted      = Color(0xFF5C5753)
private val SuccessGreen   = Color(0xFF4CAF50)
private val DangerRed      = Color(0xFFE05C5C)
private val InfoBlue       = Color(0xFF64B5F6)
private val NavBg          = Color(0xFF1E1D1B)

// ─────────────────────────────────────────────────────────────────────────────
//  NotificationCenterScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterScreen(
    notifications: List<NotificationEntity>,
    spaceInvitationViewModel: SpaceInvitationViewModel?,
    friendViewModel: FriendViewModel? = null,
    unreadCount: Int,
    onBackClick: () -> Unit,
    onMarkAsRead: (String) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onNotificationClick: (NotificationEntity) -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val toastController = LocalToastController.current
    val context = LocalContext.current
    
    val incomingInvitations by spaceInvitationViewModel?.incomingInvitations?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val incomingFriendRequests by friendViewModel?.incomingRequests?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                stringResource(R.string.notifications_title),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = TextPrimary,
                                letterSpacing = (-0.3).sp
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(GoldAccent.copy(0.15f))
                                        .border(1.dp, GoldAccent.copy(0.3f), RoundedCornerShape(50.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.new_notifs_count, unreadCount),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_desc),
                                tint = TextPrimary
                            )
                        }
                    },
                    actions = {
                        if (unreadCount > 0) {
                            IconButton(onClick = onMarkAllAsRead) {
                                Icon(
                                    Icons.Default.DoneAll,
                                    contentDescription = stringResource(R.string.mark_all_read_desc),
                                    tint = GoldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        if (notifications.isNotEmpty()) {
                            IconButton(onClick = { showClearDialog = true }) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    contentDescription = stringResource(R.string.clear_all_desc),
                                    tint = TextMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavBg,
                        titleContentColor = TextPrimary
                    )
                )
                // Bottom border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CardBorder)
                )
            }
        }
    ) { scaffoldPadding ->
        if (notifications.isEmpty()) {
            EmptyNotificationState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
            )
        } else {
            // Deduplicate friend requests so only the latest notification from a specific sender is shown
            val displayNotifications = remember(notifications) {
                val seenFriendRequestMessages = mutableSetOf<String>()
                notifications.sortedByDescending { it.createdAt }.filter { notif ->
                    if (notif.type == NotificationType.FRIEND_REQUEST_RECEIVED.name ||
                        notif.type == NotificationType.FRIEND_REQUEST_ACCEPTED.name) {
                        if (seenFriendRequestMessages.contains(notif.message)) {
                            false
                        } else {
                            seenFriendRequestMessages.add(notif.message)
                            true
                        }
                    } else {
                        true
                    }
                }
            }

            // Group notifications by time bucket
            val grouped = remember(displayNotifications) { groupByTime(displayNotifications, context) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                grouped.forEach { (header, items) ->
                    // Section header
                    item(key = "header_$header") {
                        SectionHeader(header)
                    }
                    // Notification cards
                    items(
                        items = items,
                        key = { it.id }
                    ) { notification ->
                        val pendingInvitation = remember(notification, incomingInvitations) {
                            if (notification.type == NotificationType.SPACE_INVITATION_RECEIVED.name) {
                                incomingInvitations.find { it.spaceId == notification.spaceId && it.status == "pending" }
                            } else null
                        }

                        val pendingFriendRequest = remember(notification, incomingFriendRequests) {
                            if (notification.type == NotificationType.FRIEND_REQUEST_RECEIVED.name) {
                                incomingFriendRequests.find { 
                                    notification.message.contains(it.fromAccountName) || 
                                    notification.message.contains(it.fromDisplayName)
                                }
                            } else null
                        }

                        // Per-card loading state for accept/reject
                        var isAccepting by remember { mutableStateOf(false) }
                        var isRejecting by remember { mutableStateOf(false) }
                        var isHandled by remember { mutableStateOf(false) }
                        var handledLabel by remember { mutableStateOf("") }

                        // Friend request per-card states
                        var isAcceptingFriend by remember { mutableStateOf(false) }
                        var isRejectingFriend by remember { mutableStateOf(false) }
                        var isHandledFriend by remember { mutableStateOf(false) }

                        SwipeToDeleteNotificationCard(
                            notification = notification,
                            pendingInvitation = if (isHandled) null else pendingInvitation,
                            pendingFriendRequest = if (isHandledFriend) null else pendingFriendRequest,
                            isAccepting = isAccepting,
                            isRejecting = isRejecting,
                            isAcceptingFriend = isAcceptingFriend,
                            isRejectingFriend = isRejectingFriend,
                            handledLabel = handledLabel,
                            isHandledFriend = isHandledFriend,
                            onAccept = { inv ->
                                if (isAccepting || isRejecting) return@SwipeToDeleteNotificationCard
                                isAccepting = true
                                spaceInvitationViewModel?.acceptInvitation(
                                    invitationId = inv.id,
                                    onSuccess = { spaceName ->
                                        isAccepting = false
                                        isHandled = true
                                        handledLabel = context.getString(R.string.joined_space_msg, spaceName)
                                        if (!notification.isRead) onMarkAsRead(notification.id)
                                    },
                                    onError = { _ ->
                                        isAccepting = false
                                    }
                                )
                            },
                            onReject = { inv ->
                                if (isAccepting || isRejecting) return@SwipeToDeleteNotificationCard
                                isRejecting = true
                                spaceInvitationViewModel?.rejectInvitation(inv.id)
                                isRejecting = false
                                isHandled = true
                                handledLabel = context.getString(R.string.declined_msg)
                                if (!notification.isRead) onMarkAsRead(notification.id)
                            },
                            onAcceptFriend = { req ->
                                if (isAcceptingFriend || isRejectingFriend) return@SwipeToDeleteNotificationCard
                                isAcceptingFriend = true
                                friendViewModel?.acceptRequest(req.id, req.fromUserId, req.fromDisplayName)
                                toastController.show(context.getString(R.string.now_friends_with_msg, req.fromDisplayName), ToastType.SUCCESS)
                                isAcceptingFriend = false
                                isHandledFriend = true
                                if (!notification.isRead) onMarkAsRead(notification.id)
                            },
                            onRejectFriend = { req ->
                                if (isAcceptingFriend || isRejectingFriend) return@SwipeToDeleteNotificationCard
                                isRejectingFriend = true
                                friendViewModel?.rejectRequest(req.id)
                                isRejectingFriend = false
                                isHandledFriend = true
                                if (!notification.isRead) onMarkAsRead(notification.id)
                            },
                            onClick = {
                                if (!notification.isRead) onMarkAsRead(notification.id)
                                onNotificationClick(notification)
                            },
                            onDelete = { onDelete(notification.id) }
                        )
                    }
                    // Spacer between sections
                    item(key = "spacer_$header") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    // ── Clear all confirmation dialog ────────────────────────────────────────
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceCard,
            shape = RoundedCornerShape(28.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(DangerRed.copy(0.12f))
                        .border(1.dp, DangerRed.copy(0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        null,
                        tint = DangerRed,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    stringResource(R.string.clear_all_notifs_title),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    stringResource(R.string.clear_all_notifs_desc, notifications.size),
                    fontSize = 14.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showClearDialog = false; onClearAll() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text(stringResource(R.string.clear_all_btn), fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel_dialog_btn), color = TextSecondary)
                }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Section Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SectionHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(GoldAccent, GoldLight)))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMuted,
            letterSpacing = 2.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Swipe-to-delete Notification Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SwipeToDeleteNotificationCard(
    notification: NotificationEntity,
    pendingInvitation: SpaceInvitationEntity?,
    pendingFriendRequest: FriendRequestEntity?,
    isAccepting: Boolean = false,
    isRejecting: Boolean = false,
    isAcceptingFriend: Boolean = false,
    isRejectingFriend: Boolean = false,
    handledLabel: String = "",
    isHandledFriend: Boolean = false,
    onAccept: (SpaceInvitationEntity) -> Unit,
    onReject: (SpaceInvitationEntity) -> Unit,
    onAcceptFriend: (FriendRequestEntity) -> Unit,
    onRejectFriend: (FriendRequestEntity) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Delete reveal background
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(DangerRed.copy(0.15f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier.padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    null,
                    tint = DangerRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.delete_btn),
                    color = DangerRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Foreground card
        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX < -200f) {
                                onDelete()
                            }
                            offsetX = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            offsetX = (offsetX + dragAmount).coerceIn(-300f, 0f)
                        }
                    )
                }
        ) {
            NotificationCard(
                notification = notification,
                pendingInvitation = pendingInvitation,
                pendingFriendRequest = pendingFriendRequest,
                isAccepting = isAccepting,
                isRejecting = isRejecting,
                isAcceptingFriend = isAcceptingFriend,
                isRejectingFriend = isRejectingFriend,
                handledLabel = handledLabel,
                isHandledFriend = isHandledFriend,
                onAccept = onAccept,
                onReject = onReject,
                onAcceptFriend = onAcceptFriend,
                onRejectFriend = onRejectFriend,
                onClick = onClick
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  NotificationCard
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotificationCard(
    notification: NotificationEntity,
    pendingInvitation: SpaceInvitationEntity?,
    pendingFriendRequest: FriendRequestEntity?,
    isAccepting: Boolean = false,
    isRejecting: Boolean = false,
    isAcceptingFriend: Boolean = false,
    isRejectingFriend: Boolean = false,
    handledLabel: String = "",
    isHandledFriend: Boolean = false,
    onAccept: (SpaceInvitationEntity) -> Unit,
    onReject: (SpaceInvitationEntity) -> Unit,
    onAcceptFriend: (FriendRequestEntity) -> Unit,
    onRejectFriend: (FriendRequestEntity) -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    if (notification.type == NotificationType.FRIEND_REQUEST_RECEIVED.name ||
        notification.type == NotificationType.FRIEND_REQUEST_ACCEPTED.name) {
        FriendRequestNotificationCard(
            notification = notification,
            pendingRequest = pendingFriendRequest,
            isAccepting = isAcceptingFriend,
            isRejecting = isRejectingFriend,
            isHandled = isHandledFriend,
            onAccept = onAcceptFriend,
            onReject = onRejectFriend,
            onClick = onClick
        )
        return
    }

    val type = try {
        NotificationType.valueOf(notification.type)
    } catch (_: Exception) {
        null
    }

    val iconAndAccent: Pair<ImageVector, Color> = remember(type) {
        when (type) {
            NotificationType.EXPENSE_ADDED              -> Icons.Outlined.Receipt to GoldAccent
            NotificationType.EXPENSE_DELETED             -> Icons.Outlined.RemoveCircleOutline to DangerRed
            NotificationType.EXPENSE_EDITED              -> Icons.Outlined.Edit to InfoBlue
            NotificationType.SETTLEMENT_PAID             -> Icons.Outlined.CheckCircle to SuccessGreen
            NotificationType.MEMBER_ADDED                -> Icons.Outlined.PersonAdd to InfoBlue
            NotificationType.SPACE_CREATED               -> Icons.Outlined.AddCircleOutline to GoldLight
            NotificationType.SPACE_DELETED               -> Icons.Outlined.RemoveCircleOutline to DangerRed
            NotificationType.FRIEND_REQUEST_RECEIVED     -> Icons.Outlined.PersonAdd to InfoBlue
            NotificationType.FRIEND_REQUEST_ACCEPTED     -> Icons.Outlined.CheckCircle to SuccessGreen
            NotificationType.SPACE_INVITATION_RECEIVED   -> Icons.Outlined.GroupAdd to GoldAccent
            NotificationType.SPACE_INVITATION_ACCEPTED   -> Icons.Outlined.Groups to SuccessGreen
            NotificationType.MEMBER_LEFT_SPACE           -> Icons.Outlined.PersonRemove to DangerRed
            NotificationType.MEMBER_REMOVED_FROM_SPACE   -> Icons.Outlined.PersonRemove to DangerRed
            NotificationType.ADMIN_AUTO_PROMOTED         -> Icons.Outlined.AdminPanelSettings to InfoBlue
            null -> Icons.Outlined.Notifications to TextMuted
        }
    }
    val icon = iconAndAccent.first
    val accent = iconAndAccent.second

    val cardBg = if (notification.isRead) SurfaceCard else SurfaceUnread
    val borderCol = if (notification.isRead) CardBorder else GoldAccent.copy(0.15f)

    // Unread dot pulse
    val pulse = rememberInfiniteTransition(label = "dot_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "da"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (!notification.isRead) 4.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = accent.copy(0.15f),
                spotColor = accent.copy(0.1f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    // Do not allow whole-card click navigation for received invitations,
                    // to prevent users from accessing a space before accepting.
                    if (notification.type != NotificationType.SPACE_INVITATION_RECEIVED.name) {
                        onClick()
                    }
                }
            )
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Type icon badge
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(0.12f))
                    .border(1.dp, accent.copy(0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = notification.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimeAgo(notification.createdAt, context),
                        fontSize = 11.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = notification.message,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (notification.spaceName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Workspaces,
                            null,
                            tint = TextMuted,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = notification.spaceName,
                            fontSize = 11.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // ── Invitation action area ──────────────────────────────────
                if (handledLabel.isNotEmpty()) {
                    // Show success/declined label after action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        val isJoined = handledLabel.startsWith("Joined")
                        val labelColor = if (isJoined) SuccessGreen else TextSecondary
                        val labelIcon = if (isJoined) Icons.Outlined.CheckCircle else Icons.Outlined.RemoveCircleOutline
                        Icon(
                            labelIcon, null,
                            tint = labelColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = handledLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor
                        )
                        
                        // "Go" option beside "Joined {space_name}"
                        if (isJoined) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(InfoBlue.copy(0.1f))
                                    .clickable { onClick() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.go_btn),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InfoBlue
                                )
                            }
                        }
                    }
                } else if (pendingInvitation != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        // Accept button with loading spinner
                        Button(
                            onClick = { onAccept(pendingInvitation) },
                            enabled = !isAccepting && !isRejecting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuccessGreen,
                                disabledContainerColor = SuccessGreen.copy(0.5f)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isAccepting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.joining_msg), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text(stringResource(R.string.accept_btn), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Reject button
                        OutlinedButton(
                            onClick = { onReject(pendingInvitation) },
                            enabled = !isAccepting && !isRejecting,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(stringResource(R.string.reject_btn), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Unread dot
            if (!notification.isRead) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GoldAccent.copy(alpha = dotAlpha))
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  FriendRequestNotificationCard
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FriendRequestNotificationCard(
    notification: NotificationEntity,
    pendingRequest: FriendRequestEntity?,
    isAccepting: Boolean = false,
    isRejecting: Boolean = false,
    isHandled: Boolean = false,
    onAccept: (FriendRequestEntity) -> Unit,
    onReject: (FriendRequestEntity) -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isAccepted = notification.type == NotificationType.FRIEND_REQUEST_ACCEPTED.name || isHandled
    val cardBg = if (notification.isRead) SurfaceCard else SurfaceUnread
    val borderCol = if (notification.isRead) CardBorder else if (isAccepted) SuccessGreen.copy(0.15f) else InfoBlue.copy(0.15f)
    val accent = if (isAccepted) SuccessGreen else InfoBlue

    // Unread dot pulse
    val pulse = rememberInfiniteTransition(label = "dot_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "da"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 140.dp)
            .shadow(
                elevation = if (!notification.isRead) 6.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = accent.copy(0.15f),
                spotColor = accent.copy(0.1f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Side: Text and Buttons
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = notification.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = formatTimeAgo(notification.createdAt, context),
                        fontSize = 11.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = notification.message,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Actions / Status
                if (isAccepted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.accepted_desc),
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.now_friends_msg),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen
                        )
                    }
                } else if (pendingRequest != null) {
                    // Accept / Reject buttons — fully visible, properly sized
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onAccept(pendingRequest) },
                            enabled = !isAccepting && !isRejecting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuccessGreen,
                                disabledContainerColor = SuccessGreen.copy(0.5f)
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            if (isAccepting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.accepting_msg), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            } else {
                                Text(
                                    text = stringResource(R.string.accept_btn),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onReject(pendingRequest) },
                            enabled = !isAccepting && !isRejecting,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            border = BorderStroke(1.dp, DangerRed.copy(0.5f)),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.reject_btn),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Right Side: bare illustration — no background box
            Image(
                painter = painterResource(id = R.drawable.friends_noti),
                contentDescription = stringResource(R.string.friend_request_desc),
                modifier = Modifier.size(90.dp),
                contentScale = ContentScale.Fit
            )
        }

        // Unread dot
        if (!notification.isRead) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(InfoBlue.copy(alpha = dotAlpha))
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Empty state
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun EmptyNotificationState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon container
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(GoldAccent.copy(0.06f))
                .border(1.dp, GoldAccent.copy(0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = GoldMuted,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.all_caught_up_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.all_caught_up_desc),
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Helpers
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Groups notifications into time buckets for section headers.
 */
private fun groupByTime(notifications: List<NotificationEntity>, context: Context): List<Pair<String, List<NotificationEntity>>> {
    val now = System.currentTimeMillis()
    val todayStart = now - (now % (24 * 60 * 60 * 1000))
    val yesterdayStart = todayStart - (24 * 60 * 60 * 1000)
    val weekStart = todayStart - (7 * 24 * 60 * 60 * 1000)

    val today = mutableListOf<NotificationEntity>()
    val yesterday = mutableListOf<NotificationEntity>()
    val thisWeek = mutableListOf<NotificationEntity>()
    val earlier = mutableListOf<NotificationEntity>()

    notifications.forEach { n ->
        when {
            n.createdAt >= todayStart     -> today.add(n)
            n.createdAt >= yesterdayStart  -> yesterday.add(n)
            n.createdAt >= weekStart       -> thisWeek.add(n)
            else                          -> earlier.add(n)
        }
    }

    return buildList {
        if (today.isNotEmpty())     add(context.getString(R.string.time_today) to today)
        if (yesterday.isNotEmpty()) add(context.getString(R.string.time_yesterday) to yesterday)
        if (thisWeek.isNotEmpty())  add(context.getString(R.string.time_this_week) to thisWeek)
        if (earlier.isNotEmpty())   add(context.getString(R.string.time_earlier) to earlier)
    }
}

/**
 * Formats a timestamp into a human-readable relative string.
 */
private fun formatTimeAgo(timestamp: Long, context: Context): String {
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60  -> context.getString(R.string.time_just_now)
        minutes < 60  -> context.getString(R.string.time_mins_ago, minutes)
        hours < 24    -> context.getString(R.string.time_hours_ago, hours)
        days < 2      -> context.getString(R.string.time_yesterday)
        days < 7      -> context.getString(R.string.time_days_ago, days)
        days < 30     -> context.getString(R.string.time_weeks_ago, days / 7)
        else          -> context.getString(R.string.time_months_ago, days / 30)
    }
}