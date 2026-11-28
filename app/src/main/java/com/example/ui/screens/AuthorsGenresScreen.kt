package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.Author
import com.example.domain.model.Category
import com.example.domain.model.Genre
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun AuthorsGenresScreen(dataVm: CmsDataViewModel) {
    val authors by dataVm.authors.collectAsState()
    val genres by dataVm.genres.collectAsState()
    val categories by dataVm.categories.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingAuthor by remember { mutableStateOf<Author?>(null) }
    var editingGenre by remember { mutableStateOf<Genre?>(null) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    LaunchedEffect(Unit) { dataVm.loadAuthorsAndGenres() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Authors (${authors.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Genres (${genres.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Categories (${categories.size})") })
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Author Manager",
                        subtitle = "Manage author profiles, avatars, bios, and social links",
                        action = {
                            Button(onClick = { editingAuthor = Author() }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Author")
                            }
                        }
                    )
                }
                if (authors.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PersonOutline,
                            title = "No authors yet",
                            message = "Add novel authors to link them to novels."
                        )
                    }
                } else {
                    items(authors, key = { it.id }) { a ->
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
                                if (a.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = a.avatarUrl,
                                        contentDescription = a.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                } else {
                                    Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(44.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.name, style = MaterialTheme.typography.titleMedium)
                                    Text(a.bio.ifBlank { a.slug }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                IconButton(onClick = { editingAuthor = a }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Author?", "Remove '${a.name}' from Supabase?") { dataVm.deleteAuthor(a.id) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Genre Manager",
                        subtitle = "Create, reorder, and enable/disable genres for your website",
                        action = {
                            Button(onClick = { editingGenre = Genre(displayOrder = genres.size + 1) }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Genre")
                            }
                        }
                    )
                }
                if (genres.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Sell,
                            title = "No genres configured",
                            message = "Add genres such as Fantasy, LitRPG, Romance, or Sci-Fi."
                        )
                    }
                } else {
                    itemsIndexed(genres, key = { _, g -> g.id }) { idx, g ->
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
                                    Text(g.name, style = MaterialTheme.typography.titleMedium)
                                    Text("/${g.slug} • order ${g.displayOrder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = g.isActive,
                                    onCheckedChange = { dataVm.saveGenre(g.copy(isActive = it)) }
                                )
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val mutable = genres.toMutableList()
                                        mutable.add(idx - 1, mutable.removeAt(idx))
                                        dataVm.reorderGenres(mutable)
                                    }
                                ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                                IconButton(
                                    enabled = idx < genres.lastIndex,
                                    onClick = {
                                        val mutable = genres.toMutableList()
                                        mutable.add(idx + 1, mutable.removeAt(idx))
                                        dataVm.reorderGenres(mutable)
                                    }
                                ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                                IconButton(onClick = { editingGenre = g }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Genre?", "Remove genre '${g.name}'?") { dataVm.deleteGenre(g.id) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Category Manager",
                        subtitle = "Manage primary novel classifications (e.g. Original, Translated, Fanfiction)",
                        action = {
                            Button(onClick = { editingCategory = Category(displayOrder = categories.size + 1) }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Category")
                            }
                        }
                    )
                }
                if (categories.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Category,
                            title = "No categories yet",
                            message = "Create categories to classify your web novel catalog."
                        )
                    }
                } else {
                    items(categories, key = { it.id }) { cat ->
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
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                    Text("/${cat.slug} • ${cat.description.ifBlank { "No description" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = cat.isActive, onCheckedChange = { dataVm.saveCategory(cat.copy(isActive = it)) })
                                IconButton(onClick = { editingCategory = cat }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Category?", "Remove category '${cat.name}'?") { dataVm.deleteCategory(cat.id) }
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

    editingAuthor?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var slug by remember { mutableStateOf(target.slug) }
        var avatarUrl by remember { mutableStateOf(target.avatarUrl) }
        var bio by remember { mutableStateOf(target.bio) }
        var website by remember { mutableStateOf(target.website) }
        var social by remember { mutableStateOf(target.socialLinksJson) }

        Dialog(onDismissRequest = { editingAuthor = null }) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (target.id.isBlank()) "New Author" else "Edit Author", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                        if (target.id.isBlank()) slug = SupabaseJsonMappers.slugify(it)
                    }, label = { Text("Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = avatarUrl, onValueChange = { avatarUrl = it }, label = { Text("Avatar URL") }, modifier = Modifier.fillMaxWidth())
                    MediaUploadPickerButton(
                        label = "Upload Avatar",
                        onImagePicked = { fileName, mime, bytes ->
                            dataVm.uploadMedia("avatars", "authors", fileName, mime, bytes, name) { asset ->
                                avatarUrl = asset.publicUrl
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = social, onValueChange = { social = it }, label = { Text("Social Links JSON") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingAuthor = null }) { Text("Cancel") }
                        Button(
                            enabled = name.isNotBlank(),
                            onClick = {
                                dataVm.saveAuthor(target.copy(name = name, slug = slug, avatarUrl = avatarUrl, bio = bio, website = website, socialLinksJson = social))
                                editingAuthor = null
                            }
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    editingGenre?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var slug by remember { mutableStateOf(target.slug) }
        var desc by remember { mutableStateOf(target.description) }
        AlertDialog(
            onDismissRequest = { editingGenre = null },
            title = { Text(if (target.id.isBlank()) "New Genre" else "Edit Genre") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                        if (target.id.isBlank()) slug = SupabaseJsonMappers.slugify(it)
                    }, label = { Text("Genre Name *") })
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        dataVm.saveGenre(target.copy(name = name, slug = slug, description = desc))
                        editingGenre = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingGenre = null }) { Text("Cancel") } }
        )
    }

    editingCategory?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var slug by remember { mutableStateOf(target.slug) }
        var desc by remember { mutableStateOf(target.description) }
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text(if (target.id.isBlank()) "New Category" else "Edit Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                        if (target.id.isBlank()) slug = SupabaseJsonMappers.slugify(it)
                    }, label = { Text("Category Name *") })
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        dataVm.saveCategory(target.copy(name = name, slug = slug, description = desc))
                        editingCategory = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingCategory = null }) { Text("Cancel") } }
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
