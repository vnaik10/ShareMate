package com.example.sharemate.screens.crudscreen
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import com.example.sharemate.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Workspaces

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

// ui/screens/AddMembersScreen.kt
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMembersScreen(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    spaceId: Long,
    spaceName: String,
    numberOfPeople: Int,
    onFinish: (Long) -> Unit,
    onBackClick: () -> Unit
) {
    val name by authViewModel.currentUserDisplayName.collectAsState()
    val currentUserName = name ?: "User"
    
    var memberNames by remember(numberOfPeople) { 
        mutableStateOf(
            List(numberOfPeople) { index -> 
                if (index == 0) currentUserName else "" 
            }
        ) 
    }

    var showErrors by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val handleBack = {
        viewModel.cancelSpaceCreation(spaceId)
        onBackClick()
    }

    BackHandler(onBack = { handleBack() })

    // Premium Palette Definitions
    val bgDark = Color(0xFF0F0E0D)
    val surfaceDark = Color(0xFF1E1D1B)
    val borderDark = Color(0xFF2A2825)
    val inputBg = Color(0xFF141311)
    val textPrimary = Color(0xFFF2EDE8)
    val textMuted = Color(0xFF9E9690)
    val goldAccent = Color(0xFFD4873A)
    val goldTextOnPrimary = Color(0xFF21170D)
    val errorColor = Color(0xFFCF6679)

    // Custom TextField Colors
    val premiumTextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = goldAccent,
        unfocusedBorderColor = borderDark,
        focusedContainerColor = inputBg,
        unfocusedContainerColor = inputBg,
        errorContainerColor = inputBg,
        disabledContainerColor = inputBg.copy(alpha = 0.5f),
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        disabledTextColor = textMuted,
        focusedPlaceholderColor = textMuted,
        unfocusedPlaceholderColor = textMuted,
        focusedLabelColor = goldAccent,
        unfocusedLabelColor = textMuted,
        focusedLeadingIconColor = goldAccent,
        unfocusedLeadingIconColor = textMuted,
        errorTextColor = textPrimary,
        errorBorderColor = errorColor,
        errorLeadingIconColor = errorColor,
        errorSupportingTextColor = errorColor,
        errorLabelColor = errorColor
    )

    Scaffold(
        containerColor = bgDark,
        topBar = {
            TopAppBar(
                title = { 
                    Text(stringResource(R.string.add_members_screen_title), fontWeight = FontWeight.Bold, color = textPrimary) 
                },
                navigationIcon = {
                    IconButton(onClick = { handleBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back_desc), tint = textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgDark
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Progress and header
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Premium Progress indicator
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = goldAccent,
                    trackColor = borderDark,
                    strokeCap = StrokeCap.Round
                )
                
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    stringResource(R.string.step_2_of_2),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = goldAccent
                )

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = surfaceDark
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(listOf(borderDark, borderDark))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(goldAccent.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .border(1.dp, goldAccent.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Workspaces,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                spaceName,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.members_needed, numberOfPeople),
                                fontSize = 13.sp,
                                color = textMuted
                            )
                        }
                    }
                }
            }

            // Scrollable member list
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(memberNames) { index, name ->
                    OutlinedTextField(
                        value = name,
                        onValueChange = { newValue ->
                            // Filter out special characters (allow letters, digits, spaces, ., -, _)
                            val filteredValue = newValue.filter {
                                it.isLetterOrDigit() || it == ' ' || it == '.' || it == '-' || it == '_'
                            }
                            if (filteredValue.length <= 25) {
                                memberNames = memberNames.toMutableList().apply {
                                    this[index] = filteredValue
                                }
                                showErrors = false
                            }
                        },
                        label = { Text(stringResource(R.string.member_n_name, index + 1)) },
                        placeholder = { Text("") },
                        readOnly = index == 0,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(goldAccent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    color = goldAccent,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        trailingIcon = if (index == 0) {
                            {
                                Text(
                                    stringResource(R.string.you_tag),
                                    color = goldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            }
                        } else null,
                        isError = showErrors && name.isBlank(),
                        supportingText = {
                            if (showErrors && name.isBlank()) {
                                Text(stringResource(R.string.name_required))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = premiumTextFieldColors
                    )
                }
            }

            // Bottom button
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                if (showErrors) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = inputBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(listOf(errorColor.copy(alpha=0.5f), errorColor.copy(alpha=0.5f)))
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = errorColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                stringResource(R.string.err_fill_all_names),
                                color = errorColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isSaving) return@Button
                        val allValid = memberNames.all { it.isNotBlank() }
                        if (allValid) {
                            isSaving = true
                            val trimmedNames = memberNames.map { it.trim() }
                            viewModel.addMultipleMembers(trimmedNames, spaceId, authViewModel.currentUserId)
                            onFinish(spaceId)
                        } else {
                            showErrors = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = goldTextOnPrimary
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.create_space_final_btn), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
