package com.example.sharemate.screens.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.sharemate.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import kotlinx.coroutines.launch

// ─── Design Tokens ──────────────────────────────────────────────────────────
private val HSurface2  = Color(0xFF1E1C1A)
private val HDivider   = Color(0xFF2C2A28)
private val HTextHigh  = Color(0xFFF5EFE6)
private val HTextMid   = Color(0xFFA69E96)
private val HGold      = Color(0xFFCF8733)
private val HGoldLight = Color(0xFFE8A84C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberSheet(
    spaceId: Long,
    spaceName: String,
    friendViewModel: FriendViewModel,
    spaceInvitationViewModel: SpaceInvitationViewModel,
    existingMembers: List<MemberEntity>,
    onDismiss: () -> Unit,
    onAddManualMember: (String) -> Unit
) {
    val friends by friendViewModel.friends.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }
    
    // For manual add
    var isSaving by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Filter friends
    val filteredFriends = remember(friends, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) friends else friends.filter { 
            it.displayName.lowercase().contains(q) || it.accountName.lowercase().contains(q) 
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HSurface2,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HDivider)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Text(
                text = stringResource(R.string.add_members_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = HTextHigh,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            // Section 1: Invite Friends
            if (friends.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.invite_friends_section),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = HTextMid,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_friends_hint), color = HTextMid) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = HTextMid) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, null, tint = HTextMid)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HGold,
                        unfocusedBorderColor = HDivider,
                        focusedTextColor = HTextHigh,
                        unfocusedTextColor = HTextHigh,
                        cursorColor = HGold
                    ),
                    singleLine = true
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp) // Constrain height so we can see manual entry
                ) {
                    items(filteredFriends, key = { it.userId }) { friend ->
                        val isAlreadyInSpace = existingMembers.any { it.userId == friend.userId }
                        var isInvited by remember { mutableStateOf(false) }

                        // Check initial invitation status
                        LaunchedEffect(friend.userId) {
                            val hasPending = spaceInvitationViewModel.hasPendingInvitation(friend.userId, spaceId)
                            if (hasPending) isInvited = true
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar
                            if (friend.avatarUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = friend.avatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(HDivider),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        friend.displayName.take(1).uppercase(),
                                        color = HTextHigh,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Names
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName,
                                    color = HTextHigh,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "@${friend.accountName}",
                                    color = HTextMid,
                                    fontSize = 13.sp
                                )
                            }

                            // Action Button
                            if (isAlreadyInSpace) {
                                Text(
                                    text = stringResource(R.string.in_space_label),
                                    color = HTextMid,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .background(HDivider.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            } else if (isInvited) {
                                Text(
                                    text = stringResource(R.string.invited_label),
                                    color = HGoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .background(HGold.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                        .border(1.dp, HGold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(HDivider)
                                        .clickable {
                                            isInvited = true
                                            spaceInvitationViewModel.inviteFriendToSpace(
                                                friendUserId = friend.userId,
                                                spaceId = spaceId,
                                                spaceName = spaceName,
                                                onSuccess = {
                                                    Toast.makeText(context, context.getString(R.string.invitation_sent_msg), Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    isInvited = false
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(stringResource(R.string.invite_btn), color = HTextHigh, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HDivider, thickness = 1.dp)
            }

            // Section 2: Manual Add
            Text(
                text = stringResource(R.string.add_manually_section),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = HTextMid,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = manualName,
                    onValueChange = { manualName = it; showError = false },
                    placeholder = { Text(stringResource(R.string.enter_name_hint), color = HTextMid) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (showError) Color.Red else HGold,
                        unfocusedBorderColor = if (showError) Color.Red else HDivider,
                        focusedTextColor = HTextHigh,
                        unfocusedTextColor = HTextHigh,
                        cursorColor = HGold
                    ),
                    isError = showError
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HGold)
                        .clickable {
                            if (isSaving) return@clickable
                            val finalName = manualName.trim()
                            if (finalName.isNotBlank()) {
                                isSaving = true
                                onAddManualMember(finalName)
                                manualName = ""
                                isSaving = false
                                Toast.makeText(context, context.getString(R.string.added_member_msg, finalName), Toast.LENGTH_SHORT).show()
                            } else {
                                showError = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_desc), tint = Color.Black)
                }
            }
        }
    }
}
