package com.example.sharemate.screens.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.R
import com.example.sharemate.data.viewmodel.BalanceDirection
import com.example.sharemate.data.viewmodel.BalanceUiState
import com.example.sharemate.data.viewmodel.BalanceViewModel
import com.example.sharemate.data.viewmodel.CurrencyBalance
import com.example.sharemate.data.viewmodel.PersonBalanceBreakdown
import com.example.sharemate.data.viewmodel.SpaceBalanceBreakdown
import com.example.sharemate.util.FormatUtils
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.math.abs

// ── Local palette ─────────────────────────────────────────────────────────────
private val BgDeep        = Color(0xFF0C0B0A)
private val BgDark        = Color(0xFF0F0E0D)
private val Surface1      = Color(0xFF161514)
private val Surface2      = Color(0xFF1C1B19)
private val Surface3      = Color(0xFF222120)
private val GoldPrimary   = Color(0xFFD4873A)
private val GoldLight     = Color(0xFFE8A84C)
private val GoldDim       = Color(0xFF8B5A1F)
private val TextHigh      = Color(0xFFF2EDE8)
private val TextMid       = Color(0xFF9E9690)
private val TextLow       = Color(0xFF5C5753)
private val Divider       = Color(0xFF252320)

private val GreenVibrant  = Color(0xFF34C759)
private val GreenSoft     = Color(0xFF2D9F46)
private val GreenBg       = Color(0xFF0E2115)
private val RedVibrant    = Color(0xFFFF6B6B)
private val RedSoft       = Color(0xFFD94444)
private val RedBg         = Color(0xFF200F0F)

private val AvatarPalette = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316),
    Color(0xFF84CC16)
)

