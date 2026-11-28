package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.CmsPermission

enum class SidebarGroup(val label: String) {
    OVERVIEW("OVERVIEW"),
    CONTENT("CONTENT"),
    MEDIA("MEDIA"),
    WEBSITE("WEBSITE"),
    USERS("USERS"),
    SEO("SEO"),
    SYSTEM("SYSTEM"),
    ADVANCED("ADVANCED")
}

sealed class CmsDestination(
    val route: String,
    val title: String,
    val group: SidebarGroup,
    val icon: ImageVector,
    val requiredPermission: String? = null
) {
    data object Dashboard : CmsDestination("dashboard", "Dashboard", SidebarGroup.OVERVIEW, Icons.Outlined.SpaceDashboard)
    data object WebsiteControl : CmsDestination("website_control", "Website Control", SidebarGroup.WEBSITE, Icons.Outlined.Tune, CmsPermission.MANAGE_SETTINGS.slug)

    data object Novels : CmsDestination("novels", "Novels", SidebarGroup.CONTENT, Icons.Outlined.MenuBook, CmsPermission.MANAGE_NOVELS.slug)
    data object Chapters : CmsDestination("chapters", "Chapters", SidebarGroup.CONTENT, Icons.Outlined.Article, CmsPermission.MANAGE_CHAPTERS.slug)
    data object AuthorsGenres : CmsDestination("authors_genres", "Authors & Genres", SidebarGroup.CONTENT, Icons.Outlined.AutoStories, CmsPermission.MANAGE_AUTHORS.slug)
    data object PagesComments : CmsDestination("pages_comments", "Pages & Comments", SidebarGroup.CONTENT, Icons.Outlined.Description, CmsPermission.MANAGE_PAGES.slug)

    data object MediaLibrary : CmsDestination("media", "Media Library", SidebarGroup.MEDIA, Icons.Outlined.PermMedia, CmsPermission.MANAGE_MEDIA.slug)
    data object Banners : CmsDestination("banners", "Banners", SidebarGroup.MEDIA, Icons.Outlined.ViewCarousel, CmsPermission.MANAGE_BANNERS.slug)
    data object AdsAnnouncements : CmsDestination("ads_announcements", "Ads & Announcements", SidebarGroup.MEDIA, Icons.Outlined.Campaign, CmsPermission.MANAGE_ADS.slug)

    data object Homepage : CmsDestination("homepage", "Homepage Builder", SidebarGroup.WEBSITE, Icons.Outlined.ViewQuilt, CmsPermission.MANAGE_HOMEPAGE.slug)
    data object MenusHeaderFooter : CmsDestination("menus", "Menus, Header & Footer", SidebarGroup.WEBSITE, Icons.Outlined.Menu, CmsPermission.MANAGE_SETTINGS.slug)
    data object SiteContent : CmsDestination("site_content", "Site Content (KV)", SidebarGroup.WEBSITE, Icons.Outlined.TextFields, CmsPermission.MANAGE_SETTINGS.slug)
    data object ThemeSettings : CmsDestination("theme", "Theme & Appearance", SidebarGroup.WEBSITE, Icons.Outlined.Palette, CmsPermission.MANAGE_THEME.slug)

    data object UsersRoles : CmsDestination("users_roles", "Users, Roles & RBAC", SidebarGroup.USERS, Icons.Outlined.AdminPanelSettings, CmsPermission.MANAGE_USERS.slug)

    data object SeoSettings : CmsDestination("seo", "SEO Manager", SidebarGroup.SEO, Icons.Outlined.TravelExplore, CmsPermission.MANAGE_SEO.slug)

    data object SystemLogsBackup : CmsDestination("system", "Logs, Revisions & Backup", SidebarGroup.SYSTEM, Icons.Outlined.History, CmsPermission.VIEW_LOGS.slug)
    data object AdvancedCodeApi : CmsDestination("advanced", "Custom Code & API", SidebarGroup.ADVANCED, Icons.Outlined.Code, CmsPermission.MANAGE_THEME.slug)

    companion object {
        val all: List<CmsDestination> = listOf(
            Dashboard,
            Novels,
            Chapters,
            AuthorsGenres,
            PagesComments,
            MediaLibrary,
            Banners,
            AdsAnnouncements,
            WebsiteControl,
            Homepage,
            MenusHeaderFooter,
            SiteContent,
            ThemeSettings,
            UsersRoles,
            SeoSettings,
            SystemLogsBackup,
            AdvancedCodeApi
        )

        val searchRouteMap: Map<String, String> = mapOf(
            "novels" to Novels.route,
            "chapters" to Chapters.route,
            "authors" to AuthorsGenres.route,
            "genres" to AuthorsGenres.route,
            "pages" to PagesComments.route,
            "banners" to Banners.route,
            "media" to MediaLibrary.route,
            "site_content" to SiteContent.route
        )
    }
}
