package com.example.sharemate.screens.friends

import androidx.compose.ui.res.stringResource
import com.example.sharemate.R

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sharemate.data.entity.FriendEntity
import com.example.sharemate.data.helper.performHaptic
import com.example.sharemate.ui.theme.*

private val OrbOrange  = Color(0xFFFF6B2C)
private val OrbYellow  = Color(0xFFFFB347)
private val GlassPanel = Color(0xFF201E1C)
private val GreenAccent = Color(0xFF4CAF50)

/**
 * Bottom sheet to pick friends and invite them to a space.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceInviteSheet(
    friends: List<FriendEntity>,
    spaceId: Long,
    spaceName: String,
    onInvite: (friendUserId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var sentIds by remember { mutableStateOf(setOf<String>()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF181614),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(0.15f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Title
            Text(
                stringResource(R.string.invite_to_space, spaceName),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                stringResource(R.string.select_friends_to_invite),
                fontSize = 13.sp,
                color = SoftGray.copy(0.5f),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (friends.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.GroupAdd, null,
                            tint = SoftGray.copy(0.3f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.no_friends_yet_invite),
                            fontSize = 14.sp,
                            color = SoftGray.copy(0.4f)
                        )
                        Text(
                            stringResource(R.string.add_friends_first),
                            fontSize = 12.sp,
                            color = SoftGray.copy(0.3f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    items(friends, key = { it.userId }) { friend ->
                        val isSent = friend.userId in sentIds

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassPanel)
                                .border(1.dp, Color.White.copy(0.05f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Avatar
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(0.08f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (friend.avatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = friend.avatarUrl,
                                            contentDescription = friend.displayName,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Text(
                                            friend.displayName.take(1).uppercase(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OrbOrange
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        friend.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF0ECE8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (friend.accountName.isNotBlank()) {
                                        Text(
                                            "@${friend.accountName}",
                                            fontSize = 11.sp,
                                            color = SoftGray.copy(0.5f)
                                        )
                                    }
                                }

                                // Invite button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSent) Brush.linearGradient(listOf(GreenAccent.copy(0.12f), GreenAccent.copy(0.12f)))
                                            else Brush.linearGradient(listOf(OrbOrange, OrbYellow))
                                        )
                                        .clickable(
                                            enabled = !isSent,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            performHaptic(haptic)
                                            onInvite(friend.userId)
                                            sentIds = sentIds + friend.userId
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        if (isSent) stringResource(R.string.invited_check) else stringResource(R.string.invite_action),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSent) GreenAccent else Color(0xFF1A1008)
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
