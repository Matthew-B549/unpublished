package com.unpublished.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unpublished.app.data.AppEntry
import com.unpublished.app.share.InstructionTemplates

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListScreen(
    uiState: UnpublishedUiState,
    onRefresh: () -> Unit,
    onFilterSelected: (AppFilter) -> Unit,
    onSearchChanged: (String) -> Unit,
    onPickApkClick: () -> Unit,
    onShareApp: (AppEntry) -> Unit,
    onShareSelf: () -> Unit,
    onTogglePin: (AppEntry) -> Unit,
    onToggleHide: (AppEntry) -> Unit,
    onSaveInstructions: (String?) -> Unit,
    onClearSnackbar: () -> Unit,
    onCloseShareSheet: () -> Unit,
    onShareFile: (AppEntry) -> Unit,
    onCopyInstructions: (AppEntry) -> Unit,
    onShareInstructionsOnly: (AppEntry) -> Unit,
    onStartWifiShare: (AppEntry) -> Unit,
    onStopWifiShare: () -> Unit,
    instructionsPreviewProvider: (AppEntry) -> String
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showInstructionsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Unpublished",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.customCount} custom app${if (uiState.customCount == 1) "" else "s"} ready to share",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showInstructionsDialog = true }) {
                        Icon(Icons.Default.Description, contentDescription = "Edit install instructions")
                    }
                    IconButton(onClick = onShareSelf) {
                        Icon(Icons.Default.Share, contentDescription = "Share Unpublished app")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh apps")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPickApkClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Pick .apk") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("Search apps or package name...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.filter == AppFilter.CUSTOM_ONLY,
                        onClick = { onFilterSelected(AppFilter.CUSTOM_ONLY) },
                        label = { Text("Custom (${uiState.customCount})") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.filter == AppFilter.ALL_USER,
                        onClick = { onFilterSelected(AppFilter.ALL_USER) },
                        label = { Text("All Installed (${uiState.allVisibleCount})") }
                    )
                }
                if (uiState.hiddenCount > 0 || uiState.filter == AppFilter.HIDDEN) {
                    item {
                        FilterChip(
                            selected = uiState.filter == AppFilter.HIDDEN,
                            onClick = { onFilterSelected(AppFilter.HIDDEN) },
                            label = { Text("Hidden (${uiState.hiddenCount})") }
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.visibleApps.isEmpty() -> {
                    EmptyAppsState(
                        filter = uiState.filter,
                        hasSearch = uiState.searchQuery.isNotBlank(),
                        onShowAll = { onFilterSelected(AppFilter.ALL_USER) },
                        onPickApk = onPickApkClick
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.visibleApps, key = { it.id }) { app ->
                            AppRowCard(
                                app = app,
                                isPinned = app.id in uiState.pinnedIds,
                                isHidden = app.id in uiState.hiddenIds,
                                onShareClick = { onShareApp(app) },
                                onTogglePin = { onTogglePin(app) },
                                onToggleHide = { onToggleHide(app) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInstructionsDialog) {
        InstructionsEditorDialog(
            currentTemplate = uiState.customInstructions ?: InstructionTemplates.DEFAULT_TEMPLATE,
            onDismiss = { showInstructionsDialog = false },
            onSave = { newText ->
                onSaveInstructions(newText)
                showInstructionsDialog = false
            },
            onReset = {
                onSaveInstructions(null)
                showInstructionsDialog = false
            }
        )
    }

    uiState.selectedApp?.let { selected ->
        ShareBottomSheet(
            app = selected,
            isExporting = uiState.isExporting,
            wifiSession = uiState.wifiSession,
            instructionsPreview = instructionsPreviewProvider(selected),
            onDismiss = onCloseShareSheet,
            onShareFile = { onShareFile(selected) },
            onCopyInstructions = { onCopyInstructions(selected) },
            onShareInstructionsOnly = { onShareInstructionsOnly(selected) },
            onStartWifiShare = { onStartWifiShare(selected) },
            onStopWifiShare = onStopWifiShare
        )
    }
}

@Composable
private fun AppRowCard(
    app: AppEntry,
    isPinned: Boolean,
    isHidden: Boolean,
    onShareClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onShareClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(drawable = app.icon, fallbackLetter = app.name.take(1).uppercase())

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "v${app.versionName} · ${app.formattedSize}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (app.installSource.isCustom) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = app.installSource.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (app.installSource.isCustom) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (app.isSplitApk) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Split APK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onShareClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share")
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Unpin" else "Pin to top") },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isHidden) "Unhide app" else "Hide from list") },
                        onClick = {
                            menuExpanded = false
                            onToggleHide()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppIconImage(
    drawable: Drawable?,
    fallbackLetter: String,
    sizeDp: Int = 48
) {
    val bitmap: ImageBitmap? = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, 128, 128)
                d.draw(canvas)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackLetter,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun EmptyAppsState(
    filter: AppFilter,
    hasSearch: Boolean,
    onShowAll: () -> Unit,
    onPickApk: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when {
                hasSearch -> "No matching apps"
                filter == AppFilter.CUSTOM_ONLY -> "No custom apps detected yet"
                filter == AppFilter.HIDDEN -> "No hidden apps"
                else -> "No apps found"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (filter == AppFilter.CUSTOM_ONLY && !hasSearch) {
                "Apps installed via Android Studio, ADB, or sideloaded APKs show up here automatically. You can also pick any .apk file from storage."
            } else {
                "Try clearing your search or picking a local .apk file."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filter == AppFilter.CUSTOM_ONLY) {
                OutlinedButton(onClick = onShowAll) {
                    Text("View All Installed")
                }
            }
            Button(onClick = onPickApk) {
                Text("Pick .apk File")
            }
        }
    }
}

@Composable
private fun InstructionsEditorDialog(
    currentTemplate: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: () -> Unit
) {
    var text by remember(currentTemplate) { mutableStateOf(currentTemplate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Install Instructions Template") },
        text = {
            Column {
                Text(
                    text = "Placeholders: {app_name}, {version}, {file_name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    textStyle = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) {
                    Text("Reset")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
