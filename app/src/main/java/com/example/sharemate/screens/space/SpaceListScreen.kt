package com.example.sharemate.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.TextField
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.R
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.model.SpaceDto
import com.example.sharemate.screens.profile.UserAvatarDisplay
import com.example.sharemate.ui.components.LottieLoading
import com.example.sharemate.ui.components.NotificationBell
import com.example.sharemate.ui.components.ErrorState
import com.example.sharemate.ui.components.EmptyState
import com.example.sharemate.fcm.RequestNotificationPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceListScreen(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    onSpaceClick: (Long, String) -> Unit,
    onCreateSpace: () -> Unit,
    onProfileClick: () -> Unit,
    onBalanceClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    importUri: android.net.Uri? = null,
    parentPadding: PaddingValues = PaddingValues(0.dp)
) {
    // Request POST_NOTIFICATIONS permission on Android 13+
    RequestNotificationPermission()

    val haptic = LocalHapticFeedback.current
    val spacesState by viewModel.allSpaces.collectAsStateWithLifecycle()
    val spaces = spacesState ?: emptyList()
    val isLoading = spacesState == null
    val repoError by viewModel.repositoryError.collectAsStateWithLifecycle()
    var showExportDialog by remember { mutableStateOf(false) }
    var importSpaceDto by remember { mutableStateOf<SpaceDto?>(null) }
    val context = LocalContext.current
    val toastController = com.example.sharemate.ui.components.LocalToastController.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )

    LaunchedEffect(importUri) {
        importUri?.let {
            viewModel.inspectSpace(context, it) { dto ->
                if (dto != null) {
                    importSpaceDto = dto
                } else {
                    toastController.show(context.getString(R.string.invalid_file_msg), com.example.sharemate.ui.components.ToastType.ERROR)
                }
            }
        }
    }

    // Handle delayed loading to prevent UI flash
    var showLoading by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            kotlinx.coroutines.delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }
    // ─── Premium Palette ─────────────────────────────────────────
    val themeBg = MaterialTheme.colorScheme.background
    val themeSurface = MaterialTheme.colorScheme.surface
    val goldAccent = Color(0xFFD4873A)
    val goldLight = Color(0xFFE8A84C)
    val goldDark = Color(0xFF8B5A1F)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Scaffold(
        containerColor = themeBg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                stringResource(R.string.my_spaces_title),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = textPrimary,
                                letterSpacing = (-0.3).sp
                            )
                            if (spaces.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(goldAccent, CircleShape)
                                    )
                                    Text(
                                        stringResource(R.string.space_count_label, spaces.size, if (spaces.size != 1) "s" else ""),
                                        fontSize = 12.sp,
                                        color = textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = themeSurface,
                        titleContentColor = textPrimary,
                        actionIconContentColor = textSecondary,
                        navigationIconContentColor = textPrimary
                    ),
                    actions = {
                        NotificationBell(
                            unreadCount = unreadNotificationCount,
                            onClick = onNotificationsClick
                        )
                    }
                )
                // Subtle bottom border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(borderColor)
                )
            }
        }
    ) { scaffoldPadding ->
        if (isLoading) {
            if (showLoading) {
                SpaceListShimmer(
                    modifier = Modifier.padding(scaffoldPadding)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().padding(scaffoldPadding))
            }
        } else if (repoError != null && spaces.isEmpty()) {
            ErrorState(
                message = repoError ?: stringResource(R.string.err_check_connection),
                onRetry = { viewModel.clearError() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
            )
        } else if (spaces.isEmpty()) {
            EmptySpaceState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = spaces,
                    key = { it.id }
                ) { space ->
                    SpaceCard(
                        space = space,
                        viewModel = viewModel,
                        onClick = { onSpaceClick(space.id, space.name) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }



        if (showExportDialog) {
            ExportSpaceDialog(
                spaces = spaces,
                onDismiss = { showExportDialog = false },
                onExport = { spaceId ->
                    viewModel.exportSpace(context, spaceId)
                    showExportDialog = false
                }
            )
        }

        importSpaceDto?.let { dto ->
            ImportConfirmationDialog(
                spaceDto = dto,
                onDismiss = { importSpaceDto = null },
                onConfirm = {
                    viewModel.saveImportedSpace(dto) {
                        importSpaceDto = null
                        toastController.show(context.getString(R.string.space_imported_msg), com.example.sharemate.ui.components.ToastType.SUCCESS)
                    }
                }
            )
        }
    }
}

@Composable
fun ImportConfirmationDialog(
    spaceDto: SpaceDto,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Workspaces,
                contentDescription = null,
                modifier = Modifier.size(30.4.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.import_space_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.import_space_desc))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = spaceDto.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(stringResource(R.string.import_space_stats, spaceDto.members.size, spaceDto.expenses.size))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.import_btn))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_btn))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSpaceDialog(
    spaces: List<SpaceEntity>,
    onDismiss: () -> Unit,
    onExport: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedSpace by remember { mutableStateOf<SpaceEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_space_title)) },
        text = {
            Column {
                Text(stringResource(R.string.select_space_export_desc), modifier = Modifier.padding(bottom = 8.dp))
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    TextField(
                        value = selectedSpace?.name ?: stringResource(R.string.select_space_hint),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = ExposedDropdownMenuDefaults.textFieldColors(),
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        spaces.forEach { space ->
                            DropdownMenuItem(
                                text = { Text(space.name) },
                                onClick = {
                                    selectedSpace = space
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedSpace?.let { onExport(it.id) } },
                enabled = selectedSpace != null
            ) {
                Text(stringResource(R.string.share_btn))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_btn))
            }
        }
    )
}

