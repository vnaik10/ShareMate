// ui/screens/CreateSpaceScreen.kt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharemate.R

import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import kotlinx.coroutines.launch
import kotlin.compareTo
import kotlin.text.compareTo

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSpaceScreen(
    viewModel: ExpenseViewModel,
    currencyViewModel: CurrencyViewModel,
    onNext: (Long, String, Int) -> Unit,
    onBackClick: () -> Unit,
    spaceId: Long? = null
) {
    val isEditMode = spaceId != null && spaceId > 0
    val context = LocalContext.current

    var spaceName by remember { mutableStateOf("") }
    var numberOfPeople by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var showSpaceNameError by remember { mutableStateOf(false) }
    var showPeopleError by remember { mutableStateOf(false) }
    var showCurrencyError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var currencySearchQuery by remember { mutableStateOf("") }
    var showCurrencyDropdown by remember { mutableStateOf(false) }
    var isCurrencyEditMode by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val countries by currencyViewModel.countries.collectAsStateWithLifecycle(initialValue = emptyList())
    val countriesLoading by currencyViewModel.isLoading.collectAsStateWithLifecycle(initialValue = false)
    val isUsingFallback by currencyViewModel.isUsingFallback.collectAsStateWithLifecycle(initialValue = false)

    // Show toast when dropdown is opened and using fallback
    LaunchedEffect(showCurrencyDropdown, isUsingFallback) {
        if (showCurrencyDropdown && isUsingFallback) {
            Toast.makeText(
                context,
                "Connect to internet to load more countries if you can't find yours",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val existingSpaceNames by viewModel.allSpaces
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Exclude current space name from validation in edit mode
    val existingNames = remember(existingSpaceNames, spaceName, isEditMode) {
        if (isEditMode) {
            existingSpaceNames.filter { it.id != spaceId }.map { it.name.trim() }
        } else {
            existingSpaceNames.map { it.name.trim() }
        }
    }

    // Load existing space data if in edit mode
    LaunchedEffect(spaceId) {
        if (isEditMode && spaceId != null) {
            val space = viewModel.getSpaceById(spaceId)
            if (space != null) {
                spaceName = space.name
                numberOfPeople = space.numberOfPeople.toString()
                selectedCurrency = Triple(space.currencyCode, space.currencySymbol, "") // Country name unknown, but code/symbol enough
                currencySearchQuery = "${space.currencyCode} - ${space.currencySymbol}"
            }
        }
    }

    val filteredList = remember(countries) {
        countries.flatMap { country ->
            country.currencies?.map { (code, info) ->
                CurrencyItem(
                    currencyCode = code,
                    currencySymbol = info.symbol,
                    countryName = country.name.common,
                    countryCode = country.countryCode,
                    flagUrl = country.flags.png
                )
            } ?: emptyList()
        }
    }

    val query = currencySearchQuery.trim().lowercase()

    val currencyList = remember(filteredList, query) {
        if (query.isBlank()) {
            filteredList
        } else {
            filteredList.filter { item ->
                item.countryName.lowercase().startsWith(query) ||
                        item.countryCode.lowercase().startsWith(query) ||
                        item.currencyCode.lowercase().startsWith(query)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEditMode) "Edit Space" else "Create Space",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            if (!isEditMode) {
                // Progress indicator
                LinearProgressIndicator(
                    progress = { 0.5f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Step 1 of 2",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Header Section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Workspaces,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column {
                    Text(
                        if (isEditMode) "Update Details" else "Space Details",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (isEditMode) "Update your space information" else "Name your space and set the currency",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Form Fields
            OutlinedTextField(
                value = spaceName,
                onValueChange = {
                    spaceName = it
                    showSpaceNameError = false
                },
                label = { Text("Space Name") },
                placeholder = { Text("e.g., Goa Trip, Team Dinner") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                isError = showSpaceNameError,
                supportingText = {
                    if (showSpaceNameError) {
                        Text(
                            text = when {
                                spaceName.trim().isEmpty() -> "Please enter a space name"
                                spaceName.trim() in existingNames -> "This space name already exists"
                                else -> ""
                            },
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Number of People (40%)
                OutlinedTextField(
                    value = numberOfPeople,
                    onValueChange = {
                        if (it.isEmpty() || (it.all { char -> char.isDigit() } && it.length <= 3)) {
                            numberOfPeople = it
                            showPeopleError = false
                        }
                    },
                    label = { Text("People", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("1-100") },
                    leadingIcon = { Icon(Icons.Default.Group, contentDescription = null) },
                    isError = showPeopleError,
                    supportingText = {
                        if (showPeopleError) {
                            Text("1-100", fontSize = 11.sp)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(0.4f),
                    shape = RoundedCornerShape(12.dp),
                )

                // Currency Selection (60%)
                Box(modifier = Modifier.weight(0.6f)) {
                    OutlinedTextField(
                        value = if (selectedCurrency != null && !isCurrencyEditMode)
                            "${selectedCurrency!!.first} - ${selectedCurrency!!.second}"
                        else
                            currencySearchQuery,
                        onValueChange = {
                            if (!isEditMode) {
                                currencySearchQuery = it
                                isCurrencyEditMode = true
                                showCurrencyError = false
                                showCurrencyDropdown = true
                            }
                        },
                        label = { Text("Currency", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("Search...") },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                        trailingIcon = {
                            if (!isEditMode) {
                                IconButton(
                                    onClick = {
                                        if (selectedCurrency != null && !isCurrencyEditMode) {
                                            selectedCurrency = null
                                            currencySearchQuery = ""
                                            isCurrencyEditMode = false
                                            showCurrencyDropdown = false
                                        } else {
                                            showCurrencyDropdown = !showCurrencyDropdown
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (selectedCurrency != null && !isCurrencyEditMode) Icons.Default.Close
                                        else if (showCurrencyDropdown) Icons.Default.KeyboardArrowUp
                                        else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle dropdown"
                                    )
                                }
                            }
                        },
                        isError = showCurrencyError,
                        supportingText = {
                            if (showCurrencyError) {
                                Text("Required", fontSize = 11.sp)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (isCurrencyEditMode) {
                                    keyboardController?.hide()
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isEditMode,
                        readOnly = isEditMode
                    )
                }
            }

            // Currency Dropdown
            if (showCurrencyDropdown && !isEditMode) {
                if (currencyList.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .padding(bottom = 18.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(currencyList) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedCurrency = Triple(
                                                item.currencyCode,
                                                item.currencySymbol,
                                                item.countryName
                                            )
                                            currencySearchQuery = ""
                                            showCurrencyDropdown = false
                                            isCurrencyEditMode = false
                                            showCurrencyError = false
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.flagUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Text(
                                        text = item.countryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = item.currencyCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                                )
                            }
                        }
                    }
                } else if (countriesLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(24.dp))

            // Next/Save Button
            Button(
                onClick = {
                    val trimmedName = spaceName.trim()
                    val peopleCount = numberOfPeople.toIntOrNull()

                    val isSpaceNameValid = trimmedName.isNotEmpty() && trimmedName !in existingNames
                    val isPeopleValid = peopleCount != null && peopleCount in 1..100
                    val isCurrencyValid = selectedCurrency != null

                    showSpaceNameError = !isSpaceNameValid
                    showPeopleError = !isPeopleValid
                    showCurrencyError = !isCurrencyValid

                    if (isSpaceNameValid && isPeopleValid && isCurrencyValid) {
                        isLoading = true
                        coroutineScope.launch {
                            try {
                                if (isEditMode && spaceId != null) {
                                    viewModel.editSpace(
                                        spaceId = spaceId,
                                        name = trimmedName,
                                        numberOfPeople = peopleCount!!
                                    )
                                    isLoading = false
                                    onBackClick()
                                } else {
                                    val newSpaceId = viewModel.addSpace(
                                        name = trimmedName,
                                        numberOfPeople = peopleCount!!,
                                        currencyCode = selectedCurrency!!.first,
                                        currencySymbol = selectedCurrency!!.second
                                    )
                                    isLoading = false
                                    onNext(newSpaceId, trimmedName, peopleCount)
                                }
                            } catch (e: Exception) {
                                isLoading = false
                                android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = !isLoading && (!countriesLoading || isEditMode),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        if (isEditMode) "Save Changes" else "Continue",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isEditMode) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Data class for currency items
data class CurrencyItem(
    val currencyCode: String,
    val currencySymbol: String,
    val countryName: String,
    val countryCode: String,
    val flagUrl: String
)
