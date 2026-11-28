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
import com.example.domain.model.SiteContentItem
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun SiteContentScreen(dataVm: CmsDataViewModel) {
    val items by dataVm.siteContent.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<SiteContentItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SiteContentItem?>(null) }

    LaunchedEffect(Unit) { dataVm.loadSiteContent() }

    val filtered = remember(items, search) {
        items.filter {
            search.isBlank() ||
                it.contentKey.contains(search, true) ||
                it.contentValue.contains(search, true) ||
                it.contentGroup.contains(search, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Site Content (Key-Value)",
                subtitle = "Change website headlines, labels, and copy dynamically without redeploying",
                action = {
                    Button(onClick = { editing = SiteContentItem() }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Key")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search content_key or value…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.TextFields,
                    title = "No key-value entries",
                    message = "Add keys like homepage_title, featured_title, copyright_text, or search_placeholder."
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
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
                            Text(
                                "${entry.contentKey}  [${entry.contentGroup}]",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(entry.contentValue, style = MaterialTheme.typography.bodyLarge)
                            if (entry.description.isNotBlank()) {
                                Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { editing = entry }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit key") }
                        IconButton(onClick = { deleteTarget = entry }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete key", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        var key by remember { mutableStateOf(target.contentKey) }
        var value by remember { mutableStateOf(target.contentValue) }
        var group by remember { mutableStateOf(target.contentGroup) }
        var desc by remember { mutableStateOf(target.description) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (target.id.isBlank()) "Create Site Content Key" else "Edit Site Content") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it.trim().lowercase().replace(" ", "_") },
                        label = { Text("KEY (e.g. homepage_title)") },
                        enabled = target.id.isBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("VALUE") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = { Text("Group (homepage, header, footer, auth)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Usage Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = key.isNotBlank(),
                    onClick = {
                        dataVm.upsertSiteContent(
                            target.copy(contentKey = key, contentValue = value, contentGroup = group, description = desc)
                        )
                        editing = null
                    }
                ) { Text("Save Key") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Content Key?",
            message = "Delete key '${target.contentKey}'? Your website will fall back to its default text.",
            onConfirm = {
                dataVm.deleteSiteContent(target.id, target.contentKey)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
