package com.mirageshots.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mirageshots.app.ui.components.CardFolderTile
import com.mirageshots.app.ui.components.IosQuickFilterRow
import com.mirageshots.app.ui.components.IosSearchPill
import com.mirageshots.app.ui.components.MirageInspectorSheet
import com.mirageshots.app.ui.components.ScreenshotGridCard

@Composable
fun MirageShotsApp(viewModel: ScreenshotsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showMirageInfoDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.syncDeviceScreenshots()
        }
    }

    BackHandler(enabled = state.selectedScreenshot != null || state.activeFolder != null) {
        when {
            state.selectedScreenshot != null -> viewModel.openScreenshot(null)
            state.activeFolder != null -> viewModel.openFolder(null)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top iOS-style Large Title & Action Pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.activeFolder != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.openFolder(null) }
                                .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Folders",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        // Mirage 22MB Status Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showMirageInfoDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = state.syncStatusText,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = {
                                    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        Manifest.permission.READ_MEDIA_IMAGES
                                    } else {
                                        Manifest.permission.READ_EXTERNAL_STORAGE
                                    }
                                    permissionLauncher.launch(perm)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "Sync Screenshots",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = { showNewFolderDialog = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New Folder",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = state.activeFolder?.name ?: "Screenshots",
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = state.activeFolder?.subtitle
                        ?: "${state.totalCount} indexed locally · ${state.folderCards.size} card folders",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                IosSearchPill(
                    query = state.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange
                )
            }

            IosQuickFilterRow(
                selected = state.quickFilter,
                onSelect = viewModel::onSelectQuickFilter
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Main Content: Card Folders + Screenshots Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.activeFolder == null && state.matchingFolders.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = if (state.searchQuery.isBlank()) "Smart Card Folders"
                            else "Matching Folders (${state.matchingFolders.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }

                    items(state.matchingFolders, key = { "folder_${it.folder.id}" }) { folderUi ->
                        CardFolderTile(
                            item = folderUi,
                            onClick = { viewModel.openFolder(folderUi.folder.id) }
                        )
                    }
                }

                item(span = { GridItemSpan(2) }) {
                    Text(
                        text = when {
                            state.activeFolder != null -> "${state.visibleScreenshots.size} Screenshots"
                            state.searchQuery.isNotBlank() -> "Visual & OCR Matches (${state.visibleScreenshots.size})"
                            else -> "Recent Screenshots"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                    )
                }

                if (state.visibleScreenshots.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No matching screenshots",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Try searching OCR text, colors, or tap Sync to scan your device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.visibleScreenshots, key = { it.id }) { shot ->
                        ScreenshotGridCard(
                            shot = shot,
                            onClick = { viewModel.openScreenshot(shot.id) },
                            onToggleStar = { viewModel.toggleStar(shot) }
                        )
                    }
                }
            }
        }

        // Full-Screen iOS-style Mirage Visual AI Inspector
        AnimatedVisibility(
            visible = state.selectedScreenshot != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            state.selectedScreenshot?.let { shot ->
                MirageInspectorSheet(
                    shot = shot,
                    folders = state.folderCards.map { it.folder },
                    onDismiss = { viewModel.openScreenshot(null) },
                    onMoveToFolder = { targetFolderId ->
                        viewModel.moveScreenshotToFolder(shot.id, targetFolderId)
                    },
                    onToggleStar = { viewModel.toggleStar(shot) },
                    onDelete = { viewModel.deleteScreenshot(shot.id) }
                )
            }
        }
    }

    if (showNewFolderDialog) {
        NewCardFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onCreate = { name, subtitle, color ->
                viewModel.createFolder(name, subtitle, color)
                showNewFolderDialog = false
            }
        )
    }

    if (showMirageInfoDialog) {
        AlertDialog(
            onDismissRequest = { showMirageInfoDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Mirage 22 MB Visual AI") },
            text = {
                Text(
                    "Powered by Cactus Compute Mirage (51.3M params, 2-bit quants, ~22 MB).\n\n" +
                        "Single-pass on-device perception:\n" +
                        "• Scene description & UI understanding\n" +
                        "• OCR text extraction\n" +
                        "• Object bounding boxes (0–1000)\n" +
                        "• Auto-categorization into Card Folders\n\n" +
                        "Native status: ${if (state.isNativeMirageActive) "libcactus.so + mirage.cact active" else "Preview Analyzer active (drop mirage.cact + libcactus.so to enable NPU/CPU inference)"}."
                )
            },
            confirmButton = {
                TextButton(onClick = { showMirageInfoDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun NewCardFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    val palette = listOf(0xFF007AFF, 0xFF34C759, 0xFFFF2D55, 0xFFFF9500, 0xFFAF52DE)
    var selectedColor by remember { mutableStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("New Card Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { selectedColor = hex }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColor == hex) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, subtitle, selectedColor) }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
