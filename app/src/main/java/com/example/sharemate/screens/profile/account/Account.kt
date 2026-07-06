package com.example.sharemate.screens.profile.account

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.sharemate.data.helper.performHaptic
import com.example.sharemate.util.PreferencesManager
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.model.SplitMode
import com.example.sharemate.R
import androidx.compose.ui.res.stringResource

// ── Local palette (mirrors ProfileScreen) ─────────────────────────────────────
private val OrbOrange   = Color(0xFFFF6B2C)
private val OrbYellow   = Color(0xFFFFB347)
private val CardSurface = Color(0xFF1C1A18)
private val CardBorder  = Color(0xFF2A2724)
private val GlassPanel  = Color(0xFF201E1C)
private val DangerRed   = Color(0xFFE05C5C)
private val DangerRedBg = Color(0xFF2A1515)
private val CheckGreen  = Color(0xFF4CAF50)

// ─────────────────────────────────────────────────────────────────────────────
//  PreferencesScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AccountPage(
    onBackClick: () -> Unit,
    loginMethod: String = "Google",
    onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel()
) {
    // ── Local UI state (placeholders — wire to ViewModel later) ───────────────
    val context = LocalContext.current
    val savedMode = remember {
        try { SplitMode.valueOf(PreferencesManager.getSplitMode(context)) } catch (_: Exception) { SplitMode.EQUAL }
    }
    var selectedSplitMode   by remember { mutableStateOf(savedMode) }
    var offlineSyncEnabled  by remember { mutableStateOf(true)  }
    var hapticEnabled       by remember { mutableStateOf(PreferencesManager.isHapticEnabled(context)) }
    var showSignOutDialog   by remember { mutableStateOf(false) }
    var showDeleteDialog    by remember { mutableStateOf(false) }
    val currentUserMail = authViewModel.currentUserEmail

    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDark)) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {

            // ── Header ────────────────────────────────────────────────────────
            PreferencesHeader(onBackClick = onBackClick)

            // ── Sections ──────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // ── ACCOUNT SECURITY ─────────────────────────────────────────
                PrefSection(label = stringResource(R.string.account_security_section)) {
                    LoginMethodRow(loginMethod = loginMethod, currentUserMail = currentUserMail)
                }

                // ── SPLIT BEHAVIOUR ───────────────────────────────────────────
                PrefSection(label = stringResource(R.string.split_behaviour_section)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SplitMode.entries.forEachIndexed { index, mode ->
                            SplitModeCard(
                                mode       = mode,
                                isSelected = selectedSplitMode == mode,
                                isDefault  = mode == SplitMode.EQUAL,
                                onClick    = {
                                    selectedSplitMode = mode
                                    PreferencesManager.setSplitMode(context, mode.name)
                                }
                            )
                            if (index < SplitMode.entries.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(Color.White.copy(0.05f))
                                )
                            }
                        }
                    }
                }

                // ── OFFLINE & SYNC ────────────────────────────────────────────
                PrefSection(label = stringResource(R.string.offline_sync_section)) {
                    ToggleRow(
                        icon         = Icons.Default.CloudOff,
                        iconGradient = listOf(Color(0xFF64B5F6), Color(0xFF42A5F5)),
                        label        = stringResource(R.string.allow_offline_entries_label),
                        sub          = stringResource(R.string.allow_offline_entries_desc),
                        checked      = offlineSyncEnabled,
                        onCheckedChange = { offlineSyncEnabled = it }
                    )
                }

                // ── PREFERENCES ───────────────────────────────────────────────
                PrefSection(label = stringResource(R.string.preferences_section)) {
                    ToggleRow(
                        icon         = Icons.Default.Vibration,
                        iconGradient = listOf(Color(0xFFBA68C8), Color(0xFF9C27B0)),
                        label        = stringResource(R.string.haptic_feedback_label),
                        sub          = stringResource(R.string.haptic_feedback_desc),
                        checked      = hapticEnabled,
                        onCheckedChange = { 
                            hapticEnabled = it 
                            PreferencesManager.setHapticEnabled(context, it)
                        }
                    )
                }

                // ── DANGER ZONE ───────────────────────────────────────────────
                DangerZoneSection(
                    onSignOutClick   = { showSignOutDialog = true },
                    onDeleteClick    = { showDeleteDialog  = true }
                )
            }
        }
    }

    // ── Sign-out dialog ───────────────────────────────────────────────────────
    if (showSignOutDialog) {
        DestructiveDialog(
            icon        = Icons.AutoMirrored.Filled.Logout,
            title       = stringResource(R.string.sign_out_dialog_title),
            body        = stringResource(R.string.sign_out_dialog_body),
            confirmText = stringResource(R.string.sign_out_label),
            onConfirm   = { showSignOutDialog = false; onSignOut() },
            onDismiss   = { showSignOutDialog = false }
        )
    }

    // ── Delete account dialog ─────────────────────────────────────────────────
    if (showDeleteDialog) {
        DestructiveDialog(
            icon        = Icons.Default.DeleteForever,
            title       = stringResource(R.string.delete_account_dialog_title),
            body        = stringResource(R.string.delete_account_dialog_body),
            confirmText = stringResource(R.string.delete_forever_btn),
            onConfirm   = { showDeleteDialog = false; onDeleteAccount() },
            onDismiss   = { showDeleteDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Header  –  same visual language as ProfileHeroBanner but compact
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PreferencesHeader(onBackClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val orbAnim  = rememberInfiniteTransition(label = "orb")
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
        // Background gradient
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

        // Ambient orb top-right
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

        // Fade to background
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

        // Title block
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        ) {

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.preferences_title),
                fontSize      = 26.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = Color.White,
                letterSpacing = (-0.5).sp
            )
            Text(
                stringResource(R.string.preferences_desc),
                fontSize = 13.sp,
                color    = SoftGray.copy(0.55f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PrefSection  –  glass card with label (reuses same visual style)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PrefSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Section label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier          = Modifier.padding(start = 6.dp)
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

        // Card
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

// ─────────────────────────────────────────────────────────────────────────────
//  LoginMethodRow  –  read-only, shows provider badge
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LoginMethodRow(loginMethod: String, currentUserMail: String?) {
    val isGoogle = loginMethod.lowercase() == "google"
    val gradientColors = if (isGoogle)
        listOf(Color(0xFF4285F4), Color(0xFF34A853))
    else
        listOf(OrbOrange, OrbYellow)
    val methodIconRes = if (isGoogle) com.example.sharemate.R.drawable.google_logo else com.example.sharemate.R.drawable.gmail_icon

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Icon badge
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(gradientColors.map { it.copy(0.18f) }))
                .border(
                    1.dp,
                    Brush.linearGradient(gradientColors.map { it.copy(0.35f) }),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = methodIconRes),
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.login_method_label),
                fontSize   = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color      = Color(0xFFF0ECE8)
            )
            Text(
                text = currentUserMail ?: "",
                fontSize = 12.sp,
                color    = SoftGray.copy(0.6f)
            )
        }

        // Provider pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(Brush.linearGradient(gradientColors.map { it.copy(0.15f) }))
                .border(
                    1.dp,
                    Brush.linearGradient(gradientColors.map { it.copy(0.4f) }),
                    RoundedCornerShape(50.dp)
                )
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                loginMethod,
                color      = gradientColors.first(),
                fontSize   = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SplitModeCard  –  radio-style tile with animated selection ring
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SplitModeCard(
    mode: SplitMode,
    isSelected: Boolean,
    isDefault: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val bgAlpha    by animateFloatAsState(if (isSelected) 1f else 0f, tween(250), label = "bg")
    val iconScale  by animateFloatAsState(if (isSelected) 1.1f else 1f, spring(), label = "ic")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OrbOrange.copy(bgAlpha * 0.07f))
            .clickable(interactionSource = interactionSource, indication = null, onClick = {
                performHaptic(haptic)
                onClick()
            })
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Animated radio circle
        Box(
            modifier         = Modifier.size(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                // Outer ring
                drawCircle(
                    color  = if (isSelected) OrbOrange else Color.White.copy(0.15f),
                    radius = size.minDimension / 2 - 1f,
                    style  = Stroke(if (isSelected) 2.5f else 1.5f)
                )
                // Inner fill dot
                if (isSelected) {
                    drawCircle(
                        brush  = Brush.radialGradient(listOf(OrbOrange, OrbYellow)),
                        radius = size.minDimension / 4
                    )
                }
            }
        }

        // Icon badge
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(iconScale)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isSelected)
                        Brush.linearGradient(listOf(OrbOrange.copy(0.25f), OrbYellow.copy(0.15f)))
                    else Brush.linearGradient(listOf(CardSurface, CardSurface))
                )
                .border(
                    1.dp,
                    if (isSelected)
                        Brush.linearGradient(listOf(OrbOrange.copy(0.5f), OrbYellow.copy(0.3f)))
                    else Brush.linearGradient(listOf(CardBorder, CardBorder)),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                mode.icon,
                null,
                tint     = if (isSelected) OrbOrange else SoftGray.copy(0.5f),
                modifier = Modifier.size(17.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    mode.label,
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = if (isSelected) Color.White else Color(0xFFB0A89E)
                )
                if (isDefault) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(OrbOrange.copy(0.15f))
                            .border(1.dp, OrbOrange.copy(0.3f), RoundedCornerShape(50.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "DEFAULT",
                            color         = OrbOrange,
                            fontSize      = 9.sp,
                            fontWeight    = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
            Text(
                mode.description,
                fontSize = 11.sp,
                color    = SoftGray.copy(0.45f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  ToggleRow  –  icon badge + label + custom animated switch
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ToggleRow(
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
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Icon badge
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
            Text(sub,   fontSize = 12.sp, color = SoftGray.copy(0.6f), modifier = Modifier.padding(top = 1.dp))
        }

        // Custom animated toggle
        OrbToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  OrbToggle  –  custom orange gradient switch thumb
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun OrbToggle(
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

// ─────────────────────────────────────────────────────────────────────────────
//  DangerZoneSection  –  red-tinted card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun DangerZoneSection(
    onSignOutClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Section label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier          = Modifier.padding(start = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp).height(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(DangerRed, Color(0xFFFF8A80))))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "DANGER ZONE",
                fontSize      = 10.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = DangerRed.copy(0.8f),
                letterSpacing = 2.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = DangerRed.copy(0.15f))
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1E1515))
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(DangerRed.copy(0.25f), DangerRed.copy(0.05f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 300f)
                    ),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Column {
                // Sign out
                DangerRow(
                    icon    = Icons.AutoMirrored.Filled.Logout,
                    label   = "Sign Out",
                    sub     = "Return to the sign-in screen",
                    onClick = onSignOutClick,
                    tintColor = DangerRed.copy(0.85f)
                )

                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 70.dp, end = 18.dp)
                        .height(0.5.dp)
                        .background(DangerRed.copy(0.12f))
                )

                // Delete account
                DangerRow(
                    icon      = Icons.Default.DeleteForever,
                    label     = "Delete Account",
                    sub       = "Permanently erase all your data",
                    onClick   = onDeleteClick,
                    tintColor = DangerRed
                )
            }
        }
    }
}

