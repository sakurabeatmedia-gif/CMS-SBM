package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.CmsMenu
import com.example.domain.model.MenuItem
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun MenusHeaderFooterScreen(dataVm: CmsDataViewModel) {
    val menus by dataVm.menus.collectAsState()
    val menuItems by dataVm.menuItems.collectAsState()
    val settings by dataVm.siteSettings.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMenuId by remember(menus) { mutableStateOf(menus.firstOrNull()?.id.orEmpty()) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var deleteItemTarget by remember { mutableStateOf<MenuItem?>(null) }
    var draftSettings by remember(settings) { mutableStateOf(settings) }
    var pickLogoTarget by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadMenus()
        dataVm.loadSiteSettings()
        dataVm.loadMedia()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Menus") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Header") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Footer") })
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        when (selectedTab) {
            0 -> {
                val activeMenu = menus.firstOrNull { it.id == selectedMenuId }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CmsSectionHeader(
                            title = "Navigation Menu Manager",
                            subtitle = "Configure Header, Footer, and Mobile navigation items in Supabase",
                            action = {
                                Button(
                                    enabled = selectedMenuId.isNotBlank(),
                                    onClick = { editingItem = MenuItem(menuId = selectedMenuId, displayOrder = menuItems.size + 1) }
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Link")
                                }
                            }
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            menus.forEach { m ->
                                FilterChip(
                                    selected = selectedMenuId == m.id,
                                    onClick = {
                                        selectedMenuId = m.id
                                        dataVm.loadMenuItems(m.id)
                                    },
                                    label = { Text("${m.name} (${m.location})") }
                                )
                            }
                            if (menus.none { it.location == "mobile" }) {
                                AssistChip(
                                    label = { Text("+ Mobile Menu") },
                                    onClick = { dataVm.saveMenu(CmsMenu(name = "Mobile Drawer Menu", location = "mobile", isActive = true)) }
                                )
                            }
                        }
                    }
                    if (activeMenu != null) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Menu Active (${activeMenu.location})", style = MaterialTheme.typography.titleSmall)
                                    Switch(
                                        checked = activeMenu.isActive,
                                        onCheckedChange = { dataVm.saveMenu(activeMenu.copy(isActive = it)) }
                                    )
                                }
                            }
                        }
                    }
                    if (menuItems.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Menu,
                                title = "No menu items",
                                message = "Add links like Home, Novels, Latest, Popular, Completed, Genres, About, Contact."
                            )
                        }
                    } else {
                        itemsIndexed(menuItems, key = { _, it -> it.id }) { idx, item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                                        Text("${item.url} • icon: ${item.icon.ifBlank { "none" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = item.isActive,
                                        onCheckedChange = { dataVm.saveMenuItem(item.copy(isActive = it)) }
                                    )
                                    IconButton(enabled = idx > 0, onClick = {
                                        val list = menuItems.toMutableList()
                                        list.add(idx - 1, list.removeAt(idx))
                                        dataVm.reorderMenuItems(selectedMenuId, list)
                                    }) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                                    IconButton(enabled = idx < menuItems.lastIndex, onClick = {
                                        val list = menuItems.toMutableList()
                                        list.add(idx + 1, list.removeAt(idx))
                                        dataVm.reorderMenuItems(selectedMenuId, list)
                                    }) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                                    IconButton(onClick = { editingItem = item }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                    IconButton(onClick = { deleteItemTarget = item }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CmsSectionHeader(
                            title = "Header Control",
                            subtitle = "Configure website header branding, search bar, and theme toggle",
                            action = {
                                Button(onClick = { dataVm.saveSiteSettings(draftSettings, "Header settings updated") }) {
                                    Text("Save Header")
                                }
                            }
                        )
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = draftSettings.logoUrl,
                                    onValueChange = { draftSettings = draftSettings.copy(logoUrl = it) },
                                    label = { Text("Header Logo URL") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MediaUploadPickerButton(
                                        label = "Upload Header Logo",
                                        onImagePicked = { name, mime, bytes ->
                                            dataVm.uploadMedia("site-assets", "header", name, mime, bytes, "Header Logo") { asset ->
                                                draftSettings = draftSettings.copy(logoUrl = asset.publicUrl)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { pickLogoTarget = "header" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Show Search Bar in Header")
                                    Switch(checked = draftSettings.headerShowSearch, onCheckedChange = { draftSettings = draftSettings.copy(headerShowSearch = it) })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Show Dark/Light Toggle in Header")
                                    Switch(checked = draftSettings.headerShowThemeToggle, onCheckedChange = { draftSettings = draftSettings.copy(headerShowThemeToggle = it) })
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CmsSectionHeader(
                            title = "Footer Control",
                            subtitle = "Manage footer logo, blurb, copyright line, contact email, and social links",
                            action = {
                                Button(onClick = { dataVm.saveSiteSettings(draftSettings, "Footer settings updated") }) {
                                    Text("Save Footer")
                                }
                            }
                        )
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = draftSettings.footerLogoUrl,
                                    onValueChange = { draftSettings = draftSettings.copy(footerLogoUrl = it) },
                                    label = { Text("Footer Logo URL") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MediaUploadPickerButton(
                                        label = "Upload Footer Logo",
                                        onImagePicked = { name, mime, bytes ->
                                            dataVm.uploadMedia("site-assets", "footer", name, mime, bytes, "Footer Logo") { asset ->
                                                draftSettings = draftSettings.copy(footerLogoUrl = asset.publicUrl)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { pickLogoTarget = "footer" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                                }
                                OutlinedTextField(
                                    value = draftSettings.footerDescription,
                                    onValueChange = { draftSettings = draftSettings.copy(footerDescription = it) },
                                    label = { Text("Footer Description") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draftSettings.copyrightText,
                                    onValueChange = { draftSettings = draftSettings.copy(copyrightText = it) },
                                    label = { Text("Copyright Text") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draftSettings.contactEmail,
                                    onValueChange = { draftSettings = draftSettings.copy(contactEmail = it) },
                                    label = { Text("Contact Email") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(value = draftSettings.discordUrl, onValueChange = { draftSettings = draftSettings.copy(discordUrl = it) }, label = { Text("Discord URL") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = draftSettings.telegramUrl, onValueChange = { draftSettings = draftSettings.copy(telegramUrl = it) }, label = { Text("Telegram URL") }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { target ->
        var label by remember { mutableStateOf(target.label) }
        var url by remember { mutableStateOf(target.url) }
        var icon by remember { mutableStateOf(target.icon) }
        var newTab by remember { mutableStateOf(target.openInNewTab) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text(if (target.id.isBlank()) "Add Menu Item" else "Edit Menu Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label *") })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL *") })
                    OutlinedTextField(value = icon, onValueChange = { icon = it }, label = { Text("Icon key (e.g. home, book)") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Open in New Tab")
                        Switch(checked = newTab, onCheckedChange = { newTab = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = label.isNotBlank() && url.isNotBlank(),
                    onClick = {
                        dataVm.saveMenuItem(target.copy(label = label, url = url, icon = icon, openInNewTab = newTab))
                        editingItem = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } }
        )
    }

    deleteItemTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Menu Link?",
            message = "Remove '${target.label}' from website navigation?",
            onConfirm = {
                dataVm.deleteMenuItem(target.id, selectedMenuId)
                deleteItemTarget = null
            },
            onDismiss = { deleteItemTarget = null }
        )
    }

    pickLogoTarget?.let { target ->
        MediaPickerDialog(
            assets = mediaAssets,
            onSelectUrl = { url ->
                draftSettings = if (target == "header") draftSettings.copy(logoUrl = url) else draftSettings.copy(footerLogoUrl = url)
            },
            onDismiss = { pickLogoTarget = null }
        )
    }
}
