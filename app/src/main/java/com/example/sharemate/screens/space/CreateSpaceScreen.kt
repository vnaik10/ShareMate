// ui/screens/CreateSpaceScreen.kt
package com.example.sharemate.screens.space

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import com.example.sharemate.R
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.ui.components.LocalToastController
import kotlinx.coroutines.launch
import com.example.sharemate.ui.components.LottieLoadingInline
import com.example.sharemate.ui.components.ToastType
import com.example.sharemate.util.PreferencesManager
import java.util.Currency
import java.util.Locale

// ─── Colour tokens ────────────────────────────────────────────────────────────
private val BgDark          = Color(0xFF0D0C0B)
private val SurfaceDark     = Color(0xFF181614)
private val BorderSubtle    = Color(0xFF2C2926)
private val InputBg         = Color(0xFF141210)
private val TextPrimary     = Color(0xFFF4EFE9)
private val TextSecondary   = Color(0xFFB8AFA6)
private val TextMuted       = Color(0xFF7A746D)
private val Gold            = Color(0xFFCF8733)
private val GoldLight       = Color(0xFFE0A050)
private val GoldFaint       = Color(0xFF241A0E)
private val GoldOnPrimary   = Color(0xFF1A0F00)
private val ErrorRed        = Color(0xFFBF5060)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSpaceScreen(
    viewModel: ExpenseViewModel,
    currencyViewModel: CurrencyViewModel,
    onNext: (Long, String) -> Unit,
    onBackClick: () -> Unit,
    spaceId: Long? = null
) {
    val isEditMode = spaceId != null && spaceId > 0
    val context    = LocalContext.current
    val toastController = LocalToastController.current

    // ── Form state ──────────────────────────────────────────────────────────
    var spaceName          by remember { mutableStateOf("") }
    var selectedCurrency   by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var showSpaceNameError by remember { mutableStateOf(false) }
    var showCurrencyError  by remember { mutableStateOf(false) }
    var isLoading          by remember { mutableStateOf(false) }

    // ── Bottom-sheet state ──────────────────────────────────────────────────
    var showCurrencySheet  by remember { mutableStateOf(false) }
    var currencySearch     by remember { mutableStateOf("") }

    val focusManager       = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope     = rememberCoroutineScope()
    val scrollState        = rememberScrollState()

    // ── Currency data ────────────────────────────────────────────────────────
    val countries        by currencyViewModel.countries.collectAsStateWithLifecycle(initialValue = emptyList())
    val countriesLoading by currencyViewModel.isLoading.collectAsStateWithLifecycle(initialValue = false)
    val isUsingFallback  by currencyViewModel.isUsingFallback.collectAsStateWithLifecycle(initialValue = false)

    // ── Existing space names for duplicate check ──────────────────────────────
    val existingSpaces by viewModel.allSpaces.collectAsStateWithLifecycle(initialValue = null)
    val existingSpacesList = existingSpaces ?: emptyList()
    val existingNames  = remember(existingSpacesList, isEditMode, spaceId) {
        if (isEditMode) existingSpacesList.filter { it.id != spaceId }.map { it.name.trim() }
        else existingSpacesList.map { it.name.trim() }
    }

    // ── Pre-fill in edit mode ────────────────────────────────────────────────
    LaunchedEffect(spaceId) {
        if (isEditMode && spaceId != null) {
            viewModel.getSpaceById(spaceId)?.let { space ->
                spaceName        = space.name
                selectedCurrency = Triple(space.currencyCode, space.currencySymbol, "")
            }
        }
    }

    // ── Fallback toast ───────────────────────────────────────────────────────
    LaunchedEffect(showCurrencySheet, isUsingFallback) {
        if (showCurrencySheet && isUsingFallback) {
            toastController.show(
                context.getString(R.string.warn_connect_internet_currencies),
                ToastType.WARNING,
                5000L
            )
        }
    }

    // ── Auto-detect currency from device locale ─────────────────────────────
    LaunchedEffect(countries) {
        if (!isEditMode && selectedCurrency == null &&
            PreferencesManager.isAutoDetectCurrency(context) &&
            countries.isNotEmpty()
        ) {
            try {
                val deviceLocale = Locale.getDefault()
                val localeCurrency = Currency.getInstance(deviceLocale)
                val currencyCode = localeCurrency.currencyCode          // e.g. "INR"
                val currencySymbol = localeCurrency.getSymbol(deviceLocale) // e.g. "₹"

                // Try to match from loaded countries for a better symbol
                val match = countries.firstOrNull { country ->
                    country.currencies?.containsKey(currencyCode) == true
                }
                val symbol = match?.currencies?.get(currencyCode)?.symbol ?: currencySymbol
                selectedCurrency = Triple(currencyCode, symbol, "")
            } catch (_: Exception) {
                // Silently fail — user can still pick manually
            }
        }
    }

    // ── Flattened currency list ───────────────────────────────────────────────
    val allCurrencyItems = remember(countries) {
        countries.flatMap { country ->
            country.currencies?.map { (code, info) ->
                CurrencyItem(
                    currencyCode   = code,
                    currencyName   = info.name,
                    currencySymbol = info.symbol,
                    countryName    = country.name.common,
                    countryCode    = country.countryCode,
                    flagUrl        = country.flags.png
                )
            } ?: emptyList()
        }
    }

    val filteredCurrencyItems = remember(allCurrencyItems, currencySearch) {
        val q = currencySearch.trim().lowercase()
        if (q.isBlank()) allCurrencyItems
        else allCurrencyItems.filter { item ->
            item.countryName.lowercase().contains(q) ||
                    item.countryCode.lowercase().contains(q) ||
                    item.currencyCode.lowercase().contains(q) ||
                    item.currencyName.lowercase().contains(q)
        }
    }

    // ── Shared TextField colors ───────────────────────────────────────────────
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor        = Gold,
        unfocusedBorderColor      = BorderSubtle,
        focusedContainerColor     = InputBg,
        unfocusedContainerColor   = InputBg,
        errorContainerColor       = InputBg,
        disabledContainerColor    = InputBg.copy(alpha = 0.45f),
        focusedTextColor          = TextPrimary,
        unfocusedTextColor        = TextPrimary,
        disabledTextColor         = TextMuted,
        focusedPlaceholderColor   = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        focusedLabelColor         = Gold,
        unfocusedLabelColor       = TextMuted,
        focusedLeadingIconColor   = Gold,
        unfocusedLeadingIconColor = TextMuted,
        errorTextColor            = TextPrimary,
        errorBorderColor          = ErrorRed,
        errorLeadingIconColor     = ErrorRed,
        errorSupportingTextColor  = ErrorRed,
        errorLabelColor           = ErrorRed
    )

    // ════════════════════════════════════════════════════════════════════════
    // Currency Bottom Sheet
    // ════════════════════════════════════════════════════════════════════════
    if (showCurrencySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCurrencySheet = false; currencySearch = "" },
            containerColor   = SurfaceDark,
            sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Drag pill
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 8.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(BorderSubtle)
                            .align(Alignment.CenterHorizontally)
                    )
                    // Sheet header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment      = Alignment.CenterVertically,
                        horizontalArrangement  = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(R.string.select_currency_title),
                            fontSize   = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color      = TextPrimary
                        )
                        IconButton(onClick = { showCurrencySheet = false; currencySearch = "" }) {
                            Icon(Icons.Default.Close, stringResource(R.string.close_desc), tint = TextMuted)
                        }
                    }
                    // Search field — pinned at top; keyboard pushes list up via imePadding on body
                    OutlinedTextField(
                        value           = currencySearch,
                        onValueChange   = { currencySearch = it },
                        placeholder     = { Text(stringResource(R.string.search_currency_hint)) },
                        leadingIcon     = { Icon(Icons.Default.Search, null) },
                        trailingIcon    = {
                            if (currencySearch.isNotEmpty()) {
                                IconButton(onClick = { currencySearch = "" }) {
                                    Icon(Icons.Default.Close, stringResource(R.string.clear_desc), tint = TextMuted)
                                }
                            }
                        },
                        singleLine      = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction    = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        modifier        = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        shape  = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor        = Gold,
                            unfocusedBorderColor      = BorderSubtle,
                            focusedContainerColor     = InputBg,
                            unfocusedContainerColor   = InputBg,
                            focusedTextColor          = TextPrimary,
                            unfocusedTextColor        = TextPrimary,
                            focusedPlaceholderColor   = TextMuted,
                            unfocusedPlaceholderColor = TextMuted,
                            focusedLeadingIconColor   = Gold,
                            unfocusedLeadingIconColor = TextMuted
                        )
                    )
                    HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
                }
            }
        ) {
            // ── List body — imePadding here is the KEY fix ──────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                when {
                    countriesLoading && allCurrencyItems.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LottieLoadingInline(size = 80.dp)
                                Spacer(Modifier.height(12.dp))
                                Text(stringResource(R.string.loading_currencies), color = TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                    filteredCurrencyItems.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    null,
                                    tint     = TextMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    stringResource(R.string.no_results_for, currencySearch),
                                    color    = TextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(
                                filteredCurrencyItems,
                                key = { "${it.countryCode}_${it.currencyCode}" }
                            ) { item ->
                                val isSelected =
                                    selectedCurrency?.first == item.currencyCode &&
                                            selectedCurrency?.third == item.countryName

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) GoldFaint else Color.Transparent)
                                        .clickable {
                                            selectedCurrency  = Triple(
                                                item.currencyCode,
                                                item.currencySymbol,
                                                item.countryName
                                            )
                                            showCurrencyError  = false
                                            currencySearch     = ""
                                            showCurrencySheet  = false
                                            keyboardController?.hide()
                                        }
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment     = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model              = item.flagUrl,
                                        contentDescription = null,
                                        modifier           = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale       = ContentScale.Crop
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.countryName,
                                            fontSize   = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color      = if (isSelected) GoldLight else TextPrimary,
                                            maxLines   = 1,
                                            overflow   = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            item.currencyCode,
                                            fontSize = 12.sp,
                                            color    = if (isSelected) Gold else TextMuted
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            null,
                                            tint     = Gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            item.currencySymbol,
                                            fontSize   = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color      = Gold
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier  = Modifier.padding(start = 66.dp, end = 20.dp),
                                    color     = BorderSubtle.copy(alpha = 0.5f),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Main Screen
    // ════════════════════════════════════════════════════════════════════════
    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEditMode) stringResource(R.string.edit_space_title) else stringResource(R.string.new_space_title),
                        fontWeight = FontWeight.Bold,
                        fontSize   = 18.sp,
                        color      = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back_desc), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp)
        ) {



            Spacer(Modifier.height(24.dp))

            // ── Hero header card ──────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(GoldFaint, SurfaceDark)))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(Gold.copy(0.35f), BorderSubtle)),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment      = Alignment.CenterVertically,
                    horizontalArrangement  = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Gold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Workspaces, null, tint = Gold, modifier = Modifier.size(26.dp))
                    }
                    Column {
                        Text(
                            if (isEditMode) stringResource(R.string.update_space_title) else stringResource(R.string.create_a_space_title),
                            fontSize   = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (isEditMode) stringResource(R.string.modify_space_desc)
                            else stringResource(R.string.setup_space_desc),
                            fontSize = 13.sp,
                            color    = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Space info section ─────────────────────────────────────────
            SectionLab(stringResource(R.string.space_info_section))
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value         = spaceName,
                onValueChange = { spaceName = it; showSpaceNameError = false },
                label         = { Text(stringResource(R.string.space_name_label)) },
                placeholder   = { Text(stringResource(R.string.space_name_hint)) },
                leadingIcon   = { Icon(Icons.AutoMirrored.Filled.Label, null) },
                isError       = showSpaceNameError,
                supportingText = {
                    AnimatedVisibility(showSpaceNameError) {
                        Text(
                            when {
                                spaceName.trim().isEmpty()        -> stringResource(R.string.err_enter_space_name)
                                spaceName.trim() in existingNames -> stringResource(R.string.err_space_name_taken)
                                else                              -> ""
                            }
                        )
                    }
                },
                singleLine      = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier        = Modifier.fillMaxWidth(),
                shape           = RoundedCornerShape(16.dp),
                colors          = fieldColors
            )

            Spacer(Modifier.height(24.dp))

            // ── Currency section ───────────────────────────────────────────
            SectionLab(stringResource(R.string.currency_section))
            Spacer(Modifier.height(10.dp))

            // Currency selector row — tappable, opens bottom sheet
            val currencySelected = selectedCurrency != null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (showCurrencyError) ErrorRed.copy(0.08f) else InputBg)
                    .border(
                        width = 1.dp,
                        color = when {
                            showCurrencyError -> ErrorRed
                            currencySelected  -> Gold.copy(0.6f)
                            else              -> BorderSubtle
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .then(
                        if (!isEditMode) Modifier.clickable { showCurrencySheet = true }
                        else Modifier
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment      = Alignment.CenterVertically,
                    horizontalArrangement  = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier              = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.AttachMoney,
                            null,
                            tint     = if (currencySelected) Gold else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                stringResource(R.string.currency_label),
                                fontSize      = 11.sp,
                                color         = when {
                                    showCurrencyError -> ErrorRed
                                    currencySelected  -> Gold
                                    else              -> TextMuted
                                },
                                fontWeight    = FontWeight.Medium,
                                letterSpacing = 0.3.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            if (currencySelected) {
                                Text(
                                    "${selectedCurrency!!.third}  ·  ${selectedCurrency!!.first} (${selectedCurrency!!.second})",
                                    fontSize   = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color      = TextPrimary,
                                    maxLines   = 1,
                                    overflow   = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    if (showCurrencyError) stringResource(R.string.currency_required)
                                    else stringResource(R.string.tap_to_select_currency),
                                    fontSize = 14.sp,
                                    color    = if (showCurrencyError) ErrorRed else TextMuted
                                )
                            }
                        }
                    }

                    if (!isEditMode) {
                        if (currencySelected) {
                            IconButton(
                                onClick  = { selectedCurrency = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    null,
                                    tint     = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Icon(
                                Icons.Default.ChevronRight,
                                null,
                                tint     = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (showCurrencyError) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.err_select_currency),
                    fontSize = 12.sp,
                    color    = ErrorRed,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }

            Spacer(Modifier.height(40.dp))

            // ── Primary CTA button ─────────────────────────────────────────
            Button(
                onClick = {
                    val trimmedName = spaceName.trim()

                    val nameOk     = trimmedName.isNotEmpty() && trimmedName !in existingNames
                    val currencyOk = selectedCurrency != null

                    showSpaceNameError = !nameOk
                    showCurrencyError  = !currencyOk

                    if (nameOk && currencyOk) {
                        isLoading = true
                        coroutineScope.launch {
                            try {
                                if (isEditMode && spaceId != null) {
                                    viewModel.editSpace(
                                        spaceId        = spaceId,
                                        name           = trimmedName,
                                        numberOfPeople = viewModel.getSpaceById(spaceId)?.numberOfPeople ?: 0
                                    )
                                    isLoading = false
                                    toastController.show(context.getString(R.string.space_updated_msg), ToastType.SUCCESS)
                                    onBackClick()
                                } else {
                                    val newId = viewModel.addSpace(
                                        name           = trimmedName,
                                        numberOfPeople = 0,
                                        currencyCode   = selectedCurrency!!.first,
                                        currencySymbol = selectedCurrency!!.second
                                    )
                                    isLoading = false
                                    toastController.show(context.getString(R.string.space_created_msg, trimmedName), ToastType.SUCCESS)
                                    onNext(newId, trimmedName)
                                }
                            } catch (e: Exception) {
                                isLoading = false
                                toastController.show(context.getString(R.string.err_generic_msg, e.message ?: ""), ToastType.ERROR, 5000L)
                            }
                        }
                    }
                },
                modifier  = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape     = RoundedCornerShape(16.dp),
                enabled   = !isLoading && (!countriesLoading || isEditMode),
                colors    = ButtonDefaults.buttonColors(
                    containerColor         = Gold,
                    contentColor           = GoldOnPrimary,
                    disabledContainerColor = Gold.copy(alpha = 0.38f),
                    disabledContentColor   = GoldOnPrimary.copy(alpha = 0.45f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(22.dp),
                        color       = GoldOnPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        if (isEditMode) stringResource(R.string.save_changes_btn) else stringResource(R.string.create_space_btn),
                        fontSize      = 15.sp,
                        fontWeight    = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

@Composable
private fun SectionLab(text: String) {
    Text(
        text          = text,
        fontSize      = 10.sp,
        fontWeight    = FontWeight.Bold,
        letterSpacing = 1.8.sp,
        color         = TextMuted
    )
}

// ─── Data class ───────────────────────────────────────────────────────────────

data class CurrencyItem(
    val currencyCode   : String,
    val currencyName   : String,
    val currencySymbol : String,
    val countryName    : String,
    val countryCode    : String,
    val flagUrl        : String
)