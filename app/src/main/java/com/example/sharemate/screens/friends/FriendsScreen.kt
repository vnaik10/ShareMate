package com.example.sharemate.screens.friends

import androidx.compose.ui.res.stringResource
import com.example.sharemate.R

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sharemate.data.entity.FriendEntity
import com.example.sharemate.data.entity.FriendRequestEntity
import com.example.sharemate.data.helper.performHaptic
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.UserSearchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.dotlottie.dlplayer.Mode
import com.lottiefiles.dotlottie.core.compose.ui.DotLottieAnimation
import com.lottiefiles.dotlottie.core.util.DotLottieSource

// ── Palette  (mirrors SettlementScreen / HomeScreen exactly) ─────────────────
private val FBgDeep    = Color(0xFF0C0B0A)
private val FSurface2  = Color(0xFF1C1B19)
private val FSurface3  = Color(0xFF222120)
private val FGold      = Color(0xFFD4873A)
private val FGoldLight = Color(0xFFE8A84C)
private val FGoldDim   = Color(0xFF8B5A1F)
private val FTextHigh  = Color(0xFFF2EDE8)
private val FTextMid   = Color(0xFF9E9690)
private val FTextLow   = Color(0xFF5C5753)
private val FDivider   = Color(0xFF252320)
private val FGreen     = Color(0xFF34C759)
private val FGreenBg   = Color(0xFF0E2115)
private val FRed       = Color(0xFFFF6B6B)
private val FRedBg     = Color(0xFF200F0F)
private val FBlue      = Color(0xFF60A5FA)

private val FAvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)
private fun fAvatarColor(name: String) = FAvatarPal[abs(name.hashCode()) % FAvatarPal.size]

private data class ButtonSpec(
    val text: String,
    val color: Color,
    val bg: Color,
    val enabled: Boolean,
    val onClick: () -> Unit
)

