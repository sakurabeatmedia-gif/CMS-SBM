package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.domain.model.MediaAsset
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun MediaLibraryScreen(
    dataVm: CmsDataViewModel,
    onNotify: (String) -> Unit
) {
    val assets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val buckets = listOf("all", "site-assets", "novel-covers", "chapter-images", "avatars", "banners", "advertisements")
    var selectedBucket by remember { mutableStateOf("all") }
    var uploadBucket by remember { mutableStateOf("site-assets") }
    var uploadFolder by remember { mutableStateOf("general") }
    var search by remember { mutableStateOf("") }
    var previewAsset by remember { mutableStateOf<MediaAsset?>(null) }
    var renameTarget by remember { mutableStateOf<MediaAsset?>(null) }
    var replaceTarget by remember { mutableStateOf<MediaAsset?>(null) }
    var deleteTarget by remember { mutableStateOf<MediaAsset?>(null) }

    val replaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = replaceTarget
        if (uri != null && target != null) {
            val mime = context.contentResolver.getType(uri) ?: target.mimeType.ifBlank { "image/jpeg" }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                dataVm.replaceMedia(target, bytes, mime)
            }
            replaceTarget = null
        }
    }

    LaunchedEffect(Unit) { dataVm.loadMedia() }

    val filtered = remember(assets, selectedBucket, search) {
        assets.filter { a ->
            (selectedBucket == "all" || a.bucket == selectedBucket) &&
                (search.isBlank() || a.fileName.contains(search, true) || a.folder.contains(search, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Supabase Media Library",
                subtitle = "Upload, preview, rename, replace, copy URL, and organize Storage buckets",
                action = {
                    MediaUploadPickerButton(
                        label = "Upload",
                        onImagePicked = { name, mime, bytes ->
                            val targetBucket = if (selectedBucket == "all") uploadBucket else selectedBucket
                            dataVm.uploadMedia(targetBucket, uploadFolder, name, mime, bytes)
                        }
                    )
                }
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search file name or folder…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = uploadFolder,
                        onValueChange = { uploadFolder = it },
                        label = { Text("Folder") },
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(buckets) { b ->
                        FilterChip(
                            selected = selectedBucket == b,
                            onClick = {
                                selectedBucket = b
                                if (b != "all") uploadBucket = b
                            },
                            label = { Text(b) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PermMedia,
                    title = "No media assets in this view",
                    message = "Tap 'Upload' to push images directly to Supabase Storage."
                )
            }
        } else {
            items(filtered, key = { it.id }) { asset ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = asset.publicUrl,
                            contentDescription = asset.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(asset.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${asset.bucket}/${asset.folder} • ${(asset.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                asset.publicUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(asset.publicUrl))
                                onNotify("Copied public URL")
                            }) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy URL") }
                            IconButton(onClick = { previewAsset = asset }) {
                                Icon(Icons.Outlined.ZoomIn, contentDescription = "Preview")
                            }
                            IconButton(onClick = { renameTarget = asset }) {
                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename")
                            }
                            IconButton(onClick = {
                                replaceTarget = asset
                                replaceLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) { Icon(Icons.Outlined.PublishedWithChanges, contentDescription = "Replace file") }
                            IconButton(onClick = { deleteTarget = asset }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    previewAsset?.let { asset ->
        Dialog(onDismissRequest = { previewAsset = null }) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(asset.fileName, style = MaterialTheme.typography.titleMedium)
                    AsyncImage(
                        model = asset.publicUrl,
                        contentDescription = asset.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Text("Bucket: ${asset.bucket}", style = MaterialTheme.typography.bodySmall)
                    Text("MIME: ${asset.mimeType} • ${asset.sizeBytes} bytes", style = MaterialTheme.typography.bodySmall)
                    Text("Path: ${asset.storagePath}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(asset.publicUrl))
                            onNotify("URL copied")
                        }) { Text("Copy URL") }
                        Button(onClick = { previewAsset = null }) { Text("Close") }
                    }
                }
            }
        }
    }

    renameTarget?.let { asset ->
        var newName by remember { mutableStateOf(asset.fileName) }
        var altText by remember { mutableStateOf(asset.altText) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename & Alt Text") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("File Name") })
                    OutlinedTextField(value = altText, onValueChange = { altText = it }, label = { Text("Alt Text (SEO)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    dataVm.renameMedia(asset, newName, altText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { asset ->
        ConfirmDeleteDialog(
            title = "Delete Media Asset?",
            message = "Remove '${asset.fileName}' from Supabase Storage bucket '${asset.bucket}' and media table?",
            onConfirm = {
                dataVm.deleteMedia(asset)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
