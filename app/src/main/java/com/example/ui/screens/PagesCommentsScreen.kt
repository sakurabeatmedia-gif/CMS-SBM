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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.CmsPage
import com.example.ui.components.*
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun PagesCommentsScreen(dataVm: CmsDataViewModel) {
    val pages by dataVm.pages.collectAsState()
    val comments by dataVm.comments.collectAsState()
    val entityRevisions by dataVm.entityRevisions.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingPage by remember { mutableStateOf<CmsPage?>(null) }
    var previewPage by remember { mutableStateOf<CmsPage?>(null) }
    var revisionsPage by remember { mutableStateOf<CmsPage?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    var commentFilter by remember { mutableStateOf("all") }
    var commentSearch by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { dataVm.loadPagesAndComments() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pages (${pages.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Comments (${comments.size})") })
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Page Manager",
                        subtitle = "Manage About, Contact, Privacy Policy, Terms, Disclaimer, DMCA, and FAQ pages",
                        action = {
                            Button(onClick = { editingPage = CmsPage() }) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("New Page")
                            }
                        }
                    )
                }
                item {
                    val templates = listOf("About", "Contact", "Privacy Policy", "Terms of Service", "Disclaimer", "DMCA", "FAQ")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(templates) { tpl ->
                            AssistChip(
                                onClick = {
                                    editingPage = CmsPage(
                                        title = tpl,
                                        slug = SupabaseJsonMappers.slugify(tpl),
                                        content = "# $tpl\n\nEdit this $tpl content for your web novel platform.",
                                        seoTitle = tpl
                                    )
                                },
                                label = { Text("+ $tpl") }
                            )
                        }
                    }
                }
                if (pages.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Description,
                            title = "No custom pages yet",
                            message = "Tap a quick template above or 'New Page' to publish pages to Supabase."
                        )
                    }
                } else {
                    items(pages, key = { it.id }) { p ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(p.title, style = MaterialTheme.typography.titleMedium)
                                    Text("/${p.slug}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusPill(p.status, p.status == "published")
                                }
                                IconButton(onClick = { previewPage = p }) { Icon(Icons.Outlined.Preview, contentDescription = "Preview page") }
                                IconButton(onClick = {
                                    revisionsPage = p
                                    dataVm.loadEntityRevisions("page", p.id)
                                }) { Icon(Icons.Outlined.History, contentDescription = "Revisions") }
                                IconButton(onClick = { editingPage = p }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit page") }
                                IconButton(onClick = {
                                    deleteConfirm = Triple("Delete Page?", "Delete '/${p.slug}' permanently?") { dataVm.deletePage(p.id) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete page", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredComments = remember(comments, commentFilter, commentSearch) {
                comments.filter { c ->
                    (commentFilter == "all" || c.status == commentFilter) &&
                        (commentSearch.isBlank() || c.body.contains(commentSearch, true) || c.authorName.contains(commentSearch, true))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Comment Moderation",
                        subtitle = "Approve, reject, flag spam, or delete reader comments"
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commentSearch,
                            onValueChange = { commentSearch = it },
                            placeholder = { Text("Search comments or reader names…") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("all", "pending", "approved", "rejected", "spam").forEach { st ->
                                FilterChip(
                                    selected = commentFilter == st,
                                    onClick = { commentFilter = st },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                }
                if (filteredComments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Forum,
                            title = "No matching comments",
                            message = "Reader comments submitted on the website will appear here for moderation."
                        )
                    }
                } else {
                    items(filteredComments, key = { it.id }) { c ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(c.authorName, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(c.status, c.status == "approved")
                                }
                                Text(c.body, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalButton(onClick = { dataVm.moderateComment(c.id, "approved") }) { Text("Approve") }
                                    OutlinedButton(onClick = { dataVm.moderateComment(c.id, "rejected") }) { Text("Reject") }
                                    OutlinedButton(onClick = { dataVm.moderateComment(c.id, "spam") }) { Text("Spam") }
                                    IconButton(onClick = {
                                        deleteConfirm = Triple("Delete Comment?", "Delete comment by ${c.authorName}?") { dataVm.deleteComment(c.id) }
                                    }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete comment", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPage?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var slug by remember { mutableStateOf(target.slug) }
        var content by remember { mutableStateOf(target.content) }
        var featuredImg by remember { mutableStateOf(target.featuredImage) }
        var seoTitle by remember { mutableStateOf(target.seoTitle) }
        var seoDesc by remember { mutableStateOf(target.seoDescription) }

        Dialog(onDismissRequest = { editingPage = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 660.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(if (target.id.isBlank()) "New Page" else "Edit Page", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = title, onValueChange = {
                            title = it
                            if (target.id.isBlank()) slug = SupabaseJsonMappers.slugify(it)
                        }, label = { Text("Page Title *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Page Content (HTML / Markdown)") }, minLines = 6, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = featuredImg, onValueChange = { featuredImg = it }, label = { Text("Featured Image URL") }, modifier = Modifier.fillMaxWidth())
                        MediaUploadPickerButton(
                            label = "Upload Page Image",
                            onImagePicked = { name, mime, bytes ->
                                dataVm.uploadMedia("site-assets", "pages", name, mime, bytes, title) { asset ->
                                    featuredImg = asset.publicUrl
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = seoTitle, onValueChange = { seoTitle = it }, label = { Text("SEO Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = seoDesc, onValueChange = { seoDesc = it }, label = { Text("SEO Description") }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { editingPage = null }) { Text("Cancel") }
                        TextButton(onClick = { previewPage = target.copy(title = title, content = content, status = "draft") }) { Text("Preview") }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(enabled = title.isNotBlank(), onClick = {
                            dataVm.savePage(target.copy(title = title, slug = slug, content = content, featuredImage = featuredImg, seoTitle = seoTitle, seoDescription = seoDesc, status = "draft"))
                            editingPage = null
                        }) { Text("Draft") }
                        Button(enabled = title.isNotBlank(), onClick = {
                            dataVm.savePage(target.copy(title = title, slug = slug, content = content, featuredImage = featuredImg, seoTitle = seoTitle, seoDescription = seoDesc, status = "published"))
                            editingPage = null
                        }) { Text("Publish") }
                    }
                }
            }
        }
    }

    revisionsPage?.let { p ->
        EntityRevisionsDialog(
            title = "Revisions: ${p.title}",
            revisions = entityRevisions,
            onRestore = { rev ->
                dataVm.restoreRevision(rev)
                dataVm.loadPagesAndComments()
                revisionsPage = null
            },
            onDismiss = { revisionsPage = null }
        )
    }

    previewPage?.let { p ->
        AlertDialog(
            onDismissRequest = { previewPage = null },
            title = { Text("Preview: ${p.title}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(p.content.ifBlank { "(Empty page content)" })
                }
            },
            confirmButton = { Button(onClick = { previewPage = null }) { Text("Close") } }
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
