package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.domain.model.Banner
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun BannersScreen(dataVm: CmsDataViewModel) {
    val banners by dataVm.banners.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var editing by remember { mutableStateOf<Banner?>(null) }
    var deleteTarget by remember { mutableStateOf<Banner?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadBanners()
        dataVm.loadMedia()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Banner Manager",
                subtitle = "Control scheduled desktop & mobile promotional banners on your website",
                action = {
                    Button(onClick = { editing = Banner(displayOrder = banners.size + 1) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Banner")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (banners.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ViewCarousel,
                    title = "No banners configured",
                    message = "Upload banners to Supabase Storage and assign target URLs & positions."
                )
            }
        } else {
            itemsIndexed(banners, key = { _, b -> b.id }) { idx, b ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (b.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = b.imageUrl,
                                contentDescription = b.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(b.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Pos: ${b.position} • Device: ${b.deviceTarget} • Order #${idx + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(if (b.isActive) "Active" else "Paused", b.isActive)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = b.isActive,
                                    onCheckedChange = { dataVm.saveBanner(b.copy(isActive = it)) }
                                )
                                IconButton(enabled = idx > 0, onClick = {
                                    val list = banners.toMutableList()
                                    list.add(idx - 1, list.removeAt(idx))
                                    dataVm.reorderBanners(list)
                                }) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                                IconButton(enabled = idx < banners.lastIndex, onClick = {
                                    val list = banners.toMutableList()
                                    list.add(idx + 1, list.removeAt(idx))
                                    dataVm.reorderBanners(list)
                                }) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                                IconButton(onClick = { editing = b }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit banner") }
                                IconButton(onClick = { deleteTarget = b }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete banner", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var imageUrl by remember { mutableStateOf(target.imageUrl) }
        var mobileUrl by remember { mutableStateOf(target.mobileImageUrl) }
        var targetUrl by remember { mutableStateOf(target.targetUrl) }
        var position by remember { mutableStateOf(target.position) }
        var device by remember { mutableStateOf(target.deviceTarget) }
        var order by remember { mutableStateOf(target.displayOrder.toString()) }
        var startDate by remember { mutableStateOf(target.startDate.orEmpty()) }
        var endDate by remember { mutableStateOf(target.endDate.orEmpty()) }
        var pickForMobile by remember { mutableStateOf<Boolean?>(null) }

        Dialog(onDismissRequest = { editing = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(if (target.id.isBlank()) "Create Banner" else "Edit Banner", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Desktop Image URL *") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaUploadPickerButton(
                                label = "Upload Desktop",
                                onImagePicked = { name, mime, bytes ->
                                    dataVm.uploadMedia("banners", "desktop", name, mime, bytes, title) { asset ->
                                        imageUrl = asset.publicUrl
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { pickForMobile = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                        }
                        OutlinedTextField(value = mobileUrl, onValueChange = { mobileUrl = it }, label = { Text("Mobile Image URL (optional)") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaUploadPickerButton(
                                label = "Upload Mobile",
                                onImagePicked = { name, mime, bytes ->
                                    dataVm.uploadMedia("banners", "mobile", name, mime, bytes, title) { asset ->
                                        mobileUrl = asset.publicUrl
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { pickForMobile = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                        }
                        OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("Target Link URL") }, modifier = Modifier.fillMaxWidth())
                        Text("Position", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("hero", "top", "middle", "sidebar", "footer").forEach { pos ->
                                FilterChip(selected = position == pos, onClick = { position = pos }, label = { Text(pos) })
                            }
                        }
                        Text("Device Target", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("all", "desktop", "mobile").forEach { d ->
                                FilterChip(selected = device == d, onClick = { device = d }, label = { Text(d) })
                            }
                        }
                        OutlinedTextField(value = order, onValueChange = { order = it.filter { c -> c.isDigit() } }, label = { Text("Display Order") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date ISO (optional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date ISO (optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editing = null }) { Text("Cancel") }
                        Button(
                            enabled = title.isNotBlank() && imageUrl.isNotBlank(),
                            onClick = {
                                dataVm.saveBanner(
                                    target.copy(
                                        title = title,
                                        imageUrl = imageUrl,
                                        mobileImageUrl = mobileUrl,
                                        targetUrl = targetUrl,
                                        position = position,
                                        deviceTarget = device,
                                        displayOrder = order.toIntOrNull() ?: 0,
                                        startDate = startDate.ifBlank { null },
                                        endDate = endDate.ifBlank { null }
                                    )
                                )
                                editing = null
                            }
                        ) { Text("Save Banner") }
                    }
                }
            }

            pickForMobile?.let { forMobile ->
                MediaPickerDialog(
                    assets = mediaAssets,
                    onSelectUrl = { url ->
                        if (forMobile) mobileUrl = url else imageUrl = url
                    },
                    onDismiss = { pickForMobile = null }
                )
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Banner?",
            message = "Remove banner '${target.title}' from Supabase?",
            onConfirm = {
                dataVm.deleteBanner(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
