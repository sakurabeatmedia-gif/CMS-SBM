package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.Advertisement
import com.example.domain.model.Announcement
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun AdsAnnouncementsScreen(dataVm: CmsDataViewModel) {
    val ads by dataVm.ads.collectAsState()
    val announcements by dataVm.announcements.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var adLocationFilter by remember { mutableStateOf("all") }
    var editingAd by remember { mutableStateOf<Advertisement?>(null) }
    var editingAnn by remember { mutableStateOf<Announcement?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadAdsAndAnnouncements()
        dataVm.loadMedia()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Advertisements (${ads.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Announcements (${announcements.size})") })
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        if (selectedTab == 0) {
            val locations = listOf("all", "header", "homepage", "sidebar", "before_chapter", "after_chapter", "between_chapters", "footer", "popup")
            val filteredAds = remember(ads, adLocationFilter) {
                ads.filter { adLocationFilter == "all" || it.location == adLocationFilter }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Advertisement Manager",
                        subtitle = "Configure scheduled ad placements across header, chapters, sidebar, and footer",
                        action = {
                            Button(onClick = { editingAd = Advertisement() }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("New Ad")
                            }
                        }
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(locations) { loc ->
                            FilterChip(selected = adLocationFilter == loc, onClick = { adLocationFilter = loc }, label = { Text(loc) })
                        }
                    }
                }
                if (filteredAds.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Campaign,
                            title = "No ad slots configured",
                            message = "Create ad placements for header, before_chapter, after_chapter, sidebar, or popup."
                        )
                    }
                } else {
                    items(filteredAds, key = { it.id }) { ad ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ad.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Slot: ${ad.location} • ${ad.targetUrl.ifBlank { "HTML embed" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = ad.isActive, onCheckedChange = { dataVm.saveAd(ad.copy(isActive = it)) })
                                IconButton(onClick = { editingAd = ad }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit ad") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Ad?", "Delete advertisement '${ad.name}'?") { dataVm.deleteAd(ad.id) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ad", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Website Announcements",
                        subtitle = "Broadcast site-wide banners and scheduled notices to readers",
                        action = {
                            Button(onClick = { editingAnn = Announcement() }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("New Notice")
                            }
                        }
                    )
                }
                if (announcements.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "No announcements yet",
                            message = "Publish an info, promo, warning, or maintenance notice to your website."
                        )
                    }
                } else {
                    items(announcements, key = { it.id }) { ann ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                        StatusPill(ann.type, ann.isActive)
                                    }
                                    Text(ann.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = ann.isActive, onCheckedChange = { dataVm.saveAnnouncement(ann.copy(isActive = it)) })
                                IconButton(onClick = { editingAnn = ann }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Announcement?", "Delete announcement '${ann.title}'?") { dataVm.deleteAnnouncement(ann.id) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingAd?.let { target ->
        val locations = listOf("header", "homepage", "sidebar", "before_chapter", "after_chapter", "between_chapters", "footer", "popup")
        var name by remember { mutableStateOf(target.name) }
        var loc by remember { mutableStateOf(target.location) }
        var imgUrl by remember { mutableStateOf(target.imageUrl) }
        var htmlCode by remember { mutableStateOf(target.htmlCode) }
        var targetUrl by remember { mutableStateOf(target.targetUrl) }
        var start by remember { mutableStateOf(target.startDate.orEmpty()) }
        var end by remember { mutableStateOf(target.endDate.orEmpty()) }
        var showMediaPicker by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { editingAd = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 650.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(if (target.id.isBlank()) "Create Ad Placement" else "Edit Ad Placement", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ad Label *") }, modifier = Modifier.fillMaxWidth())
                        Text("Placement Location", style = MaterialTheme.typography.labelLarge)
                        locations.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { l ->
                                    FilterChip(selected = loc == l, onClick = { loc = l }, label = { Text(l) }, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        OutlinedTextField(value = imgUrl, onValueChange = { imgUrl = it }, label = { Text("Creative Image URL") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaUploadPickerButton(
                                label = "Upload Creative",
                                onImagePicked = { fname, mime, bytes ->
                                    dataVm.uploadMedia("advertisements", loc, fname, mime, bytes, name) { asset ->
                                        imgUrl = asset.publicUrl
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { showMediaPicker = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                        }
                        OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("Destination URL") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = htmlCode, onValueChange = { htmlCode = it }, label = { Text("Or Custom Ad HTML Snippet") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date ISO (optional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date ISO (optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingAd = null }) { Text("Cancel") }
                        Button(
                            enabled = name.isNotBlank(),
                            onClick = {
                                dataVm.saveAd(target.copy(name = name, location = loc, imageUrl = imgUrl, htmlCode = htmlCode, targetUrl = targetUrl, startDate = start.ifBlank { null }, endDate = end.ifBlank { null }))
                                editingAd = null
                            }
                        ) { Text("Save Ad") }
                    }
                }
            }
            if (showMediaPicker) {
                MediaPickerDialog(
                    assets = mediaAssets,
                    onSelectUrl = { imgUrl = it },
                    onDismiss = { showMediaPicker = false }
                )
            }
        }
    }

    editingAnn?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var msg by remember { mutableStateOf(target.message) }
        var type by remember { mutableStateOf(target.type) }
        var start by remember { mutableStateOf(target.startDate.orEmpty()) }
        var end by remember { mutableStateOf(target.endDate.orEmpty()) }

        AlertDialog(
            onDismissRequest = { editingAnn = null },
            title = { Text(if (target.id.isBlank()) "Create Announcement" else "Edit Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") })
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Message *") }, minLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("info", "warning", "promo", "maintenance").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date ISO") })
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date ISO") })
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && msg.isNotBlank(),
                    onClick = {
                        dataVm.saveAnnouncement(target.copy(title = title, message = msg, type = type, startDate = start.ifBlank { null }, endDate = end.ifBlank { null }))
                        editingAnn = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAnn = null }) { Text("Cancel") } }
        )
    }

    deleteConfirm?.let { (title, msg, action) ->
        ConfirmDeleteDialog(
            title = title,
            message = msg,
            onConfirm = {
                action()
                deleteConfirm = null
            },
            onDismiss = { deleteConfirm = null }
        )
    }
}
