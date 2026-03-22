package com.example.sharemate.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.ui.theme.*
import kotlinx.coroutines.delay

/**
 * UsernameSetupScreen — Shown after successful Google Sign-In for new users.
 *
 * Design philosophy: Welcoming, premium feel with the user's Google photo as hero,
 * a styled @username input with real-time availability check, and a gradient CTA.
 */
@Composable
fun UsernameSetupScreen(
    authViewModel: AuthViewModel,
    onUsernameSet: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var isAvailable by remember { mutableStateOf<Boolean?>(null) } // null = not checked yet
    var isChecking by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    // --- Entrance animation ---
    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(200)
        contentVisible = true
    }

    // --- Debounced username availability check ---
    LaunchedEffect(username) {
        if (username.length >= 3) {
            isChecking = true
            isAvailable = null
            delay(600) // Debounce to avoid rapid Firestore queries
            authViewModel.checkUsernameAvailability(username) { available ->
                isAvailable = available
                isChecking = false
            }
        } else {
            isAvailable = null
            isChecking = false
        }
    }

    val backgroundGradient = Brush.linearGradient(
        colors = listOf(
            SolarOrangeDark.copy(alpha = 0.06f),
            BackgroundDark,
            BackgroundDark
        ),
        start = Offset(0f, 0f),
        end = Offset(800f, 1600f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.6f))

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600)) + slideInVertically(
                    initialOffsetY = { -40 },
                    animationSpec = tween(600, easing = FastOutSlowInEasing)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // ==================== USER PHOTO ====================
                    // Google profile photo in a glowing bordered circle
                    val photoUrl = authViewModel.currentUserPhotoUrl
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .graphicsLayer {
                                shadowElevation = 24f
                                shape = CircleShape
                                clip = false
                                ambientShadowColor = SolarOrange.copy(alpha = 0.3f)
                                spotShadowColor = SolarOrange.copy(alpha = 0.5f)
                            }
                            .border(
                                2.dp,
                                Brush.linearGradient(
                                    listOf(SolarOrange.copy(alpha = 0.7f), SolarOrangeDark.copy(alpha = 0.3f))
                                ),
                                CircleShape
                            )
                    ) {
                        if (photoUrl != null) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Profile Photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            // Fallback: first letter of display name
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SurfaceVariantDark, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (authViewModel.currentUserDisplayName?.firstOrNull() ?: "U").toString(),
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SolarOrange
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ==================== WELCOME TEXT ====================
                    Text(
                        text = "Welcome,",
                        fontSize = 16.sp,
                        color = SoftGray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = authViewModel.currentUserDisplayName ?: "there",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Choose a username to get started",
                        fontSize = 14.sp,
                        color = SoftGray.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // ==================== USERNAME INPUT ====================
            // Design Decision: OutlinedTextField with @ prefix, dark surface background,
            // real-time green check / red X based on availability
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600, delayMillis = 200)) + slideInVertically(
                    initialOffsetY = { 40 },
                    animationSpec = tween(600, delayMillis = 200, easing = FastOutSlowInEasing)
                )
            ) {
                Column {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { value ->
                            // Only allow lowercase alphanumeric and underscores
                            username = value.lowercase().filter { it.isLetterOrDigit() || it == '_' }
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("username", color = SoftGray.copy(alpha = 0.4f))
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.AlternateEmail,
                                contentDescription = null,
                                tint = SolarOrange
                            )
                        },
                        trailingIcon = {
                            when {
                                isChecking -> CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = SoftGray
                                )
                                isAvailable == true -> Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Available",
                                    tint = Color(0xFF4CAF50) // Green
                                )
                                isAvailable == false -> Icon(
                                    Icons.Default.Error,
                                    contentDescription = "Taken",
                                    tint = ErrorRed90
                                )
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { keyboardController?.hide() }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SolarOrange,
                            unfocusedBorderColor = OutlineVariantColor,
                            cursorColor = SolarOrange,
                            focusedContainerColor = SurfaceDark,
                            unfocusedContainerColor = SurfaceDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    // Availability hint text
                    Spacer(modifier = Modifier.height(8.dp))
                    when {
                        username.isNotEmpty() && username.length < 3 -> {
                            Text(
                                "Username must be at least 3 characters",
                                fontSize = 12.sp,
                                color = SoftGray.copy(alpha = 0.5f)
                            )
                        }
                        isAvailable == true -> {
                            Text(
                                "@$username is available ✓",
                                fontSize = 12.sp,
                                color = Color(0xFF4CAF50)
                            )
                        }
                        isAvailable == false -> {
                            Text(
                                "@$username is already taken",
                                fontSize = 12.sp,
                                color = ErrorRed90
                            )
                        }
                    }
                    if (errorMessage != null) {
                        Text(
                            errorMessage ?: "",
                            fontSize = 12.sp,
                            color = ErrorRed90,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // ==================== CONTINUE BUTTON ====================
            // Design Decision: Same gradient button style as SignUp for consistency
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600, delayMillis = 400)) + slideInVertically(
                    initialOffsetY = { 60 },
                    animationSpec = tween(600, delayMillis = 400, easing = FastOutSlowInEasing)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            if (username.length < 3) {
                                errorMessage = "Username must be at least 3 characters"
                                return@Button
                            }
                            if (isAvailable != true) {
                                errorMessage = "Please choose an available username"
                                return@Button
                            }
                            isSaving = true
                            authViewModel.saveUsername(
                                username = username,
                                onSuccess = {
                                    isSaving = false
                                    onUsernameSet()
                                },
                                onError = { error ->
                                    isSaving = false
                                    errorMessage = error
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !isSaving && username.length >= 3 && isAvailable == true,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        val isEnabled = !isSaving && username.length >= 3 && isAvailable == true
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (isEnabled) Brush.horizontalGradient(
                                        listOf(SolarOrange, SolarYellow)
                                    )
                                    else Brush.horizontalGradient(
                                        listOf(
                                            SurfaceVariantDark,
                                            SurfaceVariantDark
                                        )
                                    ),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSaving) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = SoftGray
                                    )
                                    Text(
                                        "Setting up...",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = SoftGray
                                    )
                                }
                            } else {
                                Text(
                                    "Continue",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (isEnabled) Color.Black else SoftGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "You can change this later in settings",
                        fontSize = 11.sp,
                        color = SoftGray.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
