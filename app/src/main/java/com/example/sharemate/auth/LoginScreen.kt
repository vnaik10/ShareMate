package com.example.sharemate.auth

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.R
import com.example.sharemate.data.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.sharemate.ui.theme.*

// ── Theme ────────────────────────────────────────────────────────────────────
// Colors are now imported from com.example.sharemate.ui.theme


// ── Sheet State ───────────────────────────────────────────────────────────────
private enum class SheetType { NONE, NEW_USER, EXISTING_MEMBER }

// ── Login Screen ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onSignInSuccess: () -> Unit
) {
    val context = LocalContext.current
    val toastController = com.example.sharemate.ui.components.LocalToastController.current
    val isSignedIn by authViewModel.isSignedIn.collectAsState()
    val authError by authViewModel.authError.collectAsState()

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) {
            toastController.show(context.getString(R.string.welcome_msg), com.example.sharemate.ui.components.ToastType.SUCCESS)
            onSignInSuccess()
        }
    }

    LaunchedEffect(authError) {
        if (authError != null) {
            toastController.show(context.getString(R.string.sign_in_failed, authError), com.example.sharemate.ui.components.ToastType.ERROR, 5000L)
        }
    }

    var activeSheet by remember { mutableStateOf(SheetType.NONE) }
    var showLegal by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismissSheet: () -> Unit = {
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            activeSheet = SheetType.NONE
        }
    }

    // ── Hero auto-switch every 5 seconds ──────────────────────────────────────
    var currentHero by remember { mutableIntStateOf(0) }
    LaunchedEffect(currentHero) {
        delay(5000)
        currentHero = (currentHero + 1) % 3
    }

    // ── Per-hero content ──────────────────────────────────────────────────────
    data class HeroContent(val drawableRes: Int, val tagline: AnnotatedString)

    val heroes = listOf(
        HeroContent(
            drawableRes = R.drawable.login_hero1,
            tagline = buildAnnotatedString {
                append(stringResource(R.string.hero_tagline_1a))
                withStyle(SpanStyle(color = GoldAccent)) { append(stringResource(R.string.hero_tagline_1b)) }
            }
        ),
        HeroContent(
            drawableRes = R.drawable.login_hero2,
            tagline = buildAnnotatedString {
                append(stringResource(R.string.hero_tagline_2a))
                withStyle(SpanStyle(color = GoldAccent)) { append(stringResource(R.string.hero_tagline_2b)) }
            }
        ),
        HeroContent(
            drawableRes = R.drawable.login_hero3,
            tagline = buildAnnotatedString {
                append(stringResource(R.string.hero_tagline_3a))
                withStyle(SpanStyle(color = GoldAccent)) { append(stringResource(R.string.hero_tagline_3b)) }
            }
        )
    )

    var offsetX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX > 50) {
                            currentHero = if (currentHero == 0) heroes.size - 1 else currentHero - 1
                        } else if (offsetX < -50) {
                            currentHero = (currentHero + 1) % heroes.size
                        }
                        offsetX = 0f
                    },
                    onDragCancel = { offsetX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount
                    }
                )
            }
    ) {

        // ── Hero image with crossfade ─────────────────────────────────────────
        Crossfade(
            targetState = currentHero,
            animationSpec = tween(durationMillis = 900),
            label = "heroImage"
        ) { heroIndex ->
            Image(
                painter = painterResource(id = heroes[heroIndex].drawableRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                contentScale = ContentScale.FillWidth
            )
        }

        // ── Vignette fade ─────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.6f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            BackgroundDark.copy(alpha = 0.95f),
                            BackgroundDark
                        )
                    )
                )
        )

        // ── Tagline with crossfade ────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.69f),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedContent(
                targetState = currentHero,
                transitionSpec = {
                    fadeIn(tween(500)) togetherWith fadeOut(tween(500))
                },
                label = "tagline"
            ) { heroIndex ->
                Text(
                    text = heroes[heroIndex].tagline,
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f),
            contentAlignment = Alignment.BottomCenter
        ) {
            HeroIndicators(
                total = heroes.size,
                selectedIndex = currentHero,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // ── Bottom action bar ─────────────────────────────────────────────────
        BottomSection(
            onStartSplitting = { activeSheet = SheetType.NEW_USER },
            onAlreadyMember = { activeSheet = SheetType.EXISTING_MEMBER }
        )
    }

    // ── Bottom Sheets ─────────────────────────────────────────────────────────
    if (activeSheet != SheetType.NONE) {
        ModalBottomSheet(
            onDismissRequest = dismissSheet,
            sheetState = sheetState,
            containerColor = Color.Transparent,
            dragHandle = null,
            
        ) {
            AuthSheet(
                isExisting = activeSheet == SheetType.EXISTING_MEMBER,
                onDismiss = dismissSheet,
                onShowLegal = { showLegal = true },
                authViewModel = authViewModel,
                onSignInSuccess = onSignInSuccess
            )
        }
    }

    if (showLegal) {
        Dialog(
            onDismissRequest = { showLegal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            LegalScreen(onBack = { showLegal = false })
        }
    }
}

// ── Bottom Action Bar ─────────────────────────────────────────────────────────
@Composable
fun BoxScope.BottomSection(
    onStartSplitting: () -> Unit,
    onAlreadyMember: () -> Unit
) {
    val shimmerAnim = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by shimmerAnim.animateFloat(
        initialValue = -700f, targetValue = 700f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "sx"
    )
    val glowAnim = rememberInfiniteTransition(label = "glow")
    val glow by glowAnim.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            tween(1500, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "g"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.28f)
            .align(Alignment.BottomCenter)
    ) {

        // 3-D depth base
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                .background(Color(0xFF080706))
        )

        // Main card surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                .background(
                    Brush.linearGradient(
                        listOf(SurfaceHighlight, Color(0xFF1C1B1A)),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 500f)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            GoldAccent.copy(0.45f),
                            GoldAccent.copy(0.05f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 160f)
                    ),
                    shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)
                ),
            contentAlignment = Alignment.Center
        ) {

            // Ambient gold orb
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .align(Alignment.TopStart)
                    .offset((-50).dp, (-40).dp)
                    .background(
                        Brush.radialGradient(
                            listOf(GoldAccent.copy(0.10f), Color.Transparent)
                        ),
                        CircleShape
                    )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {

                // ── Start Splitting button (3D press-in) ─────────────────────
                val buttonInteractionSource = remember { MutableInteractionSource() }
                val isPressed by buttonInteractionSource.collectIsPressedAsState()

                // Haptic feedback on press
                val view = LocalView.current
                LaunchedEffect(isPressed) {
                    if (isPressed) {
                        view.performHapticFeedback(
                            android.view.HapticFeedbackConstants.CONTEXT_CLICK
                        )
                    }
                }

                // 3D press-in animated values
                val buttonScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.96f else 1.0f,
                    animationSpec = if (isPressed) tween(80)
                        else spring(dampingRatio = 0.4f, stiffness = 300f),
                    label = "btnScale"
                )
                val buttonElevation by animateDpAsState(
                    targetValue = if (isPressed) 2.dp else 8.dp,
                    animationSpec = if (isPressed) tween(80)
                        else spring(dampingRatio = 0.5f, stiffness = 300f),
                    label = "btnElev"
                )
                val shadowAlpha by animateFloatAsState(
                    targetValue = if (isPressed) 0.10f else glow,
                    animationSpec = if (isPressed) tween(80)
                        else spring(dampingRatio = 0.5f, stiffness = 300f),
                    label = "btnShadow"
                )
                val pressOverlayAlpha by animateFloatAsState(
                    targetValue = if (isPressed) 0.18f else 0f,
                    animationSpec = if (isPressed) tween(80) else tween(300),
                    label = "btnOverlay"
                )
                val topHighlightAlpha by animateFloatAsState(
                    targetValue = if (isPressed) 0f else 0.30f,
                    animationSpec = if (isPressed) tween(80)
                        else spring(dampingRatio = 0.5f, stiffness = 300f),
                    label = "btnHighlight"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .graphicsLayer {
                            scaleX = buttonScale
                            scaleY = buttonScale
                        }
                        .shadow(
                            buttonElevation,
                            RoundedCornerShape(16.dp),
                            ambientColor = GoldAccent.copy(shadowAlpha),
                            spotColor = GoldAccent.copy(shadowAlpha)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(GoldMuted, GoldAccent, GoldLight, GoldAccent),
                                start = Offset(0f, 0f),
                                end = Offset(700f, 0f)
                            )
                        )
                        .clickable(
                            interactionSource = buttonInteractionSource,
                            indication = null,
                            onClick = onStartSplitting
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Top edge inner highlight (raised look)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(topHighlightAlpha),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Shimmer sweep
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(0.16f),
                                        Color.Transparent
                                    ),
                                    start = Offset(shimmerX, 0f),
                                    end = Offset(shimmerX + 300f, 56f)
                                )
                            )
                    )

                    // Press darkening overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(pressOverlayAlpha))
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            stringResource(R.string.start_text),
                            color = BackgroundDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .width(1.2.dp)
                                .height(22.dp)
                                .background(BackgroundDark.copy(0.35f))
                        )
                        Text(
                            stringResource(R.string.splitting_text),
                            color = BackgroundDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Already a member? ─────────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        stringResource(R.string.already_member),
                        color = GoldAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(
                            onClick = onAlreadyMember,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        )
                    )

                }
            }
        }
    }
}

