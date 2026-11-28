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
import com.example.ui.components.ContentGrowthChart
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
                title = "CMS Command Dashboard",
                subtitle = "Live telemetry & content state controlling your web novel website",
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
                            siteSettings.siteName.ifBlank { "Existing Novel Website" },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Config v${siteSettings.configVersion} • ${if (siteSettings.maintenanceMode) "MAINTENANCE ACTIVE" else "Public Website Live"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = if (realtimeConnected) "Realtime Sync" else "REST Mode",
                            active = realtimeConnected
                        )
                        OutlinedButton(onClick = { onNavigate(CmsDestination.WebsiteControl.route) }) {
                            Text("Control")
                        }
                    }
                }
            }
        }

        // Stats Grid (Responsive 2 or 3 columns via FlowRow / nested Rows)
        item {
            val cards = listOf(
                Triple("Novels", stats.totalNovels.toString(), Icons.Outlined.MenuBook to CmsDestination.Novels.route),
                Triple("Chapters", stats.totalChapters.toString(), Icons.Outlined.Article to CmsDestination.Chapters.route),
                Triple("Authors", stats.totalAuthors.toString(), Icons.Outlined.PersonOutline to CmsDestination.AuthorsGenres.route),
                Triple("Genres", stats.totalGenres.toString(), Icons.Outlined.Sell to CmsDestination.AuthorsGenres.route),
                Triple("Users", stats.totalUsers.toString(), Icons.Outlined.Group to CmsDestination.UsersRoles.route),
                Triple("Comments", stats.totalComments.toString(), Icons.Outlined.Forum to CmsDestination.PagesComments.route),
                Triple("Banners", stats.totalBanners.toString(), Icons.Outlined.ViewCarousel to CmsDestination.Banners.route),
                Triple("Media", stats.totalMedia.toString(), Icons.Outlined.PermMedia to CmsDestination.MediaLibrary.route),
                Triple("Total Views", stats.totalViews.toString(), Icons.Outlined.Visibility to CmsDestination.Novels.route)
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

        // Content Growth Chart
        item {
            ContentGrowthChart(series = stats.growthSeries)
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
                        Text("Latest Novels", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(CmsDestination.Novels.route) }) { Text("Manage All") }
                    }
                    if (stats.latestNovels.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = "No novels in Supabase yet",
                            message = "Create your first novel in Content → Novels."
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
                                        "${novel.status} • ${novel.views} views",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = novel.publicationState,
                                    active = novel.publicationState == "published"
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
                        Text("Latest Chapters", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(CmsDestination.Chapters.route) }) { Text("Open Editor") }
                    }
                    if (stats.latestChapters.isEmpty()) {
                        Text(
                            "No chapters published or drafted yet.",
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
                                    Text("Ch.${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${ch.wordCount} words",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(text = ch.status, active = ch.status == "published")
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Recent Admin Activity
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
                        Text("Recent Admin Activity", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(CmsDestination.SystemLogsBackup.route) }) { Text("Full Audit Log") }
                    }
                    if (stats.recentLogs.isEmpty()) {
                        Text(
                            "Activity logs will record automatically as admins edit CMS data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        stats.recentLogs.forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.action.uppercase()} • ${log.entityType}", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        log.actorEmail.ifBlank { "Staff" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    log.createdAt.take(16).replace("T", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
