package com.example.sharemate.screens.home

// ui/screens/home/MembersScreen.kt  �  Premium "Obsidian & Gold" Redesign

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.google.firebase.auth.FirebaseAuth

// -- Palette (identical to SettlementScreen / HomeScreen / FriendsScreen) -----
private val MBgDeep    = Color(0xFF0C0B0A)
private val MSurface1  = Color(0xFF161514)
private val MSurface2  = Color(0xFF1C1B19)
private val MSurface3  = Color(0xFF222120)
private val MGold      = Color(0xFFD4873A)
private val MGoldLight = Color(0xFFE8A84C)
private val MGoldDim   = Color(0xFF8B5A1F)
private val MTextHigh  = Color(0xFFF2EDE8)
private val MTextMid   = Color(0xFF9E9690)
private val MTextLow   = Color(0xFF5C5753)
private val MDivider   = Color(0xFF252320)
private val MRed       = Color(0xFFFF6B6B)
private val MRedBg     = Color(0xFF200F0F)

private val MAvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)
private fun mAvatarColor(name: String) = MAvatarPal[abs(name.hashCode()) % MAvatarPal.size]

// -----------------------------------------------------------------------------
//  MembersScreen
// -----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
    spaceId: Long,
    spaceName: String,
    viewModel: ExpenseViewModel,
    friendViewModel: FriendViewModel? = null,
    spaceInvitationViewModel: SpaceInvitationViewModel? = null,
) {
    val membersState by viewModel.getMembersForSpace(spaceId).collectAsStateWithLifecycle()
    val members = membersState ?: emptyList()

    // Load space data once and derive admin info synchronously from it
    // This avoids 3 separate Firestore round-trips and eliminates the flash
    // where all members appear as "Members" before admin data arrives.
    var spaceData by remember { mutableStateOf<com.example.sharemate.data.entity.SpaceEntity?>(null) }
    LaunchedEffect(spaceId) {
        spaceData = viewModel.getSpaceById(spaceId)
    }

    val ownerUserId = remember(spaceData) {
        val s = spaceData ?: return@remember ""
        s.ownerUserId.ifEmpty { s.userId }
    }
    val adminUserIds = remember(spaceData) {
        val s = spaceData ?: return@remember emptyList<String>()
        if (s.adminUserIds.isEmpty()) {
            val owner = s.ownerUserId.ifEmpty { s.userId }
            if (owner.isNotEmpty()) listOf(owner) else emptyList()
        } else s.adminUserIds
    }
    val currentUserId = remember { FirebaseAuth.getInstance().uid }
    val currentUserIsAdmin = remember(adminUserIds, ownerUserId, currentUserId) {
        if (currentUserId == null) false
        else currentUserId in adminUserIds || currentUserId == ownerUserId
    }

    // Don't render the list until space data has loaded (prevents flash)
    val isSpaceDataReady = spaceData != null

    // Sort and Group Members
    val admins = if (isSpaceDataReady) members.filter { it.userId == ownerUserId || it.userId in adminUserIds } else emptyList()
    val regularMembers = if (isSpaceDataReady) members.filter { it.userId != ownerUserId && it.userId !in adminUserIds } else emptyList()

    var showAddMemberSheet by remember { mutableStateOf(false) }
    var selectedMemberForAction by remember { mutableStateOf<MemberEntity?>(null) }
    var showRemoveConfirmDialog by remember { mutableStateOf<MemberEntity?>(null) }

    val coroutineScope     = rememberCoroutineScope()
    val toastController    = com.example.sharemate.ui.components.LocalToastController.current
    fun showSnackbar(msg: String) =
        toastController.show(msg, com.example.sharemate.ui.components.ToastType.SUCCESS)
    fun showError(msg: String) =
        toastController.show(msg, com.example.sharemate.ui.components.ToastType.ERROR)

    // Handle delayed loading to prevent UI flash
    var showLoading by remember { mutableStateOf(false) }
    LaunchedEffect(membersState, spaceData) {
        if (membersState == null || spaceData == null) {
            kotlinx.coroutines.delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }

    // No-Internet dialog state
    val context = androidx.compose.ui.platform.LocalContext.current
    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Shared animations for the hero card
    val shimmer  = rememberInfiniteTransition(label = "msh")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -500f, targetValue = 700f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "msx"
    )
    val orbAlpha by shimmer.animateFloat(
        initialValue  = 0.07f, targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "moa"
    )

Scaffold(
        containerColor = MBgDeep
    ) { paddingValues ->
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding      = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(16.dp))
                MembersHeroCard(
                    spaceName   = spaceName,
                    memberCount = members.size,
                    adminCount  = adminUserIds.size.coerceAtLeast(1), // Owner is at least 1 admin
                    shimmerX    = shimmerX,
                    orbAlpha    = orbAlpha
                )
                Spacer(Modifier.height(6.dp))
            }

            if (membersState == null || spaceData == null) {
                if (showLoading) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        MSectionLabel(
                            "LOADING MEMBERS",
                            Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    items(3) {
                        MemberSkeletonRow()
                    }
                }
            } else {

            if (admins.isNotEmpty()) {
                item {
                    MSectionLabel(
                        "ADMINS  �  ${admins.size}",
                        Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                items(admins, key = { it.id }) { member ->
                    MemberRow(
                        member = member,
                        isOwner = member.userId == ownerUserId,
                        isAdmin = true,
                        isCurrentUser = member.userId == currentUserId,
                        currentUserIsAdmin = currentUserIsAdmin,
                        onClick = {
                            if (currentUserIsAdmin && member.userId != currentUserId) {
                                selectedMemberForAction = member
                            }
                        }
                    )
                }
            }

            if (regularMembers.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    MSectionLabel(
                        "MEMBERS  �  ${regularMembers.size}",
                        Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                items(regularMembers, key = { it.id }) { member ->
                    MemberRow(
                        member = member,
                        isOwner = false,
                        isAdmin = false,
                        isCurrentUser = member.userId == currentUserId,
                        currentUserIsAdmin = currentUserIsAdmin,
                        onClick = {
                            if (currentUserIsAdmin && member.userId != currentUserId) {
                                selectedMemberForAction = member
                            }
                        }
                    )
                }
            }
            }
        }
    }

    if (showAddMemberSheet && friendViewModel != null && spaceInvitationViewModel != null) {
        AddMemberSheet(
            spaceId                  = spaceId,
            spaceName                = spaceName,
            friendViewModel          = friendViewModel,
            spaceInvitationViewModel = spaceInvitationViewModel,
            existingMembers          = members,
            onDismiss                = { showAddMemberSheet = false },
            onAddManualMember        = { memberName: String ->
                showAddMemberSheet = false
                coroutineScope.launch {
                    viewModel.addMember(memberName, spaceId)
                    val space = viewModel.getSpaceById(spaceId)
                    if (space != null) {
                        viewModel.editSpace(
                            spaceId        = space.id,
                            name           = space.name,
                            numberOfPeople = space.numberOfPeople + 1
                        )
                    }
                    showSnackbar("\"$memberName\" added successfully")
                }
            }
        )
    }

    // Contextual Action Sheet for Member Management
    selectedMemberForAction?.let { member ->
        MemberActionSheet(
            member = member,
            isOwner = member.userId == ownerUserId,
            isAdmin = member.userId in adminUserIds,
            onDismiss = { selectedMemberForAction = null },
            onPromote = {
                if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                    pendingRetryAction = {
                        member.userId?.let { uid -> viewModel.promoteToAdmin(spaceId, uid) }
                        selectedMemberForAction = null
                        showSnackbar("${member.name} promoted to Admin")
                    }
                    selectedMemberForAction = null
                    showNoInternet = true
                } else {
                    member.userId?.let { uid -> viewModel.promoteToAdmin(spaceId, uid) }
                    selectedMemberForAction = null
                    showSnackbar("${member.name} promoted to Admin")
                }
            },
            onDemote = {
                if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                    pendingRetryAction = {
                        member.userId?.let { uid -> viewModel.demoteFromAdmin(spaceId, uid) }
                        selectedMemberForAction = null
                        showSnackbar("${member.name} demoted to Member")
                    }
                    selectedMemberForAction = null
                    showNoInternet = true
                } else {
                    member.userId?.let { uid -> viewModel.demoteFromAdmin(spaceId, uid) }
                    selectedMemberForAction = null
                    showSnackbar("${member.name} demoted to Member")
                }
            },
            onRemove = {
                // Prevent removing the last member
                if (members.size <= 1) {
                    showError("Cannot remove the last member from the space")
                    selectedMemberForAction = null
                } else {
                    showRemoveConfirmDialog = member
                    selectedMemberForAction = null
                }
            }
        )
    }

    // Remove Confirmation Dialog
    showRemoveConfirmDialog?.let { member ->
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = null },
            containerColor = MSurface2,
            titleContentColor = MTextHigh,
            textContentColor = MTextMid,
            title = {
                Text(text = "Remove Member", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Are you sure you want to remove ${member.name} from the space? They will lose all access to expenses and settlements.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                            pendingRetryAction = {
                                viewModel.removeMemberFromSpace(spaceId, member)
                                showRemoveConfirmDialog = null
                                showSnackbar("${member.name} removed from space")
                            }
                            showRemoveConfirmDialog = null
                            showNoInternet = true
                        } else {
                            viewModel.removeMemberFromSpace(spaceId, member)
                            showRemoveConfirmDialog = null
                            showSnackbar("${member.name} removed from space")
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MRed)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemoveConfirmDialog = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MTextHigh)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // ── No Internet Dialog ────────────────────────────────────────────────
    if (showNoInternet) {
        com.example.sharemate.ui.components.NoInternetDialog(
            onDismiss = { showNoInternet = false },
            onRetry = {
                showNoInternet = false
                pendingRetryAction?.invoke()
                pendingRetryAction = null
            }
        )
    }

}

