package com.example.sharemate.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dotlottie.dlplayer.Mode
import com.lottiefiles.dotlottie.core.compose.ui.DotLottieAnimation
import com.lottiefiles.dotlottie.core.util.DotLottieSource

// ─────────────────────────────────────────────────────────────────────────────
//  LottieLoading – Full-screen Lottie loading overlay
// ─────────────────────────────────────────────────────────────────────────────

private const val LOTTIE_LOADING_URL =
    "https://lottie.host/77a6eb30-751c-414f-8ed7-578920697d10/KcJT2eW1uR.lottie"

/**
 * Full-screen Lottie loading composable with semi-transparent overlay.
 *
 * Drop-in replacement for `CircularProgressIndicator()` in loading states.
 *
 * @param modifier          Optional modifier for the outer Box.
 * @param animationSize     Size of the Lottie animation (default 160dp).
 * @param overlayColor      Background overlay colour (default semi-transparent black).
 * @param speed             Playback speed (default 1.2f).
 * @param useOverlay        Whether to show the semi-transparent background overlay.
 */
@Composable
fun LottieLoading(
    modifier: Modifier = Modifier,
    animationSize: Dp = 160.dp,
    overlayColor: Color = Color.Black.copy(alpha = 0.6f),
    speed: Float = 1.2f,
    useOverlay: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (useOverlay) Modifier.background(overlayColor) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        DotLottieAnimation(
            source = DotLottieSource.Url(LOTTIE_LOADING_URL),
            autoplay = true,
            loop = true,
            speed = speed,
            useFrameInterpolation = true,
            playMode = Mode.FORWARD,
            modifier = Modifier.size(animationSize)
        )
    }
}

/**
 * Inline (non-full-screen) Lottie loading indicator.
 *
 * Use this inside buttons, rows, or small containers where a full-screen
 * overlay would be inappropriate.
 *
 * @param modifier      Modifier for the animation.
 * @param size          Size of the animation (default 48dp).
 * @param speed         Playback speed (default 1.2f).
 */
@Composable
fun LottieLoadingInline(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    speed: Float = 1.2f
) {
    DotLottieAnimation(
        source = DotLottieSource.Url(LOTTIE_LOADING_URL),
        autoplay = true,
        loop = true,
        speed = speed,
        useFrameInterpolation = true,
        playMode = Mode.FORWARD,
        modifier = modifier.size(size)
    )
}
