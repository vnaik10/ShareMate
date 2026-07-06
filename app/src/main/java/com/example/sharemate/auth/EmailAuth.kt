package com.example.sharemate.auth
import android.util.Patterns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.sharemate.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.ui.theme.*

// Colors are now imported from com.example.sharemate.ui.theme

enum class EmailStep { EMAIL, PASSWORD }

// ─────────────────────────────────────────────────────────────────────────────
//  EmailAuthSheet  –  drop-in replacement body for the email flow
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun EmailAuthSheet(
    isExisting: Boolean,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit = {},
    onShowLegal: () -> Unit = {},
    authViewModel: AuthViewModel? = null
) {


    var isExistingMode by remember(isExisting) { mutableStateOf(isExisting) }
    val context = LocalContext.current
    var step by remember { mutableStateOf(EmailStep.EMAIL) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val isAuthLoading by authViewModel?.isLoading?.collectAsState() ?: remember { mutableStateOf(false) }
    var isLoadingLocal by remember { mutableStateOf(false) }
    val isLoading = isAuthLoading || isLoadingLocal

    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    // Auto-focus email on open
    LaunchedEffect(Unit) {
        delay(300)
        emailFocus.requestFocus()
    }

    // Auto-focus password when step changes
    LaunchedEffect(step) {
        if (step == EmailStep.PASSWORD) {
            delay(400)
            passwordFocus.requestFocus()
        }
    }

    // ── Pulse animation for the CTA button ───────────────────────────────────
    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulse by pulseAnim.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "p"
    )

    // ── Shimmer on CTA ────────────────────────────────────────────────────────
    val shimmerAnim = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by shimmerAnim.animateFloat(
        initialValue = -600f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "sx"
    )

    fun validateEmail(): Boolean {
        var trimmed = email.trim()
        if (trimmed.isNotBlank() && !trimmed.contains("@")) {
            trimmed = "$trimmed@gmail.com"
            email = trimmed  // update field so user sees what was submitted
        }

        // Strict regex that rejects special characters like *, (, ), spaces, etc.
        val emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()

        return when {
            trimmed.isBlank() -> {
                emailError = context.getString(R.string.err_enter_email)
                false
            }
            !trimmed.matches(emailRegex) -> {
                emailError = context.getString(R.string.err_invalid_email)
                false
            }
            else -> {
                email = trimmed  // normalize whitespace
                emailError = null
                true
            }
        }
    }

    fun validatePassword(): Boolean {
        return if (password.length < 6) {
            passwordError = context.getString(R.string.err_password_short)
            false
        } else {
            passwordError = null
            true
        }
    }

    // ── Sheet surface ─────────────────────────────────────────────────────────
    Box(modifier = Modifier.fillMaxWidth().wrapContentHeight()) {

        // Shadow depth layer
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
                        listOf(Color(0xFF2C2A28), Color(0xFF1A1917), Color(0xFF141312)),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 900f)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(GoldAccent.copy(0.5f), GoldAccent.copy(0.1f), Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(0f, 200f)
                    ),
                    RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ── Drag handle ───────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .width(40.dp).height(4.dp)
                    .clip(CircleShape)
                    .background(DividerColor)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // ── Step indicator ────────────────────────────────────────────────
            StepIndicator(currentStep = step)

            Spacer(modifier = Modifier.height(28.dp))

            // ── Headline ──────────────────────────────────────────────────────
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(400)) + slideInVertically { it / 4 }) togetherWith
                            fadeOut(tween(200))
                },
                label = "headline",
                modifier = Modifier.fillMaxWidth()
            ) { s ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (s == EmailStep.EMAIL) {
                            if (isExistingMode) stringResource(R.string.welcome_back_email) else stringResource(R.string.create_account)
                        } else {
                            if (isExistingMode) stringResource(R.string.enter_password) else stringResource(R.string.set_password)
                        },
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (s == EmailStep.EMAIL) {
                            stringResource(R.string.email_is_key)
                        } else {
                            if (isExistingMode) email else stringResource(R.string.make_it_strong)
                        },
                        color = if (s == EmailStep.PASSWORD && isExistingMode) GoldAccent else TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // ── Sign In / Sign Up Toggle (Email step only) ───────────────────
            AnimatedVisibility(
                visible = step == EmailStep.EMAIL,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    AuthModeToggle(
                        isLogin = isExistingMode,
                        onModeChange = { isExistingMode = it }
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // ── Email field ───────────────────────────────────────────────────
            GoldInputField(
                value = email,
                onValueChange = { email = it; emailError = null },
                label = stringResource(R.string.email_address_label),
                icon = Icons.Default.MailOutline,
                error = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                focusRequester = emailFocus,
                onImeAction = {
                    if (validateEmail()) {
                        if (authViewModel != null) {
                            isLoadingLocal = true
                            authViewModel.checkEmailExists(email) { exists, error ->
                                isLoadingLocal = false
                                if (error == "INVALID_EMAIL") {
                                    emailError = "Invalid email format"
                                } else if (error != null) {
                                    emailError = if (error.contains("network", ignoreCase = true) || error.contains("connect", ignoreCase = true) || error.contains("host", ignoreCase = true)) {
                                        "Connection error. Please try again."
                                    } else {
                                        error
                                    }
                                } else if (isExistingMode && !exists) {
                                    emailError = "No account found with this email"
                                } else if (!isExistingMode && exists) {
                                    emailError = "Account with this email already exists"
                                } else {
                                    step = EmailStep.PASSWORD
                                }
                            }
                        } else {
                            step = EmailStep.PASSWORD
                        }
                    }
                },
                enabled = step == EmailStep.EMAIL,
                isConfirmed = step == EmailStep.PASSWORD
            )

            // ── Password field (slides in) ────────────────────────────────────
            AnimatedVisibility(
                visible = step == EmailStep.PASSWORD,
                enter = fadeIn(tween(400, delayMillis = 100)) +
                        expandVertically(tween(400, delayMillis = 100), expandFrom = Alignment.Top),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    GoldInputField(
                        value = password,
                        onValueChange = { password = it; passwordError = null },
                        label = if (isExistingMode) stringResource(R.string.password_label) else stringResource(R.string.create_password_label),
                        icon = Icons.Default.Lock,
                        error = passwordError,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        focusRequester = passwordFocus,
                        isPassword = true,
                        showPassword = showPassword,
                        onTogglePassword = { showPassword = !showPassword },
                        onImeAction = {
                            if (validatePassword()) {
                                if (authViewModel != null) {
                                    if (isExistingMode) {
                                        authViewModel.signInWithEmailAndPassword(email, password, onSuccess)
                                    } else {
                                        authViewModel.signUpWithEmailAndPassword(email, password, onSuccess)
                                    }
                                } else {
                                    // Fallback if no viewmodel
                                    scope.launch {
                                        isLoadingLocal = true
                                        delay(1500)
                                        isLoadingLocal = false
                                        onSuccess()
                                    }
                                }
                            }
                        }
                    )

                    // Forgot password
                    if (isExistingMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.forgot_password),
                            color = GoldAccent.copy(0.8f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.End)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { /* TODO: Forgot password */ }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // ── CTA button ────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = GoldAccent.copy(pulse * 0.6f),
                        spotColor = GoldAccent.copy(pulse * 0.6f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isLoading)
                            Brush.horizontalGradient(listOf(GoldMuted, GoldMuted))
                        else
                            Brush.horizontalGradient(
                                listOf(GoldMuted, GoldAccent, GoldLight, GoldAccent)
                            )
                    )
                    .clickable(enabled = !isLoading) {
                        if (step == EmailStep.EMAIL) {
                            if (validateEmail()) {
                                if (authViewModel != null) {
                                    isLoadingLocal = true
                                    authViewModel.checkEmailExists(email) { exists, error ->
                                        isLoadingLocal = false
                                        if (error == "INVALID_EMAIL") {
                                            emailError = context.getString(R.string.err_invalid_email)
                                        } else if (error != null) {
                                            emailError = if (error.contains("network", ignoreCase = true) || error.contains("connect", ignoreCase = true) || error.contains("host", ignoreCase = true)) {
                                                context.getString(R.string.err_connection)
                                            } else {
                                                error
                                            }
                                        } else if (isExistingMode && !exists) {
                                            emailError = context.getString(R.string.err_no_account)
                                        } else if (!isExistingMode && exists) {
                                            emailError = context.getString(R.string.err_account_exists)
                                        } else {
                                            step = EmailStep.PASSWORD
                                        }
                                    }
                                } else {
                                    step = EmailStep.PASSWORD
                                }
                            }
                        } else {
                            if (validatePassword()) {
                                if (authViewModel != null) {
                                    if (isExistingMode) {
                                        authViewModel.signInWithEmailAndPassword(email, password, onSuccess)
                                    } else {
                                        authViewModel.signUpWithEmailAndPassword(email, password, onSuccess)
                                    }
                                } else {
                                    scope.launch {
                                        isLoadingLocal = true
                                        delay(1500)
                                        isLoadingLocal = false
                                        onSuccess()
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Shimmer sweep
                if (!isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(0.18f), Color.Transparent),
                                    start = Offset(shimmerX, 0f),
                                    end = Offset(shimmerX + 280f, 60f)
                                )
                            )
                    )
                }

                if (isLoading) {
                    LoadingDots()
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (step == EmailStep.EMAIL) stringResource(R.string.continue_btn) else
                                if (isExistingMode) stringResource(R.string.sign_in_btn) else stringResource(R.string.create_account_btn),
                            color = BackgroundDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = BackgroundDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val annotatedLegalString = buildAnnotatedString {
                append("By continuing, you agree to our ")
                pushStringAnnotation(tag = "legal", annotation = "legal")
                withStyle(style = SpanStyle(color = GoldAccent, fontWeight = FontWeight.SemiBold)) {
                    append("Terms & Privacy Policy")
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

// ─────────────────────────────────────────────────────────────────────────────
//  Auth Mode Toggle
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AuthModeToggle(
    isLogin: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val slideAnim by animateFloatAsState(
        targetValue = if (isLogin) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "slide"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .height(48.dp)
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black)
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceElevated)
            .border(1.dp, DividerColor, RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val indicatorWidth = maxWidth / 2

            // Glowing capsule
            Box(
                modifier = Modifier
                    .width(indicatorWidth)
                    .fillMaxHeight()
                    .offset(x = indicatorWidth * slideAnim)
                    .shadow(16.dp, RoundedCornerShape(20.dp), ambientColor = GoldAccent.copy(0.6f), spotColor = GoldAccent.copy(0.6f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(GoldMuted, GoldAccent, GoldLight, GoldAccent)
                        )
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                val loginTextColor by animateColorAsState(targetValue = if (isLogin) BackgroundDark else TextMuted, label = "loginColor")
                val signupTextColor by animateColorAsState(targetValue = if (!isLogin) BackgroundDark else TextMuted, label = "signupColor")

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (!isLogin) onModeChange(true)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.sign_in_tab), color = loginTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (isLogin) onModeChange(false)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.sign_up_tab), color = signupTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  GoldInputField  –  floating-label field with gold focus glow
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun GoldInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onImeAction: () -> Unit = {},
    enabled: Boolean = true,
    isConfirmed: Boolean = false,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }

    val isFloating = isFocused || value.isNotEmpty()
    val labelColor by animateColorAsState(
        targetValue = when {
            isConfirmed -> GoldAccent
            error != null -> Color(0xFFE05C5C)
            isFocused -> GoldAccent
            else -> TextMuted
        },
        label = "labelColor"
    )
    val borderBrush = when {
        isConfirmed -> Brush.horizontalGradient(listOf(GoldAccent, GoldLight))
        error != null -> Brush.horizontalGradient(listOf(Color(0xFFE05C5C), Color(0xFFE05C5C)))
        isFocused -> Brush.horizontalGradient(
            listOf(GoldAccent, GoldLight, GoldAccent)
        )
        else -> Brush.horizontalGradient(listOf(DividerColor, DividerColor))
    }
    val glowElevation by animateDpAsState(
        targetValue = if (isFocused && !isConfirmed) 18.dp else 0.dp,
        label = "glow"
    )
    val labelSize by animateFloatAsState(
        targetValue = if (isFloating) 10f else 14f,
        animationSpec = tween(200),
        label = "labelSize"
    )
    val labelOffsetY by animateFloatAsState(
        targetValue = if (isFloating) 0f else 1f,
        animationSpec = tween(200),
        label = "labelOffsetY"
    )

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = glowElevation,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = GoldAccent.copy(0.35f),
                    spotColor = GoldAccent.copy(0.35f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isFocused) SurfaceHighlight else SurfaceElevated
                )
                .border(1.dp, borderBrush, RoundedCornerShape(16.dp))
                .height(64.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Floating label
            Text(
                text = label,
                color = labelColor,
                fontSize = labelSize.sp,
                fontWeight = if (isFloating) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        top = if (isFloating) 8.dp else 0.dp,
                        start = 36.dp
                    )
                    .offset(y = if (!isFloating) 12.dp else 0.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Icon(
                    imageVector = if (isConfirmed) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    visualTransformation = if (isPassword && !showPassword)
                        PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                )

                // Show/hide password toggle
                if (isPassword) {
                    Text(
                        text = if (showPassword) stringResource(R.string.hide_pwd) else stringResource(R.string.show_pwd),
                        color = GoldAccent.copy(0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onTogglePassword
                        )
                    )
                }
            }
        }

        // Error message
        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(tween(200)) + expandVertically(),
            exit = fadeOut(tween(200)) + shrinkVertically()
        ) {
            Text(
                text = error ?: "",
                color = Color(0xFFE05C5C),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Step indicator  –  EMAIL ──●── PASSWORD
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun StepIndicator(currentStep: EmailStep) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        StepDot(label = stringResource(R.string.email_step), active = true, done = currentStep == EmailStep.PASSWORD)
        StepLine(filled = currentStep == EmailStep.PASSWORD)
        StepDot(label = stringResource(R.string.password_step), active = currentStep == EmailStep.PASSWORD, done = false)
    }
}

@Composable
fun StepDot(label: String, active: Boolean, done: Boolean) {
    val color by animateColorAsState(
        targetValue = when {
            done -> GoldAccent
            active -> GoldLight
            else -> TextMuted
        },
        animationSpec = tween(400),
        label = "dotColor"
    )
    val size by animateDpAsState(
        targetValue = if (active || done) 10.dp else 7.dp,
        animationSpec = tween(300),
        label = "dotSize"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(if (active) 8.dp else 0.dp, CircleShape, ambientColor = GoldAccent.copy(0.5f))
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = if (active || done) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun StepLine(filled: Boolean) {
    val color by animateColorAsState(
        targetValue = if (filled) GoldAccent else DividerColor,
        animationSpec = tween(500),
        label = "lineColor"
    )
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(1.dp)
            .padding(horizontal = 6.dp)
            .background(color)
            .padding(bottom = 14.dp) // push above the label text
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Three-dot loading animation
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun LoadingDots() {
    val anim = rememberInfiniteTransition(label = "dots")
    val delays = listOf(0, 200, 400)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        delays.forEach { delayMs ->
            val y by anim.animateFloat(
                initialValue = 0f, targetValue = -8f,
                animationSpec = infiniteRepeatable(
                    tween(500, delayMillis = delayMs, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse
                ),
                label = "dot$delayMs"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .offset(y = y.dp)
                    .clip(CircleShape)
                    .background(BackgroundDark.copy(0.8f))
            )
        }
    }
}