// ─────────────────────────────────────────────────────────────────────────────
//  FriendsScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FriendsScreen(
    friendViewModel: FriendViewModel,
    onBackClick: () -> Unit
) {
    val haptic           = LocalHapticFeedback.current
    var selectedTab      by remember { mutableIntStateOf(0) }

    val friends          by friendViewModel.friends.collectAsState()
    val incomingRequests by friendViewModel.incomingRequests.collectAsState()
    val outgoingRequests by friendViewModel.outgoingRequests.collectAsState()
    val searchResults    by friendViewModel.searchResults.collectAsState()
    val isSearching      by friendViewModel.isSearching.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(FBgDeep)) {
        Column(modifier = Modifier.fillMaxSize()) {

            FriendsHeroHeader(
                friendCount  = friends.size,
                requestCount = incomingRequests.size,
                onBackClick  = onBackClick
            )

            PremiumTabRow(
                tabs = listOf(
                    Triple(stringResource(R.string.friends_tab),  Icons.Default.Group,        friends.size),
                    Triple(stringResource(R.string.requests_tab), Icons.Default.Notifications, incomingRequests.size),
                    Triple(stringResource(R.string.find_tab),     Icons.Default.PersonSearch,  0)
                ),
                selectedTab = selectedTab,
                onTabSelect = { selectedTab = it; performHaptic(haptic) }
            )

            Box(
                modifier = Modifier.fillMaxWidth().height(1.dp).background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, FGold.copy(0.3f), FGold.copy(0.15f), Color.Transparent)
                    )
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ✅ Static tab content - no bouncing
            when (selectedTab) {
                0 -> FriendsListTab(friends = friends, onRemoveFriend = { friendViewModel.removeFriend(it) })
                1 -> RequestsTab(
                    incoming  = incomingRequests,
                    outgoing  = outgoingRequests,
                    onAccept  = { id, fromId, name -> friendViewModel.acceptRequest(id, fromId, name) },
                    onReject  = { friendViewModel.rejectRequest(it) },
                    onCancel  = { friendViewModel.cancelRequest(it) }
                )
                2 -> FindFriendsTab(
                    searchResults    = searchResults,
                    isSearching      = isSearching,
                    friends          = friends,
                    incomingRequests = incomingRequests,
                    outgoingRequests = outgoingRequests,
                    onSearch         = { friendViewModel.searchUser(it) },
                    onClear          = { friendViewModel.clearSearch() },
                    onSendRequest    = { result ->
                        friendViewModel.sendFriendRequest(
                            toUserId      = result.userId,
                            toDisplayName = result.displayName,
                            toAccountName = result.accountName,
                            toAvatarUrl   = result.avatarUrl
                        )
                    },
                    onAcceptRequest = { result, reqId ->
                        friendViewModel.acceptRequest(reqId, result.userId, result.displayName)
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Hero Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FriendsHeroHeader(
    friendCount: Int,
    requestCount: Int,
    onBackClick: () -> Unit
) {
    val orbAnim  = rememberInfiniteTransition(label = "forb")
    val orbAlpha by orbAnim.animateFloat(
        initialValue  = 0.08f, targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "foa"
    )
    val orbScale by orbAnim.animateFloat(
        initialValue  = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "fos"
    )

    Box(
        modifier = Modifier.fillMaxWidth().background(
            Brush.verticalGradient(listOf(Color(0xFF181410), FBgDeep), endY = 600f)
        )
    ) {
        // Ambient orbs
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .size((220 * orbScale).dp).align(Alignment.TopEnd)
                    .offset(x = 60.dp, y = (-20).dp)
                    .background(Brush.radialGradient(listOf(FBlue.copy(orbAlpha * 0.6f), Color.Transparent)), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(140.dp).align(Alignment.TopStart)
                    .offset(x = (-40).dp, y = 10.dp)
                    .background(Brush.radialGradient(listOf(FGold.copy(orbAlpha * 0.4f), Color.Transparent)), CircleShape)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 20.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp).clip(CircleShape).background(FSurface3)
                        .border(1.dp, FDivider, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null,
                            onClick           = onBackClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = FTextHigh, modifier = Modifier.size(17.dp))
                }

                if (friendCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(FGold.copy(0.1f))
                            .border(1.dp, FGold.copy(0.25f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Group, null, tint = FGoldLight, modifier = Modifier.size(13.dp))
                            Text(
                                stringResource(R.string.friend_count_label, friendCount, if (friendCount != 1) "s" else ""),
                                color = FGoldLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    stringResource(R.string.friends_title),
                    fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                    color = FTextHigh, letterSpacing = (-0.8).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier.size(6.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(FGoldLight, FGold)))
                    )
                    Text(
                        text = if (requestCount > 0)
                            stringResource(R.string.pending_requests_msg, requestCount, if (requestCount > 1) "s" else "")
                        else stringResource(R.string.find_manage_connections),
                        fontSize   = 13.sp,
                        color      = if (requestCount > 0) FRed.copy(0.85f) else FTextLow,
                        fontWeight = if (requestCount > 0) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().height(28.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, FBgDeep)))
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Tab Row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PremiumTabRow(
    tabs: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, Int>>,
    selectedTab: Int,
    onTabSelect: (Int) -> Unit
) {
    Row(
        modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { index, (label, icon, badge) ->
            val isSelected = selectedTab == index

            Box(
                modifier = Modifier
                    .weight(1f).height(42.dp)

                    .shadow(
                        if (isSelected) 10.dp else 0.dp, RoundedCornerShape(14.dp),
                        ambientColor = FGold.copy(0.25f), spotColor = FGold.copy(0.25f)
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) Brush.linearGradient(listOf(FGoldDim, FGold, FGoldLight))
                        else Brush.linearGradient(listOf(FSurface2, FSurface2))
                    )
                    .border(1.dp, if (isSelected) Color.Transparent else FDivider, RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null
                    ) { onTabSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(icon, null, modifier = Modifier.size(14.dp),
                        tint = if (isSelected) Color(0xFF1A0E04) else FTextMid)
                    Text(
                        label, fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color      = if (isSelected) Color(0xFF1A0E04) else FTextMid
                    )
                    if (badge > 0) {
                        Box(
                            modifier = Modifier.size(18.dp).clip(CircleShape)
                                .background(if (isSelected) Color(0xFF1A0E04).copy(0.2f) else FRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$badge", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color(0xFF1A0E04) else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Tab 1 — Friends List
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FriendsListTab(
    friends: List<FriendEntity>,
    onRemoveFriend: (String) -> Unit
) {
    if (friends.isEmpty()) {
        FEmptyState(Icons.Default.GroupAdd, stringResource(R.string.no_friends_yet), stringResource(R.string.use_find_tab_hint))
    } else {
        LazyColumn(
            contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FSectionLabel(
                    stringResource(R.string.friend_section_label, friends.size, if (friends.size != 1) "S" else ""),
                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            items(friends, key = { it.userId }) { friend ->
                FriendCard(
                    avatarUrl   = friend.avatarUrl,
                    displayName = friend.displayName,
                    accountName = friend.accountName,
                    trailing    = {
                        Box(
                            modifier = Modifier
                                .size(36.dp).clip(CircleShape)
                                .background(FRedBg).border(1.dp, FRed.copy(0.3f), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication        = null
                                ) { onRemoveFriend(friend.userId) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PersonRemove, null, tint = FRed.copy(0.85f), modifier = Modifier.size(16.dp))
                        }
                    }
                )
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Tab 2 — Requests
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun RequestsTab(
    incoming: List<FriendRequestEntity>,
    outgoing: List<FriendRequestEntity>,
    onAccept: (String, String, String) -> Unit,
    onReject: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    if (incoming.isEmpty() && outgoing.isEmpty()) {
        FEmptyState(Icons.Default.MailOutline, stringResource(R.string.no_pending_requests), stringResource(R.string.friend_requests_here))
        return
    }
    LazyColumn(
        contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (incoming.isNotEmpty()) {
            item { FSectionLabel(stringResource(R.string.incoming_label, incoming.size), Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) }
            items(incoming, key = { it.id }) { req ->
                FriendCard(
                    avatarUrl   = req.fromAvatarUrl,
                    displayName = req.fromDisplayName,
                    accountName = req.fromAccountName,
                    trailing    = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionCircleButton(
                                icon    = Icons.Default.Check,
                                color   = FGreen,
                                bg      = FGreenBg,
                                onClick = { onAccept(req.id, req.fromUserId, req.fromDisplayName) }
                            )
                            ActionCircleButton(
                                icon    = Icons.Default.Close,
                                color   = FRed,
                                bg      = FRedBg,
                                onClick = { onReject(req.id) }
                            )
                        }
                    }
                )
            }
        }
        if (outgoing.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                FSectionLabel(stringResource(R.string.sent_label, outgoing.size), Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            }
            items(outgoing, key = { it.id }) { req ->
                FriendCard(
                    avatarUrl   = req.toAvatarUrl,
                    displayName = req.toDisplayName,
                    accountName = req.toAccountName,
                    trailing    = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50)).background(FGold.copy(0.1f))
                                    .border(1.dp, FGold.copy(0.25f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(stringResource(R.string.pending_label), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = FGoldLight)
                            }
                            ActionCircleButton(
                                icon    = Icons.Default.Close,
                                color   = FRed,
                                bg      = FRedBg,
                                size    = 30,
                                iconSize = 13,
                                onClick = { onCancel(req.id) }
                            )
                        }
                    }
                )
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Tab 3 — Find Friends
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FindFriendsTab(
    searchResults: List<UserSearchResult>,
    isSearching: Boolean,
    friends: List<FriendEntity>,
    incomingRequests: List<FriendRequestEntity>,
    outgoingRequests: List<FriendRequestEntity>,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,
    onSendRequest: (UserSearchResult) -> Unit,
    onAcceptRequest: (UserSearchResult, String) -> Unit
) {
    var query          by remember { mutableStateOf("") }
    var sentUserIds    by remember { mutableStateOf(setOf<String>()) }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // ── Search bar ────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = FGold.copy(0.1f))
                .clip(RoundedCornerShape(16.dp))
                .background(FSurface2)
                .border(
                    1.dp,
                    if (query.isNotEmpty())
                        Brush.horizontalGradient(listOf(FGold.copy(0.4f), FGoldLight.copy(0.2f), FGold.copy(0.1f)))
                    else
                        Brush.horizontalGradient(listOf(FDivider, FDivider)),
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Default.Search, null,
                    tint     = if (query.isNotEmpty()) FGold else FTextLow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value         = query,
                    onValueChange = {
                        query = it
                        coroutineScope.launch {
                            delay(300)
                            if (query == it && it.isNotBlank()) onSearch(it)
                            else if (it.isBlank()) onClear()
                        }
                    },
                    textStyle    = TextStyle(color = FTextHigh, fontSize = 15.sp),
                    cursorBrush  = SolidColor(FGold),
                    singleLine   = true,
                    modifier     = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            if (query.isEmpty())
                                Text(stringResource(R.string.search_handle_hint), color = FTextLow, fontSize = 14.sp)
                            inner()
                        }
                    }
                )
                AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp).clip(CircleShape).background(FSurface3)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null
                            ) { query = ""; onClear() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, null, tint = FTextMid, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            isSearching -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DotLottieAnimation(
                            source = DotLottieSource.Asset("search_anim.json"),
                            autoplay = true,
                            loop = true,
                            playMode = Mode.FORWARD,
                            modifier = Modifier.size(260.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.searching_msg), color = FTextLow, fontSize = 13.sp)
                    }
                }
            }

            searchResults.isEmpty() && query.isNotBlank() ->
                FEmptyState(Icons.Default.SearchOff, stringResource(R.string.no_users_found), stringResource(R.string.try_different_handle))

            searchResults.isEmpty() -> {
                // Tip / onboarding card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FSurface2)
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(FGold.copy(0.2f), FDivider),
                                start = Offset(0f, 0f), end = Offset(0f, 140f)
                            ),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp).clip(RoundedCornerShape(10.dp))
                                    .background(FGold.copy(0.12f))
                                    .border(1.dp, FGold.copy(0.3f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lightbulb, null, tint = FGoldLight, modifier = Modifier.size(16.dp))
                            }
                            Text(stringResource(R.string.how_to_find_friends), fontWeight = FontWeight.SemiBold, color = FGoldLight, fontSize = 13.sp)
                        }
                        HintRow(Icons.Default.AlternateEmail, stringResource(R.string.hint_search_handle))
                        HintRow(Icons.Default.Tag,            stringResource(R.string.hint_search_uid))
                        HintRow(Icons.Default.Share,          stringResource(R.string.hint_share_handle))
                    }
                }
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FSectionLabel(
                            stringResource(R.string.result_count_label, searchResults.size, if (searchResults.size != 1) "S" else ""),
                            Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    items(searchResults, key = { it.userId }) { result ->
                        val isFriend       = friends.any { it.userId == result.userId }
                        val incomingReq    = incomingRequests.find { it.fromUserId == result.userId }
                        val isOutgoing     = outgoingRequests.any { it.toUserId == result.userId }
                        val wasSentLocally = result.userId in sentUserIds

                        val spec = when {
                            isFriend                         -> ButtonSpec(stringResource(R.string.friends_check),  FGreen,     FGreenBg,          false) {}
                            incomingReq != null              -> ButtonSpec(stringResource(R.string.accept_btn),      FGreen,     FGreenBg,          true)  { onAcceptRequest(result, incomingReq.id) }
                            isOutgoing || wasSentLocally     -> ButtonSpec(stringResource(R.string.sent_btn),        FGoldLight, FGold.copy(0.08f), false) {}
                            else                             -> ButtonSpec(stringResource(R.string.add_btn),         FGoldLight, FGold.copy(0.12f), true)  {
                                onSendRequest(result); sentUserIds = sentUserIds + result.userId
                            }
                        }

                        FriendCard(
                            avatarUrl   = result.avatarUrl,
                            displayName = result.displayName,
                            accountName = result.accountName,
                            trailing    = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(spec.bg)
                                        .border(1.dp, spec.color.copy(0.3f), RoundedCornerShape(12.dp))
                                        .clickable(
                                            enabled           = spec.enabled,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication        = null,
                                            onClick           = spec.onClick
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment     = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (spec.text == "Add") {
                                            Icon(Icons.Default.PersonAdd, null, tint = spec.color, modifier = Modifier.size(12.dp))
                                        }
                                        Text(spec.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = spec.color)
                                    }
                                }
                            }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shared helpers
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FriendCard(
    avatarUrl: String,
    displayName: String,
    accountName: String,
    trailing: @Composable () -> Unit
) {
    val memberColor = fAvatarColor(displayName)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.3f))
            .clip(RoundedCornerShape(18.dp))
            .background(FSurface2)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(memberColor.copy(0.12f), FDivider, Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 70f)
                ),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Colored accent bar
            Box(
                modifier = Modifier
                    .width(3.dp).height(40.dp).clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(memberColor.copy(0.9f), memberColor.copy(0.15f))))
            )
            // Avatar
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
                Box(
                    modifier = Modifier.size(46.dp)
                        .background(Brush.radialGradient(listOf(memberColor.copy(0.18f), Color.Transparent)), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp).clip(CircleShape)
                        .background(memberColor.copy(0.15f))
                        .border(1.5.dp, memberColor.copy(0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model             = avatarUrl,
                            contentDescription = displayName,
                            modifier          = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            displayName.take(1).uppercase(),
                            fontSize   = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = memberColor
                        )
                    }
                }
            }
            // Name + handle
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = FTextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (accountName.isNotBlank()) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.AlternateEmail, null, tint = FTextLow, modifier = Modifier.size(10.dp))
                        Text(accountName, fontSize = 12.sp, color = FTextMid, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            trailing()
        }
    }
}

@Composable
private fun ActionCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    bg: Color,
    size: Int = 36,
    iconSize: Int = 17,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size.dp).clip(CircleShape).background(bg)
            .border(1.dp, color.copy(0.35f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null,
                onClick           = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(iconSize.dp))
    }
}

@Composable
private fun FSectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(FGold, FGoldLight)))
        )
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = FTextLow, letterSpacing = 2.sp)
    }
}

@Composable
private fun HintRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp).clip(CircleShape).background(FSurface3).border(1.dp, FDivider, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = FTextMid, modifier = Modifier.size(13.dp))
        }
        Text(text, fontSize = 12.sp, color = FTextMid, lineHeight = 17.sp)
    }
}

@Composable
private fun FEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier            = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp).clip(RoundedCornerShape(22.dp)).background(FSurface2)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(FGold.copy(0.2f), FDivider),
                        start = Offset(0f, 0f), end = Offset(0f, 72f)
                    ),
                    RoundedCornerShape(22.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = FTextLow, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FTextMid)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = 13.sp, color = FTextLow, textAlign = TextAlign.Center, lineHeight = 19.sp)
    }
}