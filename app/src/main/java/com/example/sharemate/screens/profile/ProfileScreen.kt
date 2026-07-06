package com.example.sharemate.screens.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.util.PreferencesManager
import com.example.sharemate.ui.components.AvatarConstants
import com.example.sharemate.ui.theme.*
import com.example.sharemate.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalHapticFeedback

// ── Local palette ─────────────────────────────────────────────────────────────
private val OrbOrange    = Color(0xFFFF6B2C)
private val OrbYellow    = Color(0xFFFFB347)
private val CardSurface  = Color(0xFF1C1A18)
private val CardBorder   = Color(0xFF2A2724)
private val GlassPanel   = Color(0xFF201E1C)
private val DangerRed    = Color(0xFFE05C5C)
private val DangerRedBg  = Color(0xFF2A1515)
private val CheckGreen   = Color(0xFF4CAF50)
private val LightBlueIc  = Color(0xFF64B5F6)

// ─────────────────────────────────────────────────────────────────────────────
//  ProfileScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onPrivacyClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onGeneralSettingsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onFriendsClick: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel()
) {
    val displayName       by authViewModel.currentUserDisplayName.collectAsStateWithLifecycle()
    val accountName       by authViewModel.accountName.collectAsStateWithLifecycle()
    val selectedAvatarUrl by authViewModel.avatarUrl.collectAsStateWithLifecycle()
    val isLoading         by authViewModel.isSaving.collectAsStateWithLifecycle()



    var showEditSheet      by remember { mutableStateOf(false) }
    var showThemeSheet     by remember { mutableStateOf(false) }
    var showSignOutDialog  by remember { mutableStateOf(false) }
    var showAboutDialog    by remember { mutableStateOf(false) }
    var showHelpDialog     by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    // Parallax: how far the user has scrolled (used to shift hero orb)
    val scrollPx = scrollState.value.toFloat()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {

            // ── Hero banner ───────────────────────────────────────────────────
            ProfileHeroBanner(
                displayName       = displayName ?: "ShareMate User",
                accountName       = accountName ?: "",
                userId            = authViewModel.currentUserId,
                avatarUrl         = selectedAvatarUrl,
                scrollPx          = scrollPx,
                onBackClick       = onBackClick,
                onEditClick       = { showEditSheet = true }
            )

            // ── Body ──────────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {



                // App
                MenuSection(label = "APP") {
                    MenuRow(
                        icon        = Icons.Default.Group,
                        iconGradient = listOf(Color(0xFF7C4DFF), Color(0xFFB388FF)),
                        label       = "Friends",
                        sub         = "Find & manage friends",
                        onClick     = onFriendsClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon        = Icons.Default.Notifications,
                        iconGradient = listOf(OrbYellow, Color(0xFFFFD54F)),
                        label       = "Notifications",
                        sub         = "Reminders & updates",
                        onClick     = onNotificationsClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon        = Icons.Default.Palette,
                        iconGradient = listOf(Color(0xFFBA68C8), Color(0xFF9C27B0)),
                        label       = "Appearance",
                        sub         = "Theme & display",
                        onClick     = { showThemeSheet = true }
                    )
                }

                // SETTING
                MenuSection(label = "SETTING") {
                    MenuRow(
                        icon        = Icons.Default.Person,
                        iconGradient = listOf(LightBlueIc, Color(0xFF42A5F5)),
                        label       = "Account Setting",
                        sub         = "Manage your account",
                        onClick     = onAccountClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon        = Icons.Default.Settings,
                        iconGradient = listOf(Color(0xFF78909C), Color(0xFF546E7A)),
                        label       = "General Settings",
                        sub         = "Language, currency & more",
                        onClick     = onGeneralSettingsClick
                    )
                }

                // Support
                MenuSection(label = "SUPPORT") {
                    MenuRow(
                        icon        = Icons.Default.Lock,
                        iconGradient = listOf(OrbOrange, OrbYellow),
                        label       = "Privacy & Policy",
                        sub         = "Data & visibility info",
                        onClick     = onPrivacyClick
                    )
                    MenuRow(
                        icon        = Icons.Default.HelpOutline,
                        iconGradient = listOf(Color(0xFF4DB6AC), Color(0xFF26A69A)),
                        label       = "Help & FAQ",
                        onClick     = { showHelpDialog = true }
                    )
                    MenuDivider()
                    MenuRow(
                        icon        = Icons.Default.Info,
                        iconGradient = listOf(SoftGray, SoftGray.copy(0.6f)),
                        label       = "About ShareMate",
                        sub         = "Version 1.0.0",
                        onClick     = { showAboutDialog = true }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))


            }
        }
    }

    // ── Edit sheet ────────────────────────────────────────────────────────────
    if (showEditSheet) {
        ModalBottomSheet(
            onDismissRequest  = { showEditSheet = false },
            sheetState        = sheetState,
            containerColor    = Color(0xFF141210),
            shape             = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle        = null
        ) {
            EditProfileSheet(
                authViewModel      = authViewModel,
                currentDisplayName = displayName ?: "",
                currentAccountName = accountName ?: "",
                currentAvatarUrl   = selectedAvatarUrl,
                isLoading          = isLoading,
                onDismiss          = { showEditSheet = false }
            )
        }
    }

    // ── Sign-out dialog ───────────────────────────────────────────────────────
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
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
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        null,
                        tint     = DangerRed,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    "Sign Out?",
                    fontWeight = FontWeight.Bold,
                    color      = Color.White,
                    textAlign  = TextAlign.Center,
                    modifier   = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    "You'll be returned to the sign-in screen. Your spaces and data stay safe.",
                    fontSize  = 14.sp,
                    color     = SoftGray,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showSignOutDialog = false; authViewModel.signOut() },
                    shape   = RoundedCornerShape(14.dp),
                    colors  = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = SoftGray)
                }
            }
        )
    }

    // ── About dialog ──────────────────────────────────────────────────────────
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = GlassPanel,
            shape = RoundedCornerShape(28.dp),
            title = { Text("About ShareMate", color = Color.White) },
            text = {
                Text(
                    "ShareMate is a modern expense sharing app designed for speed and simplicity.\n\nVersion 1.0.0 (Build 42)\nDeveloped with ❤️ by ShareMate Team.",
                    color = SoftGray
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = OrbOrange)
                }
            }
        )
    }

    // ── Help dialog ───────────────────────────────────────────────────────────
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = GlassPanel,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Help & FAQ", color = Color.White) },
            text = {
                Text(
                    "Need help? You can find our full documentation and support on our website.\n\nCommon Questions:\n- How to create a space?\n- How to invite friends?\n- How to settle up?",
                    color = SoftGray
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("OK", color = OrbOrange)
                }
            }
        )
    }

    // ── Theme selection sheet ─────────────────────────────────────────────────
    if (showThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF141210),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            ThemeSelectionSheet(
                onDismiss = { showThemeSheet = false }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Theme Selection Sheet
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ThemeSelectionSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentTheme = remember { PreferencesManager.getThemeMode(context) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = 40.dp)
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp).height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(0.1f))
        )
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Appearance",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "Choose how ShareMate looks on your device",
            fontSize = 12.sp,
            color = SoftGray.copy(0.5f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        val options = listOf(
            Triple("SYSTEM", "System Default", Icons.Default.Settings),
            Triple("LIGHT", "Light Mode", Icons.Default.LightMode),
            Triple("DARK", "Dark Mode", Icons.Default.DarkMode)
        )

        options.forEach { (mode, label, icon) ->
            val isSelected = currentTheme == mode
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) OrbOrange.copy(0.1f) else Color.Transparent)
                    .clickable {
                        com.example.sharemate.data.helper.performHaptic(haptic)
                        PreferencesManager.setThemeMode(context, mode)
                        // Trigger theme change
                        when (mode) {
                            "LIGHT" -> androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO)
                            "DARK" -> androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES)
                            else -> androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                        }
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) OrbOrange.copy(0.2f) else Color.White.copy(0.05f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            null,
                            tint = if (isSelected) OrbOrange else SoftGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        fontSize = 16.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Color.White else SoftGray
                    )

                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            null,
                            tint = OrbOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Hero Banner  –  mesh gradient background + avatar + name
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ProfileHeroBanner(
    displayName: String,
    accountName: String,
    userId: String?,
    avatarUrl: String?,
    scrollPx: Float,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    // Pulsing orb
    val orbAnim  = rememberInfiniteTransition(label = "orb")
    val orbAlpha by orbAnim.animateFloat(
        initialValue = 0.18f, targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "oa"
    )
    val orbScale by orbAnim.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "os"
    )

    // Rotating ring on avatar
    val ringRot by orbAnim.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "rr"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        // ── Mesh gradient background ──────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF1A1512),
                            0.5f to Color(0xFF211A14),
                            1.0f to BackgroundDark
                        ),
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 900f)
                    )
                )
        )

        // ── Ambient orb (parallax with scroll) ────────────────────────────────
        Box(
            modifier = Modifier
                .size((280 * orbScale).dp)
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-scrollPx * 0.15f).dp)
                .background(
                    Brush.radialGradient(listOf(OrbOrange.copy(orbAlpha), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.CenterStart)
                .offset(x = (-50).dp, y = 20.dp)
                .background(
                    Brush.radialGradient(listOf(OrbYellow.copy(orbAlpha * 0.5f), Color.Transparent)),
                    CircleShape
                )
        )

        // ── Diagonal line accent ──────────────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                brush = Brush.linearGradient(
                    listOf(OrbOrange.copy(0.10f), Color.Transparent),
                    start = Offset(0f, size.height * 0.4f),
                    end   = Offset(size.width * 0.7f, size.height)
                ),
                start       = Offset(0f, size.height * 0.4f),
                end         = Offset(size.width * 0.7f, size.height),
                strokeWidth = 1f
            )
        }

        // ── Fade to background at bottom ──────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, BackgroundDark))
                )
        )

        // ── Back button ───────────────────────────────────────────────────────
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
                    indication = null,
                    onClick = onBackClick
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

        // ── Avatar + identity (bottom of hero) ────────────────────────────────
        Column(
            modifier            = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar with rotating ring
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp)) {
                // Outer glow
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            Brush.radialGradient(listOf(OrbOrange.copy(0.25f), Color.Transparent)),
                            CircleShape
                        )
                )
                // Rotating sweep ring
                Canvas(modifier = Modifier.size(92.dp).rotate(ringRot)) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                OrbOrange.copy(0.3f),
                                OrbYellow.copy(0.9f),
                                OrbOrange,
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension / 2 - 1.5f,
                        style  = Stroke(3f)
                    )
                }
                // Avatar image
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(GlassPanel)
                        .border(3.dp, CardBorder, CircleShape)
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(avatarUrl).crossfade(true).build(),
                            contentDescription  = "Avatar",
                            contentScale        = ContentScale.Crop,
                            modifier            = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(OrbOrange, OrbYellow))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                displayName.take(1).uppercase(),
                                fontSize   = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color      = Color.Black
                            )
                        }
                    }
                }
                // Edit badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(28.dp)
                        .shadow(8.dp, CircleShape, ambientColor = OrbOrange.copy(0.4f))
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(OrbOrange, OrbYellow)))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onEditClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Edit,
                        null,
                        tint     = Color.Black,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Display name
            Text(
                text       = displayName,
                fontSize   = 22.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.White,
                letterSpacing = (-0.3).sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            // @handle + UID row
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (accountName.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(OrbOrange.copy(0.15f))
                            .border(1.dp, OrbOrange.copy(0.3f), RoundedCornerShape(50.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "@$accountName",
                            color      = OrbOrange,
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (userId != null) {
                    val shortId = if (userId.length > 8) userId.take(8) + "…" else userId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.White.copy(0.06f))
                            .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(50.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { clipboardManager.setText(AnnotatedString(userId)) }
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                null,
                                tint     = SoftGray.copy(0.6f),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                "UID $shortId",
                                color    = SoftGray.copy(0.6f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  MenuSection  –  glass panel with gradient-left-border accent
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MenuSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Section label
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

        // Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation    = 8.dp,
                    shape        = RoundedCornerShape(20.dp),
                    ambientColor = Color.Black.copy(0.4f)
                )
                .clip(RoundedCornerShape(20.dp))
                .background(GlassPanel)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(0.07f),
                            Color.Transparent,
                            Color.White.copy(0.03f)
                        ),
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 300f)
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            Column(content = content)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  MenuRow  –  icon gradient pill + press-scale micro-interaction
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MenuRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    sub: String? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bgAlpha by animateFloatAsState(
        targetValue      = if (isPressed) 1f else 0f,
        animationSpec    = tween(120),
        label            = "rowBg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(OrbOrange.copy(bgAlpha * 0.05f))
            .clickable(
                interactionSource = interactionSource,
                indication        = null,
                onClick           = onClick
            )
            .padding(horizontal = 18.dp, vertical = 15.dp)
    ) {
        Row(
            verticalAlignment    = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Gradient icon badge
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
                Icon(
                    icon,
                    null,
                    tint     = iconGradient.first(),
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    fontSize      = 15.sp,
                    fontWeight    = FontWeight.SemiBold,
                    color         = Color(0xFFF0ECE8)
                )
                if (sub != null) {
                    Text(
                        sub,
                        fontSize = 12.sp,
                        color    = SoftGray.copy(0.6f),
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }

            // Arrow
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.05f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    null,
                    tint     = SoftGray.copy(0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp, end = 18.dp)
            .height(0.5.dp)
            .background(Color.White.copy(0.06f))
    )
}


// ─────────────────────────────────────────────────────────────────────────────
//  Edit Profile Bottom Sheet  –  premium redesign
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun EditProfileSheet(
    authViewModel: AuthViewModel,
    currentDisplayName: String,
    currentAccountName: String,
    currentAvatarUrl: String?,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    var editDisplayName        by remember { mutableStateOf(currentDisplayName) }
    var editAccountName        by remember { mutableStateOf(currentAccountName) }
    var editAvatarUrl          by remember { mutableStateOf(currentAvatarUrl ?: "") }
    var errorMsg               by remember { mutableStateOf<String?>(null) }
    var isCheckingAvailability by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    // Shimmer on save button
    val shimmer  = rememberInfiniteTransition(label = "sh")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -400f, targetValue = 400f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label         = "sx"
    )
    val pulse by shimmer.animateFloat(
        initialValue  = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "p"
    )
    val busy = isLoading || isCheckingAvailability
    val scrollState = rememberScrollState()
    val toastController = com.example.sharemate.ui.components.LocalToastController.current

    Box(modifier = Modifier.fillMaxWidth().wrapContentHeight()) {

        // Shadow depth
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
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 800f)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(OrbOrange.copy(0.45f), OrbOrange.copy(0.08f), Color.Transparent),
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 180f)
                    ),
                    RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 40.dp)
        ) {

            // Drag handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp).height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.1f))
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Header row
            Row(
                modifier             = Modifier.fillMaxWidth(),
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        stringResource(R.string.edit_profile_title),
                        fontSize   = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color      = Color.White
                    )
                    Text(
                        stringResource(R.string.changes_save_immediately),
                        fontSize = 12.sp,
                        color    = SoftGray.copy(0.5f)
                    )
                }
                // Current avatar mini preview
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassPanel)
                        .border(2.dp, OrbOrange.copy(0.5f), CircleShape)
                ) {
                    if (editAvatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(editAvatarUrl).crossfade(true).build(),
                            contentDescription = null,
                            contentScale       = ContentScale.Crop,
                            modifier           = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Brush.linearGradient(listOf(OrbOrange, OrbYellow))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                editDisplayName.take(1).uppercase(),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Avatar picker
            SectionLabel(stringResource(R.string.choose_avatar_label))
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarConstants.avatarList.chunked(5).forEach { row ->
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { url ->
                            val isSelected = url == editAvatarUrl
                            val borderAnim by animateDpAsState(
                                targetValue   = if (isSelected) 2.5.dp else 0.dp,
                                animationSpec = spring(), label = "av_border"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f).aspectRatio(1f)
                                    .shadow(
                                        if (isSelected) 10.dp else 0.dp, CircleShape,
                                        ambientColor = OrbOrange.copy(0.4f)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected)
                                            Brush.linearGradient(listOf(OrbOrange, OrbYellow))
                                        else Brush.linearGradient(listOf(GlassPanel, GlassPanel))
                                    )
                                    .padding(borderAnim)
                                    .clip(CircleShape)
                                    .clickable { editAvatarUrl = url }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(url).crossfade(true).build(),
                                    contentDescription = null,
                                    contentScale       = ContentScale.Crop,
                                    modifier           = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }
                        }
                        repeat(5 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Display name field
            SectionLabel(stringResource(R.string.display_name_label))
            Spacer(modifier = Modifier.height(8.dp))
            SheetInputField(
                value        = editDisplayName,
                onValueChange = {
                    if (it.length <= 30) { editDisplayName = it; errorMsg = null }
                },
                placeholder  = stringResource(R.string.your_full_name_hint),
                icon         = Icons.Default.Badge,
                maxLen       = 30,
                currentLen   = editDisplayName.length,
                onDone       = { keyboardController?.hide() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Account name field
            SectionLabel(stringResource(R.string.account_name_label))
            Spacer(modifier = Modifier.height(8.dp))
            SheetInputField(
                value         = editAccountName,
                onValueChange = {
                    if (it.length <= 25 && it.none { c -> c.isWhitespace() }) {
                        editAccountName = it; errorMsg = null
                    }
                },
                placeholder   = stringResource(R.string.your_handle_hint),
                prefix        = "@",
                icon          = Icons.Default.AlternateEmail,
                maxLen        = 25,
                currentLen    = editAccountName.length,
                onDone        = { keyboardController?.hide() }
            )

            // Error
            AnimatedVisibility(
                visible = errorMsg != null,
                enter   = fadeIn(tween(200)) + expandVertically(),
                exit    = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DangerRed.copy(0.1f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, null, tint = DangerRed, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(errorMsg ?: "", color = DangerRed, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Save button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(
                        elevation    = if (!busy) 20.dp else 0.dp,
                        shape        = RoundedCornerShape(18.dp),
                        ambientColor = OrbOrange.copy(if (!busy) pulse * 0.5f else 0f),
                        spotColor    = OrbOrange.copy(if (!busy) pulse * 0.5f else 0f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (!busy)
                            Brush.linearGradient(
                                listOf(OrbOrange, OrbYellow, OrbOrange),
                                start = Offset(0f, 0f),
                                end   = Offset(700f, 0f)
                            )
                        else Brush.linearGradient(listOf(GlassPanel, CardSurface))
                    )
                    .clickable(enabled = !busy) {
                        keyboardController?.hide()
                        errorMsg = null
                        val newDisplay = editDisplayName.trim()
                        val newAccount = editAccountName.trim().lowercase()

                        when {
                            newDisplay.isBlank() -> { errorMsg = context.getString(R.string.err_display_name_empty); return@clickable }
                            newAccount.isBlank()  -> { errorMsg = context.getString(R.string.err_account_name_empty); return@clickable }
                            newAccount.length < 3 -> { errorMsg = context.getString(R.string.err_account_name_length); return@clickable }
                        }
                        if (newAccount == currentAccountName) {
                            authViewModel.updateProfile(
                                displayName = newDisplay,
                                accountName = newAccount,
                                avatarUrl   = editAvatarUrl.ifBlank { null },
                                onSuccess   = { 
                                    onDismiss()
                                    toastController.show(context.getString(R.string.profile_updated_msg), com.example.sharemate.ui.components.ToastType.SUCCESS)
                                },
                                onError     = { errorMsg = it }
                            )
                        } else {
                            isCheckingAvailability = true
                            authViewModel.checkAccountNameAvailability(newAccount) { available ->
                                isCheckingAvailability = false
                                if (available) {
                                    authViewModel.updateProfile(
                                        displayName = newDisplay,
                                        accountName = newAccount,
                                        avatarUrl   = editAvatarUrl.ifBlank { null },
                                        onSuccess   = { 
                                            onDismiss()
                                            toastController.show(context.getString(R.string.profile_updated_msg), com.example.sharemate.ui.components.ToastType.SUCCESS)
                                        },
                                        onError     = { errorMsg = it }
                                    )
                                } else {
                                    errorMsg = context.getString(R.string.err_account_taken, newAccount)
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Shimmer sweep
                if (!busy) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(0.18f), Color.Transparent),
                                start = Offset(shimmerX, 0f),
                                end   = Offset(shimmerX + 240f, 58f)
                            )
                        )
                    )
                }
                if (busy) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color       = SoftGray.copy(0.5f)
                        )
                        Text(
                            if (isCheckingAvailability) stringResource(R.string.checking_availability) else stringResource(R.string.saving_changes),
                            color      = SoftGray.copy(0.5f),
                            fontSize   = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            null,
                            tint     = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.save_changes),
                            color      = Color.Black,
                            fontSize   = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Sheet helpers
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SectionLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp).height(12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(OrbOrange, OrbYellow)))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text,
            fontSize      = 11.sp,
            fontWeight    = FontWeight.ExtraBold,
            color         = SoftGray.copy(0.7f),
            letterSpacing = 1.5.sp
        )
    }
}

@Composable
private fun SheetInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    maxLen: Int,
    currentLen: Int,
    prefix: String? = null,
    onDone: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderBrush = if (isFocused)
        Brush.linearGradient(listOf(OrbOrange, OrbYellow, OrbOrange), Offset(0f,0f), Offset(400f,0f))
    else
        Brush.linearGradient(listOf(CardBorder, CardBorder))

    val glowDp by animateDpAsState(if (isFocused) 14.dp else 0.dp, label = "fieldGlow")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(glowDp, RoundedCornerShape(16.dp), ambientColor = OrbOrange.copy(0.25f))
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, borderBrush, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp)   // ← single, tight padding
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, null,
                tint     = if (isFocused) OrbOrange else SoftGray.copy(0.5f),
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            if (prefix != null) {
                Text(prefix, color = OrbOrange, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(2.dp))
            }
            // BasicTextField — no internal padding or min-height imposed by Material
            BasicTextField(
                value         = value,
                onValueChange = onValueChange,
                modifier      = Modifier
                    .weight(1f)
                    .onFocusChanged { isFocused = it.isFocused },
                singleLine    = true,
                textStyle     = LocalTextStyle.current.copy(
                    color      = Color.White,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush   = SolidColor(OrbOrange),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(placeholder, color = SoftGray.copy(0.3f), fontSize = 15.sp)
                        }
                        inner()
                    }
                }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("$currentLen/$maxLen", color = SoftGray.copy(0.35f), fontSize = 11.sp)
        }
    }
}

// Keep UserAvatarDisplay public for reuse across other screens
@Composable
fun UserAvatarDisplay(
    avatarUrl: String?,
    displayName: String,
    size: Int = 56,
    modifier: Modifier = Modifier
) {
    val sizeDp = size.dp
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .border(2.dp, OrbOrange.copy(0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(avatarUrl).crossfade(true).build(),
                contentDescription = "Avatar",
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(OrbOrange, OrbYellow))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    displayName.take(1).uppercase(),
                    fontSize   = (size / 2.5f).sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.Black
                )
            }
        }
    }
}