@Composable
private fun DangerRow(
    icon: ImageVector,
    label: String,
    sub: String,
    tintColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bgAlpha by animateFloatAsState(if (isPressed) 1f else 0f, tween(120), label = "dbg")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tintColor.copy(bgAlpha * 0.07f))
            .clickable(interactionSource = interactionSource, indication = null, onClick = {
                performHaptic(haptic)
                onClick()
            })
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tintColor.copy(0.12f))
                .border(1.dp, tintColor.copy(0.25f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tintColor, modifier = Modifier.size(19.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = tintColor)
            Text(sub, fontSize = 12.sp, color = tintColor.copy(0.5f), modifier = Modifier.padding(top = 1.dp))
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tintColor.copy(0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ChevronRight, null, tint = tintColor.copy(0.5f), modifier = Modifier.size(16.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DestructiveDialog  –  reusable for Sign Out & Delete Account
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun DestructiveDialog(
    icon: ImageVector,
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = GlassPanel,
        shape            = RoundedCornerShape(28.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DangerRedBg)
                    .border(1.dp, DangerRed.copy(0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = DangerRed, modifier = Modifier.size(26.dp))
            }
        },
        title = {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                color      = Color.White,
                textAlign  = TextAlign.Center,
                modifier   = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(body, fontSize = 14.sp, color = SoftGray, textAlign = TextAlign.Center)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape   = RoundedCornerShape(14.dp),
                colors  = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoftGray)
            }
        }
    )
}