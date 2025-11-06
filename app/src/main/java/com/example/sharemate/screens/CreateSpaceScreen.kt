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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSpaceScreen(
    viewModel: ExpenseViewModel,
    currencyViewModel: CurrencyViewModel,
    onNext: (Long, String, Int) -> Unit,
    onBackClick: () -> Unit
) {
    var spaceName by remember { mutableStateOf("") }
    var numberOfPeople by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var showSpaceNameError by remember { mutableStateOf(false) }
    var showPeopleError by remember { mutableStateOf(false) }
    var showCurrencyError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var currencySearchQuery by remember { mutableStateOf("") }
    var showCurrencyDropdown by remember { mutableStateOf(false) }
    var isCurrencyEditMode by remember { mutableStateOf(false) } // NEW: Track edit mode
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current // NEW: Keyboard controller

    val countries by currencyViewModel.countries.collectAsStateWithLifecycle(initialValue = emptyList())
    val countriesLoading by currencyViewModel.isLoading.collectAsStateWithLifecycle(initialValue = false)

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val existingSpaceNames by viewModel.allSpaces
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val existingNames = existingSpaceNames.map { it.name.trim() }


    val filteredList = countries.flatMap { country ->
        country.currencies?.map { (code, info) ->
            CurrencyItem(
                currencyCode = code,
                currencySymbol = info.symbol,
                countryName = country.name.common,
                countryCode = country.countryCode,
                flagUrl = country.flags.png
            )
        } ?: emptyList()
    }.distinctBy { it.currencyCode }

    val query = currencySearchQuery.trim().lowercase()

    val currencyList = if (query.isBlank()) {
        filteredList
    } else {

        filteredList.filter { item ->
            item.countryName.lowercase().startsWith(query) ||
                    item.countryCode.lowercase().startsWith(query) ||
                    item.currencyCode.lowercase().startsWith(query)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Create Space",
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
                    titleContentColor = MaterialTheme.colorScheme.onSurface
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
            // Progress indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { 0.5f },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                "Step 1 of 2",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp)
            )
            // Cute workspace icon
            // Replace the icon section with this:
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .size(60.dp)  // Increased from 44.dp to 60.dp for zoom effect
                            .clip(CircleShape) .graphicsLayer {
                                scaleX = 1.3f  // Zoom in by 50%
                                scaleY = 1.3f  // Zoom in by 50%
                            },
                        contentScale = ContentScale.Crop  // Changed from Fit to Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Title
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Space Details",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    "Create a space for your trip, event, or group expense tracking",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = spaceName,
                onValueChange = {
                    spaceName = it
                    showSpaceNameError = false
                },
                label = { Text("Space Name") },
                placeholder = { Text("e.g., Goa Trip, Team Dinner") },
                leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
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
                shape = RoundedCornerShape(12.dp)
            )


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
                    label = {  Text(
                        "People",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )},
                    placeholder = { Text("1-100") },
                    leadingIcon = {
                        Icon(Icons.Default.Group, contentDescription = null)
                    },
                    isError = showPeopleError,
                    supportingText = {
                        if (showPeopleError) {
                            Text("1-100", fontSize = 11.sp)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                            currencySearchQuery = it
                            isCurrencyEditMode = true 
                            showCurrencyError = false
                            showCurrencyDropdown = true
                        },
                        label = {  Text(
                            "Currency",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        ) },
                        placeholder = { Text("Search...") },
                        leadingIcon = {
                            Icon(Icons.Default.AttachMoney, contentDescription = null)
                        },
                        trailingIcon = {
                            if (selectedCurrency != null && !isCurrencyEditMode) {
                                // FIX: Show clear button when currency is selected
                                IconButton(
                                    onClick = {
                                        selectedCurrency = null
                                        currencySearchQuery = ""
                                        isCurrencyEditMode = false
                                        showCurrencyDropdown = false
                                    }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear currency")
                                }
                            } else {
                                // FIX: Show dropdown toggle only in edit mode
                                IconButton(
                                    onClick = {
                                        showCurrencyDropdown = !showCurrencyDropdown
                                    }
                                ) {
                                    Icon(
                                        if (showCurrencyDropdown) Icons.Default.KeyboardArrowUp
                                        else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle dropdown"
                                    )
                                }
                            }
                        },
                        isError = showCurrencyError,
                        supportingText = {
                            if (showCurrencyError) {
                                Text("Select currency", fontSize = 11.sp)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done // FIX: Add IME action
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (isCurrencyEditMode) {
                                    keyboardController?.hide()
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Currency Dropdown
            if (showCurrencyDropdown && currencyList.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp).padding(bottom = 18.dp),

                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(currencyList.take(50)) { item ->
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
                                        isCurrencyEditMode = false // FIX: Reset edit mode
                                        showCurrencyError = false
                                        keyboardController?.hide() // FIX: Dismiss keyboard
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Flag
                                AsyncImage(
                                    model = item.flagUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                // Country Name
                                Text(
                                    text = item.countryName,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )

                                // Currency Code
                                Text(
                                    text = item.currencyCode,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (currencyList.indexOf(item) < currencyList.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            } else if (showCurrencyDropdown && countriesLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            }

            // Next Button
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
                            val spaceId = viewModel.addSpace(
                                name = trimmedName,
                                numberOfPeople = peopleCount,
                                currencyCode = selectedCurrency!!.first,
                                currencySymbol = selectedCurrency!!.second
                            )
                            isLoading = false
                            onNext(spaceId, trimmedName, peopleCount)
                        }
                    }

                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading && !countriesLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                    }
                }
            }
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
