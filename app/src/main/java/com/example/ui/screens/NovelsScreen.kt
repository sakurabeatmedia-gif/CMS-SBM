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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.domain.model.Novel
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

/**
 * Kelola novel Nara Novel. Novel baru dibuat lewat website (menu Tulis),
 * CMS hanya mengedit dan menghapus.
 */
@Composable
fun NovelsScreen(
    dataVm: CmsDataViewModel,
    onOpenChapters: (String) -> Unit = {}
) {
    val novels by dataVm.novels.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var stateFilter by remember { mutableStateOf("all") }
    var editingNovel by remember { mutableStateOf<Novel?>(null) }
    var deleteTarget by remember { mutableStateOf<Novel?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadNovelsAndTaxonomies()
    }

    val filtered = remember(novels, searchQuery, stateFilter) {
        novels.filter { n ->
            (stateFilter == "all" || n.novelStatus == stateFilter) &&
                (searchQuery.isBlank() || n.title.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Novel",
                subtitle = "Edit dan hapus novel Nara Novel. Novel baru dibuat lewat website."
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari novel berdasarkan judul…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "Semua", "Berlanjut" to "Berlanjut", "Tamat" to "Tamat").forEach { (value, label) ->
                        FilterChip(
                            selected = stateFilter == value,
                            onClick = { stateFilter = value },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "Tidak ada novel",
                    message = "Novel baru dibuat lewat website (menu Tulis)."
                )
            }
        } else {
            items(filtered, key = { it.id }) { novel ->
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
                                    "${novel.authorName} • ${novel.genres.joinToString(", ").ifBlank { "Tanpa genre" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${novel.novelStatus} • ${novel.chapterCount} bab • ${novel.readCount} baca",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { onOpenChapters(novel.id) }) {
                                Icon(Icons.Outlined.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bab")
                            }
                            Spacer(Modifier.weight(1f))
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
            onUploadCover = { fileName, mime, bytes, onUrl ->
                dataVm.uploadCover(fileName, mime, bytes) { url -> onUrl(url) }
            },
            onSave = { updated ->
                dataVm.saveNovel(updated)
                editingNovel = null
            },
            onDismiss = { editingNovel = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Novel?",
            message = "Hapus '${target.title}' beserta semua babnya dari Supabase? Tidak bisa dibatalkan.",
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
    onUploadCover: (String, String, ByteArray, (String) -> Unit) -> Unit,
    onSave: (Novel) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var genresText by remember { mutableStateOf(initial.genres.joinToString(", ")) }
    var coverUrl by remember { mutableStateOf(initial.coverUrl) }
    var synopsis by remember { mutableStateOf(initial.synopsis) }
    var status by remember { mutableStateOf(initial.novelStatus) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Edit Novel", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = genresText,
                        onValueChange = { genresText = it },
                        label = { Text("Genre (pisah koma, 1-10)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Status", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Berlanjut", "Tamat").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it.take(1000) },
                        label = { Text("Sinopsis (maks 1000 karakter)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${synopsis.length} / 1000 karakter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = coverUrl,
                        onValueChange = { coverUrl = it },
                        label = { Text("URL Sampul") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    MediaUploadPickerButton(
                        label = "Unggah Sampul Baru",
                        onImagePicked = { name, mime, bytes ->
                            onUploadCover(name, mime, bytes) { url -> coverUrl = url }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            val genreList = genresText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            if (genreList.isEmpty() || genreList.size > 10) {
                                error = "Genre harus 1-10, dipisah koma."
                                return@Button
                            }
                            onSave(
                                initial.copy(
                                    title = title.trim(),
                                    genres = genreList,
                                    novelStatus = status,
                                    synopsis = synopsis.trim(),
                                    coverUrl = coverUrl.trim()
                                )
                            )
                        }
                    ) { Text("Simpan") }
                }
            }
        }
    }
}
