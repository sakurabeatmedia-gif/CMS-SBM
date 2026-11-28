package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.SiteSettings
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.CmsStatCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.navigation.CmsDestination
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun DashboardScreen(
    dataVm: CmsDataViewModel,
    siteSettings: SiteSettings,
    realtimeConnected: Boolean,
    onNavigate: (String) -> Unit
) {
    val stats by dataVm.dashboard.collectAsState()
    val loading by dataVm.loading.collectAsState()

    LaunchedEffect(Unit) {
        dataVm.loadDashboard()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CmsSectionHeader(
                title = "Dashboard",
                subtitle = "Ringkasan Nara Novel dari Supabase",
                action = {
                    FilledTonalButton(
                        onClick = { dataVm.loadDashboard() },
                        modifier = Modifier.testTag("refresh_dashboard_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh")
                    }
                }
            )
        }

        if (loading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // Website Sync Status Banner
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            siteSettings.siteName.ifBlank { "Nara Novel" },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "novel.sbmedia.my.id • Public Website Live",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (realtimeConnected) "Realtime Sync" else "REST Mode",
                        active = realtimeConnected
                    )
                }
            }
        }

        // Stats Grid
        item {
            val cards = listOf(
                Triple("Novel", stats.totalNovels.toString(), Icons.Outlined.MenuBook to CmsDestination.Novels.route),
                Triple("Bab", stats.totalChapters.toString(), Icons.Outlined.Article to CmsDestination.Novels.route),
                Triple("Penulis", stats.totalAuthors.toString(), Icons.Outlined.PersonOutline to CmsDestination.AuthorsGenres.route),
                Triple("Banner", stats.totalBanners.toString(), Icons.Outlined.ViewCarousel to CmsDestination.Banners.route),
                Triple("Event", stats.totalEvents.toString(), Icons.Outlined.Event to CmsDestination.Events.route),
                Triple("Total Baca", stats.totalViews.toString(), Icons.Outlined.Visibility to CmsDestination.Novels.route)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (label, value, pair) ->
                            CmsStatCard(
                                label = label,
                                value = value,
                                icon = pair.first,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(pair.second) }
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Latest Novels
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Novel Terbaru", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(CmsDestination.Novels.route) }) { Text("Kelola Semua") }
                    }
                    if (stats.latestNovels.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = "Belum ada novel di Supabase",
                            message = "Novel baru dibuat lewat website (menu Tulis)."
                        )
                    } else {
                        stats.latestNovels.forEach { novel ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(novel.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${novel.authorName} • ${novel.novelStatus} • ${novel.readCount} baca • ${novel.chapterCount} bab",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = novel.novelStatus,
                                    active = novel.novelStatus == "Berlanjut"
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Latest Chapters
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bab Terbaru", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(CmsDestination.Novels.route) }) { Text("Buka Editor") }
                    }
                    if (stats.latestChapters.isEmpty()) {
                        Text(
                            "Belum ada bab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        stats.latestChapters.forEach { ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bab ${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${ch.wordCount} kata",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(text = ch.status, active = ch.status == "approved")
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
