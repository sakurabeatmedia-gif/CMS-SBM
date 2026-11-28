package com.example.domain.model

enum class CmsPermission(val slug: String, val label: String) {
    MANAGE_SETTINGS("manage_settings", "Manage Site Settings"),
    MANAGE_HOMEPAGE("manage_homepage", "Manage Homepage"),
    MANAGE_BANNERS("manage_banners", "Manage Banners"),
    MANAGE_NOVELS("manage_novels", "Manage Novels"),
    MANAGE_CHAPTERS("manage_chapters", "Manage Chapters"),
    MANAGE_AUTHORS("manage_authors", "Manage Authors"),
    MANAGE_GENRES("manage_genres", "Manage Genres"),
    MANAGE_PAGES("manage_pages", "Manage Pages"),
    MANAGE_USERS("manage_users", "Manage Users"),
    MANAGE_COMMENTS("manage_comments", "Moderate Comments"),
    MANAGE_ADS("manage_ads", "Manage Ads"),
    MANAGE_MEDIA("manage_media", "Manage Media"),
    MANAGE_SEO("manage_seo", "Manage SEO"),
    MANAGE_THEME("manage_theme", "Manage Theme & Code"),
    MANAGE_BACKUP("manage_backup", "Manage Backup"),
    VIEW_LOGS("view_logs", "View Activity Logs")
}

data class UserProfile(
    val id: String,
    val email: String,
    val username: String = "",
    val displayName: String,
    val avatarUrl: String,
    val roleSlug: String,
    val isActive: Boolean,
    val lastActiveAt: String? = null,
    val createdAt: String = ""
) {
    val isCmsStaff: Boolean
        get() = isActive && roleSlug in setOf("super_admin", "admin", "editor", "author")
}

data class RoleDefinition(
    val slug: String,
    val name: String,
    val description: String,
    val isSystem: Boolean
)

data class PermissionDefinition(
    val slug: String,
    val name: String,
    val category: String,
    val description: String
)

/**
 * Penulis di tabel authors proyek Nara Novel.
 * novelCount/chapterCount dihitung dari tabel novels (bukan kolom).
 */
data class Author(
    val id: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val novelCount: Int = 0,
    val chapterCount: Int = 0
)

data class Genre(
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true
)

data class Category(
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true
)

/**
 * Novel di tabel novels proyek Nara Novel.
 * Field seo* hanya penanda kompatibilitas untuk layar SEO yang diparkir
 * (tidak ada kolomnya di skema asli).
 */
data class Novel(
    val id: String = "",
    val title: String = "",
    val authorName: String = "",
    val authorId: String? = null,
    val genres: List<String> = emptyList(),
    val novelStatus: String = "Berlanjut",
    val synopsis: String = "",
    val coverUrl: String = "",
    val readCount: Long = 0L,
    val chapterCount: Int = 0,
    val updatedAt: String = "",
    val seoTitle: String = "",
    val seoDescription: String = "",
    val seoImage: String = "",
    val canonicalUrl: String = ""
)

data class Chapter(
    val id: String = "",
    val novelId: String = "",
    val chapterNumber: Int = 1,
    val title: String = "",
    val content: String = "",
    val status: String = "approved",
    val wordCount: Int = 0
)

data class MediaAsset(
    val id: String = "",
    val bucket: String = "site-assets",
    val fileName: String = "",
    val storagePath: String = "",
    val publicUrl: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val folder: String = "general",
    val altText: String = "",
    val createdAt: String = ""
)

/**
 * Banner di tabel site_banners proyek Nara Novel.
 * btn1Target/btn2Target salah satu dari:
 * beranda, jelajahi, peringkat, event, tulis, perpustakaan, akun.
 */