// -----------------------------------------------------------------------------
//  Hero Summary Card
// -----------------------------------------------------------------------------
@Composable
private fun MembersHeroCard(
    spaceName: String,
    memberCount: Int,
    adminCount: Int,
    shimmerX: Float,
    orbAlpha: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = MGold.copy(0.12f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(MSurface2, MSurface1, MSurface2),
                    start = Offset(0f, 0f), end = Offset(0f, 160f)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(MGold.copy(0.38f), MGold.copy(0.08f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 160f)
                ),
                RoundedCornerShape(24.dp)
            )
    ) {
        // Ambient orb
        Box(
            modifier = Modifier
                .size(160.dp).align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-30).dp)
                .background(
                    Brush.radialGradient(listOf(MGold.copy(orbAlpha * 0.5f), Color.Transparent)),
                    CircleShape
                )
        )
        // Shimmer sweep
        Box(modifier = Modifier.matchParentSize().background(
            Brush.linearGradient(
                listOf(Color.Transparent, MTextHigh.copy(0.03f), Color.Transparent),
                start = Offset(shimmerX, 0f), end = Offset(shimmerX + 280f, 160f)
            )
        ))

        Column(
            modifier            = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon badge
            Box(
                modifier = Modifier
                    .size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(MGold.copy(0.12f))
                    .border(1.dp, MGold.copy(0.3f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Group, null, tint = MGoldLight, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.height(14.dp))

            Text(
                spaceName,
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                color = MTextHigh, letterSpacing = (-0.3).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "SPACE MEMBERS",
                fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
                color = MTextLow, letterSpacing = 2.sp
            )

            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier.fillMaxWidth(0.7f).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, MDivider, Color.Transparent)))
            )
            Spacer(Modifier.height(16.dp))

            // Stats row
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                MStatColumn(memberCount.toString(), "MEMBERS",  MTextHigh)
                Box(modifier = Modifier.width(1.dp).height(32.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, MDivider, Color.Transparent))))
                MStatColumn(adminCount.toString(),               "ADMINS",   MGoldLight)
                Box(modifier = Modifier.width(1.dp).height(32.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, MDivider, Color.Transparent))))
                MStatColumn((memberCount - adminCount).coerceAtLeast(0).toString(),"MEMBERS", MTextMid)
            }
        }
    }
}

