package com.luma.launcher.appdrawer

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppRepository
import com.luma.launcher.apps.AppShortcutItem
import com.luma.launcher.apps.ShortcutHelper
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.AppIconView

/**
 * Long-press contextual menu for any app: shows real dynamic/manifest app shortcuts
 * (when LUMA is default launcher), favorite toggle, add to folder, hide, app info, and uninstall.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: AppInfo,
    appRepository: AppRepository,
    iconPackKey: String?,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToFolder: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    var shortcuts by remember(app.packageName) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }

    LaunchedEffect(app.packageName) {
        shortcuts = ShortcutHelper.getShortcutsForPackage(context, app.packageName, app.label)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface.copy(alpha = 0.98f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconView(app = app, appRepository = appRepository, iconPackKey = iconPackKey, size = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }

            if (shortcuts.isNotEmpty()) {
                HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(vertical = 8.dp))
                shortcuts.forEach { sc ->
                    ShortcutRow(sc) {
                        onDismiss()
                        ShortcutHelper.launchShortcut(context, sc)
                    }
                }
            }

            HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(vertical = 8.dp))

            ContextActionRow(Icons.Rounded.PlayArrow, "Open ${app.label}") {
                onDismiss()
                onLaunch()
            }
            ContextActionRow(
                icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                title = if (isFavorite) "Remove from Favourites" else "Add to Favourites"
            ) {
                onToggleFavorite()
                onDismiss()
            }
            ContextActionRow(Icons.AutoMirrored.Rounded.DriveFileMove, "Add to Folder") {
                onDismiss()
                onAddToFolder()
            }
            ContextActionRow(Icons.Rounded.VisibilityOff, "Hide Application") {
                onHide()
                onDismiss()
            }
            ContextActionRow(Icons.Rounded.Info, "App Info") {
                onDismiss()
                onAppInfo()
            }
            if (!app.isSystemApp) {
                ContextActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Uninstall",
                    tintDanger = true
                ) {
                    onDismiss()
                    onUninstall()
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(shortcut: AppShortcutItem, onClick: () -> Unit) {
    val colors = LocalLumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val bm: Bitmap? = shortcut.iconBitmap
        if (bm != null) {
            Image(
                bitmap = bm.asImageBitmap(),
                contentDescription = shortcut.label,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(shortcut.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    title: String,
    tintDanger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalLumaColors.current
    val tint = if (tintDanger) colors.danger else colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (tintDanger) colors.danger else colors.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderViewSheet(
    folder: AppFolderUi,
    appRepository: AppRepository,
    iconPackKey: String?,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onRemoveApp: (AppInfo) -> Unit,
    onRenameFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit
) {
    val colors = LocalLumaColors.current
    var showRename by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface.copy(alpha = 0.98f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent)
                Spacer(Modifier.width(10.dp))
                Text(folder.name, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                TextButton(onClick = { showRename = true }) { Text("Rename", color = colors.accent) }
                IconButton(onClick = {
                    onDeleteFolder()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Folder", tint = colors.danger)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (folder.apps.isEmpty()) {
                Text(
                    "No apps in this folder yet. Long-press any app to add it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(folder.apps, key = { it.componentKey }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    onLaunchApp(app)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconView(app, appRepository, iconPackKey, size = 40.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onRemoveApp(app) }) {
                                Text("Remove", color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        var newName by remember { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = colors.cardSurfaceElevated,
            title = { Text("Rename Folder", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Folder name") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) onRenameFolder(newName.trim())
                        showRename = false
                    }
                ) { Text("Save", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
fun AddToFolderDialog(
    app: AppInfo,
    folders: List<AppFolderUi>,
    onDismiss: () -> Unit,
    onSelectFolder: (Long) -> Unit,
    onCreateFolderAndAdd: (String) -> Unit
) {
    val colors = LocalLumaColors.current
    var newFolderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurfaceElevated,
        title = { Text("Add ${app.label} to Folder", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cardSurface)
                            .clickable {
                                onSelectFolder(folder.id)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Text(folder.name, color = colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                    label = { Text("Or create new folder") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (newFolderName.isNotBlank()) {
                        onCreateFolderAndAdd(newFolderName.trim())
                        onDismiss()
                    }
                }
            ) { Text("Create & Add", color = colors.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = colors.textSecondary) }
        }
    )
}

@Composable
fun CreateFolderDialog(
    apps: List<AppInfo>,
    onDismiss: () -> Unit,
    onCreate: (String, List<AppInfo>) -> Unit
) {
    val colors = LocalLumaColors.current
    var name by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurfaceElevated,
        title = { Text("New Folder", color = colors.textPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Select apps", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(apps, key = { it.componentKey }) { app ->
                        val checked = app.componentKey in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selected.remove(app.componentKey)
                                    else selected.add(app.componentKey)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selected.add(app.componentKey)
                                    else selected.remove(app.componentKey)
                                }
                            )
                            Text(app.label, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onCreate(trimmed, apps.filter { it.componentKey in selected })
                        onDismiss()
                    }
                }
            ) { Text("Create", color = colors.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}