@Composable
fun SpaceCard(
    space: SpaceEntity,
    viewModel: ExpenseViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {  // Premium palette
    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outlineVariant
    val goldAccent = Color(0xFFD4873A)
    val goldLight = Color(0xFFE8A84C)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    // Colorful avatars per space
    val spaceColors = listOf(
        Color(0xFFD4873A), Color(0xFF3B82F6), Color(0xFF10B981),
        Color(0xFFF59E0B), Color(0xFF8B5CF6), Color(0xFFEF4444),
        Color(0xFF06B6D4), Color(0xFFEC4899)
    )
    val spaceColor = spaceColors[(space.id % spaceColors.size).toInt()]
    val spaceInitials = space.name.split(" ")
        .take(2)
        .joinToString("") { it.firstOrNull()?.uppercase() ?: "" }

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    // Dynamically fetch actual member count to fix legacy desyncs
    var actualMemberCount by remember { mutableStateOf(space.numberOfPeople) }
    LaunchedEffect(space.id) {
        try {
            actualMemberCount = viewModel.getMemberCountInSpace(space.id)
        } catch (e: Exception) {
            // fallback to static numberOfPeople if fetch fails
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable {
                isPressed = true
                onClick()
                isPressed = false
            },
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Colorful avatar with initials
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(spaceColor.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spaceInitials,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = spaceColor
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = space.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        letterSpacing = (-0.2).sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = goldAccent.copy(alpha = 0.7f)
                        )
                        Text(
                            text = stringResource(R.string.members_count_label, actualMemberCount.toString(), if (actualMemberCount != 1) "s" else ""),
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                }
            }

            // Chevron in subtle circle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(0xFF2A2927), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = stringResource(R.string.open_desc),
                    tint = textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EmptySpaceState(modifier: Modifier = Modifier) {
    EmptyState(
        imageRes = R.drawable.empty_space,
        title = stringResource(R.string.no_spaces_title),
        description = stringResource(R.string.no_spaces_desc),
        modifier = modifier
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Space List Shimmer — skeleton matching SpaceCard dimensions
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SpaceListShimmer(modifier: Modifier = Modifier) {
    val shimmer = rememberInfiniteTransition(label = "spaceShimmer")
    val shimmerX by shimmer.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "shimmerX"
    )

    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outlineVariant
    val surface3 = MaterialTheme.colorScheme.surfaceVariant
    val divider = MaterialTheme.colorScheme.outlineVariant

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(5) {
            val shimmerBrush = Brush.linearGradient(
                listOf(surface3, divider, surface3),
                start = Offset(shimmerX, 0f),
                end = Offset(shimmerX + 250f, 0f)
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Avatar skeleton
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(shimmerBrush)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Name skeleton
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(shimmerBrush)
                            )
                            // Members count skeleton
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(shimmerBrush)
                            )
                        }
                    }
                    // Chevron skeleton
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(shimmerBrush)
                    )
                }
            }
        }
    }
}
