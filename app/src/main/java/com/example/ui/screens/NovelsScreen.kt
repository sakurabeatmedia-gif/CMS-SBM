package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.Author
import com.example.domain.model.Category
import com.example.domain.model.Genre
import com.example.domain.model.Novel
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun NovelsScreen(
    dataVm: CmsDataViewModel,
    onOpenChapters: () -> Unit = {}
) {
    val novels by dataVm.novels.collectAsState()
    val authors by dataVm.authors.collectAsState()
    val genres by dataVm.genres.collectAsState()
    val categories by dataVm.categories.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val entityRevisions by dataVm.entityRevisions.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var stateFilter by remember { mutableStateOf("all") }
    var editingNovel by remember { mutableStateOf<Novel?>(null) }
    var revisionsNovel by remember { mutableStateOf<Novel?>(null) }
    var deleteTarget by remember { mutableStateOf<Novel?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadNovelsAndTaxonomies()
        dataVm.loadMedia()
    }

    val filtered = remember(novels, searchQuery, stateFilter) {
        novels.filter { n ->
            (stateFilter == "all" || n.publicationState == stateFilter) &&
                (searchQuery.isBlank() || n.title.contains(searchQuery, ignoreCase = true) || n.slug.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Novel Control",
                subtitle = "Create, schedule, publish, feature, and manage SEO for all web novels",
                action = {
                    Button(
                        onClick = { editingNovel = Novel() },
                        modifier = Modifier.testTag("add_novel_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("New Novel")
                    }
                }
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter novels by title or slug…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all", "published", "draft", "scheduled").forEach { filter ->
                        FilterChip(
                            selected = stateFilter == filter,
                            onClick = { stateFilter = filter },
                            label = { Text(filter.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "No novels found",
                    message = "Tap 'New Novel' to publish or draft a novel in Supabase."
                )
            }
        } else {
            items(filtered, key = { it.id }) { novel ->
                val authorName = authors.firstOrNull { it.id == novel.authorId }?.name ?: "Unassigned"
                val genreName = genres.firstOrNull { it.id == novel.genreId }?.name ?: "No Genre"
                val isPublished = novel.publicationState == "published"
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (novel.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = novel.coverUrl,
                                    contentDescription = novel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 82.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.size(width = 58.dp, height = 82.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Image, contentDescription = null)
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(novel.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$authorName • $genreName • ${novel.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(novel.publicationState, isPublished)
                                    if (novel.isFeatured) StatusPill("Featured", true)
                                    if (novel.isTrending) StatusPill("Trending", true)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = {
                                dataVm.selectNovelForChapters(novel.id)
                                onOpenChapters()
                            }) {
                                Icon(Icons.Outlined.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Chapters")
                            }
                            FilledTonalButton(onClick = {
                                val next = if (isPublished) "draft" else "published"
                                dataVm.saveNovel(novel.copy(publicationState = next))
                            }) {
                                Text(if (isPublished) "Unpublish" else "Publish")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                revisionsNovel = novel
                                dataVm.loadEntityRevisions("novel", novel.id)
                            }) { Icon(Icons.Outlined.History, contentDescription = "Revisions") }
                            IconButton(onClick = { editingNovel = novel }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit novel")
                            }
                            IconButton(onClick = { deleteTarget = novel }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete novel", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingNovel?.let { target ->
        NovelEditorDialog(
            initial = target,
            authors = authors,
            genres = genres,
            categories = categories,
            mediaAssets = mediaAssets,
            onUploadCover = { fileName, mime, bytes, onUrl ->
                dataVm.uploadMedia("novel-covers", "covers", fileName, mime, bytes, target.title) { asset ->
                    onUrl(asset.publicUrl)
                }
            },
            onSave = { updated ->
                dataVm.saveNovel(updated)
                editingNovel = null
            },
            onDismiss = { editingNovel = null }
        )
    }

    revisionsNovel?.let { n ->
        EntityRevisionsDialog(
            title = "Revisions: ${n.title}",
            revisions = entityRevisions,
            onRestore = { rev ->
                dataVm.restoreRevision(rev)
                dataVm.loadNovelsAndTaxonomies()
                revisionsNovel = null
            },
            onDismiss = { revisionsNovel = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Novel?",
            message = "Delete '${target.title}' and all its chapters from Supabase? This cannot be undone.",
            onConfirm = {
                dataVm.deleteNovel(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun NovelEditorDialog(
    initial: Novel,
    authors: List<Author>,
    genres: List<Genre>,
    categories: List<Category>,
    mediaAssets: List<com.example.domain.model.MediaAsset>,
    onUploadCover: (String, String, ByteArray, (String) -> Unit) -> Unit,
    onSave: (Novel) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var slug by remember { mutableStateOf(initial.slug) }
    var coverUrl by remember { mutableStateOf(initial.coverUrl) }
    var synopsis by remember { mutableStateOf(initial.synopsis) }
    var authorId by remember { mutableStateOf(initial.authorId) }
    var genreId by remember { mutableStateOf(initial.genreId) }
    var categoryId by remember { mutableStateOf(initial.categoryId) }
    var storyStatus by remember { mutableStateOf(initial.status) }
    var publishedAt by remember { mutableStateOf(initial.publishedAt.orEmpty()) }
    var isFeatured by remember { mutableStateOf(initial.isFeatured) }
    var isPopular by remember { mutableStateOf(initial.isPopular) }
    var isTrending by remember { mutableStateOf(initial.isTrending) }
    var seoTitle by remember { mutableStateOf(initial.seoTitle) }
    var seoDesc by remember { mutableStateOf(initial.seoDescription) }
    var showMediaPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    if (initial.id.isBlank()) "Create Novel" else "Edit Novel",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (initial.id.isBlank()) slug = SupabaseJsonMappers.slugify(it)
                        },
                        label = { Text("Novel Title *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it },
                        label = { Text("URL Slug") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = coverUrl,
                        onValueChange = { coverUrl = it },
                        label = { Text("Cover Image URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaUploadPickerButton(
                            label = "Upload Cover",
                            onImagePicked = { name, mime, bytes ->
                                onUploadCover(name, mime, bytes) { url -> coverUrl = url }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showMediaPicker = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Library") }
                    }
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it },
                        label = { Text("Synopsis") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    CmsDropdownField(
                        label = "Author",
                        items = authors,
                        selectedItem = authors.firstOrNull { it.id == authorId },
                        itemLabel = { it.name },
                        onSelect = { authorId = it?.id }
                    )
                    CmsDropdownField(
                        label = "Genre",
                        items = genres,
                        selectedItem = genres.firstOrNull { it.id == genreId },
                        itemLabel = { it.name },
                        onSelect = { genreId = it?.id }
                    )
                    CmsDropdownField(
                        label = "Category",
                        items = categories,
                        selectedItem = categories.firstOrNull { it.id == categoryId },
                        itemLabel = { it.name },
                        onSelect = { categoryId = it?.id }
                    )

                    Text("Story Status", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ongoing", "completed", "hiatus", "archived").forEach { st ->
                            FilterChip(
                                selected = storyStatus == st,
                                onClick = { storyStatus = st },
                                label = { Text(st) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Featured on Homepage")
                        Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Popular List")
                        Switch(checked = isPopular, onCheckedChange = { isPopular = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Trending Now")
                        Switch(checked = isTrending, onCheckedChange = { isTrending = it })
                    }

                    OutlinedTextField(
                        value = publishedAt,
                        onValueChange = { publishedAt = it },
                        label = { Text("Schedule ISO Timestamp (optional, e.g. 2026-12-01T10:00:00Z)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = seoTitle,
                        onValueChange = { seoTitle = it },
                        label = { Text("SEO Title Override") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = seoDesc,
                        onValueChange = { seoDesc = it },
                        label = { Text("SEO Meta Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSave(
                                initial.copy(
                                    title = title,
                                    slug = slug,
                                    coverUrl = coverUrl,
                                    synopsis = synopsis,
                                    authorId = authorId,
                                    genreId = genreId,
                                    categoryId = categoryId,
                                    status = storyStatus,
                                    publicationState = "draft",
                                    isFeatured = isFeatured,
                                    isPopular = isPopular,
                                    isTrending = isTrending,
                                    seoTitle = seoTitle,
                                    seoDescription = seoDesc,
                                    publishedAt = publishedAt.ifBlank { null }
                                )
                            )
                        }
                    ) { Text("Save Draft") }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            val nextState = if (publishedAt.isNotBlank()) "scheduled" else "published"
                            onSave(
                                initial.copy(
                                    title = title,
                                    slug = slug,
                                    coverUrl = coverUrl,
                                    synopsis = synopsis,
                                    authorId = authorId,
                                    genreId = genreId,
                                    categoryId = categoryId,
                                    status = storyStatus,
                                    publicationState = nextState,
                                    isFeatured = isFeatured,
                                    isPopular = isPopular,
                                    isTrending = isTrending,
                                    seoTitle = seoTitle,
                                    seoDescription = seoDesc,
                                    publishedAt = publishedAt.ifBlank { null }
                                )
                            )
                        }
                    ) { Text(if (publishedAt.isNotBlank()) "Schedule" else "Publish") }
                }
            }
        }
    }

    if (showMediaPicker) {
        MediaPickerDialog(
            assets = mediaAssets,
            onSelectUrl = { coverUrl = it },
            onDismiss = { showMediaPicker = false }
        )
    }
}
