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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.Chapter
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

/**
 * Kelola bab satu novel Nara Novel.
 * Aturan: isi bab minimal 1.000 kata (dicek di UI dan di repository).
 */
@Composable
fun ChaptersScreen(dataVm: CmsDataViewModel, novelId: String) {
    val novels by dataVm.novels.collectAsState()
    val chapters by dataVm.chapters.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Chapter?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val novelTitle = novels.firstOrNull { it.id == novelId }?.title ?: "Novel"

    LaunchedEffect(novelId) {
        if (novels.isEmpty()) dataVm.loadNovelsAndTaxonomies()
        dataVm.loadChapters(novelId)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Bab — $novelTitle",
                subtitle = "Tambah, edit, dan hapus bab. Isi bab minimal 1.000 kata.",
                action = {
                    Button(
                        onClick = { adding = true },
                        modifier = Modifier.testTag("add_chapter_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Bab")
                    }
                }
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (error != null) {
            item {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        if (chapters.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Article,
                    title = "Belum ada bab",
                    message = "Tekan 'Tambah Bab' untuk menulis bab pertama novel ini."
                )
            }
        } else {
            items(chapters, key = { it.id }) { ch ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Bab ${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${ch.wordCount} kata • ${ch.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { editingChapter = ch }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit bab")
                            }
                            IconButton(onClick = { deleteTarget = ch }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bab", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        ChapterEditorDialog(
            initial = Chapter(novelId = novelId, chapterNumber = 0),
            onDismiss = { adding = false },
            onSave = { draft ->
                dataVm.saveChapter(draft, novelId)
                adding = false
            }
        )
    }

    editingChapter?.let { target ->
        ChapterEditorDialog(
            initial = target,
            onDismiss = { editingChapter = null },
            onSave = { draft ->
                dataVm.saveChapter(draft, novelId)
                editingChapter = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Bab ${target.chapterNumber}?",
            message = "Hapus '${target.title}' dari Supabase?",
            onConfirm = {
                dataVm.deleteChapter(target.id, novelId)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ChapterEditorDialog(
    initial: Chapter,
    onDismiss: () -> Unit,
    onSave: (Chapter) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var content by remember { mutableStateOf(initial.content) }
    var error by remember { mutableStateOf<String?>(null) }
    val wordCount = remember(content) { content.trim().split(Regex("\\s+")).count { it.isNotBlank() } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (initial.id.isBlank()) "Tambah Bab" else "Edit Bab ${initial.chapterNumber}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        "$wordCount / 1000 kata",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (wordCount >= 1000) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(10.dp))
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
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Isi (minimal 1.000 kata)") },
                        minLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            if (wordCount < 1000) {
                                error = "Isi bab minimal 1.000 kata."
                                return@Button
                            }
                            onSave(initial.copy(title = title.trim(), content = content))
                        }
                    ) { Text("Simpan") }
                }
            }
        }
    }
}