// ── Auth Bottom Sheet ─────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthSheet(
    isExisting: Boolean,
    onDismiss: () -> Unit,
    onShowLegal: () -> Unit = {},
    authViewModel: AuthViewModel? = null,
    onSignInSuccess: () -> Unit = {}
) {
    val context = LocalContext.current

    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var showEmailSheet by remember { mutableStateOf(false) }

    AnimatedContent(
        targetState = showEmailSheet,
        transitionSpec = {
            if (targetState) {
                (slideInVertically(tween(350)) { it / 3 } + fadeIn(tween(300)))
                    .togetherWith(fadeOut(tween(200)))
                    .using(SizeTransform(clip = false) { _, _ -> tween(350) })
            } else {
                (slideInVertically(tween(350)) { -it / 3 } + fadeIn(tween(300)))
                    .togetherWith(fadeOut(tween(200)))
                    .using(SizeTransform(clip = false) { _, _ -> tween(350) })
            }
        },
        label = "AuthSheetTransition"
    ) { showsEmail ->
        if (showsEmail) {
            EmailAuthSheet(
                isExisting = isExisting,
                onDismiss = { showEmailSheet = false },
                onSuccess = onSignInSuccess,
                onShowLegal = onShowLegal,
                authViewModel = authViewModel
            )
        } else {
            val headline = if (isExisting) stringResource(R.string.resume_splits) else stringResource(R.string.join_split_expenses)
            val subtitle = if (isExisting) stringResource(R.string.welcome_back_subtitle)
            else stringResource(R.string.free_to_join_subtitle)
            val googleLabel = stringResource(R.string.continue_with_google)
            val emailLabel = stringResource(R.string.continue_with_email)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                // Shadow depth base
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .matchParentSize()
                        .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .background(Color(0xFF070605))
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF2C2A28),
                                    Color(0xFF1A1917),
                                    Color(0xFF141312)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(0f, 800f)
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    GoldAccent.copy(0.5f),
                                    GoldAccent.copy(0.1f),
                                    Color.Transparent
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(0f, 200f)
                            ),
                            RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        )
                        .padding(horizontal = 24.dp)
                        .padding(top = 16.dp, bottom = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    // Drag handle pill
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(DividerColor)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Gold icon badge
                    Image(
                        painter = painterResource(id = R.drawable.coin),
                        contentDescription = "Coin",
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape, // just for shadow shape
                                clip = false,
                                ambientColor = GoldAccent.copy(0.4f),
                                spotColor = GoldAccent.copy(0.4f)
                            )
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = headline,
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.2.sp
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // ── Continue with Google ──────────────────────────────────────────
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(
                                12.dp, RoundedCornerShape(16.dp),
                                ambientColor = Color.White.copy(0.04f)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceHighlight)
                            .border(1.dp, DividerColor, RoundedCornerShape(16.dp))
                            .clickable {
                                if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                                    pendingRetryAction = {
                                        authViewModel?.clearError()
                                        authViewModel?.signInWithGoogle(context)
                                    }
                                    showNoInternet = true
                                } else {
                                    authViewModel?.clearError()
                                    authViewModel?.signInWithGoogle(context)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.google_logo),
                                contentDescription = "Google",
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = googleLabel,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // ── Continue with Email ───────────────────────────────────────────
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Transparent)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(GoldAccent.copy(0.4f), GoldMuted.copy(0.2f))
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                                    pendingRetryAction = {
                                        authViewModel?.clearError()
                                        showEmailSheet = true
                                    }
                                    showNoInternet = true
                                } else {
                                    authViewModel?.clearError()
                                    showEmailSheet = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                emailLabel,
                                color = GoldAccent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val annotatedLegalString = buildAnnotatedString {
                        append(stringResource(R.string.agree_to_terms))
                        pushStringAnnotation(tag = "legal", annotation = "legal")
                        withStyle(style = SpanStyle(color = GoldAccent, fontWeight = FontWeight.SemiBold)) {
                            append(stringResource(R.string.terms_and_privacy))
                        }
                        pop()
                    }
                    ClickableText(
                        text = annotatedLegalString,
                        style = TextStyle(
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        ),
                        onClick = { offset ->
                            annotatedLegalString.getStringAnnotations(tag = "legal", start = offset, end = offset)
                                .firstOrNull()?.let {
                                    onShowLegal()
                                }
                        }
                    )
                }
            }
        }

        // ── No Internet Dialog ─────────────────────────────────────────────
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
}

@Composable
fun HeroIndicators(
    total: Int,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->

            val isSelected = index == selectedIndex

            val width by animateDpAsState(
                targetValue = if (isSelected) 18.dp else 6.dp,
                label = "width"
            )

            val color by animateColorAsState(
                targetValue = if (isSelected) GoldAccent else Color.Gray.copy(0.4f),
                label = "color"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}