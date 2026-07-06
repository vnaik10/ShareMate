package com.example.sharemate.screens.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.res.stringResource
import com.example.sharemate.R
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.ui.components.AvatarConstants
import com.example.sharemate.ui.theme.*
import kotlinx.coroutines.delay

// ── Local theme tokens (mirrors the app palette) ───────────────────────────────
private val OrbOrange   = Color(0xFFFF6B2C)
private val OrbYellow   = Color(0xFFFFB347)
private val CardSurface = Color(0xFF1E1C1A)
private val CardBorder  = Color(0xFF2E2B28)
private val InputSurface = Color(0xFF252320)
private val CheckGreen  = Color(0xFF4CAF50)

// ─────────────────────────────────────────────────────────────────────────────
//  UsernameSetupScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsernameSetupScreen(
    authViewModel: AuthViewModel,
    onUsernameSet: () -> Unit
) {
    val context = LocalContext.current
    val displayNameFromVm by authViewModel.currentUserDisplayName.collectAsState()
    val toastController = com.example.sharemate.ui.components.LocalToastController.current

    var accountName    by remember { mutableStateOf("") }
    var displayName    by remember { mutableStateOf("") }
    var isEditingName  by remember { mutableStateOf(false) }

    LaunchedEffect(displayNameFromVm) {
        if (displayName.isEmpty() && !displayNameFromVm.isNullOrEmpty())
            displayName = displayNameFromVm!!
    }

    var availabilityState by remember { mutableStateOf(AvailabilityState.IDLE) }
    var isSaving          by remember { mutableStateOf(false) }
    var errorMessage      by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedAvatar by remember { mutableStateOf(AvatarConstants.avatarList.random()) }
    var showAvatarSheet by remember { mutableStateOf(false) }

    // Staggered entrance
    var wave1 by remember { mutableStateOf(false) }
    var wave2 by remember { mutableStateOf(false) }
    var wave3 by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100); wave1 = true
        delay(150); wave2 = true
        delay(150); wave3 = true
    }

    LaunchedEffect(accountName) {
        if (accountName.length < 3) { availabilityState = AvailabilityState.IDLE; return@LaunchedEffect }
        delay(600)
        availabilityState = AvailabilityState.CHECKING
        authViewModel.checkAccountNameAvailability(accountName) { available ->
            availabilityState = if (available) AvailabilityState.AVAILABLE else AvailabilityState.TAKEN
        }
    }

    // ── Ambient orb pulse ─────────────────────────────────────────────────────
    val orbAnim  = rememberInfiniteTransition(label = "orb")
    val orbScale by orbAnim.animateFloat(
        initialValue = 0.88f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "os"
    )
    val orbAlpha by orbAnim.animateFloat(
        initialValue = 0.12f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "oa"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .imePadding()
    ) {

        // ── Top ambient orb ───────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .size((320 * orbScale).dp)
                .align(Alignment.TopCenter)
                .offset(y = (-60).dp)
                .background(
                    Brush.radialGradient(
                        listOf(OrbOrange.copy(orbAlpha), Color.Transparent)
                    ), CircleShape
                )
        )

        // ── Bottom ambient orb ────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-60).dp, y = 60.dp)
                .background(
                    Brush.radialGradient(
                        listOf(OrbYellow.copy(orbAlpha * 0.6f), Color.Transparent)
                    ), CircleShape
                )
        )

        // ── Diagonal accent line ──────────────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                brush = Brush.linearGradient(
                    listOf(OrbOrange.copy(0.06f), Color.Transparent),
                    start = Offset(0f, size.height * 0.2f),
                    end = Offset(size.width, size.height * 0.6f)
                ),
                start = Offset(0f, size.height * 0.2f),
                end = Offset(size.width, size.height * 0.6f),
                strokeWidth = 1.5f
            )
        }

        // ── Scrollable content ────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(48.dp))

            // ── App label ─────────────────────────────────────────────────────
            SlideReveal(visible = wave1, offsetY = -24) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(OrbOrange)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.app_name).uppercase(),
                        color = OrbOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(OrbOrange)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ── Avatar hero ───────────────────────────────────────────────────
            SlideReveal(visible = wave1, offsetY = -32) {
                AvatarHero(
                    selectedAvatar = selectedAvatar,
                    onClick = { showAvatarSheet = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Display name section ──────────────────────────────────────────
            SlideReveal(visible = wave1, offsetY = -20) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isEditingName) {
                        InlineNameEditor(
                            value = displayName,
                            onValueChange = { displayName = it; errorMessage = null },
                            onDone = { isEditingName = false; keyboardController?.hide() }
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayName.ifBlank { stringResource(R.string.your_name_placeholder) },
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(InputSurface)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { isEditingName = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.edit_name_desc),
                                    tint = SoftGray,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.set_unique_account_name),
                        color = SoftGray.copy(0.55f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // ── Account name card ─────────────────────────────────────────────
            SlideReveal(visible = wave2, offsetY = 32) {
                AccountNameCard(
                    accountName = accountName,
                    availabilityState = availabilityState,
                    onValueChange = { accountName = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }; errorMessage = null },
                    onDone = { keyboardController?.hide() }
                )
            }

            // ── Error message ─────────────────────────────────────────────────
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ErrorRed90.copy(0.12f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, null, tint = ErrorRed90, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(errorMessage ?: "", color = ErrorRed90, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // ── CTA ───────────────────────────────────────────────────────────
            SlideReveal(visible = wave3, offsetY = 40) {
                val isEnabled = !isSaving &&
                        accountName.length >= 3 &&
                        availabilityState == AvailabilityState.AVAILABLE &&
                        displayName.isNotBlank()

                ContinueButton(
                    enabled = isEnabled,
                    loading = isSaving,
                    onClick = {
                        keyboardController?.hide()
                        when {
                            displayName.isBlank() -> { errorMessage = context.getString(R.string.err_enter_display_name); return@ContinueButton }
                            accountName.length < 3 -> { errorMessage = context.getString(R.string.err_account_name_length); return@ContinueButton }
                            availabilityState != AvailabilityState.AVAILABLE -> { errorMessage = context.getString(R.string.err_account_name_unavailable); return@ContinueButton }
                        }
                        isSaving = true
                        authViewModel.updateProfile(
                            accountName = accountName,
                            displayName = displayName,
                            avatarUrl = selectedAvatar,
                            onSuccess = { 
                                isSaving = false
                                toastController.show(context.getString(R.string.profile_setup_complete), com.example.sharemate.ui.components.ToastType.SUCCESS)
                                onUsernameSet() 
                            },
                            onError = { isSaving = false; errorMessage = it }
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(R.string.can_change_later),
                color = SoftGray.copy(0.35f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // ── Avatar picker bottom sheet ────────────────────────────────────────────
    if (showAvatarSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAvatarSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1A1816),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            AvatarPickerSheet(
                selected = selectedAvatar,
                onPick = { selectedAvatar = it; showAvatarSheet = false }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Avatar Hero  –  large centered avatar with animated ring + edit badge
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AvatarHero(selectedAvatar: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "av_scale"
    )

    // Rotating dashed ring
    val ringRotation by rememberInfiniteTransition(label = "ring")
        .animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
            label = "rot"
        )

    Box(
        modifier = Modifier
            .size(130.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow
        Box(
            modifier = Modifier
                .size(130.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(OrbOrange.copy(0.25f), Color.Transparent)
                    )
                )
        )

        // Rotating gradient ring
        Canvas(modifier = Modifier.size(116.dp).rotate(ringRotation)) {
            val strokeWidth = 2.5f
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        OrbOrange.copy(0.3f),
                        OrbYellow.copy(0.8f),
                        OrbOrange,
                        Color.Transparent
                    )
                ),
                radius = size.minDimension / 2 - strokeWidth / 2,
                style = Stroke(strokeWidth)
            )
        }

        // Avatar image
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(InputSurface)
                .border(3.dp, CardBorder, CircleShape)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(selectedAvatar)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.avatar_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Edit badge
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(32.dp)
                .shadow(8.dp, CircleShape, ambientColor = OrbOrange.copy(0.4f))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(OrbOrange, OrbYellow))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.change_avatar_desc),
                tint = Color.Black,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Account Name Card  –  premium input panel with floating tag + status
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AccountNameCard(
    accountName: String,
    availabilityState: AvailabilityState,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderBrush = when {
        availabilityState == AvailabilityState.AVAILABLE ->
            Brush.linearGradient(listOf(CheckGreen.copy(0.7f), CheckGreen.copy(0.3f)))
        availabilityState == AvailabilityState.TAKEN ->
            Brush.linearGradient(listOf(ErrorRed90.copy(0.7f), ErrorRed90.copy(0.3f)))
        isFocused ->
            Brush.linearGradient(
                listOf(OrbOrange, OrbYellow, OrbOrange),
                start = Offset(0f, 0f),
                end = Offset(400f, 0f)
            )
        else -> Brush.linearGradient(listOf(CardBorder, CardBorder))
    }

    val glowColor = when {
        availabilityState == AvailabilityState.AVAILABLE -> CheckGreen
        availabilityState == AvailabilityState.TAKEN     -> ErrorRed90
        isFocused                                         -> OrbOrange
        else                                              -> Color.Transparent
    }
    val glowDp by animateDpAsState(
        targetValue = if (isFocused || availabilityState != AvailabilityState.IDLE) 16.dp else 0.dp,
        label = "glow"
    )

    Column(modifier = Modifier.fillMaxWidth()) {

        // ── Label chip ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp).height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(listOf(OrbOrange, OrbYellow))
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(R.string.account_name_label),
                color = SoftGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }

        // ── Input field ───────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = glowDp,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = glowColor.copy(0.3f),
                    spotColor   = glowColor.copy(0.3f)
                )
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(CardSurface, InputSurface),
                        start = Offset(0f, 0f),
                        end   = Offset(0f, 120f)
                    )
                )
                .border(1.dp, borderBrush, RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {

                // @ prefix pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(OrbOrange.copy(0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "@",
                        color = OrbOrange,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                BasicTextField(
                    value = accountName,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isFocused = it.isFocused },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(OrbOrange),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    decorationBox = { inner ->
                        if (accountName.isEmpty()) {
                            Text(
                                stringResource(R.string.your_name_placeholder),
                                color = SoftGray.copy(0.3f),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        inner()
                    }
                )

                // Trailing status icon
                Spacer(modifier = Modifier.width(12.dp))
                AccountNameStatusIcon(availabilityState)
            }
        }

        // ── Status hint row ───────────────────────────────────────────────────
        AnimatedContent(
            targetState = Pair(accountName, availabilityState),
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "hint"
        ) { (name, state) ->
            Row(
                modifier = Modifier.padding(start = 8.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    name.isNotEmpty() && name.length < 3 -> HintText(stringResource(R.string.hint_min_chars), SoftGray.copy(0.5f))
                    state == AvailabilityState.CHECKING  -> HintText(stringResource(R.string.hint_checking), SoftGray.copy(0.5f))
                    state == AvailabilityState.AVAILABLE -> HintText(stringResource(R.string.hint_available, name), CheckGreen)
                    state == AvailabilityState.TAKEN     -> HintText(stringResource(R.string.hint_taken, name), ErrorRed90)
                    else -> HintText(stringResource(R.string.hint_allowed_chars), SoftGray.copy(0.35f))
                }
            }
        }
    }
}

@Composable
private fun HintText(text: String, color: Color) {
    Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
}

// ─────────────────────────────────────────────────────────────────────────────
//  Inline name editor with orange accent
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun InlineNameEditor(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(0.75f),
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = OrbOrange,
            unfocusedBorderColor = CardBorder,
            cursorColor = OrbOrange,
            focusedContainerColor = InputSurface,
            unfocusedContainerColor = InputSurface,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        ),
        trailingIcon = {
            IconButton(onClick = onDone) {
                Icon(Icons.Default.CheckCircle, null, tint = OrbOrange)
            }
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Continue Button  –  gradient with shimmer + loader
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ContinueButton(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    val shimmerAnim = rememberInfiniteTransition(label = "sh")
    val shimmerX by shimmerAnim.animateFloat(
        initialValue = -500f, targetValue = 500f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "sx"
    )
    val pulseAnim = rememberInfiniteTransition(label = "pu")
    val pulse by pulseAnim.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "p"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(
                elevation = if (enabled) 20.dp else 0.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = OrbOrange.copy(if (enabled) pulse * 0.5f else 0f),
                spotColor   = OrbOrange.copy(if (enabled) pulse * 0.5f else 0f)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (enabled)
                    Brush.linearGradient(
                        listOf(OrbOrange, OrbYellow, OrbOrange),
                        start = Offset(0f, 0f),
                        end   = Offset(700f, 0f)
                    )
                else
                    Brush.linearGradient(listOf(CardSurface, InputSurface))
            )
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Shimmer sweep (only when enabled)
        if (enabled && !loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(0.18f), Color.Transparent),
                            start = Offset(shimmerX, 0f),
                            end   = Offset(shimmerX + 250f, 60f)
                        )
                    )
            )
        }

        if (loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.Black.copy(0.6f)
                )
                Text(
                    stringResource(R.string.setting_up),
                    color = Color.Black.copy(0.7f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.continue_btn),
                    color = if (enabled) Color.Black else SoftGray.copy(0.4f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                )
                if (enabled) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        Icons.Default.ArrowForward,
                        null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Avatar Picker Sheet  –  redesigned with gold-tinted selection ring
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AvatarPickerSheet(selected: String, onPick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 16.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .width(40.dp).height(4.dp)
                .clip(CircleShape)
                .background(CardBorder)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp).height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(OrbOrange, OrbYellow)))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                stringResource(R.string.choose_avatar_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            stringResource(R.string.tap_to_select_avatar),
            color = SoftGray.copy(0.5f),
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 14.dp).fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(AvatarConstants.avatarList) { url ->
                val isSelected = url == selected
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = when {
                        isSelected -> 1.06f
                        isPressed  -> 0.92f
                        else       -> 1f
                    },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "av"
                )

                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .scale(scale)
                        .shadow(
                            elevation = if (isSelected) 12.dp else 0.dp,
                            shape = CircleShape,
                            ambientColor = OrbOrange.copy(0.4f)
                        )
                        .clip(CircleShape)
                        .background(
                            if (isSelected)
                                Brush.linearGradient(listOf(OrbOrange, OrbYellow))
                            else
                                Brush.linearGradient(listOf(CardSurface, InputSurface))
                        )
                        .padding(if (isSelected) 3.dp else 2.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onPick(url) }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(url).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shared helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AccountNameStatusIcon(state: AvailabilityState) {
    when (state) {
        AvailabilityState.CHECKING -> CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = SoftGray.copy(0.6f)
        )
        AvailabilityState.AVAILABLE -> Icon(
            Icons.Default.CheckCircle,
            null,
            tint = CheckGreen,
            modifier = Modifier.size(22.dp)
        )
        AvailabilityState.TAKEN -> Icon(
            Icons.Default.Error,
            null,
            tint = ErrorRed90,
            modifier = Modifier.size(22.dp)
        )
        AvailabilityState.IDLE -> Spacer(modifier = Modifier.size(22.dp))
    }
}

/** Reusable slide + fade entrance wrapper. offsetY > 0 = slides up from below, < 0 = from above. */
@Composable
private fun SlideReveal(
    visible: Boolean,
    offsetY: Int = 40,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(600)) + slideInVertically(
            initialOffsetY = { offsetY },
            animationSpec = tween(600, easing = FastOutSlowInEasing)
        )
    ) {
        content()
    }
}

private enum class AvailabilityState { IDLE, CHECKING, AVAILABLE, TAKEN }