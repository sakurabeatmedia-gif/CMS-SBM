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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.SiteEvent
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

/**
 * Kelola event Nara Novel (tabel site_events).
 * Event dengan urutan terkecil yang aktif tampil sebagai kartu utama
 * di halaman Event; isi (body) dipisah baris kosong per paragraf.
 */
@Composable
fun EventsScreen(dataVm: CmsDataViewModel) {
    val events by dataVm.events.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var editing by remember { mutableStateOf<SiteEvent?>(null) }
    var deleteTarget by remember { mutableStateOf<SiteEvent?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadEvents()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Event",
                subtitle = "Kelola event di halaman Event novel.sbmedia.my.id",
                action = {
                    Button(onClick = { editing = SiteEvent(sortOrder = events.size + 1) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Event")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (events.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Event,
                    title = "Belum ada event",
                    message = "Tambah event pertama untuk halaman Event website."
                )
            }
        } else {
            items(events, key = { it.id }) { e ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(e.title, style = MaterialTheme.typography.titleMedium)
                        if (e.body.isNotBlank()) {
                            Text(
                                e.body.take(200),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(if (e.isActive) "Aktif" else "Nonaktif", e.isActive)
                                Text(
                                    "Urutan #${e.sortOrder}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editing = e }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit event") }
                                IconButton(onClick = { deleteTarget = e }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        EventEditorDialog(
            initial = target,
            onSave = { updated ->
                dataVm.saveEvent(updated)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Event?",
            message = "Hapus event '${target.title}' dari Supabase?",
            onConfirm = {
                dataVm.deleteEvent(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun EventEditorDialog(
    initial: SiteEvent,
    onSave: (SiteEvent) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var order by remember { mutableStateOf(initial.sortOrder.toString()) }
    var isActive by remember { mutableStateOf(initial.isActive) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(if (initial.id.isBlank()) "Tambah Event" else "Edit Event", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi (paragraf dipisah baris kosong)") },
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = order, onValueChange = { order = it.filter { c -> c.isDigit() } }, label = { Text("Urutan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Aktif")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSave(
                                initial.copy(
                                    title = title.trim(),
                                    body = body,
                                    sortOrder = order.toIntOrNull() ?: 0,
                                    isActive = isActive
                                )
                            )
                        }
                    ) { Text("Simpan") }
                }
            }
        }
    }
}