@Composable
private fun MStatColumn(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MTextLow, letterSpacing = 1.2.sp)
    }
}

// -----------------------------------------------------------------------------
//  Member Row (Read-only view with click support)
// -----------------------------------------------------------------------------
@Composable
private fun MemberRow(
    member: MemberEntity,
    isOwner: Boolean,
    isAdmin: Boolean,
    isCurrentUser: Boolean,
    currentUserIsAdmin: Boolean,
    onClick: () -> Unit
) {
    val memberColor = mAvatarColor(member.name)
    val displayAvatarUrl = if (member.avatarUrl.isNotEmpty()) member.avatarUrl
    else if (isCurrentUser) FirebaseAuth.getInstance().currentUser?.photoUrl?.toString() ?: ""
    else ""

    val isClickable = currentUserIsAdmin && !isCurrentUser

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.35f))
            .clip(RoundedCornerShape(18.dp))
            .background(MSurface2)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        if (isAdmin || isOwner) MGold.copy(0.22f) else memberColor.copy(0.10f),
                        MDivider, Color.Transparent
                    ),
                    start = Offset(0f, 0f), end = Offset(0f, 80f)
                ),
                RoundedCornerShape(18.dp)
            )
            .run {
                if (isClickable) clickable(onClick = onClick) else this
            }
    ) {
        // Left accent bar
        Box(
            modifier = Modifier
                .width(4.dp).fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isAdmin || isOwner) MGold.copy(0.9f) else memberColor.copy(0.8f),
                            Color.Transparent
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with glow ring
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp)) {
                Box(
                    modifier = Modifier.size(50.dp).background(
                        Brush.radialGradient(listOf(memberColor.copy(0.18f), Color.Transparent)), CircleShape
                    )
                )
                Box(
                    modifier = Modifier
                        .size(44.dp).clip(CircleShape)
                        .background(memberColor.copy(0.15f))
                        .border(
                            1.5.dp,
                            if (isAdmin || isOwner) Brush.linearGradient(listOf(MGold, MGoldLight))
                            else Brush.linearGradient(listOf(memberColor.copy(0.5f), memberColor.copy(0.2f))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (displayAvatarUrl.isNotEmpty()) {
                        AsyncImage(
                            model              = displayAvatarUrl,
                            contentDescription = null,
                            contentScale       = ContentScale.Crop,
                            modifier           = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            member.name.firstOrNull()?.uppercase() ?: "?",
                            fontSize   = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = memberColor
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    member.name.removeSuffix(" (You)"),
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = MTextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Role Badge
                    if (isOwner) {
                        RoleBadge(icon = Icons.Outlined.WorkspacePremium, text = "Owner", color = MGoldLight, bgColor = MGold.copy(0.12f))
                    } else if (isAdmin) {
                        RoleBadge(icon = Icons.Outlined.AdminPanelSettings, text = "Admin", color = MGoldLight, bgColor = MGold.copy(0.12f))
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp)).background(MSurface3)
                                .border(1.dp, MDivider, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text("Member", fontSize = 10.sp, color = MTextMid, fontWeight = FontWeight.Medium)
                        }
                    }

                    if (isCurrentUser) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MGold.copy(0.08f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("You", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MGoldLight.copy(0.8f))
                        }
                    }
                }
            }

            if (isClickable) {
                Icon(
                    Icons.Outlined.MoreVert, null,
                    tint = MTextMid,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color, bgColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, color.copy(0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(10.dp))
            Text(text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

// -----------------------------------------------------------------------------
//  Member Action Bottom Sheet
// -----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberActionSheet(
    member: MemberEntity,
    isOwner: Boolean,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onPromote: () -> Unit,
    onDemote: () -> Unit,
    onRemove: () -> Unit
) {
    val memberColor = mAvatarColor(member.name)
    val displayAvatarUrl = if (member.avatarUrl.isNotEmpty()) member.avatarUrl else ""

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MSurface1,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MDivider)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Summary
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(70.dp)) {
                Box(
                    modifier = Modifier.size(70.dp).background(
                        Brush.radialGradient(listOf(memberColor.copy(0.18f), Color.Transparent)), CircleShape
                    )
                )
                Box(
                    modifier = Modifier
                        .size(60.dp).clip(CircleShape)
                        .background(memberColor.copy(0.15f))
                        .border(
                            1.5.dp,
                            if (isAdmin || isOwner) Brush.linearGradient(listOf(MGold, MGoldLight))
                            else Brush.linearGradient(listOf(memberColor.copy(0.5f), memberColor.copy(0.2f))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (displayAvatarUrl.isNotEmpty()) {
                        AsyncImage(
                            model              = displayAvatarUrl,
                            contentDescription = null,
                            contentScale       = ContentScale.Crop,
                            modifier           = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            member.name.firstOrNull()?.uppercase() ?: "?",
                            fontSize   = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = memberColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = member.name.removeSuffix(" (You)"),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MTextHigh
            )

            Spacer(Modifier.height(4.dp))
            if (isOwner) {
                RoleBadge(icon = Icons.Outlined.WorkspacePremium, text = "Owner", color = MGoldLight, bgColor = MGold.copy(0.12f))
            } else if (isAdmin) {
                RoleBadge(icon = Icons.Outlined.AdminPanelSettings, text = "Admin", color = MGoldLight, bgColor = MGold.copy(0.12f))
            } else {
                Text("Member", fontSize = 12.sp, color = MTextMid)
            }

            Spacer(Modifier.height(24.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MDivider))
            Spacer(Modifier.height(12.dp))

            // Actions
            if (!isOwner) {
                // Cannot promote or demote the owner
                if (isAdmin) {
                    ActionRow(
                        icon = Icons.Outlined.PersonRemove,
                        text = "Demote to Member",
                        subtext = "Remove admin privileges",
                        iconColor = MTextMid,
                        onClick = onDemote
                    )
                } else {
                    ActionRow(
                        icon = Icons.Outlined.AdminPanelSettings,
                        text = "Make Admin",
                        subtext = "Grant admin privileges",
                        iconColor = MGoldLight,
                        onClick = onPromote
                    )
                }

                ActionRow(
                    icon = Icons.Outlined.RemoveCircleOutline,
                    text = "Remove from Space",
                    subtext = "This member will lose access",
                    iconColor = MRed,
                    textColor = MRed,
                    onClick = onRemove
                )
            } else {
                Text(
                    "The Space Owner cannot be managed.",
                    color = MTextMid,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    subtext: String,
    iconColor: Color,
    textColor: Color = MTextHigh,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp).clip(CircleShape)
                .background(iconColor.copy(0.15f))
                .border(1.dp, iconColor.copy(0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Text(subtext, fontSize = 12.sp, color = MTextLow)
        }
    }
}

// -----------------------------------------------------------------------------
//  Section label
// -----------------------------------------------------------------------------
@Composable
private fun MSectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(MGold, MGoldLight)))
        )
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = MTextLow, letterSpacing = 2.sp)
    }
}


// -----------------------------------------------------------------------------
//  Member Skeleton Row (Loading state)
// -----------------------------------------------------------------------------
@Composable
private fun MemberSkeletonRow() {
    val shimmer = rememberInfiniteTransition(label = "skel")
    val shimmerX by shimmer.animateFloat(
        initialValue = -200f, targetValue = 800f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "skelX"
    )
    val shimmerBrush = Brush.linearGradient(
        listOf(MSurface3, MDivider, MSurface3),
        start = Offset(shimmerX, 0f), end = Offset(shimmerX + 200f, 0f)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.35f))
            .clip(RoundedCornerShape(18.dp))
            .background(MSurface2)
            .border(1.dp, MDivider, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar skeleton
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Name skeleton
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerBrush)
                )
                // Role badge skeleton
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerBrush)
                )
            }
        }
    }
}

