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

/** Target tombol banner di situs Nara Novel. */
val BANNER_TARGETS = listOf("beranda", "jelajahi", "peringkat", "event", "tulis", "perpustakaan", "akun")

/**
 * Kelola banner beranda Nara Novel (tabel site_banners).
 * Judul boleh berisi baris baru (Enter).
 */
@Composable
fun BannersScreen(dataVm: CmsDataViewModel) {
    val banners by dataVm.banners.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var editing by remember { mutableStateOf<Banner?>(null) }
    var deleteTarget by remember { mutableStateOf<Banner?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadBanners()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Banner",
                subtitle = "Kelola slide banner beranda novel.sbmedia.my.id",
                action = {
                    Button(onClick = { editing = Banner(sortOrder = banners.size + 1) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Banner")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (banners.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ViewCarousel,
                    title = "Belum ada banner",
                    message = "Tambah banner pertama untuk beranda website."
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
                                if (b.badge.isNotBlank()) {
                                    Text(b.badge, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(b.title, style = MaterialTheme.typography.titleMedium)
                                if (b.subtitle.isNotBlank()) {
                                    Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "Tombol: ${b.btn1Text} → ${b.btn1Target}" +
                                        (if (b.btn2Text.isNotBlank()) " • ${b.btn2Text} → ${b.btn2Target}" else "") +
                                        " • Urutan #${b.sortOrder}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(if (b.isActive) "Aktif" else "Nonaktif", b.isActive)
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
        BannerEditorDialog(
            initial = target,
            onUploadImage = { fileName, mime, bytes, onUrl ->
                dataVm.uploadCover(fileName, mime, bytes) { url -> onUrl(url) }
            },
            onSave = { updated ->
                dataVm.saveBanner(updated)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Banner?",
            message = "Hapus banner '${target.title}' dari Supabase?",
            onConfirm = {
                dataVm.deleteBanner(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun BannerEditorDialog(
    initial: Banner,
    onUploadImage: (String, String, ByteArray, (String) -> Unit) -> Unit,
    onSave: (Banner) -> Unit,
    onDismiss: () -> Unit
) {
    var badge by remember { mutableStateOf(initial.badge) }
    var title by remember { mutableStateOf(initial.title) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var imageUrl by remember { mutableStateOf(initial.imageUrl) }
    var btn1Text by remember { mutableStateOf(initial.btn1Text) }
    var btn1Target by remember { mutableStateOf(initial.btn1Target) }
    var btn2Text by remember { mutableStateOf(initial.btn2Text) }
    var btn2Target by remember { mutableStateOf(initial.btn2Target) }
    var order by remember { mutableStateOf(initial.sortOrder.toString()) }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(if (initial.id.isBlank()) "Tambah Banner" else "Edit Banner", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul * (baris baru = Enter)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subjudul") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("URL Gambar *") }, modifier = Modifier.fillMaxWidth())
                    MediaUploadPickerButton(
                        label = "Unggah Gambar",
                        onImagePicked = { name, mime, bytes ->
                            onUploadImage(name, mime, bytes) { url -> imageUrl = url }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = btn1Text, onValueChange = { btn1Text = it }, label = { Text("Tombol 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Target Tombol 1", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        BANNER_TARGETS.forEach { t ->
                            FilterChip(selected = btn1Target == t, onClick = { btn1Target = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = btn2Text, onValueChange = { btn2Text = it }, label = { Text("Tombol 2 (boleh kosong)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Target Tombol 2", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        BANNER_TARGETS.forEach { t ->
                            FilterChip(selected = btn2Target == t, onClick = { btn2Target = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = order, onValueChange = { order = it.filter { c -> c.isDigit() } }, label = { Text("Urutan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Aktif")
                    }
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            if (imageUrl.isBlank()) {
                                error = "Gambar wajib diisi (URL atau unggah)."
                                return@Button
                            }
                            onSave(
                                initial.copy(
                                    badge = badge.trim(),
                                    title = title.trim(),
                                    subtitle = subtitle.trim(),
                                    imageUrl = imageUrl.trim(),
                                    btn1Text = btn1Text.trim(),
                                    btn1Target = btn1Target,
                                    btn2Text = btn2Text.trim(),
                                    btn2Target = btn2Target,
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
