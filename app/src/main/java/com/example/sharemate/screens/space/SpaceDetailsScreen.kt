package com.example.sharemate.screens.space

import com.example.sharemate.util.FormatUtils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.R
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType
import com.example.sharemate.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import com.example.sharemate.data.entity.FriendEntity
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import com.example.sharemate.screens.friends.SpaceInviteSheet

// ── Local palette (same system as rest of app) ────────────────────────────────
private val BgDeep      = Color(0xFF0C0B0A)
private val BgDark      = Color(0xFF0F0E0D)
private val Surface1    = Color(0xFF161514)
private val Surface2    = Color(0xFF1C1B19)
private val Surface3    = Color(0xFF222120)
private val GoldPrimary = Color(0xFFD4873A)
private val GoldLight   = Color(0xFFE8A84C)
private val GoldDim     = Color(0xFF8B5A1F)
private val TextHigh    = Color(0xFFF2EDE8)
private val TextMid     = Color(0xFF9E9690)
private val TextLow     = Color(0xFF5C5753)
private val Border      = Color(0xFF2A2825)
private val GreenV      = Color(0xFF34C759)
private val GreenBg     = Color(0xFF0E2115)
private val RedV        = Color(0xFFFF6B6B)
private val RedBg       = Color(0xFF200F0F)
private val BlueAccent  = Color(0xFF64B5F6)

private val AvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)
private fun aColor(name: String) = AvatarPal[abs(name.hashCode()) % AvatarPal.size]

// ── Helpers ───────────────────────────────────────────────────────────────────
fun formatDate(timestamp: Long): String =
    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))

fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()).format(Date(timestamp))

