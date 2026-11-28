package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.Author
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

/**
 * Kelola penulis Nara Novel (tabel authors).
 * Penulis baru dibuat lewat pendaftaran di website, bukan dari CMS.
 * Akun sendiri tidak bisa dihapus.
 */
@Composable
fun AuthorsGenresScreen(dataVm: CmsDataViewModel, currentAuthorId: String = "") {
    val authors by dataVm.authors.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var editingAuthor by remember { mutableStateOf<Author?>(null) }
    var deleteConfirm by remember { mutableStateOf<Author?>(null) }

    LaunchedEffect(Unit) { dataVm.loadAuthors() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Penulis",
                subtitle = "Edit nama dan bio penulis. Penulis baru dibuat lewat pendaftaran di website."
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (authors.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PersonOutline,
                    title = "Belum ada penulis",
                    message = "Penulis terdaftar lewat website (menu Masuk / Daftar)."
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
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(44.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("@${a.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (a.bio.isNotBlank()) {
                                Text(a.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                            Text(
                                "${a.novelCount} novel • ${a.chapterCount} bab",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingAuthor = a }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                        if (a.id != currentAuthorId) {
                            IconButton(onClick = { deleteConfirm = a }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingAuthor?.let { target ->
        var displayName by remember { mutableStateOf(target.displayName) }
        var bio by remember { mutableStateOf(target.bio) }

        Dialog(onDismissRequest = { editingAuthor = null }) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Edit Penulis", style = MaterialTheme.typography.titleLarge)
                    Text("@${target.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingAuthor = null }) { Text("Batal") }
                        Button(
                            enabled = displayName.isNotBlank(),
                            onClick = {
                                dataVm.saveAuthor(target.copy(displayName = displayName.trim(), bio = bio.trim()))
                                editingAuthor = null
                            }
                        ) { Text("Simpan") }
                    }
                }
            }
        }
    }

    deleteConfirm?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Penulis?",
            message = "Hapus akun '${target.displayName}' (@${target.username})? Novelnya tetap ada (tanpa penulis).",
            onConfirm = {
                dataVm.deleteAuthor(target.id)
                deleteConfirm = null
            },
            onDismiss = { deleteConfirm = null }
        )
    }
}
