package com.example.sharemate.screens.profile.notification

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.data.helper.performHaptic
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType
import com.example.sharemate.util.PreferencesManager
import com.example.sharemate.ui.theme.*
import com.example.sharemate.R
import androidx.compose.ui.res.stringResource

// ── Local palette ─────────────────────────────────────
private val OrbOrange   = Color(0xFFFF6B2C)
private val OrbYellow   = Color(0xFFFFB347)
private val CardBorder  = Color(0xFF2A2724)
private val GlassPanel  = Color(0xFF201E1C)

@Composable
fun NotificationSettingsScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val toastController = LocalToastController.current
    val scrollState = rememberScrollState()

    // ── Persisted toggle states ──────────────────────────────────────────────
    var notifyExpenses by remember {
        mutableStateOf(PreferencesManager.isNotifyExpenses(context))
    }
    var notifySettlements by remember {
        mutableStateOf(PreferencesManager.isNotifySettlements(context))
    }
    var notifyMembers by remember {
        mutableStateOf(PreferencesManager.isNotifyMembers(context))
    }
    var notifySpaces by remember {
        mutableStateOf(PreferencesManager.isNotifySpaces(context))
    }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDark)) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {

            // ── Header ────────────────────────────────────────────────────────
            NotifSettingsHeader(onBackClick = onBackClick)

            // ── Sections ──────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // ── ACTIVITY NOTIFICATIONS ──────────────────────────────────
                NotifSection(label = stringResource(R.string.activity_notifs_section)) {
                    NotifToggleRow(
                        icon         = Icons.Default.Receipt,
                        iconGradient = listOf(OrbOrange, OrbYellow),
                        label        = stringResource(R.string.expense_activity_label),
                        sub          = stringResource(R.string.expense_activity_desc),
                        checked      = notifyExpenses,
                        onCheckedChange = {
                            notifyExpenses = it
                            PreferencesManager.setNotifyExpenses(context, it)
                            toastController.show(
                                if (it) context.getString(R.string.expense_notifs_enabled) else context.getString(R.string.expense_notifs_disabled),
                                ToastType.SUCCESS
                            )
                        }
                    )
                    NotifDivider()
                    NotifToggleRow(
                        icon         = Icons.Default.CheckCircle,
                        iconGradient = listOf(Color(0xFF66BB6A), Color(0xFF43A047)),
                        label        = stringResource(R.string.settlements_label),
                        sub          = stringResource(R.string.settlements_desc),
                        checked      = notifySettlements,
                        onCheckedChange = {
                            notifySettlements = it
                            PreferencesManager.setNotifySettlements(context, it)
                            toastController.show(
                                if (it) context.getString(R.string.settlements_notifs_enabled) else context.getString(R.string.settlements_notifs_disabled),
                                ToastType.SUCCESS
                            )
                        }
                    )
                }

                // ── SPACE & MEMBER NOTIFICATIONS ────────────────────────────
                NotifSection(label = stringResource(R.string.space_members_section)) {
                    NotifToggleRow(
                        icon         = Icons.Default.PersonAdd,
                        iconGradient = listOf(Color(0xFF64B5F6), Color(0xFF42A5F5)),
                        label        = stringResource(R.string.member_changes_label),
                        sub          = stringResource(R.string.member_changes_desc),
                        checked      = notifyMembers,
                        onCheckedChange = {
                            notifyMembers = it
                            PreferencesManager.setNotifyMembers(context, it)
                            toastController.show(
                                if (it) context.getString(R.string.member_notifs_enabled) else context.getString(R.string.member_notifs_disabled),
                                ToastType.SUCCESS
                            )
                        }
                    )
                    NotifDivider()
                    NotifToggleRow(
                        icon         = Icons.Default.Workspaces,
                        iconGradient = listOf(Color(0xFFBA68C8), Color(0xFF9C27B0)),
                        label        = stringResource(R.string.space_activity_label),
                        sub          = stringResource(R.string.space_activity_desc),
                        checked      = notifySpaces,
                        onCheckedChange = {
                            notifySpaces = it
                            PreferencesManager.setNotifySpaces(context, it)
                            toastController.show(
                                if (it) context.getString(R.string.space_notifs_enabled) else context.getString(R.string.space_notifs_disabled),
                                ToastType.SUCCESS
                            )
                        }
                    )
                }

                // ── INFO SECTION ────────────────────────────────────────────
                NotifSection(label = stringResource(R.string.about_section)) {
                    NotifInfoRow(
                        icon         = Icons.Default.Info,
                        iconGradient = listOf(SoftGray, SoftGray.copy(0.6f)),
                        label        = stringResource(R.string.push_notifs_label),
                        value        = stringResource(R.string.coming_soon_desc)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Header (matching GeneralSettings pattern)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotifSettingsHeader(onBackClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val orbAnim = rememberInfiniteTransition(label = "orb")
    val orbAlpha by orbAnim.animateFloat(
        initialValue  = 0.12f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "oa"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF1A1512),
                            1.0f to BackgroundDark
                        ),
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 500f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-30).dp)
                .background(
                    Brush.radialGradient(listOf(OrbOrange.copy(orbAlpha), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, BackgroundDark)))
        )

        // Back button
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(0.08f))
                .border(1.dp, Color.White.copy(0.1f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null,
                    onClick           = {
                        performHaptic(haptic)
                        onBackClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint     = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        // Title
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.notifications_title),
                fontSize      = 26.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = Color.White,
                letterSpacing = (-0.5).sp
            )
            Text(
                stringResource(R.string.notif_settings_desc),
                fontSize = 13.sp,
                color    = SoftGray.copy(0.55f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Section card (same pattern as GeneralSettings)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotifSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp).height(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(OrbOrange, OrbYellow)))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text          = label,
                fontSize      = 10.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = SoftGray.copy(0.7f),
                letterSpacing = 2.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.4f))
                .clip(RoundedCornerShape(20.dp))
                .background(GlassPanel)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Color.White.copy(0.07f), Color.Transparent, Color.White.copy(0.03f)),
                        start = Offset(0f, 0f), end = Offset(0f, 300f)
                    ),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun NotifDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp, end = 18.dp)
            .height(0.5.dp)
            .background(Color.White.copy(0.05f))
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Toggle row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotifToggleRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    sub: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null
            ) {
                performHaptic(haptic)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(iconGradient.map { it.copy(0.18f) }))
                .border(
                    1.dp,
                    Brush.linearGradient(iconGradient.map { it.copy(0.3f) }),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconGradient.first(), modifier = Modifier.size(19.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF0ECE8))
            Text(sub, fontSize = 12.sp, color = SoftGray.copy(0.6f), modifier = Modifier.padding(top = 1.dp))
        }

        NotifOrbToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Info row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotifInfoRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(iconGradient.map { it.copy(0.18f) }))
                .border(
                    1.dp,
                    Brush.linearGradient(iconGradient.map { it.copy(0.3f) }),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconGradient.first(), modifier = Modifier.size(19.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF0ECE8))
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(Color.White.copy(0.06f))
                .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(50.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                value,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium,
                color      = SoftGray.copy(0.5f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Orb toggle (same style as GeneralSettings)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotifOrbToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val thumbOffsetX by animateDpAsState(
        targetValue   = if (checked) 20.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label         = "thumb"
    )
    val trackAlpha by animateFloatAsState(
        targetValue   = if (checked) 1f else 0f,
        animationSpec = tween(250),
        label         = "track"
    )

    Box(
        modifier = Modifier
            .width(48.dp).height(28.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        OrbOrange.copy(trackAlpha),
                        OrbYellow.copy(trackAlpha * 0.8f)
                    )
                )
            )
            .background(CardBorder.copy(1f - trackAlpha))
            .border(1.dp, Color.White.copy(0.1f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null
            ) {
                performHaptic(haptic)
                onCheckedChange(!checked)
            }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetX)
                .padding(top = 3.dp)
                .size(22.dp)
                .shadow(4.dp, CircleShape, ambientColor = OrbOrange.copy(0.4f))
                .clip(CircleShape)
                .background(
                    if (checked)
                        Brush.radialGradient(listOf(Color.White, Color(0xFFFFF0E0)))
                    else Brush.radialGradient(listOf(SoftGray.copy(0.6f), SoftGray.copy(0.3f)))
                )
        )
    }
}