fun getRelativeTime(context: Context, timestamp: Long): String {
    val diff   = System.currentTimeMillis() - timestamp
    val mins   = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours  = TimeUnit.MILLISECONDS.toHours(diff)
    val days   = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        mins  < 1  -> context.getString(R.string.time_just_now)
        mins  < 60 -> context.getString(R.string.time_mins_ago, mins)
        hours < 24 -> context.getString(R.string.time_hours_ago, hours)
        days  < 2  -> context.getString(R.string.time_yesterday)
        days  < 7  -> context.getString(R.string.time_days_ago, days)
        else       -> formatDate(timestamp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SpaceDetailsScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceDetailsScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    onBackClick: () -> Unit,
    onEditSpace: () -> Unit,
    friendViewModel: FriendViewModel? = null,
    spaceInvitationViewModel: SpaceInvitationViewModel? = null,
    onNavigateToActivity: () -> Unit = {}
) {
    val context        = LocalContext.current
    val toastController = LocalToastController.current
    val scope          = rememberCoroutineScope()

    var space                    by remember { mutableStateOf<SpaceEntity?>(null) }
    val membersRaw               by viewModel.getMembersForSpace(spaceId).collectAsState(initial = null)
    val members                  = membersRaw ?: emptyList()
    val expensesRaw              by viewModel.getExpensesForSpace(spaceId).collectAsState(initial = emptyList())
    val expenses                 = expensesRaw ?: emptyList()
    var isExporting              by remember { mutableStateOf(false) }
    var isTransactionsExpanded   by remember { mutableStateOf(false) }
    // showHistorySheet removed — activity is now a dedicated tab
    var showOverflowMenu         by remember { mutableStateOf(false) }
    var showInviteSheet          by remember { mutableStateOf(false) }
    var showLeaveDialog          by remember { mutableStateOf(false) }
    val currentUserId            = remember { com.google.firebase.auth.FirebaseAuth.getInstance().uid }

    // Leave space info (admin status, member count, admin count)
    var leaveSpaceInfo by remember { mutableStateOf(ExpenseViewModel.LeaveSpaceInfo(false, 0, 0)) }

    // No-Internet dialog state
    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Collect friends for invite sheet
    val friends by (friendViewModel?.friends ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList<FriendEntity>()))
        .collectAsState()

    LaunchedEffect(spaceId) {
        space = viewModel.getSpaceById(spaceId)
        leaveSpaceInfo = viewModel.getLeaveSpaceInfo(spaceId)
    }

    val totalExpenses          = expenses.sumOf { it.amount }
    val avgExpensePerPerson    = if (members.isNotEmpty()) totalExpenses / members.size else 0.0
    val largestExpense         = expenses.maxByOrNull { it.amount }
    val avgTransactions        = if (members.isNotEmpty()) expenses.size.toDouble() / members.size else 0.0
    val activeDays             = remember(space?.createdAt) {
        TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - (space?.createdAt ?: System.currentTimeMillis())).coerceAtLeast(1)
    }
    val memberSpending         = remember(expenses) {
        mutableMapOf<Long, Double>().also { m -> expenses.forEach { m[it.paidById] = m.getOrDefault(it.paidById, 0.0) + it.amount } }
    }
    val memberTransactionCount = remember(expenses) {
        mutableMapOf<Long, Int>().also { m -> expenses.forEach { m[it.paidById] = m.getOrDefault(it.paidById, 0) + 1 } }
    }

    fun sharePdf(uri: Uri) {
        context.startActivity(Intent.createChooser(Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.expense_report_subject, space?.name ?: ""))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.expense_report_body, space?.name ?: "", "${space?.currencySymbol ?: ""}${FormatUtils.formatAmount(context, totalExpenses)}"))
            type = "application/pdf"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, context.getString(R.string.share_expense_report_title)))
    }

    Scaffold(
        containerColor = BgDeep,
        topBar = {
            SpaceDetailsTopBar(
                spaceName        = space?.name ?: "",
                currencyCode     = space?.currencyCode ?: "",
                currencySymbol   = space?.currencySymbol ?: "",
                isExporting      = isExporting,
                showOverflowMenu = showOverflowMenu,
                onMenuToggle     = { showOverflowMenu = it },
                onBackClick      = onBackClick,
                onShare          = {
                    space?.let { s ->
                        isExporting = true
                        scope.launch {
                            try {
                                val uri = exportSpaceToPdf(context, s, members, expenses, totalExpenses, avgExpensePerPerson)
                                sharePdf(uri)
                            } catch (e: Exception) {
                                toastController.show(context.getString(R.string.err_failed_to_generate_pdf, e.message.toString()), ToastType.ERROR, 5000L)
                            } finally { isExporting = false }
                        }
                    }
                },
                onExportPdf      = {
                    space?.let { s ->
                        isExporting = true
                        scope.launch {
                            try {
                                exportSpaceToPdf(context, s, members, expenses, totalExpenses, avgExpensePerPerson)
                                toastController.show(context.getString(R.string.pdf_exported_msg), ToastType.SUCCESS, 4000L)
                            } catch (e: Exception) {
                                toastController.show(context.getString(R.string.err_export_failed, e.message.toString()), ToastType.ERROR, 5000L)
                            } finally { isExporting = false }
                        }
                    }
                },
                onEditSpace      = onEditSpace,
                onInviteFriends  = { showInviteSheet = true },
                onLeaveSpace     = { showLeaveDialog = true }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // ── 1. Hero card ──────────────────────────────────────────────────
            TotalSpentHeroCard(
                currencySymbol = space?.currencySymbol ?: "",
                totalExpenses  = totalExpenses,
                createdAt      = space?.createdAt ?: 0L,
                activeDays     = activeDays
            )

            // ── 2. Stat strip ─────────────────────────────────────────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatTile(
                    modifier     = Modifier.weight(1f),
                    icon         = Icons.Default.Group,
                    label        = stringResource(R.string.members_label),
                    value        = members.size.toString(),
                    accentColor  = GoldPrimary
                )
                MiniStatTile(
                    modifier     = Modifier.weight(1f),
                    icon         = Icons.Default.Receipt,
                    label        = stringResource(R.string.expenses_label),
                    value        = expenses.size.toString(),
                    accentColor  = BlueAccent
                )
                MiniStatTile(
                    modifier     = Modifier.weight(1f),
                    icon         = Icons.Default.Person,
                    label        = stringResource(R.string.avg_per_person_label),
                    value        = "${space?.currencySymbol ?: ""}${String.format("%.0f", avgExpensePerPerson)}",
                    accentColor  = GreenV
                )
            }

            // ── 3. Transaction overview ───────────────────────────────────────
            SectionHeader(title = stringResource(R.string.txn_overview_title), icon = Icons.Default.BarChart)
            ExpandableTotalTransactionsCard(
                totalTransactions    = expenses.size,
                avgPerMember         = avgTransactions,
                largestExpense       = largestExpense,
                largestExpensePaidBy = members.find { it.id == largestExpense?.paidById }?.name?.removeSuffix(" (You)") ?: "",
                currentUserName      = members.find { it.userId == currentUserId }?.name?.removeSuffix(" (You)"),
                currentUserId        = currentUserId,
                currencySymbol       = space?.currencySymbol ?: "",
                isExpanded           = isTransactionsExpanded,
                onToggle             = { isTransactionsExpanded = !isTransactionsExpanded },
                members              = members,
                memberTransactionCount = memberTransactionCount
            )

            // ── 4. Recent activity ────────────────────────────────────────────
            if (expenses.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.recent_activity_title), icon = Icons.Default.History)
                RecentActivitySection(
                    expenses       = expenses.sortedByDescending { it.createdAt }.take(3),
                    members        = members,
                    currentUserId  = currentUserId,
                    currencySymbol = space?.currencySymbol ?: "",
                    onViewAll      = onNavigateToActivity
                )
            }

            // ── 5. Member spending ────────────────────────────────────────────
            if (members.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.member_spending_title), icon = Icons.Default.PieChart)
                MemberSpendingCard(
                    members         = members,
                    memberSpending  = memberSpending,
                    totalExpenses   = totalExpenses,
                    currencySymbol  = space?.currencySymbol ?: "",
                    currentUserId   = currentUserId,
                    currentUserName = members.find { it.userId == currentUserId }?.name?.removeSuffix(" (You)")
                )
            }

            // ── 6. Space information ──────────────────────────────────────────
            SectionHeader(title = stringResource(R.string.space_info_title), icon = Icons.Default.Info)
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoTile(Modifier.weight(1f), Icons.Default.Label,           stringResource(R.string.space_name_label), space?.name ?: "")
                InfoTile(Modifier.weight(1f), Icons.Default.CurrencyExchange, stringResource(R.string.currency_label),   "${space?.currencyCode} (${space?.currencySymbol})")
            }
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoTile(Modifier.weight(1f), Icons.Default.Group,         stringResource(R.string.members_label), "${members.size}")
                InfoTile(Modifier.weight(1f), Icons.Default.CalendarToday, stringResource(R.string.created_label), formatDate(space?.createdAt ?: 0L))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // History bottom sheet removed — activity is now a dedicated tab via onNavigateToActivity

    // Invite friends sheet
    if (showInviteSheet && spaceInvitationViewModel != null) {
        SpaceInviteSheet(
            friends = friends,
            spaceId = spaceId,
            spaceName = space?.name ?: "",
            onInvite = { friendUserId ->
                spaceInvitationViewModel.inviteFriendToSpace(
                    friendUserId = friendUserId,
                    spaceId = spaceId,
                    spaceName = space?.name ?: ""
                )
            },
            onDismiss = { showInviteSheet = false }
        )
    }

    // Leave space dialog (for ALL members — including admins/owners)
    if (showLeaveDialog) {
        val isLastMember = leaveSpaceInfo.memberCount <= 1
        val isLastAdmin = leaveSpaceInfo.isCurrentUserAdmin && leaveSpaceInfo.adminCount <= 1 && leaveSpaceInfo.memberCount > 1

        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor   = Surface2,
            shape            = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(RedBg)
                        .border(1.dp, RedV.copy(0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ExitToApp, null, tint = RedV, modifier = Modifier.size(26.dp))
                }
            },
            title = {
                Text(
                    stringResource(R.string.leave_space_title),
                    fontWeight = FontWeight.Bold,
                    color      = TextHigh,
                    textAlign  = TextAlign.Center,
                    modifier   = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.leave_space_desc, space?.name ?: ""),
                        fontSize  = 14.sp,
                        color     = TextMid,
                        textAlign = TextAlign.Center
                    )
                    if (isLastMember) {
                        Text(
                            stringResource(R.string.leave_space_last_member_warn),
                            fontSize  = 13.sp,
                            color     = RedV,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    } else if (isLastAdmin) {
                        Text(
                            stringResource(R.string.leave_space_last_admin_warn),
                            fontSize  = 13.sp,
                            color     = GoldPrimary,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                            pendingRetryAction = {
                                viewModel.leaveSpace(spaceId, space?.name ?: "")
                                showLeaveDialog = false
                                onBackClick()
                            }
                            showNoInternet = true
                        } else {
                            viewModel.leaveSpace(spaceId, space?.name ?: "")
                            showLeaveDialog = false
                            onBackClick()
                        }
                    },
                    shape  = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedV)
                ) { Text(if (isLastMember) stringResource(R.string.leave_and_delete_btn) else stringResource(R.string.leave_btn), fontWeight = FontWeight.Bold, color = Color.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(stringResource(R.string.cancel_btn), color = TextMid)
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

// ─────────────────────────────────────────────────────────────────────────────
//  Top Bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SpaceDetailsTopBar(
    spaceName: String,
    currencyCode: String,
    currencySymbol: String,
    isExporting: Boolean,
    showOverflowMenu: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onEditSpace: () -> Unit,
    onInviteFriends: () -> Unit = {},
    onLeaveSpace: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface1)
    ) {
        // Hairline bottom border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(0.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldPrimary.copy(0.2f), Color.Transparent)
                    )
                )
        )
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Back + title
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(TextHigh.copy(0.06f))
                        .border(0.5.dp, Border, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null,
                            onClick           = onBackClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextHigh, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        spaceName,
                        fontSize      = 17.sp,
                        fontWeight    = FontWeight.Bold,
                        color         = TextHigh,
                        letterSpacing = (-0.3).sp,
                        maxLines      = 1,
                        overflow      = TextOverflow.Ellipsis
                    )
                    if (currencyCode.isNotBlank()) {
                        Text(
                            "$currencyCode · $currencySymbol",
                            fontSize  = 11.sp,
                            color     = TextLow,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Actions
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color       = GoldPrimary
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(TextHigh.copy(0.06f))
                            .border(0.5.dp, Border, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null
                            ) { onMenuToggle(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MoreVert, null, tint = TextMid, modifier = Modifier.size(18.dp))
                    }

                    DropdownMenu(
                        expanded          = showOverflowMenu,
                        onDismissRequest  = { onMenuToggle(false) },
                        containerColor    = Surface2,
                        shape             = RoundedCornerShape(16.dp),
                        shadowElevation   = 8.dp
                    ) {
                        // Invite Friends
                        DropdownMenuItem(
                            text         = { Text(stringResource(R.string.invite_friends_menu), color = TextHigh, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon  = { Icon(Icons.Default.GroupAdd, null, tint = Color(0xFF7C4DFF), modifier = Modifier.size(18.dp)) },
                            onClick      = { onMenuToggle(false); onInviteFriends() }
                        )
                        HorizontalDivider(color = Border.copy(0.5f), modifier = Modifier.padding(horizontal = 12.dp))
                        DropdownMenuItem(
                            text         = { Text(stringResource(R.string.share_report_menu), color = TextHigh, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon  = { Icon(Icons.Default.Share, null, tint = GoldPrimary, modifier = Modifier.size(18.dp)) },
                            onClick      = { onMenuToggle(false); onShare() },
                            enabled      = !isExporting
                        )
                        DropdownMenuItem(
                            text         = { Text(stringResource(R.string.export_pdf_menu), color = TextHigh, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon  = { Icon(Icons.Default.PictureAsPdf, null, tint = BlueAccent, modifier = Modifier.size(18.dp)) },
                            onClick      = { onMenuToggle(false); onExportPdf() },
                            enabled      = !isExporting
                        )
                        HorizontalDivider(color = Border.copy(0.5f), modifier = Modifier.padding(horizontal = 12.dp))
                        DropdownMenuItem(
                            text         = { Text(stringResource(R.string.edit_space_menu), color = TextHigh, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon  = { Icon(Icons.Default.Edit, null, tint = GreenV, modifier = Modifier.size(18.dp)) },
                            onClick      = { onMenuToggle(false); onEditSpace() }
                        )
                        // Leave Space — always shown for all members
                        DropdownMenuItem(
                            text         = { Text(stringResource(R.string.leave_space_menu), color = RedV, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingIcon  = { Icon(Icons.Default.ExitToApp, null, tint = RedV, modifier = Modifier.size(18.dp)) },
                            onClick      = { onMenuToggle(false); onLeaveSpace() }
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Total Spent Hero Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TotalSpentHeroCard(
    currencySymbol: String,
    totalExpenses: Double,
    createdAt: Long,
    activeDays: Long = 1
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = GoldPrimary.copy(0.15f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1A1714), Color(0xFF14120F)),
                    start = Offset(0f, 0f), end = Offset(400f, 200f)
                )
            )
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(GoldPrimary.copy(0.3f), GoldPrimary.copy(0.06f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 140f)
                ),
                RoundedCornerShape(24.dp)
            )
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left gold accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(110.dp)
                    .align(Alignment.CenterVertically)
                    .background(
                        Brush.verticalGradient(listOf(GoldPrimary, GoldLight)),
                        RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    )
            )
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(R.string.total_spent_label),
                    fontSize      = 10.sp,
                    fontWeight    = FontWeight.ExtraBold,
                    color         = TextLow,
                    letterSpacing = 2.sp
                )
                Text(
                    "$currencySymbol${String.format("%,.2f", totalExpenses)}",
                    fontSize      = 36.sp,
                    fontWeight    = FontWeight.ExtraBold,
                    color         = TextHigh,
                    maxLines      = 1,
                    overflow      = TextOverflow.Ellipsis,
                    letterSpacing = (-1.5).sp
                )
                Row(
                    verticalAlignment    = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.since_date_label, formatDate(createdAt)),
                        fontSize = 11.sp,
                        color    = TextLow.copy(0.7f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(GoldPrimary.copy(0.1f))
                            .border(0.5.dp, GoldPrimary.copy(0.25f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(stringResource(R.string.days_active_label, activeDays), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = GoldPrimary)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Mini Stat Tile
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MiniStatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(accentColor.copy(0.2f), Border),
                    start = Offset(0f, 0f), end = Offset(0f, 80f)
                ),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Colored top strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accentColor, modifier = Modifier.size(15.dp))
                }
                Text(
                    value,
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color      = TextHigh,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Text(label, fontSize = 11.sp, color = TextMid)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Section Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier              = Modifier.padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp).height(13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(GoldPrimary, GoldLight)))
        )
        Text(
            title,
            fontSize      = 13.sp,
            fontWeight    = FontWeight.Bold,
            color         = TextHigh,
            letterSpacing = 0.2.sp
        )
        Spacer(modifier = Modifier.weight(1f))
        Icon(icon, null, tint = TextLow, modifier = Modifier.size(15.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Expandable Transaction Overview Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ExpandableTotalTransactionsCard(
    totalTransactions: Int,
    avgPerMember: Double,
    largestExpense: ExpenseEntity?,
    largestExpensePaidBy: String,
    currencySymbol: String,
    currentUserId: String?,
    currentUserName: String? = null,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    members: List<MemberEntity>,
    memberTransactionCount: Map<Long, Int>
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val chevronRot by animateFloatAsState(
        targetValue   = if (isExpanded) 180f else 0f,
        animationSpec = tween(280),
        label         = "txnChevron"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(if (isExpanded) GoldPrimary.copy(0.2f) else Border, Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 120f)
                ),
                RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null,
                onClick           = onToggle
            )
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Metrics row
            Row(
                modifier          = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TxnMetric(Modifier.weight(1f), stringResource(R.string.total_label),        "$totalTransactions",                                                              GoldPrimary)
                Box(modifier = Modifier.width(0.5.dp).height(40.dp).background(Border))
                TxnMetric(Modifier.weight(1f), stringResource(R.string.avg_per_member_label), String.format("%.1f", avgPerMember),                                              BlueAccent)
                Box(modifier = Modifier.width(0.5.dp).height(40.dp).background(Border))
                TxnMetric(Modifier.weight(1f), stringResource(R.string.largest_label),      if (largestExpense != null) "$currencySymbol${String.format("%.0f", largestExpense.amount)}" else "—", GreenV)
            }

            // Largest expense detail
            if (largestExpense != null) {
                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Border))
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TrendingUp, null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                        }
                        Column {
                            Text(stringResource(R.string.biggest_txn_label), fontSize = 10.sp, color = TextLow)
                            Text(
                                largestExpense.description.take(28) + if (largestExpense.description.length > 28) "…" else "",
                                fontSize   = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = TextHigh
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$currencySymbol${FormatUtils.formatAmount(context, largestExpense.amount)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                        if (largestExpensePaidBy.isNotEmpty())
                            Text(stringResource(R.string.by_person_label, largestExpensePaidBy), fontSize = 10.sp, color = TextLow)
                    }
                }
            }

            // Expand indicator
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    if (isExpanded) stringResource(R.string.hide_member_breakdown) else stringResource(R.string.view_member_breakdown),
                    fontSize = 11.sp,
                    color    = TextLow.copy(0.7f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Default.KeyboardArrowDown, null,
                    tint     = TextLow.copy(0.7f),
                    modifier = Modifier.size(15.dp).rotate(chevronRot)
                )
            }

            // Expanded member breakdown
            AnimatedVisibility(
                visible = isExpanded,
                enter   = fadeIn(tween(200)) + expandVertically(tween(260)),
                exit    = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Border))
                    val maxCount = memberTransactionCount.values.maxOrNull() ?: 1
                    members.forEach { member ->
                        val count    = memberTransactionCount.getOrDefault(member.id, 0)
                        val fraction = if (maxCount > 0) count.toFloat() / maxCount else 0f
                        val animFrac by animateFloatAsState(targetValue = fraction, animationSpec = tween(600), label = "txBar${member.id}")
                        val isYou    = member.userId == currentUserId
                        val dName    = member.name.removeSuffix(" (You)")

                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val ac = aColor(dName)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ac.copy(0.12f))
                                    .border(1.dp, ac.copy(0.28f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dName.take(1).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ac)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        if (isYou) stringResource(R.string.name_you_format, dName) else dName,
                                        fontSize   = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color      = if (isYou) GoldPrimary else TextHigh,
                                        maxLines   = 1,
                                        overflow   = TextOverflow.Ellipsis,
                                        modifier   = Modifier.weight(1f)
                                    )
                                    Text(stringResource(R.string.txn_count_format, count, if (count != 1) "s" else ""), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BlueAccent)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Border)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animFrac.coerceIn(0f, 1f))
                                            .height(4.dp)
                                            .background(
                                                Brush.horizontalGradient(listOf(BlueAccent, BlueAccent.copy(0.5f))),
                                                RoundedCornerShape(2.dp)
                                            )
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

@Composable
private fun TxnMetric(modifier: Modifier, label: String, value: String, color: Color) {
    Column(
        modifier            = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 10.sp, color = TextLow, textAlign = TextAlign.Center)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Recent Activity Section
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun RecentActivitySection(
    expenses: List<ExpenseEntity>,
    members: List<MemberEntity>,
    currentUserId: String?,
    currencySymbol: String,
    onViewAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        expenses.forEach { expense ->
            TransactionHistoryCard(expense, members, currentUserId, currencySymbol)
        }
        // View All row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Surface2)
                .border(0.5.dp, Border, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null,
                    onClick           = onViewAll
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.view_all_txns_btn), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = GoldPrimary)
                Icon(Icons.Default.ArrowForward, null, tint = GoldPrimary, modifier = Modifier.size(13.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Transaction History Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TransactionHistoryCard(
    expense: ExpenseEntity,
    members: List<MemberEntity>,
    currentUserId: String?,
    currencySymbol: String
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val paidByMember  = members.find { it.id == expense.paidById }
    val paidForMember = members.find { it.id == expense.paidForId }
    val paidByBase    = paidByMember?.name?.removeSuffix(" (You)") ?: "Unknown"
    val paidForBase   = paidForMember?.name?.removeSuffix(" (You)") ?: "Unknown"
    val isPaidByYou   = paidByMember?.userId == currentUserId
    val isPaidForYou  = paidForMember?.userId == currentUserId
    val paidByName    = if (isPaidByYou) context.getString(R.string.name_you_format, paidByBase) else paidByBase
    val paidForName   = if (isPaidForYou) context.getString(R.string.name_you_format, paidForBase) else paidForBase
    val addedByName   = if (isPaidByYou) context.getString(R.string.you_label) else paidByBase
    val byColor       = aColor(paidByBase)

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(TextHigh.copy(0.06f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 80f)
                ),
                RoundedCornerShape(14.dp)
            )
            .padding(14.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Avatar initial badge instead of generic icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(byColor.copy(0.13f))
                .border(1.dp, byColor.copy(0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                paidByBase.take(1).uppercase(),
                fontSize   = 15.sp,
                fontWeight = FontWeight.Bold,
                color      = byColor
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // "Added by" attribution line
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(stringResource(R.string.added_by_label), fontSize = 10.sp, color = TextLow)
                Text(
                    addedByName,
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color      = if (isPaidByYou) GoldPrimary else TextHigh,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
            }
            // Pay flow
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(paidByName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                Icon(Icons.Default.ArrowForward, null, tint = TextLow, modifier = Modifier.size(11.dp))
                Text(paidForName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
            }
            if (expense.description.isNotEmpty())
                Text(expense.description, fontSize = 11.sp, color = TextMid, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(getRelativeTime(context, expense.createdAt), fontSize = 10.sp, color = TextLow)
        }

        Text("$currencySymbol${FormatUtils.formatAmount(context, expense.amount)}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Member Spending Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MemberSpendingCard(
    members: List<MemberEntity>,
    memberSpending: Map<Long, Double>,
    totalExpenses: Double,
    currencySymbol: String,
    currentUserId: String?,
    currentUserName: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(TextHigh.copy(0.07f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 120f)
                ),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            members.forEachIndexed { index, member ->
                val spent    = memberSpending.getOrDefault(member.id, 0.0)
                val fraction = if (totalExpenses > 0) (spent / totalExpenses).toFloat() else 0f
                val pct      = (fraction * 100).toInt()
                val animFrac by animateFloatAsState(
                    targetValue   = fraction,
                    animationSpec = tween(800, delayMillis = index * 80),
                    label         = "spendBar${member.id}"
                )
                val isYou  = member.userId == currentUserId
                val dName  = member.name.removeSuffix(" (You)")
                val ac     = aColor(dName)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ac.copy(0.13f))
                                .border(1.dp, ac.copy(0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(dName.take(1).uppercase(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ac)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isYou) stringResource(R.string.name_you_format, dName) else dName,
                                fontSize   = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = if (isYou) GoldPrimary else TextHigh,
                                maxLines   = 1,
                                overflow   = TextOverflow.Ellipsis
                            )
                            Text(stringResource(R.string.pct_of_total_format, pct), fontSize = 11.sp, color = TextMid)
                        }
                        Text(
                            "$currencySymbol${FormatUtils.formatAmount(context, spent)}",
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color      = if (spent > 0) GoldPrimary else TextLow
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Border.copy(0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animFrac.coerceIn(0f, 1f))
                                .height(6.dp)
                                .background(
                                    if (spent > 0)
                                        Brush.horizontalGradient(listOf(GoldDim, GoldPrimary, GoldLight))
                                    else
                                        Brush.horizontalGradient(listOf(BlueAccent.copy(0.4f), BlueAccent.copy(0.2f))),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                }

                if (index < members.lastIndex) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Border))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Info Tile
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun InfoTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Surface2)
            .border(0.5.dp, Border, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(GoldPrimary.copy(0.1f))
                    .border(0.5.dp, GoldPrimary.copy(0.2f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = GoldPrimary, modifier = Modifier.size(15.dp))
            }
            Text(label, fontSize = 11.sp, color = TextMid)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextHigh, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  History Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryBottomSheet(
    expenses: List<ExpenseEntity>,
    members: List<MemberEntity>,
    currentUserId: String?,
    currencySymbol: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = Color.Transparent,
        dragHandle       = null
    ) {
        Box(modifier = Modifier.fillMaxWidth().wrapContentHeight()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth().matchParentSize()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(Color(0xFF080706))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2A2825), Color(0xFF1C1A18), Color(0xFF141210)),
                            start = Offset(0f, 0f), end = Offset(0f, 700f)
                        )
                    )
                    .border(
                        0.5.dp,
                        Brush.linearGradient(
                            listOf(GoldPrimary.copy(0.38f), GoldPrimary.copy(0.05f), Color.Transparent),
                            start = Offset(0f, 0f), end = Offset(0f, 140f)
                        ),
                        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
                    .navigationBarsPadding()
            ) {
                // Handle + header
                Column(
                    modifier            = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp).height(4.dp)
                            .clip(CircleShape)
                            .background(TextHigh.copy(0.1f))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.txn_history_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextHigh)
                            Text(stringResource(R.string.txn_count_format, expenses.size, if (expenses.size != 1) "s" else ""), fontSize = 12.sp, color = TextMid)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(TextHigh.copy(0.06f))
                                .border(0.5.dp, Border, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication        = null,
                                    onClick           = onDismiss
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, null, tint = TextMid, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Border))
                }

                if (expenses.isEmpty()) {
                    Box(
                        modifier         = Modifier.fillMaxWidth().padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ReceiptLong, null, tint = TextLow.copy(0.4f), modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(stringResource(R.string.no_txns_yet_msg), fontSize = 14.sp, color = TextMid)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier        = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        contentPadding  = PaddingValues(top = 12.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(expenses) { _, expense ->
                            TransactionHistoryCard(expense, members, currentUserId, currencySymbol)
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Stat Card + Financial / Info Row kept for backward compat
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun StatCard(modifier: Modifier = Modifier, icon: ImageVector, title: String, value: String, color: Color) {
    MiniStatTile(modifier = modifier, icon = icon, label = title, value = value, accentColor = color)
}

@Composable
fun FinancialRow(label: String, value: String, icon: ImageVector) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 14.sp, color = TextMid)
        }
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextHigh)
    }
}

@Composable
fun InfoRow(label: String, value: String, icon: ImageVector) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 14.sp, color = TextMid)
        }
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextHigh)
    }
}

