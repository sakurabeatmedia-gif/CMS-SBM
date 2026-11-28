package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.config.SupabaseConfig
import com.example.domain.model.ActivityLog
import com.example.domain.model.ContentRevision
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun SystemLogsBackupScreen(
    dataVm: CmsDataViewModel,
    onNotify: (String) -> Unit
) {
    val logs by dataVm.activityLogs.collectAsState()
    val revisions by dataVm.revisions.collectAsState()
    val exportedJson by dataVm.exportedBackupJson.collectAsState()
    val settings by dataVm.siteSettings.collectAsState()
    val loading by dataVm.loading.collectAsState()

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var importJson by remember { mutableStateOf("") }
    var restoreTarget by remember { mutableStateOf<ContentRevision?>(null) }
    var entityFilter by remember { mutableStateOf("all") }
    var actionFilter by remember { mutableStateOf("all") }
    var selectedLog by remember { mutableStateOf<ActivityLog?>(null) }

    LaunchedEffect(Unit) { dataVm.loadSystemAudit() }

    val filteredLogs = remember(logs, entityFilter, actionFilter) {
        logs.filter { log ->
            (entityFilter == "all" || log.entityType.equals(entityFilter, ignoreCase = true)) &&
                (actionFilter == "all" || log.action.equals(actionFilter, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Activity Logs") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Revisions") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Backup & Export") })
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Admin Activity Logs",
                        subtitle = "Immutable audit trail recorded on content and website mutations",
                        action = {
                            OutlinedButton(onClick = { dataVm.loadSystemAudit() }) { Text("Refresh") }
                        }
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("all", "novel", "chapter", "banner", "site_settings", "homepage_section", "menu_item", "page", "media").forEach { ent ->
                                FilterChip(
                                    selected = entityFilter == ent,
                                    onClick = { entityFilter = ent },
                                    label = { Text(ent) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("all", "create", "update", "delete", "restore").forEach { act ->
                                FilterChip(
                                    selected = actionFilter == act,
                                    onClick = { actionFilter = act },
                                    label = { Text(act.uppercase()) }
                                )
                            }
                        }
                    }
                }
                if (filteredLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = "No matching audit logs",
                            message = "Actions like editing novels, banners, menus, or settings are logged automatically."
                        )
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { selectedLog = log }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${log.action.uppercase()} • ${log.entityType}", style = MaterialTheme.typography.titleSmall)
                                    Text(log.createdAt.take(19).replace("T", " "), style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                                }
                                Text("Actor: ${log.actorEmail.ifBlank { "Staff" }} • Target ID: ${log.entityId}", style = MaterialTheme.typography.bodySmall)
                                if (!log.newDataJson.isNullOrBlank()) {
                                    Text(
                                        log.newDataJson.take(160),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Revision History",
                        subtitle = "Inspect previous snapshots and restore Novels, Chapters, Pages, Sections, or Site Content"
                    )
                }
                if (revisions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Restore,
                            title = "No revisions recorded yet",
                            message = "Saving Novels, Chapters, Pages, or Settings creates restorable version snapshots."
                        )
                    }
                } else {
                    items(revisions, key = { it.id }) { rev ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill("v${rev.versionNumber}", true)
                                        Text("${rev.entityType} • ${rev.changeSummary}", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        rev.snapshotJson.take(140),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(onClick = { restoreTarget = rev }) { Text("Restore") }
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Backup & Configuration Portability",
                        subtitle = "Export or restore site_settings, seo_settings, site_content, menus, genres, banners, and pages (v${settings.configVersion})"
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { dataVm.exportBackup() }, modifier = Modifier.testTag("export_backup_button")) {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Generate JSON Export")
                        }
                        if (!exportedJson.isNullOrBlank()) {
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(exportedJson!!))
                                onNotify("Backup JSON copied to clipboard")
                            }) { Text("Copy JSON") }
                            OutlinedButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "NovelCMS Backup Snapshot")
                                    putExtra(Intent.EXTRA_TEXT, exportedJson)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Backup JSON"))
                            }) { Text("Share") }
                        }
                    }
                }
                if (!exportedJson.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                exportedJson!!.take(1500),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Import Configuration JSON", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = importJson,
                                onValueChange = { importJson = it },
                                label = { Text("Paste exported NovelCMS JSON snapshot") },
                                minLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                enabled = importJson.isNotBlank(),
                                onClick = { dataVm.importBackup(importJson) }
                            ) { Text("Restore Configuration to Supabase") }
                        }
                    }
                }
            }
        }
    }

    selectedLog?.let { log ->
        Dialog(onDismissRequest = { selectedLog = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${log.action.uppercase()} • ${log.entityType}", style = MaterialTheme.typography.titleLarge)
                        IconButton(onClick = { selectedLog = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close log details")
                        }
                    }
                    Text("Actor: ${log.actorEmail.ifBlank { "Staff" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Entity ID: ${log.entityId}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("Timestamp: ${log.createdAt.replace("T", " ").take(19)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    if (!log.oldDataJson.isNullOrBlank()) {
                        Text("Previous State (old_data)", style = MaterialTheme.typography.labelLarge)
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Text(log.oldDataJson, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (!log.newDataJson.isNullOrBlank()) {
                        Text("New State (new_data)", style = MaterialTheme.typography.labelLarge)
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Text(log.newDataJson, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }
    }

    restoreTarget?.let { rev ->
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text("Restore Revision v${rev.versionNumber}?") },
            text = { Text("Restore ${rev.entityType} (${rev.entityId}) back to this saved snapshot?") },
            confirmButton = {
                Button(onClick = {
                    dataVm.restoreRevision(rev)
                    restoreTarget = null
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { restoreTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdvancedCodeApiScreen(
    dataVm: CmsDataViewModel,
    onUpdatePassword: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val saved by dataVm.siteSettings.collectAsState()
    var draft by remember(saved) { mutableStateOf(saved) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var newPassword by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) { dataVm.loadSiteSettings() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Custom CSS & Code") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("API & Contract") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Security") })
        }

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Custom CSS & Inject Code",
                        subtitle = "Stored in Supabase site_settings for your website to read intentionally",
                        action = {
                            Button(onClick = { dataVm.saveSiteSettings(draft, "Custom CSS/Code updated") }) {
                                Text("Save Code")
                            }
                        }
                    )
                }
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                "Security Warning: Custom CSS, Header, and Footer snippets are saved as configuration in Supabase and never executed inside this CMS. Only insert verified, trusted code for your website.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                item { OutlinedTextField(value = draft.customCss, onValueChange = { draft = draft.copy(customCss = it) }, label = { Text("Custom CSS") }, minLines = 5, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = draft.customHeaderCode, onValueChange = { draft = draft.copy(customHeaderCode = it) }, label = { Text("Custom Header Code (<head>)") }, minLines = 4, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = draft.customFooterCode, onValueChange = { draft = draft.copy(customFooterCode = it) }, label = { Text("Custom Footer Code") }, minLines = 4, modifier = Modifier.fillMaxWidth()) }
            }

            1 -> {
                val contractSnippet = remember(saved.configVersion) {
                    """
                    // Existing Website Supabase Data Contract (v${saved.configVersion})
                    // Base URL: ${SupabaseConfig.url.ifBlank { "https://<project>.supabase.co" }}
                    GET /rest/v1/site_settings?singleton_key=eq.global
                    GET /rest/v1/seo_settings?singleton_key=eq.global
                    GET /rest/v1/site_content?select=content_key,content_value
                    GET /rest/v1/homepage_sections?is_active=eq.true&order=display_order.asc&select=*,homepage_section_items(*)
                    GET /rest/v1/banners?is_active=eq.true&order=display_order.asc
                    GET /rest/v1/menus?is_active=eq.true&select=*,menu_items(*)
                    GET /rest/v1/novels?publication_state=eq.published&order=updated_at.desc
                    GET /rest/v1/chapters?status=eq.published&order=chapter_number.asc
                    GET /rest/v1/pages?status=eq.published
                    GET /rest/v1/advertisements?is_active=eq.true
                    GET /rest/v1/announcements?is_active=eq.true
                    """.trimIndent()
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CmsSectionHeader(
                            title = "Website Data Contract & Cache Sync",
                            subtitle = "Live Supabase endpoints & Realtime channels consumed by your existing web novel website",
                            action = {
                                FilledTonalButton(onClick = { dataVm.bumpCacheVersion() }) {
                                    Text("Bump v${saved.configVersion}")
                                }
                            }
                        )
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Quick Maintenance Switch", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (saved.maintenanceMode) "Website currently displays maintenance notice" else "Website is live and public",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = saved.maintenanceMode,
                                    onCheckedChange = { enabled ->
                                        dataVm.saveSiteSettings(
                                            saved.copy(maintenanceMode = enabled),
                                            if (enabled) "Enabled maintenance mode" else "Disabled maintenance mode"
                                        )
                                    }
                                )
                            }
                        }
                    }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(contractSnippet, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                                Button(onClick = {
                                    clipboard.setText(AnnotatedString(contractSnippet))
                                    onNotify("API contract copied")
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Contract Endpoints")
                                }
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "Admin Account Security",
                        subtitle = "Reset your Supabase Auth password & inspect security boundaries"
                    )
                }
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Reset Your Password", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New Password (min 8 chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                enabled = newPassword.length >= 8,
                                onClick = {
                                    onUpdatePassword(newPassword)
                                    newPassword = ""
                                }
                            ) { Text("Update Password") }
                        }
                    }
                }
            }
        }
    }
}
