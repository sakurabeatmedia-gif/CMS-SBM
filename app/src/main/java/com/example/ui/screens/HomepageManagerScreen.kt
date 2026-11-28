package com.example.ui.screens

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.domain.model.Banner
import com.example.domain.model.HomepageSection
import com.example.domain.model.Novel
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun HomepageManagerScreen(dataVm: CmsDataViewModel) {
    val sections by dataVm.homepageSections.collectAsState()
    val sectionItems by dataVm.homepageSectionItems.collectAsState()
    val novels by dataVm.novels.collectAsState()
    val banners by dataVm.banners.collectAsState()
    val entityRevisions by dataVm.entityRevisions.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var localSections by remember(sections) { mutableStateOf(sections) }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var editing by remember { mutableStateOf<HomepageSection?>(null) }
    var pinningSection by remember { mutableStateOf<HomepageSection?>(null) }
    var revisionsSection by remember { mutableStateOf<HomepageSection?>(null) }
    var deleteTarget by remember { mutableStateOf<HomepageSection?>(null) }

    LaunchedEffect(Unit) { dataVm.loadHomepageSections() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Homepage Layout Builder",
                subtitle = "Long-press & drag or use arrows to reorder display_order consumed by the website",
                action = {
                    Button(onClick = { editing = HomepageSection(displayOrder = localSections.size + 1) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Section")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (localSections.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ViewQuilt,
                    title = "No homepage sections yet",
                    message = "Add Hero, Banner, Featured Novels, Latest Novels, Popular, or Custom sections."
                )
            }
        } else {
            itemsIndexed(localSections, key = { _, s -> s.id }) { index, section ->
                val isDragging = draggedIndex == index
                Surface(
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) dragOffsetY else 0f }
                        .pointerInput(localSections.size) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggedIndex = index
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                    val threshold = 95f
                                    val cur = draggedIndex ?: return@detectDragGesturesAfterLongPress
                                    if (dragOffsetY > threshold && cur < localSections.lastIndex) {
                                        val list = localSections.toMutableList()
                                        list.add(cur + 1, list.removeAt(cur))
                                        localSections = list
                                        draggedIndex = cur + 1
                                        dragOffsetY -= threshold
                                    } else if (dragOffsetY < -threshold && cur > 0) {
                                        val list = localSections.toMutableList()
                                        list.add(cur - 1, list.removeAt(cur))
                                        localSections = list
                                        draggedIndex = cur - 1
                                        dragOffsetY += threshold
                                    }
                                },
                                onDragEnd = {
                                    draggedIndex = null
                                    dragOffsetY = 0f
                                    dataVm.reorderHomepageSections(localSections)
                                },
                                onDragCancel = {
                                    draggedIndex = null
                                    dragOffsetY = 0f
                                }
                            )
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = if (isDragging) 6.dp else 1.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.DragIndicator, contentDescription = "Drag to reorder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${index + 1}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                                    Text(section.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "${section.sectionType} • ${section.subtitle.ifBlank { section.description }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = section.isActive,
                                onCheckedChange = { dataVm.saveHomepageSection(section.copy(isActive = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = {
                                pinningSection = section
                                dataVm.loadHomepageSectionItems(section.id)
                            }) {
                                Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pinned Items")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(enabled = index > 0, onClick = {
                                val list = localSections.toMutableList()
                                list.add(index - 1, list.removeAt(index))
                                localSections = list
                                dataVm.reorderHomepageSections(list)
                            }) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                            IconButton(enabled = index < localSections.lastIndex, onClick = {
                                val list = localSections.toMutableList()
                                list.add(index + 1, list.removeAt(index))
                                localSections = list
                                dataVm.reorderHomepageSections(list)
                            }) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                            IconButton(onClick = {
                                revisionsSection = section
                                dataVm.loadEntityRevisions("homepage_section", section.id)
                            }) { Icon(Icons.Outlined.History, contentDescription = "Section revisions") }
                            IconButton(onClick = { editing = section }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit section") }
                            IconButton(onClick = { deleteTarget = section }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete section", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    pinningSection?.let { sec ->
        var selectedNovel by remember { mutableStateOf<Novel?>(null) }
        var selectedBanner by remember { mutableStateOf<Banner?>(null) }
        Dialog(onDismissRequest = { pinningSection = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pinned Items: ${sec.title}", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { pinningSection = null }) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
                    }
                    CmsDropdownField(
                        label = "Pin a Novel",
                        items = novels,
                        selectedItem = selectedNovel,
                        itemLabel = { it.title },
                        onSelect = {
                            selectedNovel = it
                            if (it != null) {
                                dataVm.addHomepageSectionItem(sec.id, it.id, null)
                                selectedNovel = null
                            }
                        }
                    )
                    CmsDropdownField(
                        label = "Or Pin a Banner",
                        items = banners,
                        selectedItem = selectedBanner,
                        itemLabel = { it.title },
                        onSelect = {
                            selectedBanner = it
                            if (it != null) {
                                dataVm.addHomepageSectionItem(sec.id, null, it.id)
                                selectedBanner = null
                            }
                        }
                    )
                    HorizontalDivider()
                    if (sectionItems.isEmpty()) {
                        Text("No manually pinned items. Dynamic sections automatically query Supabase.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(sectionItems, key = { it.id }) { item ->
                                val label = when {
                                    item.novelId != null -> "Novel: " + (novels.firstOrNull { it.id == item.novelId }?.title ?: item.novelId)
                                    item.bannerId != null -> "Banner: " + (banners.firstOrNull { it.id == item.bannerId }?.title ?: item.bannerId)
                                    else -> "Custom Item"
                                }
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        IconButton(onClick = { dataVm.deleteHomepageSectionItem(item.id, sec.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Unpin", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        val types = listOf(
            "hero", "banner", "featured_novels", "latest_novels",
            "popular_novels", "trending_novels", "completed_novels",
            "genre_list", "announcement", "custom"
        )
        var type by remember { mutableStateOf(target.sectionType) }
        var title by remember { mutableStateOf(target.title) }
        var subtitle by remember { mutableStateOf(target.subtitle) }
        var desc by remember { mutableStateOf(target.description) }
        var settingsJson by remember { mutableStateOf(target.settingsJson) }

        Dialog(onDismissRequest = { editing = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(if (target.id.isBlank()) "Add Homepage Section" else "Edit Homepage Section", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Section Type", style = MaterialTheme.typography.labelLarge)
                        types.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { t ->
                                    FilterChip(
                                        selected = type == t,
                                        onClick = { type = t },
                                        label = { Text(t) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Section Title *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = settingsJson, onValueChange = { settingsJson = it }, label = { Text("Section Config JSON (e.g. {\"limit\": 10})") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editing = null }) { Text("Cancel") }
                        Button(
                            enabled = title.isNotBlank(),
                            onClick = {
                                dataVm.saveHomepageSection(
                                    target.copy(
                                        sectionType = type,
                                        title = title,
                                        subtitle = subtitle,
                                        description = desc,
                                        settingsJson = settingsJson
                                    )
                                )
                                editing = null
                            }
                        ) { Text("Save Section") }
                    }
                }
            }
        }
    }

    revisionsSection?.let { sec ->
        EntityRevisionsDialog(
            title = "Revisions: ${sec.title}",
            revisions = entityRevisions,
            onRestore = { rev ->
                dataVm.restoreRevision(rev)
                dataVm.loadHomepageSections()
                revisionsSection = null
            },
            onDismiss = { revisionsSection = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Homepage Section?",
            message = "Remove '${target.title}' from the website homepage layout?",
            onConfirm = {
                dataVm.deleteHomepageSection(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