@Composable
fun TotalTransactionsCard(
    totalTransactions: Int, avgPerMember: Double, largestExpense: ExpenseEntity?,
    largestExpensePaidBy: String, currencySymbol: String
) {
    ExpandableTotalTransactionsCard(
        totalTransactions = totalTransactions, avgPerMember = avgPerMember,
        largestExpense = largestExpense, largestExpensePaidBy = largestExpensePaidBy,
        currencySymbol = currencySymbol, currentUserId = null, isExpanded = false, onToggle = {},
        members = emptyList(), memberTransactionCount = emptyMap()
    )
}

@Composable
fun TransactionMetric(modifier: Modifier = Modifier, label: String, value: String, valueColor: Color) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 10.sp, color = TextLow, textAlign = TextAlign.Center)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PDF Export (unchanged)
// ─────────────────────────────────────────────────────────────────────────────
suspend fun exportSpaceToPdf(
    context: Context,
    space: SpaceEntity,
    members: List<MemberEntity>,
    expenses: List<ExpenseEntity>,
    totalExpenses: Double,
    avgExpensePerPerson: Double
): Uri = withContext(Dispatchers.IO) {
    val pdfDocument = PdfDocument()
    val pageWidth = 595; val pageHeight = 842
    val paint = Paint().apply { textSize = 12f; color = android.graphics.Color.BLACK }
    val titlePaint = Paint().apply { textSize = 24f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = android.graphics.Color.BLACK }
    val headingPaint = Paint().apply { textSize = 16f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = android.graphics.Color.BLACK }
    val subheadingPaint = Paint().apply { textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = android.graphics.Color.DKGRAY }
    val smallPaint = Paint().apply { textSize = 10f; color = android.graphics.Color.GRAY }
    val borderPaint = Paint().apply { color = android.graphics.Color.LTGRAY; style = Paint.Style.STROKE; strokeWidth = 1f }

    val memberSpending = mutableMapOf<Long, Double>()
    val memberReceiving = mutableMapOf<Long, Double>()
    expenses.forEach { e ->
        memberSpending[e.paidById] = memberSpending.getOrDefault(e.paidById, 0.0) + e.amount
        memberReceiving[e.paidForId] = memberReceiving.getOrDefault(e.paidForId, 0.0) + e.amount
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas = page.canvas
    var yPosition = 60f

    try { val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo); canvas.drawBitmap(Bitmap.createScaledBitmap(logo, 80, 80, true), 40f, yPosition, paint) } catch (_: Exception) {}
    canvas.drawText("ShareMate", 140f, yPosition + 30, titlePaint)
    canvas.drawText("Expense Report", 140f, yPosition + 55, headingPaint)
    yPosition += 100
    canvas.drawLine(40f, yPosition, pageWidth - 40f, yPosition, paint); yPosition += 30
    canvas.drawText("SPACE DETAILS", 40f, yPosition, headingPaint); yPosition += 25
    canvas.drawText("Space Name:", 40f, yPosition, paint); canvas.drawText(space.name, 200f, yPosition, paint); yPosition += 20
    canvas.drawText("Currency:", 40f, yPosition, paint); canvas.drawText("${space.currencyCode} (${space.currencySymbol})", 200f, yPosition, paint); yPosition += 20
    canvas.drawText("Expected Members:", 40f, yPosition, paint); canvas.drawText("${space.numberOfPeople}", 200f, yPosition, paint); yPosition += 20
    canvas.drawText("Actual Members:", 40f, yPosition, paint); canvas.drawText("${members.size}", 200f, yPosition, paint); yPosition += 20
    canvas.drawText("Created On:", 40f, yPosition, paint); canvas.drawText(formatDate(space.createdAt), 200f, yPosition, paint); yPosition += 20
    canvas.drawText("Report Generated:", 40f, yPosition, paint); canvas.drawText(formatDate(System.currentTimeMillis()), 200f, yPosition, paint); yPosition += 35
    canvas.drawLine(40f, yPosition, pageWidth - 40f, yPosition, paint); yPosition += 25
    canvas.drawText("FINANCIAL SUMMARY", 40f, yPosition, headingPaint); yPosition += 30
    val boxPaint = Paint().apply { color = android.graphics.Color.parseColor("#F5F5F5"); style = Paint.Style.FILL }
    canvas.drawRect(40f, yPosition - 5, pageWidth - 40f, yPosition + 85, boxPaint)
    canvas.drawRect(40f, yPosition - 5, pageWidth - 40f, yPosition + 85, borderPaint)
    canvas.drawText("Total Expenses:", 50f, yPosition + 15, subheadingPaint)
    canvas.drawText("${space.currencySymbol}${FormatUtils.formatAmount(context, totalExpenses)}", pageWidth - 150f, yPosition + 15, subheadingPaint)
    canvas.drawText("Number of Transactions:", 50f, yPosition + 40, paint); canvas.drawText("${expenses.size}", pageWidth - 150f, yPosition + 40, paint)
    canvas.drawText("Average per Person:", 50f, yPosition + 60, paint); canvas.drawText("${space.currencySymbol}${FormatUtils.formatAmount(context, avgExpensePerPerson)}", pageWidth - 150f, yPosition + 60, paint)
    canvas.drawText("Expected per Person:", 50f, yPosition + 80, paint); canvas.drawText("${space.currencySymbol}${FormatUtils.formatAmount(context, totalExpenses / space.numberOfPeople)}", pageWidth - 150f, yPosition + 80, paint)
    yPosition += 110
    canvas.drawLine(40f, yPosition, pageWidth - 40f, yPosition, paint); yPosition += 25
    canvas.drawText("MEMBERS (${members.size})", 40f, yPosition, headingPaint); yPosition += 25
    members.forEachIndexed { index, member ->
        if (yPosition > pageHeight - 100) { canvas.drawText("Page $pageNumber", pageWidth / 2 - 20f, pageHeight - 30f, smallPaint); pdfDocument.finishPage(page); pageNumber++; pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create(); page = pdfDocument.startPage(pageInfo); canvas = page.canvas; yPosition = 60f; canvas.drawText("MEMBERS (continued)", 40f, yPosition, headingPaint); yPosition += 25 }
        val spent = memberSpending.getOrDefault(member.id, 0.0); val received = memberReceiving.getOrDefault(member.id, 0.0); val balance = spent - received
        val displayName = member.name.removeSuffix(" (You)")
        canvas.drawText("${index + 1}. $displayName", 50f, yPosition, subheadingPaint); yPosition += 20
        canvas.drawText("Total Paid: ${space.currencySymbol}${FormatUtils.formatAmount(context, spent)}", 60f, yPosition, smallPaint)
        canvas.drawText("Total Received: ${space.currencySymbol}${FormatUtils.formatAmount(context, received)}", 250f, yPosition, smallPaint)
        canvas.drawText("Net Balance: ${space.currencySymbol}${FormatUtils.formatAmount(context, balance)}", 420f, yPosition, smallPaint); yPosition += 25
    }
    canvas.drawText("Page $pageNumber", pageWidth / 2 - 20f, pageHeight - 30f, smallPaint); pdfDocument.finishPage(page)

    pageNumber++; pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create(); page = pdfDocument.startPage(pageInfo); canvas = page.canvas; yPosition = 60f
    canvas.drawText("CHRONOLOGICAL EXPENSE HISTORY", 40f, yPosition, headingPaint); yPosition += 25
    val sortedExpenses = expenses.sortedByDescending { it.createdAt }
    sortedExpenses.forEachIndexed { index, expense ->
        if (yPosition > pageHeight - 120) { canvas.drawText("Page $pageNumber", pageWidth / 2 - 20f, pageHeight - 30f, smallPaint); pdfDocument.finishPage(page); pageNumber++; pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create(); page = pdfDocument.startPage(pageInfo); canvas = page.canvas; yPosition = 60f; canvas.drawText("EXPENSE HISTORY (continued)", 40f, yPosition, headingPaint); yPosition += 25 }
        val expBox = Paint().apply { color = if (index % 2 == 0) android.graphics.Color.parseColor("#FAFAFA") else android.graphics.Color.WHITE; style = Paint.Style.FILL }
        canvas.drawRect(40f, yPosition - 5, pageWidth - 40f, yPosition + 75, expBox); canvas.drawRect(40f, yPosition - 5, pageWidth - 40f, yPosition + 75, borderPaint)
        canvas.drawText("Expense #${index + 1}", 50f, yPosition + 15, subheadingPaint); canvas.drawText(formatDate(expense.createdAt), pageWidth - 180f, yPosition + 15, smallPaint)
        canvas.drawText("Description:", 50f, yPosition + 35, paint); canvas.drawText(expense.description.take(40) + if (expense.description.length > 40) "..." else "", 150f, yPosition + 35, paint)
        canvas.drawText("Amount:", 50f, yPosition + 55, paint)
        val amtPaint = Paint().apply { textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = android.graphics.Color.parseColor("#2E7D32") }
        canvas.drawText("${space.currencySymbol}${FormatUtils.formatAmount(context, expense.amount)}", 150f, yPosition + 55, amtPaint)
        canvas.drawText("Paid by: ${members.find { it.id == expense.paidById }?.name ?: "Unknown"}", 320f, yPosition + 35, smallPaint)
        canvas.drawText("Paid for: ${members.find { it.id == expense.paidForId }?.name ?: "Unknown"}", 320f, yPosition + 55, smallPaint)
        yPosition += 90
    }
    canvas.drawText("Page $pageNumber", pageWidth / 2 - 20f, pageHeight - 30f, smallPaint)
    canvas.drawText("Generated on ${formatDateTime(System.currentTimeMillis())}", 40f, pageHeight - 30f, smallPaint)
    pdfDocument.finishPage(page)

    val fileName = "${space.name.replace(" ", "_")}_Expenses_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.pdf"
    val contentValues = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, fileName); put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf"); put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS) }
    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues) ?: throw IOException("Failed to create MediaStore entry")
    context.contentResolver.openOutputStream(uri)?.use { pdfDocument.writeTo(it) } ?: throw IOException("Failed to open output stream")
    pdfDocument.close()
    uri
}