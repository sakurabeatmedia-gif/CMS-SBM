package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.StatusPill
import com.example.ui.navigation.CmsDestination
import com.example.ui.navigation.SidebarGroup
import com.example.ui.screens.*
import com.example.ui.theme.NovelCmsTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.CmsDataViewModel
import com.example.ui.viewmodel.CmsSessionViewModel
import kotlinx.coroutines.launch

@Composable
fun CmsApp(sessionVm: CmsSessionViewModel = viewModel()) {
    val authState by sessionVm.authState.collectAsState()
    val authBusy by sessionVm.authBusy.collectAsState()
    val darkOverride by sessionVm.darkModeOverride.collectAsState()
    val isDark = darkOverride ?: isSystemInDarkTheme()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        sessionVm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    NovelCmsTheme(darkTheme = isDark) {
        when (val state = authState) {
            is AuthUiState.Checking -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Verifying Supabase CMS session…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            is AuthUiState.Unauthenticated -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        AuthLoginScreen(
                            busy = authBusy,
                            errorMessage = state.message,
                            onSignIn = sessionVm::signIn,
                            onSendRecovery = sessionVm::sendRecovery
                        )
                    }
                }
            }

            is AuthUiState.Authenticated -> {
                val dataVm: CmsDataViewModel = viewModel(
                    factory = CmsDataViewModel.Factory(
                        controlRepo = sessionVm.controlRepo,
                        contentRepo = sessionVm.contentRepo,
                        onNotify = sessionVm::notify,
                        onSettingsUpdated = sessionVm::updateCachedSettings
                    )
                )
                AuthenticatedCmsShell(
                    auth = state,
                    sessionVm = sessionVm,
                    dataVm = dataVm,
                    isDark = isDark,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCmsShell(
    auth: AuthUiState.Authenticated,
    sessionVm: CmsSessionViewModel,
    dataVm: CmsDataViewModel,
    isDark: Boolean,
    snackbarHostState: SnackbarHostState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: CmsDestination.Dashboard.route

    val siteSettings by sessionVm.siteSettings.collectAsState()
    val realtimeConnected by sessionVm.realtimeConnected.collectAsState()
    val searchResults by sessionVm.searchResults.collectAsState()
    val searchLoading by sessionVm.searchLoading.collectAsState()

    var showSearchDialog by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val allowedDestinations = remember(auth) {
        CmsDestination.all.filter { dest ->
            dest.requiredPermission == null || auth.hasPermission(dest.requiredPermission)
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
        scope.launch { drawerState.close() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { evt ->
                if (evt.type == KeyEventType.KeyDown && evt.isCtrlPressed && evt.key == Key.K) {
                    showSearchDialog = true
                    true
                } else {
                    false
                }
            }
    ) {
        val isExpanded = maxWidth >= 840.dp

        val drawerContent: @Composable () -> Unit = {
            CmsSidebarContent(
                destinations = allowedDestinations,
                currentRoute = currentRoute,
                auth = auth,
                onSelectRoute = navigateTo,
                onSignOut = sessionVm::signOut
            )
        }

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_sidebar_button")
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = CmsDestination.all.firstOrNull { it.route == currentRoute }?.title ?: "NovelCMS",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${siteSettings.siteName} • v${siteSettings.configVersion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            if (siteSettings.maintenanceMode) {
                                StatusPill("MAINT", false, modifier = Modifier.padding(end = 6.dp))
                            }
                            StatusPill(
                                text = if (realtimeConnected) "LIVE" else "SYNC",
                                active = realtimeConnected,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            IconButton(
                                onClick = { showSearchDialog = true },
                                modifier = Modifier.testTag("topbar_search_button")
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = "Global search (Ctrl+K)")
                            }
                            IconButton(
                                onClick = { sessionVm.toggleDarkMode(isDark) },
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle dark mode"
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = CmsDestination.Dashboard.route
                    ) {
                        composable(CmsDestination.Dashboard.route) {
                            DashboardScreen(dataVm, siteSettings, realtimeConnected, navigateTo)
                        }
                        composable(CmsDestination.WebsiteControl.route) {
                            WebsiteControlScreen(dataVm, navigateTo)
                        }
                        composable(CmsDestination.Novels.route) {
                            NovelsScreen(dataVm, onOpenChapters = { navigateTo(CmsDestination.Chapters.route) })
                        }
                        composable(CmsDestination.Chapters.route) { ChaptersScreen(dataVm) }
                        composable(CmsDestination.AuthorsGenres.route) { AuthorsGenresScreen(dataVm) }
                        composable(CmsDestination.PagesComments.route) { PagesCommentsScreen(dataVm) }
                        composable(CmsDestination.MediaLibrary.route) {
                            MediaLibraryScreen(dataVm, sessionVm::notify)
                        }
                        composable(CmsDestination.Banners.route) { BannersScreen(dataVm) }
                        composable(CmsDestination.AdsAnnouncements.route) { AdsAnnouncementsScreen(dataVm) }
                        composable(CmsDestination.Homepage.route) { HomepageManagerScreen(dataVm) }
                        composable(CmsDestination.MenusHeaderFooter.route) { MenusHeaderFooterScreen(dataVm) }
                        composable(CmsDestination.SiteContent.route) { SiteContentScreen(dataVm) }
                        composable(CmsDestination.ThemeSettings.route) { ThemeSettingsScreen(dataVm) }
                        composable(CmsDestination.UsersRoles.route) { UsersRolesScreen(dataVm) }
                        composable(CmsDestination.SeoSettings.route) { SeoSettingsScreen(dataVm) }
                        composable(CmsDestination.SystemLogsBackup.route) {
                            SystemLogsBackupScreen(dataVm, sessionVm::notify)
                        }
                        composable(CmsDestination.AdvancedCodeApi.route) {
                            AdvancedCodeApiScreen(dataVm, sessionVm::updatePassword, sessionVm::notify)
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(modifier = Modifier.width(272.dp)) {
                        drawerContent()
                    }
                }
            ) {
                mainScaffold()
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(292.dp)) {
                        drawerContent()
                    }
                }
            ) {
                mainScaffold()
            }
        }
    }

    if (showSearchDialog) {
        GlobalSearchDialog(
            results = searchResults,
            loading = searchLoading,
            onQueryChange = { q -> sessionVm.performGlobalSearch(q, CmsDestination.searchRouteMap) },
            onSelectResult = { res ->
                showSearchDialog = false
                navigateTo(res.route)
            },
            onDismiss = { showSearchDialog = false }
        )
    }
}

@Composable
private fun CmsSidebarContent(
    destinations: List<CmsDestination>,
    currentRoute: String,
    auth: AuthUiState.Authenticated,
    onSelectRoute: (String) -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.cms_launcher_icon),
                contentDescription = "NovelCMS Icon",
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("NovelCMS", style = MaterialTheme.typography.titleMedium)
                Text(
                    auth.profile.roleSlug.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        SidebarGroup.entries.forEach { group ->
            val groupItems = destinations.filter { it.group == group }
            if (groupItems.isNotEmpty()) {
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                groupItems.forEach { dest ->
                    NavigationDrawerItem(
                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                        label = { Text(dest.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = currentRoute == dest.route,
                        onClick = { onSelectRoute(dest.route) },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("nav_${dest.route}")
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        auth.profile.displayName.ifBlank { auth.profile.email },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        auth.profile.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("logout_button")
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = "Sign out")
                }
            }
        }
    }
}
