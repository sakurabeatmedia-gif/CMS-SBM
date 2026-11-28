package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.MediaPickerDialog
import com.example.ui.components.MediaUploadPickerButton
import com.example.ui.navigation.CmsDestination
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun WebsiteControlScreen(
    dataVm: CmsDataViewModel,
    onNavigate: (String) -> Unit
) {
    val saved by dataVm.siteSettings.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var draft by remember(saved) { mutableStateOf(saved) }
    var pickField by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadSiteSettings()
        dataVm.loadMedia()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Website Control Center",
                subtitle = "Master control hub for branding, maintenance, social links, and cache invalidation (v${saved.configVersion})",
                action = {
                    Button(onClick = { dataVm.saveSiteSettings(draft, "Website Control update") }) {
                        Icon(Icons.Outlined.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Save & Sync")
                    }
                }
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Website Subsystems", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.Homepage.route) }, modifier = Modifier.weight(1f)) { Text("Homepage") }
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.Banners.route) }, modifier = Modifier.weight(1f)) { Text("Banners") }
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.MenusHeaderFooter.route) }, modifier = Modifier.weight(1f)) { Text("Menus/Header") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.ThemeSettings.route) }, modifier = Modifier.weight(1f)) { Text("Theme") }
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.AdsAnnouncements.route) }, modifier = Modifier.weight(1f)) { Text("Ads & Notice") }
                        FilledTonalButton(onClick = { onNavigate(CmsDestination.SeoSettings.route) }, modifier = Modifier.weight(1f)) { Text("Global SEO") }
                    }
                }
            }
        }

        item {
            Surface(
                color = if (draft.maintenanceMode) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Website visitors see the maintenance screen while CMS remains fully accessible to admins.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.maintenanceMode,
                            onCheckedChange = { draft = draft.copy(maintenanceMode = it) }
                        )
                    }
                    OutlinedTextField(
                        value = draft.maintenanceMessage,
                        onValueChange = { draft = draft.copy(maintenanceMessage = it) },
                        label = { Text("Maintenance Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Website Identity & Branding", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = draft.siteName, onValueChange = { draft = draft.copy(siteName = it) }, label = { Text("Website Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.tagline, onValueChange = { draft = draft.copy(tagline = it) }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.siteDescription, onValueChange = { draft = draft.copy(siteDescription = it) }, label = { Text("Site Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.siteUrl, onValueChange = { draft = draft.copy(siteUrl = it) }, label = { Text("Website URL (https://...)") }, modifier = Modifier.fillMaxWidth())

                    OutlinedTextField(value = draft.logoUrl, onValueChange = { draft = draft.copy(logoUrl = it) }, label = { Text("Header Logo URL") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaUploadPickerButton(
                            label = "Upload Logo",
                            onImagePicked = { name, mime, bytes ->
                                dataVm.uploadMedia("site-assets", "branding", name, mime, bytes, "Site Logo") { asset ->
                                    draft = draft.copy(logoUrl = asset.publicUrl)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { pickField = "logo" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                    }

                    OutlinedTextField(value = draft.faviconUrl, onValueChange = { draft = draft.copy(faviconUrl = it) }, label = { Text("Favicon URL") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaUploadPickerButton(
                            label = "Upload Favicon",
                            onImagePicked = { name, mime, bytes ->
                                dataVm.uploadMedia("site-assets", "branding", name, mime, bytes, "Favicon") { asset ->
                                    draft = draft.copy(faviconUrl = asset.publicUrl)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { pickField = "favicon" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Library") }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Contact & Social Channels", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = draft.contactEmail, onValueChange = { draft = draft.copy(contactEmail = it) }, label = { Text("Contact Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.discordUrl, onValueChange = { draft = draft.copy(discordUrl = it) }, label = { Text("Discord URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.telegramUrl, onValueChange = { draft = draft.copy(telegramUrl = it) }, label = { Text("Telegram URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.twitterUrl, onValueChange = { draft = draft.copy(twitterUrl = it) }, label = { Text("Twitter / X URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.instagramUrl, onValueChange = { draft = draft.copy(instagramUrl = it) }, label = { Text("Instagram URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.facebookUrl, onValueChange = { draft = draft.copy(facebookUrl = it) }, label = { Text("Facebook URL") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OutlinedButton(onClick = { dataVm.bumpCacheVersion() }) {
                            Icon(Icons.Outlined.Cached, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Invalidate Website Cache")
                        }
                        Button(onClick = { dataVm.saveSiteSettings(draft, "Website Control update") }) {
                            Text("Save All Changes")
                        }
                    }
                }
            }
        }
    }

    pickField?.let { field ->
        MediaPickerDialog(
            assets = mediaAssets,
            onSelectUrl = { url ->
                draft = if (field == "logo") draft.copy(logoUrl = url) else draft.copy(faviconUrl = url)
            },
            onDismiss = { pickField = null }
        )
    }
}
