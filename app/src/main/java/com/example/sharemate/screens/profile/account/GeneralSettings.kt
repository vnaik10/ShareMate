package com.example.sharemate.screens.profile.account

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.io.File

// ── Local palette ─────────────────────────────────────────────────────────────
private val OrbOrange   = Color(0xFFFF6B2C)
private val OrbYellow   = Color(0xFFFFB347)
private val CardBorder  = Color(0xFF2A2724)
private val GlassPanel  = Color(0xFF201E1C)

/** Recursively calculate directory size in bytes */
private fun dirSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var size = 0L
    dir.listFiles()?.forEach { file ->
        size += if (file.isDirectory) dirSize(file) else file.length()
    }
    return size
}

/** Format bytes to human-readable string */
private fun formatBytes(bytes: Long): String = when {
    bytes < 1024         -> "$bytes B"
    bytes < 1024 * 1024  -> "%.1f KB".format(bytes / 1024.0)
    else                 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

// ─────────────────────────────────────────────────────────────────────────────
//  GeneralSettingsPage
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun GeneralSettingsPage(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val toastController = LocalToastController.current
    val scrollState = rememberScrollState()

    // ── Functional toggle states (persisted) ──────────────────────────────────
    var autoDetectCurrency by remember {
        mutableStateOf(PreferencesManager.isAutoDetectCurrency(context))
    }
    var reducedMotion by remember {
        mutableStateOf(PreferencesManager.isReducedMotion(context))
    }
    var groupByDate by remember {
        mutableStateOf(PreferencesManager.isGroupByDate(context))
    }
    var autoBackup by remember {
        mutableStateOf(PreferencesManager.isAutoBackupEnabled(context))
    }

    // ── Cache size state ──────────────────────────────────────────────────────
    var cacheSizeBytes by remember {
        mutableStateOf(dirSize(context.cacheDir) + dirSize(context.externalCacheDir))
    }

    // ── Functional formatting & UI states (persisted) ─────────────────────────
    var smartRounding by remember {
        mutableStateOf(PreferencesManager.isSmartRounding(context))
    }
    var showDecimalPlaces by remember {
        mutableStateOf(PreferencesManager.isShowDecimalPlaces(context))
    }
    var compactAmounts by remember {
        mutableStateOf(PreferencesManager.isCompactAmounts(context))
    }
    var quickAdd by remember {
        mutableStateOf(PreferencesManager.isQuickAddEnabled(context))
    }

    // ── Functional selection states (persisted) ──
    var selectedLanguage by remember {
        val currentCode = PreferencesManager.getAppLanguage(context)
        val name = when (currentCode) {
            "de" -> context.getString(R.string.lang_german)
            "es" -> context.getString(R.string.lang_spanish)
            else -> context.getString(R.string.lang_english)
        }
        mutableStateOf(name)
    }
    var selectedDateFormat by remember {
        mutableStateOf(PreferencesManager.getDateFormat(context))
    }
    var selectedStartDay by remember {
        mutableStateOf(PreferencesManager.getWeekStartsOn(context))
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {

            // ── Header ────────────────────────────────────────────────────────
            GeneralSettingsHeader(onBackClick = onBackClick)

            // ── Sections ──────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // ── LANGUAGE & REGION ─────────────────────────────────────────
                SettingsSection(label = stringResource(R.string.lang_region_section)) {
                    SettingsSelectRow(
                        icon         = Icons.Default.Language,
                        iconGradient = listOf(Color(0xFF64B5F6), Color(0xFF42A5F5)),
                        label        = stringResource(R.string.app_language_label),
                        sub          = selectedLanguage,
                        options      = listOf(
                            stringResource(R.string.lang_english),
                            stringResource(R.string.lang_spanish),
                            stringResource(R.string.lang_german)
                        ),
                        selectedOption = selectedLanguage,
                        onOptionSelected = {
                            selectedLanguage = it
                            val langCode = when (it) {
                                context.getString(R.string.lang_german) -> "de"
                                context.getString(R.string.lang_spanish) -> "es"
                                else -> "en"
                            }
                            PreferencesManager.setAppLanguage(context, langCode)
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langCode))
                        }
                    )
                    SettingsDivider()
                    SettingsSelectRow(
                        icon         = Icons.Default.CalendarMonth,
                        iconGradient = listOf(Color(0xFFBA68C8), Color(0xFF9C27B0)),
                        label        = stringResource(R.string.date_format_label),
                        sub          = selectedDateFormat,
                        options      = listOf("DD/MM/YYYY", "MM/DD/YYYY", "YYYY-MM-DD"),
                        selectedOption = selectedDateFormat,
                        onOptionSelected = {
                            selectedDateFormat = it
                            PreferencesManager.setDateFormat(context, it)
                        }
                    )
                    SettingsDivider()
                    SettingsSelectRow(
                        icon         = Icons.Default.DateRange,
                        iconGradient = listOf(Color(0xFF4DB6AC), Color(0xFF26A69A)),
                        label        = stringResource(R.string.week_starts_on_label),
                        sub          = selectedStartDay,
                        options      = listOf("Monday", "Sunday", "Saturday"),
                        selectedOption = selectedStartDay,
                        onOptionSelected = {
                            selectedStartDay = it
                            PreferencesManager.setWeekStartsOn(context, it)
                        }
                    )
                }

                // ── CURRENCY DISPLAY ──────────────────────────────────────────
                SettingsSection(label = stringResource(R.string.currency_display_section)) {
                    SettingsToggleRow(
                        icon         = Icons.Default.AutoFixHigh,
                        iconGradient = listOf(OrbOrange, OrbYellow),
                        label        = stringResource(R.string.smart_rounding_label),
                        sub          = stringResource(R.string.smart_rounding_desc, "₹100", "₹100.00"),
                        checked      = smartRounding,
                        onCheckedChange = {
                            smartRounding = it
                            PreferencesManager.setSmartRounding(context, it)
                            toastController.show(if (it) context.getString(R.string.smart_rounding_enabled) else context.getString(R.string.smart_rounding_disabled), ToastType.SUCCESS)
                        }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon         = Icons.Default.CurrencyExchange,
                        iconGradient = listOf(Color(0xFF66BB6A), Color(0xFF43A047)),
                        label        = stringResource(R.string.auto_detect_currency_label),
                        sub          = stringResource(R.string.auto_detect_currency_desc),
                        checked      = autoDetectCurrency,
                        onCheckedChange = {
                            autoDetectCurrency = it
                            PreferencesManager.setAutoDetectCurrency(context, it)
                            toastController.show(
                                if (it) context.getString(R.string.auto_detect_currency_enabled) else context.getString(R.string.auto_detect_currency_disabled),
                                ToastType.SUCCESS
                            )
                        }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon         = Icons.Outlined.Numbers,
                        iconGradient = listOf(Color(0xFF7986CB), Color(0xFF5C6BC0)),
                        label        = stringResource(R.string.show_decimal_places_label),
                        sub          = stringResource(R.string.show_decimal_places_desc),
                        checked      = showDecimalPlaces,
                        onCheckedChange = {
                            showDecimalPlaces = it
                            PreferencesManager.setShowDecimalPlaces(context, it)
                            toastController.show(if (it) context.getString(R.string.decimals_shown) else context.getString(R.string.decimals_hidden), ToastType.SUCCESS)
                        }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon         = Icons.Default.Compress,
                        iconGradient = listOf(Color(0xFFFF7043), Color(0xFFF4511E)),
                        label        = stringResource(R.string.compact_amounts_label),
                        sub          = stringResource(R.string.compact_amounts_desc),
                        checked      = compactAmounts,
                        onCheckedChange = {
                            compactAmounts = it
                            PreferencesManager.setCompactAmounts(context, it)
                            toastController.show(if (it) context.getString(R.string.compact_amounts_enabled) else context.getString(R.string.compact_amounts_disabled), ToastType.SUCCESS)
                        }
                    )
                }

                // ── EXPENSES ──────────────────────────────────────────────────
                SettingsSection(label = stringResource(R.string.expenses_settings_section)) {
                    SettingsToggleRow(
                        icon         = Icons.Default.Sort,
                        iconGradient = listOf(Color(0xFF4FC3F7), Color(0xFF039BE5)),
                        label        = stringResource(R.string.group_by_date_label),
                        sub          = stringResource(R.string.group_by_date_desc),
                        checked      = groupByDate,
                        onCheckedChange = {
                            groupByDate = it
                            PreferencesManager.setGroupByDate(context, it)
                        }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon         = Icons.Default.FlashOn,
                        iconGradient = listOf(Color(0xFFFFD54F), Color(0xFFFFC107)),
                        label        = stringResource(R.string.quick_add_label),
                        sub          = stringResource(R.string.quick_add_desc),
                        checked      = quickAdd,
                        onCheckedChange = {
                            quickAdd = it
                            PreferencesManager.setQuickAddEnabled(context, it)
                            toastController.show(if (it) context.getString(R.string.quick_add_shown) else context.getString(R.string.quick_add_hidden), ToastType.SUCCESS)
                        }
                    )
                }

                // ── DATA & STORAGE ────────────────────────────────────────────
                SettingsSection(label = stringResource(R.string.data_storage_section)) {
                    SettingsToggleRow(
                        icon         = Icons.Default.CloudSync,
                        iconGradient = listOf(Color(0xFF81C784), Color(0xFF66BB6A)),
                        label        = stringResource(R.string.auto_backup_label),
                        sub          = stringResource(R.string.auto_backup_desc),
                        checked      = autoBackup,
                        onCheckedChange = {
                            autoBackup = it
                            PreferencesManager.setAutoBackupEnabled(context, it)
                        }
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon         = Icons.Default.DeleteSweep,
                        iconGradient = listOf(Color(0xFFEF5350), Color(0xFFE53935)),
                        label        = stringResource(R.string.clear_cache_label),
                        sub          = stringResource(R.string.clear_cache_desc, formatBytes(cacheSizeBytes)),
                        actionLabel  = stringResource(R.string.balance_clear),
                        onAction     = {
                            val freedSize = cacheSizeBytes
                            context.cacheDir?.deleteRecursively()
                            context.externalCacheDir?.deleteRecursively()
                            cacheSizeBytes = dirSize(context.cacheDir) + dirSize(context.externalCacheDir)
                            toastController.show(
                                context.getString(R.string.cleared_cache_msg, formatBytes(freedSize)),
                                ToastType.SUCCESS
                            )
                        }
                    )
                }

                // ── ACCESSIBILITY ─────────────────────────────────────────────
                SettingsSection(label = stringResource(R.string.accessibility_section)) {
                    SettingsToggleRow(
                        icon         = Icons.Default.Animation,
                        iconGradient = listOf(Color(0xFFCE93D8), Color(0xFFAB47BC)),
                        label        = stringResource(R.string.reduced_motion_label),
                        sub          = stringResource(R.string.reduced_motion_desc),
                        checked      = reducedMotion,
                        onCheckedChange = {
                            reducedMotion = it
                            PreferencesManager.setReducedMotion(context, it)
                            toastController.show(
                                if (it) "Animations minimized" else "Animations restored",
                                ToastType.SUCCESS
                            )
                        }
                    )
                    SettingsDivider()
                    SettingsInfoRow(
                        icon         = Icons.Default.Info,
                        iconGradient = listOf(SoftGray, SoftGray.copy(0.6f)),
                        label        = stringResource(R.string.app_version_label),
                        value        = "1.0.0 (Build 42)"
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun GeneralSettingsHeader(onBackClick: () -> Unit) {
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
                stringResource(R.string.general_settings_title),
                fontSize      = 26.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = Color.White,
                letterSpacing = (-0.5).sp
            )
            Text(
                stringResource(R.string.general_settings_desc),
                fontSize = 13.sp,
                color    = SoftGray.copy(0.55f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SettingsSection – glass card with label
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp, end = 18.dp)
            .height(0.5.dp)
            .background(Color.White.copy(0.05f))
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  SettingsToggleRow
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsToggleRow(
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

        GeneralOrbToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SettingsSelectRow – tap to cycle through options
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsSelectRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    sub: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null
                ) {
                    performHaptic(haptic)
                    expanded = !expanded
                }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment    = Alignment.CenterVertically,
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

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(OrbOrange.copy(0.12f))
                    .border(1.dp, OrbOrange.copy(0.3f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    selectedOption,
                    color      = OrbOrange,
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Dropdown options
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 70.dp, end = 18.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option == selectedOption
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) OrbOrange.copy(0.1f) else Color.Transparent)
                            .clickable {
                                performHaptic(haptic)
                                onOptionSelected(option)
                                expanded = false
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                option,
                                fontSize   = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color      = if (isSelected) OrbOrange else Color(0xFFB0A89E)
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    null,
                                    tint     = OrbOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SettingsActionRow – row with a tappable action button
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    sub: String,
    actionLabel: String,
    onAction: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment    = Alignment.CenterVertically,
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

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(iconGradient.first().copy(0.12f))
                .border(1.dp, iconGradient.first().copy(0.3f), RoundedCornerShape(50.dp))
                .clickable {
                    performHaptic(haptic)
                    onAction()
                }
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                actionLabel,
                color      = iconGradient.first(),
                fontSize   = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SettingsInfoRow – read-only info row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment    = Alignment.CenterVertically,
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

        Text(
            value,
            fontSize   = 13.sp,
            fontWeight = FontWeight.Medium,
            color      = SoftGray.copy(0.5f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  GeneralOrbToggle – same orange gradient toggle as Account page
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun GeneralOrbToggle(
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
