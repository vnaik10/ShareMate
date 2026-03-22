package com.example.sharemate.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.R
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.ui.theme.*

/**
 * SignUpScreen — Dark Luxurious, Centered-Card design for ShareMate.
 *
 * Key design choices:
 *  • Full-screen deep dark canvas with two large ambient orbs (orange + blue)
 *    that give the background depth without being distracting.
 *  • Logo lives ABOVE the card, floating in open space with a breathing
 *    radial-glow animation layered in three rings (outer → mid → core).
 *  • A single glassmorphic Card with an angular gradient border holds all
 *    sign-in UI — feels like a premium modal dropped onto the screen.
 *  • The Google button uses a bold orange→yellow gradient so it reads
 *    as the clear, singular CTA.
 *  • Typography is intentionally restrained: one large hero word,
 *    one soft subtitle — nothing competes with the visuals.
 */
@Composable
fun SignUpScreen(
    authViewModel: AuthViewModel,
    onSignInSuccess: () -> Unit
) {
    val context = LocalContext.current
    val isLoading by authViewModel.isLoading.collectAsState()
    val isSignedIn by authViewModel.isSignedIn.collectAsState()
    val authError by authViewModel.authError.collectAsState()

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) onSignInSuccess()
    }

    // ── Infinite breathing animation drives both the logo glow and the
    //    background orb intensity, keeping everything in sync.
    val breathe = rememberInfiniteTransition(label = "breathe")

    val glowScale by breathe.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glowScale"
    )
    val glowAlpha by breathe.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    // Subtle card shimmer — the border brightness gently shifts
    val shimmer by breathe.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.50f,
        animationSpec = infiniteRepeatable(
            tween(3200, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    // ── Root: pure dark canvas ──────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {

        // ── Ambient background orbs drawn with Canvas for zero recomposition ──
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right: warm orange orb — the "sun" behind the card
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SolarOrange.copy(alpha = glowAlpha * 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.08f),
                radius = size.width * 0.65f
            )
            // Bottom-left: cool blue orb — balances the warmth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LightBlue.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.92f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.10f, size.height * 0.92f),
                radius = size.width * 0.55f
            )
        }

        // ── Main content column ────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // ════════════════════════════════════════════════════════════════
            //  LOGO  — floating above the card with a three-ring glow aura
            // ════════════════════════════════════════════════════════════════
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                // Ring 3 — outermost diffuse halo
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer { scaleX = glowScale; scaleY = glowScale }
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SolarOrange.copy(alpha = glowAlpha * 0.22f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
                // Ring 2 — mid glow ring
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SolarOrange.copy(alpha = glowAlpha * 0.40f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
                // Ring 1 — tight core glow
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SolarOrange.copy(alpha = glowAlpha * 0.55f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )

                // Logo shell: dark circle + animated gradient border
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            shadowElevation = 40f
                            shape = CircleShape
                            clip = true
                            ambientShadowColor = SolarOrange.copy(alpha = 0.55f)
                            spotShadowColor = SolarOrange.copy(alpha = 0.75f)
                        }
                        .background(SurfaceDark, CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    SolarOrange,
                                    SolarYellow.copy(alpha = 0.7f),
                                    SolarOrangeDark.copy(alpha = 0.3f),
                                    SolarOrange
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "ShareMate Logo",
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── App name & tagline ─────────────────────────────────────────
            Text(
                text = "ShareMate",
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your smart expense companion",
                fontSize = 14.sp,
                color = SoftGray,
                letterSpacing = 0.4.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            // ════════════════════════════════════════════════════════════════
            //  GLASSMORPHIC CARD
            //  Dark translucent surface + animated gradient border.
            //  The border subtly shifts opacity via [shimmer] so the card
            //  feels "alive" without being distracting.
            // ════════════════════════════════════════════════════════════════
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1C1C1E).copy(alpha = 0.85f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            SolarOrange.copy(alpha = shimmer),
                            OutlineVariantColor.copy(alpha = 0.45f),
                            LightBlue.copy(alpha = shimmer * 0.4f),
                            OutlineVariantColor.copy(alpha = 0.25f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 900f)
                    )
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    // Card header text
                    Text(
                        text = "Welcome back",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sign in to split, track and settle\nexpenses with your group",
                        fontSize = 13.sp,
                        color = SoftGray,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Subtle separator
                    HorizontalDivider(
                        color = OutlineVariantColor.copy(alpha = 0.6f),
                        thickness = 0.5.dp
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // ── Auth error chip ────────────────────────────────────
                    if (authError != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = ErrorRed30),
                            border = BorderStroke(0.5.dp, ErrorRed90.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = authError ?: "",
                                color = ErrorRed90,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }

                    // ════════════════════════════════════════════════════════
                    //  GOOGLE SIGN-IN BUTTON
                    //  Gradient fill (orange → yellow) is the loudest element
                    //  in the card — intentionally so. Single clear CTA.
                    //  google_logo drawable is rendered inside a white pill
                    //  so the Google colours always read correctly on the
                    //  dark-or-gradient background behind it.
                    // ════════════════════════════════════════════════════════
                    Button(
                        onClick = {
                            authViewModel.clearError()
                            authViewModel.signInWithGoogle(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(18.dp),
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = if (!isLoading)
                                        Brush.horizontalGradient(
                                            listOf(SolarOrange, SolarYellow)
                                        )
                                    else
                                        Brush.horizontalGradient(
                                            listOf(SurfaceVariantDark, SurfaceVariantDark)
                                        ),
                                    shape = RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(21.dp),
                                        strokeWidth = 2.dp,
                                        color = SoftGray
                                    )
                                    Text(
                                        text = "Signing in…",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = SoftGray
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // White pill housing the Google logo so brand
                                    // colours always render correctly
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.google_logo),
                                            contentDescription = "Google",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Continue with Google",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // ── Terms footnote ─────────────────────────────────────
                    Text(
                        text = "By continuing, you agree to our Terms of Service\nand Privacy Policy",
                        fontSize = 11.sp,
                        color = SoftGray.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}