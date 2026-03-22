package com.example.sharemate.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.TextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.R
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.model.SpaceDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SpaceListScreen(
    viewModel: ExpenseViewModel,
    onSpaceClick: (Long, String) -> Unit,
    onCreateSpace: () -> Unit,
    importUri: android.net.Uri? = null,
    parentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val spaces by viewModel.allSpaces.collectAsStateWithLifecycle(initialValue = emptyList())
    var showDeleteDialog by remember { mutableStateOf<SpaceEntity?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var importSpaceDto by remember { mutableStateOf<SpaceDto?>(null) }
    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.inspectSpace(context, it) { dto ->
                if (dto != null) {
                    importSpaceDto = dto
                } else {
                    Toast.makeText(context, "Invalid file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(importUri) {
        importUri?.let {
            viewModel.inspectSpace(context, it) { dto ->
                if (dto != null) {
                    importSpaceDto = dto
                } else {
                    Toast.makeText(context, "Invalid file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "My Spaces",
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        )
                        if (spaces.isNotEmpty()) {
                            Text(
                                "${spaces.size} space${if (spaces.size != 1) "s" else ""}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export Space") },
                            onClick = {
                                showMenu = false
                                showExportDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Import Space") },
                            onClick = {
                                showMenu = false
                                filePickerLauncher.launch(arrayOf("application/json", "application/octet-stream"))
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateSpace,
                icon = { Icon(Icons.Default.Add, contentDescription = "Create Space") },
                text = { Text("Create Space") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(parentPadding).padding(bottom = 10.dp)
            )
        },
        floatingActionButtonPosition = FabPosition.End
    ) { scaffoldPadding ->
        if (spaces.isEmpty()) {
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
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 11.4.dp),
                verticalArrangement = Arrangement.spacedBy(11.4.dp)
            ) {
                items(
                    items = spaces,
                    key = { it.id }
                ) { space ->
                    SpaceCard(
                        space = space,
                        onClick = { onSpaceClick(space.id, space.name) },
                        onLongPress = { showDeleteDialog = space },
                        viewModel = viewModel,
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

        showDeleteDialog?.let { space ->
            DeleteSpaceDialog(
                space = space,
                onDismiss = { showDeleteDialog = null },
                onConfirm = {
                    viewModel.deleteSpace(space)
                    showDeleteDialog = null
                }
            )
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
                        Toast.makeText(context, "Space imported successfully!", Toast.LENGTH_SHORT).show()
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
        title = { Text("Import Space?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Do you want to import this space?")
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
                        Text("${spaceDto.members.size} members • ${spaceDto.expenses.size} expenses")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Import")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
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
        title = { Text("Export Space") },
        text = {
            Column {
                Text("Select a space to export:", modifier = Modifier.padding(bottom = 8.dp))
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    TextField(
                        value = selectedSpace?.name ?: "Select Space",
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
                Text("Share")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpaceCard(
    space: SpaceEntity,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val memberCount by viewModel.getMembersForSpace(space.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = 3.8.dp,
                shape = RoundedCornerShape(19.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            )
            .combinedClickable(
                onClick = {
                    isPressed = true
                    onClick()
                    isPressed = false
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(19.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.9.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(15.2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(15.2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.8.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Workspaces,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(3.8.dp)
                ) {
                    Text(
                        text = space.name,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(11.4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = null,
                                modifier = Modifier.size(13.3.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${memberCount.size} members",
                                fontSize = 11.4.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Open",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun EmptySpaceState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.scale(0.95f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(114.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "App Logo",
                modifier = Modifier
                    .size(130.dp)  // Increased from 44.dp to 60.dp for zoom effect
                    .clip(CircleShape) .graphicsLayer {
                        scaleX = 1.3f  // Zoom in by 50%
                        scaleY = 1.3f  // Zoom in by 50%
                    },
                contentScale = ContentScale.Crop  // Changed from Fit to Crop
            )
        }

        Spacer(modifier = Modifier.height(22.8.dp))

        Text(
            text = "No Spaces Yet",
            fontSize = 22.8.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(7.6.dp))

        Text(
            text = "Create a space for your trip,\nevent, or group expense",
            fontSize = 13.3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(30.4.dp))

        Icon(
            Icons.Default.ArrowDownward,
            contentDescription = null,
            modifier = Modifier.size(30.4.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun DeleteSpaceDialog(
    space: SpaceEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                modifier = Modifier.size(30.4.dp),
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                "Delete Space?",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.6.dp)) {
                Text(
                    "Are you sure you want to delete \"${space.name}\"?",
                    fontSize = 15.2.sp
                )
                Text(
                    "⚠️ This will permanently delete all members and expenses in this space. This action cannot be undone.",
                    fontSize = 13.3.sp,
                    color = MaterialTheme.colorScheme.error,
                    lineHeight = 19.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(22.8.dp),
        modifier = Modifier.scale(0.95f)
    )
}
