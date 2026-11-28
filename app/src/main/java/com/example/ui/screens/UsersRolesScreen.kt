package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.UserProfile
import com.example.ui.components.CmsSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.CmsDataViewModel

@Composable
fun UsersRolesScreen(dataVm: CmsDataViewModel) {
    val users by dataVm.users.collectAsState()
    val roles by dataVm.roles.collectAsState()
    val permissions by dataVm.permissions.collectAsState()
    val rolePerms by dataVm.selectedRolePermissions.collectAsState()
    val activityLogs by dataVm.activityLogs.collectAsState()
    val loading by dataVm.loading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("all") }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var activityTarget by remember { mutableStateOf<UserProfile?>(null) }
    var selectedRoleSlug by remember { mutableStateOf("editor") }

    LaunchedEffect(Unit) {
        dataVm.loadUsersAndRoles(selectedRoleSlug)
        dataVm.loadSystemAudit()
    }

    val filteredUsers = remember(users, searchQuery, roleFilter) {
        users.filter { u ->
            (roleFilter == "all" || u.roleSlug == roleFilter) &&
                (searchQuery.isBlank() ||
                    u.displayName.contains(searchQuery, ignoreCase = true) ||
                    u.email.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Users (${users.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Roles & Permissions") })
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
                        title = "User Access Control",
                        subtitle = "Assign CMS roles (super_admin, admin, editor, author, reader) and activate/disable accounts"
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search users by name or email…") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("users_search_input")
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("all", "super_admin", "admin", "editor", "author", "reader").forEach { slug ->
                                FilterChip(
                                    selected = roleFilter == slug,
                                    onClick = { roleFilter = slug },
                                    label = { Text(if (slug == "all") "All (${users.size})" else slug) }
                                )
                            }
                        }
                    }
                }
                if (filteredUsers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Group,
                            title = "No matching users",
                            message = "Adjust your role filter or verify you are signed in with manage_users permission."
                        )
                    }
                } else {
                    items(filteredUsers, key = { it.id }) { u ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(u.displayName.ifBlank { u.email }, style = MaterialTheme.typography.titleMedium)
                                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "Joined: ${u.createdAt.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(u.roleSlug, u.isCmsStaff)
                                        StatusPill(if (u.isActive) "Active" else "Disabled", u.isActive)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        dataVm.loadSystemAudit()
                                        activityTarget = u
                                    },
                                    modifier = Modifier.testTag("user_activity_${u.id}")
                                ) {
                                    Icon(Icons.Outlined.History, contentDescription = "View user activity")
                                }
                                IconButton(
                                    onClick = { editingUser = u },
                                    modifier = Modifier.testTag("manage_user_${u.id}")
                                ) {
                                    Icon(Icons.Outlined.ManageAccounts, contentDescription = "Manage user role")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CmsSectionHeader(
                        title = "RBAC Permission Matrix",
                        subtitle = "Permissions are enforced server-side in PostgreSQL Row Level Security policies"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roles.filter { it.slug != "reader" }.forEach { r ->
                            FilterChip(
                                selected = selectedRoleSlug == r.slug,
                                onClick = {
                                    selectedRoleSlug = r.slug
                                    dataVm.loadPermissionsForRole(r.slug)
                                },
                                label = { Text(r.name) }
                            )
                        }
                    }
                }
                items(permissions, key = { it.slug }) { p ->
                    val granted = p.slug in rolePerms
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall)
                                Text("${p.slug} • ${p.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = granted,
                                enabled = selectedRoleSlug != "super_admin",
                                onCheckedChange = { dataVm.toggleRolePermission(selectedRoleSlug, p.slug, it) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var role by remember { mutableStateOf(target.roleSlug) }
        var active by remember { mutableStateOf(target.isActive) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Manage Access: ${target.email}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Role", style = MaterialTheme.typography.labelLarge)
                    listOf("super_admin", "admin", "editor", "author", "reader").forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = role == r, onClick = { role = r })
                            Text(r)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Account Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    dataVm.updateUserAccess(target.id, role, active)
                    editingUser = null
                }) { Text("Save Access") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("Cancel") } }
        )
    }

    activityTarget?.let { target ->
        val userLogs = remember(activityLogs, target) {
            activityLogs.filter {
                it.userId == target.id || (target.email.isNotBlank() && it.actorEmail.equals(target.email, ignoreCase = true))
            }
        }
        Dialog(onDismissRequest = { activityTarget = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("User Activity", style = MaterialTheme.typography.titleLarge)
                            Text(target.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { activityTarget = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    }
                    if (userLogs.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = "No activity recorded",
                            message = "No recent audit entries matched this staff account."
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(userLogs, key = { it.id }) { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${log.action.uppercase()} • ${log.entityType}", style = MaterialTheme.typography.titleSmall)
                                            Text(log.createdAt.take(19).replace("T", " "), style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                                        }
                                        Text("Target: ${log.entityId}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