// ─────────────────────────────────────────────────────────────────────────────
//  BalanceScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceScreen(
    viewModel: BalanceViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        when {
            uiState.isLoading -> BalanceShimmerState(onBackClick = onBackClick)
            uiState.isEmpty   -> BalanceEmptyState(onBackClick = onBackClick)
            else              -> BalanceContent(state = uiState, onBackClick = onBackClick)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Main content
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BalanceContent(state: BalanceUiState, onBackClick: () -> Unit) {
    LazyColumn(
        modifier            = Modifier.fillMaxSize().background(BgDeep),
        contentPadding      = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ── Custom hero header ────────────────────────────────────────────────
        item {
            BalanceHeroHeader(
                currencies  = state.currencyBalances,
                onBackClick = onBackClick
            )
        }

        // ── Space breakdown cards ─────────────────────────────────────────────
        state.currencyBalances.forEach { currency ->
            if (currency.spaceBreakdowns.isNotEmpty()) {
                item {
                    SectionDivider(
                        label  = "SPACES · ${currency.currencyCode}",
                        symbol = currency.currencySymbol
                    )
                }
                itemsIndexed(currency.spaceBreakdowns) { _, breakdown ->
                    SpaceBreakdownCard(
                        breakdown      = breakdown,
                        currencySymbol = currency.currencySymbol,
                        modifier       = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Hero Header  –  cinematic banner with orb + currency swipe cards
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BalanceHeroHeader(
    currencies: List<CurrencyBalance>,
    onBackClick: () -> Unit
) {
    val orbAnim  = rememberInfiniteTransition(label = "orb")
    val orbAlpha by orbAnim.animateFloat(
        initialValue = 0.14f, targetValue = 0.24f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "oa"
    )
    val orbScale by orbAnim.animateFloat(
        initialValue = 0.88f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "os"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF161210), BgDeep),
                    endY = 700f
                )
            )
    ) {
        // Ambient orb
        Box(
            modifier = Modifier
                .size((300 * orbScale).dp)
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = (-40).dp)
                .background(
                    Brush.radialGradient(listOf(GoldPrimary.copy(orbAlpha), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.CenterStart)
                .offset(x = (-60).dp, y = 20.dp)
                .background(
                    Brush.radialGradient(listOf(GoldLight.copy(orbAlpha * 0.4f), Color.Transparent)),
                    CircleShape
                )
        )
        // Diagonal accent
        Canvas(modifier = Modifier.fillMaxWidth().height(260.dp)) {
            drawLine(
                brush       = Brush.linearGradient(
                    listOf(GoldPrimary.copy(0.07f), Color.Transparent),
                    start = Offset(0f, size.height * 0.5f),
                    end   = Offset(size.width, size.height)
                ),
                start       = Offset(0f, size.height * 0.5f),
                end         = Offset(size.width, size.height),
                strokeWidth = 1.2f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // ── Top navigation row ────────────────────────────────────────────
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(TextHigh.copy(0.07f))
                        .border(1.dp, TextHigh.copy(0.08f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null,
                            onClick           = onBackClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        null,
                        tint     = TextHigh,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        stringResource(R.string.balance_title),
                        fontSize      = 20.sp,
                        fontWeight    = FontWeight.Bold,
                        color         = TextHigh,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        "ACROSS ALL SPACES",
                        fontSize      = 10.sp,
                        color         = TextLow,
                        letterSpacing = 1.8.sp,
                        fontWeight    = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Swipeable currency summary cards ──────────────────────────────
            LazyRow(
                contentPadding        = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(currencies) { currency ->
                    CurrencyHeroCard(currency = currency)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Currency Hero Card  –  premium glass card with big net number
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun CurrencyHeroCard(currency: CurrencyBalance) {
    val isPositive = currency.netBalance > 0.005
    val isNegative = currency.netBalance < -0.005
    val netColor   = when {
        isPositive -> GreenVibrant
        isNegative -> RedVibrant
        else       -> TextMid
    }
    val netBg = when {
        isPositive -> GreenBg
        isNegative -> RedBg
        else       -> Surface2
    }
    val netIcon = when {
        isPositive -> Icons.Outlined.TrendingUp
        isNegative -> Icons.Outlined.TrendingDown
        else       -> Icons.Outlined.Balance
    }
    val netLabel = when {
        isPositive -> "you get back"
        isNegative -> "you owe"
        else       -> "all settled"
    }

    // Shimmer on the card
    val shimmer  = rememberInfiniteTransition(label = "cardSh")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -400f, targetValue = 800f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label         = "csx"
    )

    Box(
        modifier = Modifier
            .width(300.dp)
            .shadow(
                elevation    = 20.dp,
                shape        = RoundedCornerShape(28.dp),
                ambientColor = netColor.copy(0.2f),
                spotColor    = netColor.copy(0.2f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Surface2, Surface1, Surface2),
                    start = Offset(0f, 0f),
                    end   = Offset(0f, 400f)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        netColor.copy(0.35f),
                        netColor.copy(0.08f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end   = Offset(0f, 200f)
                ),
                RoundedCornerShape(28.dp)
            )
    ) {
        // Shimmer sweep
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.Transparent, TextHigh.copy(0.04f), Color.Transparent),
                        start = Offset(shimmerX, 0f),
                        end   = Offset(shimmerX + 300f, 200f)
                    )
                )
        )

        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Currency badge row
            Row(
                verticalAlignment    = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier             = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment    = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(0.12f))
                            .border(1.dp, GoldPrimary.copy(0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            currency.currencySymbol,
                            fontSize   = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color      = GoldLight
                        )
                    }
                    Text(
                        currency.currencyCode,
                        fontSize      = 11.sp,
                        fontWeight    = FontWeight.ExtraBold,
                        color         = TextLow,
                        letterSpacing = 2.sp
                    )
                }
                // Status chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(netBg)
                        .border(1.dp, netColor.copy(0.25f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(netIcon, null, tint = netColor, modifier = Modifier.size(12.dp))
                        Text(netLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = netColor)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Hero net amount
            Text(
                text          = "${currency.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, abs(currency.netBalance))}",
                fontSize      = 44.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = netColor,
                letterSpacing = (-2).sp,
                lineHeight    = 44.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, Divider, Color.Transparent))
                    )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Owe / Get row
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BalStatChip(
                    label  = "YOU OWE",
                    value  = "${currency.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, currency.totalYouOwe)}",
                    color  = if (currency.totalYouOwe > 0.005) RedVibrant else TextLow,
                    dotColor = RedVibrant
                )
                BalStatChip(
                    label  = "YOU GET",
                    value  = "${currency.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, currency.totalYouGetBack)}",
                    color  = if (currency.totalYouGetBack > 0.005) GreenVibrant else TextLow,
                    dotColor = GreenVibrant,
                    alignEnd = true
                )
            }
        }
    }
}

@Composable
private fun BalStatChip(
    label: String,
    value: String,
    color: Color,
    dotColor: Color,
    alignEnd: Boolean = false
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(
            verticalAlignment    = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!alignEnd) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(dotColor))
            }
            Text(
                label,
                fontSize      = 9.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = TextLow,
                letterSpacing = 1.2.sp
            )
            if (alignEnd) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(dotColor))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            fontSize   = 18.sp,
            fontWeight = FontWeight.Bold,
            color      = color
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Section divider  –  thin ruled label
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SectionDivider(label: String, symbol: String) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp).height(13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(GoldPrimary, GoldLight)))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            label,
            fontSize      = 10.sp,
            fontWeight    = FontWeight.ExtraBold,
            color         = TextLow,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(GoldPrimary.copy(0.1f))
                .border(1.dp, GoldPrimary.copy(0.25f), RoundedCornerShape(50.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(symbol, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldLight)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Space Breakdown Card  –  expandable with left accent bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SpaceBreakdownCard(
    breakdown: SpaceBalanceBreakdown,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isPositive = breakdown.netBalance > 0.005
    val isNegative = breakdown.netBalance < -0.005
    val netColor   = when {
        isPositive -> GreenVibrant
        isNegative -> RedVibrant
        else       -> TextMid
    }

    val bgAlpha by animateFloatAsState(
        targetValue   = if (isPressed) 0.06f else 0f,
        animationSpec = tween(120),
        label         = "spacePressAlpha"
    )
    val expandAnim by animateFloatAsState(
        targetValue   = if (isExpanded) 1f else 0f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label         = "expandRot"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness    = Spring.StiffnessMediumLow
                )
            )
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.4f))
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .background(netColor.copy(bgAlpha))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        if (isExpanded) netColor.copy(0.3f) else Divider,
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end   = Offset(0f, 200f)
                ),
                RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication        = null
            ) { isExpanded = !isExpanded }
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {

            // ── Left accent bar ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(netColor.copy(0.9f), netColor.copy(0.2f))
                        ),
                        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                    )
                    .align(Alignment.CenterVertically)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                // ── Header ────────────────────────────────────────────────────
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier             = Modifier.weight(1f)
                    ) {
                        // Icon badge
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(GoldPrimary.copy(0.15f), GoldDim.copy(0.08f))
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(GoldPrimary.copy(0.3f), Color.Transparent)),
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Groups,
                                null,
                                tint     = GoldLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column {
                            Text(
                                breakdown.spaceName,
                                fontSize     = 15.sp,
                                fontWeight   = FontWeight.SemiBold,
                                color        = TextHigh,
                                maxLines     = 1,
                                overflow     = TextOverflow.Ellipsis
                            )
                            Text(
                                "${breakdown.personBreakdowns.size} people involved",
                                fontSize = 11.sp,
                                color    = TextLow
                            )
                        }
                    }

                    // Amount + chevron
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${currencySymbol}${FormatUtils.formatAmount(LocalContext.current, abs(breakdown.netBalance))}",
                                fontSize   = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color      = netColor
                            )
                            Text(
                                when {
                                    isPositive -> "get back"
                                    isNegative -> "owe"
                                    else       -> "settled"
                                },
                                fontSize   = 10.sp,
                                color      = netColor.copy(0.7f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        // Animated chevron
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(TextHigh.copy(0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ExpandMore,
                                null,
                                tint     = TextMid.copy(0.6f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(expandAnim * 180f)
                            )
                        }
                    }
                }

                // ── Expanded content ──────────────────────────────────────────
                AnimatedVisibility(
                    visible = isExpanded,
                    enter   = fadeIn(tween(300)) + expandVertically(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                    ),
                    exit    = fadeOut(tween(200)) + shrinkVertically(
                        spring(stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column(modifier = Modifier.padding(top = 16.dp)) {

                        // Owe / Get summary mini card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BgDark)
                                .border(1.dp, Divider, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("YOU OWE", fontSize = 9.sp, color = TextLow, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${currencySymbol}${FormatUtils.formatAmount(LocalContext.current, breakdown.youOwe)}",
                                    fontSize   = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color      = if (breakdown.youOwe > 0.005) RedVibrant else TextLow
                                )
                            }
                            // Mini divider
                            Box(modifier = Modifier.width(1.dp).height(32.dp).background(Divider))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("YOU GET", fontSize = 9.sp, color = TextLow, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${currencySymbol}${FormatUtils.formatAmount(LocalContext.current, breakdown.youGetBack)}",
                                    fontSize   = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color      = if (breakdown.youGetBack > 0.005) GreenVibrant else TextLow
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Person rows
                        breakdown.personBreakdowns.forEachIndexed { i, person ->
                            PersonRow(
                                person           = person,
                                currencySymbol   = currencySymbol,
                                avatarColorIndex = i,
                                modifier         = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Person Row  –  premium with flow arrow indicator
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PersonRow(
    person: PersonBalanceBreakdown,
    currencySymbol: String,
    avatarColorIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val isOwe      = person.direction == BalanceDirection.OWE
    val dirColor   = if (isOwe) RedVibrant else GreenVibrant
    val dirBg      = if (isOwe) RedBg else GreenBg
    val avatarColor = AvatarPalette[avatarColorIndex % AvatarPalette.size]
    val initials    = person.personName.split(" ").take(2).joinToString("") { it.first().uppercase() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(dirColor.copy(0.15f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end   = Offset(400f, 0f)
                ),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment    = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier             = Modifier.weight(1f)
        ) {
            // Avatar circle
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(0.15f))
                    .border(1.5.dp, avatarColor.copy(0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initials,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color      = avatarColor
                )
            }

            Column {
                Text(
                    person.personName,
                    fontSize     = 14.sp,
                    fontWeight   = FontWeight.SemiBold,
                    color        = TextHigh,
                    maxLines     = 1,
                    overflow     = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment    = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (isOwe) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        null,
                        tint     = dirColor,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        if (isOwe) stringResource(R.string.you_owe_label) else stringResource(R.string.owes_you_label),
                        fontSize   = 11.sp,
                        color      = dirColor.copy(0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Amount pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(dirBg)
                .border(1.dp, dirColor.copy(0.25f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${currencySymbol}${FormatUtils.formatAmount(LocalContext.current, person.amount)}",
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold,
                color      = dirColor
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shimmer Loading State  –  skeleton placeholders
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BalanceShimmerState(onBackClick: () -> Unit) {
    val shimmer  = rememberInfiniteTransition(label = "skeletonSh")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -600f, targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label         = "skX"
    )

    val shimmerBrush = Brush.linearGradient(
        listOf(Surface2, Surface3, Surface2),
        start = Offset(shimmerX, 0f),
        end   = Offset(shimmerX + 600f, 0f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Back + title skeleton
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick    = onBackClick
                    )
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack, null,
                    tint     = TextHigh,
                    modifier = Modifier.align(Alignment.Center).size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Box(modifier = Modifier.width(120.dp).height(18.dp).clip(RoundedCornerShape(6.dp)).background(shimmerBrush))
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.width(80.dp).height(10.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Hero card skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(shimmerBrush)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Section label skeleton
        Box(modifier = Modifier.width(100.dp).height(10.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
        Spacer(modifier = Modifier.height(14.dp))

        // Space card skeletons
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(shimmerBrush)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            stringResource(R.string.calculating_balances),
            fontSize  = 13.sp,
            color     = TextLow,
            textAlign = TextAlign.Center,
            modifier  = Modifier.fillMaxWidth()
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Empty State  –  atmospheric with ambient orb
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BalanceEmptyState(onBackClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "ep")
    val alpha by pulse.animateFloat(
        initialValue  = 0.10f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "ea"
    )
    val scale by pulse.animateFloat(
        initialValue  = 0.85f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "es"
    )

    Box(modifier = Modifier.fillMaxSize().background(BgDeep)) {
        // Ambient orb
        Box(
            modifier = Modifier
                .size((260 * scale).dp)
                .align(Alignment.Center)
                .offset(y = (-40).dp)
                .background(
                    Brush.radialGradient(listOf(GoldPrimary.copy(alpha), Color.Transparent)),
                    CircleShape
                )
        )

        // Back button
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(TextHigh.copy(0.07f))
                .border(1.dp, TextHigh.copy(0.08f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null,
                    onClick           = onBackClick
                )
                .align(Alignment.TopStart),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextHigh, modifier = Modifier.size(18.dp))
        }

        Column(
            modifier            = Modifier.align(Alignment.Center).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon badge
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .shadow(24.dp, CircleShape, ambientColor = GoldPrimary.copy(0.3f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(Surface3, Surface2))
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(GoldPrimary.copy(0.4f), GoldDim.copy(0.1f))),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter          = painterResource(id = R.drawable.expense_wallet),
                    contentDescription = null,
                    tint             = Color.Unspecified,
                    modifier         = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                stringResource(R.string.no_balances_yet_title),
                fontSize      = 24.sp,
                fontWeight    = FontWeight.Bold,
                color         = TextHigh,
                letterSpacing = (-0.3).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                stringResource(R.string.no_balances_yet_desc),
                fontSize   = 14.sp,
                color      = TextMid,
                textAlign  = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(GoldPrimary.copy(0.1f))
                    .border(1.dp, GoldPrimary.copy(0.25f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    stringResource(R.string.only_new_spaces_appear),
                    fontSize   = 11.sp,
                    color      = GoldLight.copy(0.7f),
                    textAlign  = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        }
    }
}