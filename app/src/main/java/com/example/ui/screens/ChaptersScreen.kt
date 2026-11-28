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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.Chapter
import com.example.domain.model.Novel
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun ChaptersScreen(dataVm: CmsDataViewModel) {
    val novels by dataVm.novels.collectAsState()
    val chapters by dataVm.chapters.collectAsState()
    val preselectedNovelId by dataVm.selectedNovelForChapters.collectAsState()
    val entityRevisions by dataVm.entityRevisions.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedNovelId by remember(preselectedNovelId) { mutableStateOf(preselectedNovelId) }
    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var previewChapter by remember { mutableStateOf<Chapter?>(null) }
    var revisionsChapter by remember { mutableStateOf<Chapter?>(null) }
    var deleteTarget by remember { mutableStateOf<Chapter?>(null) }

    LaunchedEffect(preselectedNovelId) {
        dataVm.loadChapters(preselectedNovelId)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Chapter Rich Editor",
                subtitle = "Long-form chapter authoring with Draft, Formatted Preview, Schedule, Publish, and Revisions",
                action = {
                    Button(
                        enabled = novels.isNotEmpty(),
                        onClick = {
                            val targetNovel = selectedNovelId ?: novels.firstOrNull()?.id.orEmpty()
                            val nextNum = (chapters.filter { it.novelId == targetNovel }.maxOfOrNull { it.chapterNumber } ?: 0) + 1
                            editingChapter = Chapter(novelId = targetNovel, chapterNumber = nextNum)
                        },
                        modifier = Modifier.testTag("add_chapter_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("New Chapter")
                    }
                }
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        // Full Scrollable Novel Filter Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedNovelId == null,
                        onClick = {
                            selectedNovelId = null
                            dataVm.selectNovelForChapters(null)
                            dataVm.loadChapters(null)
                        },
                        label = { Text("All Novels") }
                    )
                }
                items(novels, key = { it.id }) { n ->
                    FilterChip(
                        selected = selectedNovelId == n.id,
                        onClick = {
                            selectedNovelId = n.id
                            dataVm.selectNovelForChapters(n.id)
                            dataVm.loadChapters(n.id)
                        },
                        label = { Text(n.title) }
                    )
                }
            }
        }

        if (chapters.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Article,
                    title = "No chapters found",
                    message = if (novels.isEmpty()) "Create a Novel first before adding chapters." else "Tap 'New Chapter' to write a chapter."
                )
            }
        } else {
            items(chapters, key = { it.id }) { ch ->
                val novelTitle = novels.firstOrNull { it.id == ch.novelId }?.title ?: "Novel"
                val isPub = ch.status == "published"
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
                            Text("Ch.${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$novelTitle • ${ch.wordCount} words",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(ch.status, isPub)
                                TextButton(
                                    onClick = {
                                        val next = if (isPub) "draft" else "published"
                                        dataVm.saveChapter(ch.copy(status = next), selectedNovelId)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) { Text(if (isPub) "Unpublish" else "Publish") }
                            }
                        }
                        Row {
                            IconButton(onClick = { previewChapter = ch }) {
                                Icon(Icons.Outlined.Preview, contentDescription = "Preview chapter")
                            }
                            IconButton(onClick = {
                                revisionsChapter = ch
                                dataVm.loadEntityRevisions("chapter", ch.id)
                            }) {
                                Icon(Icons.Outlined.History, contentDescription = "Chapter revisions")
                            }
                            IconButton(onClick = { editingChapter = ch }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit chapter")
                            }
                            IconButton(onClick = { deleteTarget = ch }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete chapter", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingChapter?.let { target ->
        ChapterRichEditorDialog(
            initial = target,
            novels = novels,
            onUploadInlineImage = { name, mime, bytes, onUrl ->
                dataVm.uploadMedia("chapter-images", "chapters", name, mime, bytes, target.title) { asset ->
                    onUrl(asset.publicUrl)
                }
            },
            onSave = { updated ->
                dataVm.saveChapter(updated, selectedNovelId)
                editingChapter = null
            },
            onPreview = { draft -> previewChapter = draft },
            onDismiss = { editingChapter = null }
        )
    }

    previewChapter?.let { ch ->
        ChapterFormattedPreviewDialog(chapter = ch, onDismiss = { previewChapter = null })
    }

    revisionsChapter?.let { ch ->
        EntityRevisionsDialog(
            title = "Revisions: Ch.${ch.chapterNumber}",
            revisions = entityRevisions,
            onRestore = { rev ->
                dataVm.restoreRevision(rev)
                dataVm.loadChapters(selectedNovelId)
                revisionsChapter = null
            },
            onDismiss = { revisionsChapter = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Chapter ${target.chapterNumber}?",
            message = "Delete '${target.title}' permanently from Supabase?",
            onConfirm = {
                dataVm.deleteChapter(target.id, selectedNovelId)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ChapterFormattedPreviewDialog(
    chapter: Chapter,
    onDismiss: () -> Unit
) {
    val blocks = remember(chapter.content) { chapter.content.lines() }
    val imageRegex = remember { Regex("""!\[.*?]\((https?://[^)]+)\)""") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill("PREVIEW (${chapter.status})", chapter.status == "published")
                        Spacer(Modifier.height(4.dp))
                        Text("Chapter ${chapter.chapterNumber}: ${chapter.title}", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preview")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chapter.content.isBlank()) {
                        Text("(Empty chapter body)", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        blocks.forEach { rawLine ->
                            val line = rawLine.trim()
                            val imgMatch = imageRegex.find(line)
                            when {
                                line == "---" -> HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                imgMatch != null -> {
                                    AsyncImage(
                                        model = imgMatch.groupValues[1],
                                        contentDescription = "Chapter illustration",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                }
                                line.startsWith("## ") -> Text(
                                    line.removePrefix("## "),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                line.startsWith("> ") -> Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        line.removePrefix("> "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                line.isNotBlank() -> Text(
                                    line.replace("**", "").replace("*", ""),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterRichEditorDialog(
    initial: Chapter,
    novels: List<Novel>,
    onUploadInlineImage: (String, String, ByteArray, (String) -> Unit) -> Unit,
    onSave: (Chapter) -> Unit,
    onPreview: (Chapter) -> Unit,
    onDismiss: () -> Unit
) {
    var novelId by remember { mutableStateOf(initial.novelId) }
    var chapterNum by remember { mutableStateOf(initial.chapterNumber.toString()) }
    var title by remember { mutableStateOf(initial.title) }
    var slug by remember { mutableStateOf(initial.slug) }
    var content by remember { mutableStateOf(initial.content) }
    var scheduledAt by remember { mutableStateOf(initial.publishedAt.orEmpty()) }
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
                        if (initial.id.isBlank()) "Write Chapter" else "Edit Chapter",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text("$wordCount words", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CmsDropdownField(
                        label = "Target Novel *",
                        items = novels,
                        selectedItem = novels.firstOrNull { it.id == novelId },
                        itemLabel = { it.title },
                        allowNone = false,
                        onSelect = { if (it != null) novelId = it.id }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chapterNum,
                            onValueChange = { chapterNum = it.filter { c -> c.isDigit() } },
                            label = { Text("No.") },
                            modifier = Modifier.width(84.dp)
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (initial.id.isBlank()) {
                                    slug = "chapter-${chapterNum.ifBlank { "1" }}-${SupabaseJsonMappers.slugify(it)}"
                                }
                            },
                            label = { Text("Chapter Title *") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it },
                        label = { Text("Chapter Slug") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = { content += "\n\n## Scene Heading\n" }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("H2") }
                        FilledTonalButton(onClick = { content += "**bold text**" }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("B") }
                        FilledTonalButton(onClick = { content += "*italic text*" }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("I") }
                        FilledTonalButton(onClick = { content += "\n> Quote block\n" }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Quote") }
                        FilledTonalButton(onClick = { content += "\n\n---\n\n" }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("HR") }
                    }

                    MediaUploadPickerButton(
                        label = "Insert Chapter Image",
                        onImagePicked = { name, mime, bytes ->
                            onUploadInlineImage(name, mime, bytes) { url ->
                                content += "\n\n![Illustration]($url)\n\n"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Long-form Chapter Content (Markdown / Rich Text)") },
                        minLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = scheduledAt,
                        onValueChange = { scheduledAt = it },
                        label = { Text("Schedule Publish ISO (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(onClick = {
                        onPreview(
                            initial.copy(
                                novelId = novelId,
                                chapterNumber = chapterNum.toIntOrNull() ?: 1,
                                title = title,
                                slug = slug,
                                content = content
                            )
                        )
                    }) { Text("Preview") }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        enabled = title.isNotBlank() && novelId.isNotBlank(),
                        onClick = {
                            onSave(
                                initial.copy(
                                    novelId = novelId,
                                    chapterNumber = chapterNum.toIntOrNull() ?: 1,
                                    title = title,
                                    slug = slug,
                                    content = content,
                                    status = "draft",
                                    publishedAt = scheduledAt.ifBlank { null }
                                )
                            )
                        }
                    ) { Text("Draft") }
                    Button(
                        enabled = title.isNotBlank() && novelId.isNotBlank(),
                        onClick = {
                            val status = if (scheduledAt.isNotBlank()) "scheduled" else "published"
                            onSave(
                                initial.copy(
                                    novelId = novelId,
                                    chapterNumber = chapterNum.toIntOrNull() ?: 1,
                                    title = title,
                                    slug = slug,
                                    content = content,
                                    status = status,
                                    publishedAt = scheduledAt.ifBlank { null }
                                )
                            )
                        }
                    ) { Text(if (scheduledAt.isNotBlank()) "Schedule" else "Publish") }
                }
            }
        }
    }
}
