package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.CmsPage
import com.example.domain.model.Novel
import com.example.domain.model.SiteSettings
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.MediaPickerDialog
import com.example.ui.components.MediaUploadPickerButton
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun ThemeSettingsScreen(dataVm: CmsDataViewModel) {
    val saved by dataVm.siteSettings.collectAsState()
    val loading by dataVm.loading.collectAsState()
    var draft by remember(saved) { mutableStateOf(saved) }

    LaunchedEffect(Unit) { dataVm.loadSiteSettings() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Website Theme Control",
                subtitle = "Customize colors, border radii, and font family read by the existing novel website",
                action = {
                    Button(
                        onClick = { dataVm.saveSiteSettings(draft, "Theme tokens updated") },
                        modifier = Modifier.testTag("save_theme_button")
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Save Theme")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            WebsiteThemeLivePreviewCard(draft = draft)
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {
                        draft = draft.copy(
                            primaryColor = "#4F46E5",
                            secondaryColor = "#F59E0B",
                            backgroundColor = "#FFFFFF",
                            surfaceColor = "#F8FAFC",
                            textColor = "#0F172A",
                            mutedTextColor = "#64748B",
                            borderColor = "#E2E8F0"
                        )
                    },
                    label = { Text("Indigo Light Preset") }
                )
                AssistChip(
                    onClick = {
                        draft = draft.copy(
                            primaryColor = "#38BDF8",
                            secondaryColor = "#FBBF24",
                            backgroundColor = "#0B1120",
                            surfaceColor = "#111827",
                            textColor = "#F8FAFC",
                            mutedTextColor = "#94A3B8",
                            borderColor = "#1E293B"
                        )
                    },
                    label = { Text("Midnight Slate Preset") }
                )
                AssistChip(
                    onClick = {
                        draft = draft.copy(
                            primaryColor = "#059669",
                            secondaryColor = "#D97706",
                            backgroundColor = "#FAF9F6",
                            surfaceColor = "#F3F1EC",
                            textColor = "#1C1917",
                            mutedTextColor = "#78716C",
                            borderColor = "#E7E5E4"
                        )
                    },
                    label = { Text("Warm Paper Preset") }
                )
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Color Tokens (Hex)", style = MaterialTheme.typography.titleMedium)
                    HexColorField("Primary Color", draft.primaryColor) { draft = draft.copy(primaryColor = it) }
                    HexColorField("Secondary Color", draft.secondaryColor) { draft = draft.copy(secondaryColor = it) }
                    HexColorField("Background Color", draft.backgroundColor) { draft = draft.copy(backgroundColor = it) }
                    HexColorField("Surface Color", draft.surfaceColor) { draft = draft.copy(surfaceColor = it) }
                    HexColorField("Text Color", draft.textColor) { draft = draft.copy(textColor = it) }
                    HexColorField("Muted Text Color", draft.mutedTextColor) { draft = draft.copy(mutedTextColor = it) }
                    HexColorField("Border Color", draft.borderColor) { draft = draft.copy(borderColor = it) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Shape & Typography", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.buttonRadius,
                            onValueChange = { draft = draft.copy(buttonRadius = it) },
                            label = { Text("Button Radius") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.cardRadius,
                            onValueChange = { draft = draft.copy(cardRadius = it) },
                            label = { Text("Card Radius") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = draft.fontFamily,
                        onValueChange = { draft = draft.copy(fontFamily = it) },
                        label = { Text("Website Font Family") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WebsiteThemeLivePreviewCard(draft: SiteSettings) {
    val bgColor = parseHexColor(draft.backgroundColor, MaterialTheme.colorScheme.background)
    val surfaceColor = parseHexColor(draft.surfaceColor, MaterialTheme.colorScheme.surface)
    val primaryColor = parseHexColor(draft.primaryColor, MaterialTheme.colorScheme.primary)
    val secondaryColor = parseHexColor(draft.secondaryColor, MaterialTheme.colorScheme.secondary)
    val textColor = parseHexColor(draft.textColor, MaterialTheme.colorScheme.onSurface)
    val mutedColor = parseHexColor(draft.mutedTextColor, MaterialTheme.colorScheme.onSurfaceVariant)
    val borderColor = parseHexColor(draft.borderColor, MaterialTheme.colorScheme.outlineVariant)
    val cardRadius = parseRadiusDp(draft.cardRadius, 14.dp)
    val btnRadius = parseRadiusDp(draft.buttonRadius, 10.dp)

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(cardRadius),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE WEBSITE PREVIEW • ${draft.siteName.ifBlank { "NovelVerse" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = draft.fontFamily.ifBlank { "Plus Jakarta Sans" },
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor
                )
            }
            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(cardRadius),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Featured Novel Card",
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor
                        )
                        Surface(color = secondaryColor, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "TRENDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Previewing background, card surface, border, typography, and accent button tokens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = primaryColor,
                            shape = RoundedCornerShape(btnRadius)
                        ) {
                            Text(
                                text = "Read Chapter 1",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(btnRadius),
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                text = "Bookmark",
                                style = MaterialTheme.typography.labelMedium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(fallback)
}

private fun parseRadiusDp(raw: String, fallback: Dp): Dp {
    val numeric = raw.trim().removeSuffix("px").removeSuffix("dp").toFloatOrNull()
    return if (numeric != null) numeric.coerceIn(0f, 32f).dp else fallback
}

@Composable
private fun HexColorField(label: String, hex: String, onValueChange: (String) -> Unit) {
    val parsedColor = remember(hex) {
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(parsedColor ?: MaterialTheme.colorScheme.surfaceVariant)
        )
        OutlinedTextField(
            value = hex,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SeoSettingsScreen(dataVm: CmsDataViewModel) {
    val saved by dataVm.seoSettings.collectAsState()
    val novels by dataVm.novels.collectAsState()
    val pages by dataVm.pages.collectAsState()
    val mediaAssets by dataVm.mediaAssets.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var draft by remember(saved) { mutableStateOf(saved) }
    var auditQuery by remember { mutableStateOf("") }
    var showMediaPicker by remember { mutableStateOf(false) }
    var editingNovelSeo by remember { mutableStateOf<Novel?>(null) }
    var editingPageSeo by remember { mutableStateOf<CmsPage?>(null) }

    LaunchedEffect(Unit) {
        dataVm.loadSeo()
        dataVm.loadMedia()
    }

    val filteredNovels = remember(novels, auditQuery) {
        novels.filter { auditQuery.isBlank() || it.title.contains(auditQuery, true) || it.slug.contains(auditQuery, true) }
    }
    val filteredPages = remember(pages, auditQuery) {
        pages.filter { auditQuery.isBlank() || it.title.contains(auditQuery, true) || it.slug.contains(auditQuery, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "SEO Manager",
                subtitle = "Global meta tags, Open Graph defaults, canonical URL, robots, and inline entity SEO",
                action = {
                    Button(
                        onClick = { dataVm.saveSeo(draft) },
                        modifier = Modifier.testTag("save_global_seo_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Save Global SEO")
                    }
                }
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = draft.siteTitle, onValueChange = { draft = draft.copy(siteTitle = it) }, label = { Text("Global Site Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.metaDescription, onValueChange = { draft = draft.copy(metaDescription = it) }, label = { Text("Global Meta Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.ogImage, onValueChange = { draft = draft.copy(ogImage = it) }, label = { Text("Default OG Image URL") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaUploadPickerButton(
                            label = "Upload OG",
                            onImagePicked = { name, mime, bytes ->
                                dataVm.uploadMedia("site-assets", "seo", name, mime, bytes, "OG Image") { asset ->
                                    draft = draft.copy(ogImage = asset.publicUrl)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showMediaPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Media Library")
                        }
                    }
                    OutlinedTextField(value = draft.canonicalUrl, onValueChange = { draft = draft.copy(canonicalUrl = it) }, label = { Text("Canonical Base URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.robots, onValueChange = { draft = draft.copy(robots = it) }, label = { Text("Robots Directive (e.g. index, follow)") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Per-Novel & Per-Page SEO Editor", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = auditQuery,
                    onValueChange = { auditQuery = it },
                    placeholder = { Text("Filter novels or pages for SEO editing…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(filteredNovels, key = { "novel_${it.id}" }) { n ->
            val ok = n.seoTitle.isNotBlank() && n.seoDescription.isNotBlank()
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Novel: ${n.title}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(n.seoTitle.ifBlank { "Using fallback novel title" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusPill(if (ok) "SEO Complete" else "Needs Meta", ok)
                    IconButton(onClick = { editingNovelSeo = n }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Novel SEO")
                    }
                }
            }
        }
        items(filteredPages, key = { "page_${it.id}" }) { p ->
            val ok = p.seoTitle.isNotBlank() && p.seoDescription.isNotBlank()
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Page: ${p.title}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("/${p.slug}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(if (ok) "SEO Complete" else "Needs Meta", ok)
                    IconButton(onClick = { editingPageSeo = p }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Page SEO")
                    }
                }
            }
        }
    }

    if (showMediaPicker) {
        MediaPickerDialog(
            assets = mediaAssets,
            onSelectUrl = { url -> draft = draft.copy(ogImage = url) },
            onDismiss = { showMediaPicker = false }
        )
    }

    editingNovelSeo?.let { novel ->
        var seoTitle by remember(novel) { mutableStateOf(novel.seoTitle) }
        var seoDesc by remember(novel) { mutableStateOf(novel.seoDescription) }
        var seoImage by remember(novel) { mutableStateOf(novel.seoImage) }
        var canonical by remember(novel) { mutableStateOf(novel.canonicalUrl) }
        var showNovelMediaPicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingNovelSeo = null },
            title = { Text("Novel SEO: ${novel.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = seoTitle, onValueChange = { seoTitle = it }, label = { Text("SEO Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = seoDesc, onValueChange = { seoDesc = it }, label = { Text("SEO Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = seoImage, onValueChange = { seoImage = it }, label = { Text("OG Image URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { showNovelMediaPicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.PermMedia, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick OG Image from Media")
                    }
                    OutlinedTextField(value = canonical, onValueChange = { canonical = it }, label = { Text("Canonical URL") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    dataVm.saveNovel(
                        novel.copy(
                            seoTitle = seoTitle.trim(),
                            seoDescription = seoDesc.trim(),
                            seoImage = seoImage.trim(),
                            canonicalUrl = canonical.trim()
                        )
                    )
                    editingNovelSeo = null
                }) { Text("Save Novel SEO") }
            },
            dismissButton = { TextButton(onClick = { editingNovelSeo = null }) { Text("Cancel") } }
        )

        if (showNovelMediaPicker) {
            MediaPickerDialog(
                assets = mediaAssets,
                onSelectUrl = { seoImage = it },
                onDismiss = { showNovelMediaPicker = false }
            )
        }
    }

    editingPageSeo?.let { page ->
        var seoTitle by remember(page) { mutableStateOf(page.seoTitle) }
        var seoDesc by remember(page) { mutableStateOf(page.seoDescription) }
        AlertDialog(
            onDismissRequest = { editingPageSeo = null },
            title = { Text("Page SEO: ${page.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = seoTitle, onValueChange = { seoTitle = it }, label = { Text("SEO Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = seoDesc, onValueChange = { seoDesc = it }, label = { Text("SEO Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    dataVm.savePage(
                        page.copy(
                            seoTitle = seoTitle.trim(),
                            seoDescription = seoDesc.trim()
                        )
                    )
                    editingPageSeo = null
                }) { Text("Save Page SEO") }
            },
            dismissButton = { TextButton(onClick = { editingPageSeo = null }) { Text("Cancel") } }
        )
    }
}