data class Banner(
    val id: String = "",
    val badge: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val btn1Text: String = "",
    val btn1Target: String = "tulis",
    val btn2Text: String = "",
    val btn2Target: String = "event",
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

/** Event di tabel site_events proyek Nara Novel. */
data class SiteEvent(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

data class HomepageSection(
    val id: String = "",
    val sectionType: String = "featured_novels",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val isActive: Boolean = true,
    val displayOrder: Int = 0,
    val settingsJson: String = "{}"
)

data class HomepageSectionItem(
    val id: String = "",
    val sectionId: String = "",
    val novelId: String? = null,
    val bannerId: String? = null,
    val displayOrder: Int = 0
)

data class SiteSettings(
    val id: String = "",
    val siteName: String = "NovelVerse",
    val tagline: String = "",
    val siteDescription: String = "",
    val siteUrl: String = "",
    val logoUrl: String = "",
    val footerLogoUrl: String = "",
    val faviconUrl: String = "",
    val defaultOgImage: String = "",
    val primaryColor: String = "#4F46E5",
    val secondaryColor: String = "#F59E0B",
    val backgroundColor: String = "#FFFFFF",
    val surfaceColor: String = "#F8FAFC",
    val textColor: String = "#0F172A",
    val mutedTextColor: String = "#64748B",
    val borderColor: String = "#E2E8F0",
    val buttonRadius: String = "10px",
    val cardRadius: String = "14px",
    val fontFamily: String = "Plus Jakarta Sans",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val contactEmail: String = "",
    val facebookUrl: String = "",
    val instagramUrl: String = "",
    val twitterUrl: String = "",
    val telegramUrl: String = "",
    val discordUrl: String = "",
    val headerShowSearch: Boolean = true,
    val headerShowThemeToggle: Boolean = true,
    val footerDescription: String = "",
    val copyrightText: String = "",
    val customCss: String = "",
    val customHeaderCode: String = "",
    val customFooterCode: String = "",
    val configVersion: Long = 1L,
    val updatedAt: String = ""
)

data class SiteContentItem(
    val id: String = "",
    val contentKey: String = "",
    val contentValue: String = "",
    val contentGroup: String = "general",
    val description: String = "",
    val updatedAt: String = ""
)

data class CmsMenu(
    val id: String = "",
    val name: String = "",
    val location: String = "header",
    val isActive: Boolean = true
)

data class MenuItem(
    val id: String = "",
    val menuId: String = "",
    val label: String = "",
    val url: String = "/",
    val icon: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val openInNewTab: Boolean = false
)

data class CmsPage(
    val id: String = "",
    val title: String = "",
    val slug: String = "",
    val content: String = "",
    val featuredImage: String = "",
    val seoTitle: String = "",
    val seoDescription: String = "",
    val status: String = "draft",
    val updatedAt: String = ""
)

data class Advertisement(
    val id: String = "",
    val name: String = "",
    val location: String = "header",
    val imageUrl: String = "",
    val htmlCode: String = "",
    val targetUrl: String = "",
    val startDate: String? = null,
    val endDate: String? = null,
    val isActive: Boolean = true
)

data class Announcement(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "info",
    val isActive: Boolean = true,
    val startDate: String? = null,
    val endDate: String? = null
)

data class NovelComment(
    val id: String = "",
    val novelId: String? = null,
    val chapterId: String? = null,
    val authorName: String = "",
    val body: String = "",
    val status: String = "pending",
    val createdAt: String = ""
)

data class SeoSettings(
    val id: String = "",
    val siteTitle: String = "",
    val metaDescription: String = "",
    val ogImage: String = "",
    val canonicalUrl: String = "",
    val robots: String = "index, follow"
)

data class ActivityLog(
    val id: String = "",
    val userId: String? = null,
    val actorEmail: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val oldDataJson: String? = null,
    val newDataJson: String? = null,
    val createdAt: String = ""
)

data class ContentRevision(
    val id: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val versionNumber: Int = 1,
    val snapshotJson: String = "{}",
    val changeSummary: String = "",
    val createdAt: String = ""
)

data class DashboardStats(
    val totalNovels: Int = 0,
    val totalChapters: Int = 0,
    val totalAuthors: Int = 0,
    val totalBanners: Int = 0,
    val totalEvents: Int = 0,
    val totalViews: Long = 0L,
    val latestNovels: List<Novel> = emptyList(),
    val latestChapters: List<Chapter> = emptyList()
)

data class GlobalSearchResult(
    val type: String,
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String
)
