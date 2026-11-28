package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CmsContentRepository
import com.example.data.repository.CmsControlRepository
import com.example.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CmsDataViewModel(
    private val controlRepo: CmsControlRepository,
    private val contentRepo: CmsContentRepository,
    private val onNotify: (String) -> Unit,
    private val onSettingsUpdated: (SiteSettings) -> Unit
) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val dashboard = MutableStateFlow(DashboardStats())
    val novels = MutableStateFlow<List<Novel>>(emptyList())
    val chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val authors = MutableStateFlow<List<Author>>(emptyList())
    val genres = MutableStateFlow<List<Genre>>(emptyList())
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val mediaAssets = MutableStateFlow<List<MediaAsset>>(emptyList())
    val banners = MutableStateFlow<List<Banner>>(emptyList())
    val events = MutableStateFlow<List<SiteEvent>>(emptyList())
    val homepageSections = MutableStateFlow<List<HomepageSection>>(emptyList())
    val siteSettings = MutableStateFlow(SiteSettings())
    val siteContent = MutableStateFlow<List<SiteContentItem>>(emptyList())
    val menus = MutableStateFlow<List<CmsMenu>>(emptyList())
    val menuItems = MutableStateFlow<List<MenuItem>>(emptyList())
    val pages = MutableStateFlow<List<CmsPage>>(emptyList())
    val ads = MutableStateFlow<List<Advertisement>>(emptyList())
    val announcements = MutableStateFlow<List<Announcement>>(emptyList())
    val comments = MutableStateFlow<List<NovelComment>>(emptyList())
    val seoSettings = MutableStateFlow(SeoSettings())
    val users = MutableStateFlow<List<UserProfile>>(emptyList())
    val roles = MutableStateFlow<List<RoleDefinition>>(emptyList())
    val permissions = MutableStateFlow<List<PermissionDefinition>>(emptyList())
    val selectedRolePermissions = MutableStateFlow<Set<String>>(emptySet())
    val activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val revisions = MutableStateFlow<List<ContentRevision>>(emptyList())
    val entityRevisions = MutableStateFlow<List<ContentRevision>>(emptyList())
    val homepageSectionItems = MutableStateFlow<List<HomepageSectionItem>>(emptyList())
    val selectedNovelForChapters = MutableStateFlow<String?>(null)
    val exportedBackupJson = MutableStateFlow<String?>(null)

    private fun runTask(successMsg: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            runCatching { block() }
                .onSuccess {
                    if (!successMsg.isNullOrBlank()) onNotify(successMsg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Operation failed"
                    _error.value = msg
                    onNotify(msg)
                }
            _loading.value = false
        }
    }

    fun loadDashboard() = runTask { dashboard.value = controlRepo.loadDashboardStats() }

    fun loadNovelsAndTaxonomies() = runTask {
        novels.value = contentRepo.getNovels()
        authors.value = contentRepo.getAuthors()
    }

    fun saveNovel(novel: Novel) = runTask("Novel saved to Supabase") {
        contentRepo.saveNovel(novel)
        novels.value = contentRepo.getNovels()
    }

    fun deleteNovel(id: String) = runTask("Novel deleted") {
        contentRepo.deleteNovel(id)
        novels.value = contentRepo.getNovels()
    }

    fun loadChapters(novelId: String? = null) = runTask {
        if (novels.value.isEmpty()) novels.value = contentRepo.getNovels()
        chapters.value = contentRepo.getChapters(novelId)
    }

    fun saveChapter(chapter: Chapter, filterNovelId: String? = null) = runTask("Chapter saved to Supabase") {
        contentRepo.saveChapter(chapter)
        chapters.value = contentRepo.getChapters(filterNovelId)
    }

    fun deleteChapter(id: String, filterNovelId: String? = null) = runTask("Chapter deleted") {
        contentRepo.deleteChapter(id)
        chapters.value = contentRepo.getChapters(filterNovelId)
    }

    fun loadAuthors() = runTask {
        authors.value = contentRepo.getAuthors()
    }

    fun loadAuthorsAndGenres() = loadAuthors()

    fun saveAuthor(author: Author) = runTask("Author saved") {
        contentRepo.saveAuthor(author)
        authors.value = contentRepo.getAuthors()
    }

    fun deleteAuthor(id: String) = runTask("Author deleted") {
        contentRepo.deleteAuthor(id)
        authors.value = contentRepo.getAuthors()
    }

    fun saveGenre(genre: Genre) = runTask("Genre saved") {
        contentRepo.saveGenre(genre)
        genres.value = contentRepo.getGenres()
    }

    fun reorderGenres(reordered: List<Genre>) = runTask("Genre order updated") {
        genres.value = reordered
        contentRepo.reorderGenres(reordered)
    }

    fun deleteGenre(id: String) = runTask("Genre deleted") {
        contentRepo.deleteGenre(id)
        genres.value = contentRepo.getGenres()
    }

    fun saveCategory(category: Category) = runTask("Category saved") {
        contentRepo.saveCategory(category)
        categories.value = contentRepo.getCategories()
    }

    fun deleteCategory(id: String) = runTask("Category deleted") {
        contentRepo.deleteCategory(id)
        categories.value = contentRepo.getCategories()
    }

    fun selectNovelForChapters(novelId: String?) {
        selectedNovelForChapters.value = novelId
    }

    fun loadEntityRevisions(entityType: String, entityId: String) = runTask {
        entityRevisions.value = contentRepo.getRevisionsForEntity(entityType, entityId)
    }

    fun loadMedia(bucket: String? = null) = runTask {
        mediaAssets.value = contentRepo.getMedia(bucket)
    }

    fun uploadMedia(
        bucket: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        altText: String = "",
        onUploaded: ((MediaAsset) -> Unit)? = null
    ) = runTask("Uploaded to Supabase Storage ($bucket)") {
        val asset = contentRepo.uploadMedia(bucket, folder, fileName, mimeType, bytes, altText)
        mediaAssets.value = contentRepo.getMedia()
        onUploaded?.invoke(asset)
    }

    fun renameMedia(asset: MediaAsset, newName: String, altText: String) = runTask("Media renamed") {
        contentRepo.renameMedia(asset, newName, altText)
        mediaAssets.value = contentRepo.getMedia()
    }

    fun replaceMedia(asset: MediaAsset, bytes: ByteArray, mimeType: String) = runTask("Media file replaced") {
        contentRepo.replaceMediaFile(asset, bytes, mimeType)
        mediaAssets.value = contentRepo.getMedia()
    }

    fun deleteMedia(asset: MediaAsset) = runTask("Media removed from storage & DB") {
        contentRepo.deleteMedia(asset)
        mediaAssets.value = contentRepo.getMedia()
    }

    /** Unggah gambar langsung ke bucket Storage "covers" (Nara Novel). */
    fun uploadCover(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        onUploaded: ((String) -> Unit)? = null
    ) = runTask("Cover uploaded to Supabase Storage") {
        val url = contentRepo.uploadCoverImage(fileName, mimeType, bytes)
        onUploaded?.invoke(url)
    }

    fun loadBanners() = runTask { banners.value = contentRepo.getBanners() }

    fun saveBanner(banner: Banner) = runTask("Banner saved") {
        contentRepo.saveBanner(banner)
        banners.value = contentRepo.getBanners()
    }

    fun reorderBanners(reordered: List<Banner>) = runTask("Banner order updated") {
        banners.value = reordered
        contentRepo.reorderBanners(reordered)
    }

    fun deleteBanner(id: String) = runTask("Banner deleted") {
        contentRepo.deleteBanner(id)
        banners.value = contentRepo.getBanners()
    }

    fun loadEvents() = runTask { events.value = contentRepo.getEvents() }

    fun saveEvent(event: SiteEvent) = runTask("Event saved") {
        contentRepo.saveEvent(event)
        events.value = contentRepo.getEvents()
    }

    fun deleteEvent(id: String) = runTask("Event deleted") {
        contentRepo.deleteEvent(id)
        events.value = contentRepo.getEvents()
    }

    fun loadHomepageSections() = runTask {
        homepageSections.value = controlRepo.getHomepageSections()
        if (novels.value.isEmpty()) novels.value = contentRepo.getNovels()
        if (banners.value.isEmpty()) banners.value = controlRepo.getBanners()
    }

    fun saveHomepageSection(section: HomepageSection) = runTask("Homepage section saved") {
        controlRepo.saveHomepageSection(section)
        homepageSections.value = controlRepo.getHomepageSections()
    }

    fun reorderHomepageSections(reordered: List<HomepageSection>) = runTask("Homepage order updated") {
        homepageSections.value = reordered
        controlRepo.reorderHomepageSections(reordered)
    }

    fun deleteHomepageSection(id: String) = runTask("Section deleted") {
        controlRepo.deleteHomepageSection(id)
        homepageSections.value = controlRepo.getHomepageSections()
    }

    fun loadHomepageSectionItems(sectionId: String) = runTask {
        homepageSectionItems.value = controlRepo.getHomepageSectionItems(sectionId)
    }

    fun addHomepageSectionItem(sectionId: String, novelId: String?, bannerId: String?) = runTask("Pinned item to homepage section") {
        val nextOrd = homepageSectionItems.value.size + 1
        controlRepo.addHomepageSectionItem(sectionId, novelId, bannerId, nextOrd)
        homepageSectionItems.value = controlRepo.getHomepageSectionItems(sectionId)
    }

    fun deleteHomepageSectionItem(itemId: String, sectionId: String) = runTask("Removed pinned item") {
        controlRepo.deleteHomepageSectionItem(itemId)
        homepageSectionItems.value = controlRepo.getHomepageSectionItems(sectionId)
    }

    fun loadSiteSettings() = runTask {
        val s = controlRepo.getSiteSettings()
        siteSettings.value = s
        onSettingsUpdated(s)
    }

    fun saveSiteSettings(settings: SiteSettings, summary: String = "Updated site settings") = runTask("Settings saved & cache bumped") {
        val updated = controlRepo.saveSiteSettings(settings, summary)
        siteSettings.value = updated
        onSettingsUpdated(updated)
    }

    fun bumpCacheVersion() = runTask("Website cache version incremented") {
        controlRepo.bumpCacheVersion()
        loadSiteSettings()
    }

    fun loadSiteContent() = runTask { siteContent.value = controlRepo.getSiteContent() }

    fun upsertSiteContent(item: SiteContentItem) = runTask("Content key saved") {
        controlRepo.upsertSiteContent(item)
        siteContent.value = controlRepo.getSiteContent()
    }

    fun deleteSiteContent(id: String, key: String) = runTask("Content key deleted") {
        controlRepo.deleteSiteContent(id, key)
        siteContent.value = controlRepo.getSiteContent()
    }

    fun loadMenus(selectedMenuId: String? = null) = runTask {
        val list = controlRepo.getMenus()
        menus.value = list
        val targetId = selectedMenuId ?: list.firstOrNull()?.id
        if (!targetId.isNullOrBlank()) {
            menuItems.value = controlRepo.getMenuItems(targetId)
        }
    }

    fun saveMenu(menu: CmsMenu) = runTask("Menu configuration updated") {
        controlRepo.saveMenu(menu)
        menus.value = controlRepo.getMenus()
    }

    fun loadMenuItems(menuId: String) = runTask {
        menuItems.value = controlRepo.getMenuItems(menuId)
    }

    fun saveMenuItem(item: MenuItem) = runTask("Menu item saved") {
        controlRepo.saveMenuItem(item)
        menuItems.value = controlRepo.getMenuItems(item.menuId)
    }

    fun reorderMenuItems(menuId: String, reordered: List<MenuItem>) = runTask("Menu order updated") {
        menuItems.value = reordered
        controlRepo.reorderMenuItems(reordered)
    }

    fun deleteMenuItem(id: String, menuId: String) = runTask("Menu item removed") {
        controlRepo.deleteMenuItem(id)
        menuItems.value = controlRepo.getMenuItems(menuId)
    }

    fun loadPagesAndComments() = runTask {
        pages.value = contentRepo.getPages()
        comments.value = contentRepo.getComments()
    }

    fun savePage(page: CmsPage) = runTask("Page saved") {
        contentRepo.savePage(page)
        pages.value = contentRepo.getPages()
    }

    fun deletePage(id: String) = runTask("Page deleted") {
        contentRepo.deletePage(id)
        pages.value = contentRepo.getPages()
    }

    fun moderateComment(id: String, status: String) = runTask("Comment marked $status") {
        contentRepo.moderateComment(id, status)
        comments.value = contentRepo.getComments()
    }

    fun deleteComment(id: String) = runTask("Comment deleted") {
        contentRepo.deleteComment(id)
        comments.value = contentRepo.getComments()
    }

    fun loadAdsAndAnnouncements() = runTask {
        ads.value = controlRepo.getAds()
        announcements.value = controlRepo.getAnnouncements()
    }

    fun saveAd(ad: Advertisement) = runTask("Advertisement saved") {
        controlRepo.saveAd(ad)
        ads.value = controlRepo.getAds()
    }

    fun deleteAd(id: String) = runTask("Advertisement deleted") {
        controlRepo.deleteAd(id)
        ads.value = controlRepo.getAds()
    }

    fun saveAnnouncement(ann: Announcement) = runTask("Announcement saved") {
        controlRepo.saveAnnouncement(ann)
        announcements.value = controlRepo.getAnnouncements()
    }

    fun deleteAnnouncement(id: String) = runTask("Announcement deleted") {
        controlRepo.deleteAnnouncement(id)
        announcements.value = controlRepo.getAnnouncements()
    }

    fun loadSeo() = runTask {
        seoSettings.value = controlRepo.getSeoSettings()
        novels.value = contentRepo.getNovels()
        pages.value = contentRepo.getPages()
    }

    fun saveSeo(seo: SeoSettings) = runTask("Global SEO settings saved") {
        seoSettings.value = controlRepo.saveSeoSettings(seo)
    }

    fun loadUsersAndRoles(selectedRole: String = "editor") = runTask {
        users.value = controlRepo.getUsers()
        roles.value = controlRepo.getRoles()
        permissions.value = controlRepo.getPermissions()
        selectedRolePermissions.value = controlRepo.fetchRolePermissions(selectedRole)
    }

    fun loadPermissionsForRole(roleSlug: String) = runTask {
        selectedRolePermissions.value = controlRepo.fetchRolePermissions(roleSlug)
    }

    fun updateUserAccess(userId: String, roleSlug: String, isActive: Boolean) = runTask("User access updated") {
        controlRepo.updateUserRoleAndStatus(userId, roleSlug, isActive)
        users.value = controlRepo.getUsers()
    }

    fun toggleRolePermission(roleSlug: String, permSlug: String, grant: Boolean) = runTask("Role permission updated") {
        controlRepo.toggleRolePermission(roleSlug, permSlug, grant)
        selectedRolePermissions.value = controlRepo.fetchRolePermissions(roleSlug)
    }

    fun loadSystemAudit() = runTask {
        activityLogs.value = controlRepo.getActivityLogs()
        revisions.value = contentRepo.getRevisions()
        siteSettings.value = controlRepo.getSiteSettings()
    }

    fun restoreRevision(rev: ContentRevision) = runTask("Restored revision v${rev.versionNumber}") {
        contentRepo.restoreRevision(rev)
        activityLogs.value = controlRepo.getActivityLogs()
    }

    fun exportBackup() = runTask("Backup snapshot generated") {
        exportedBackupJson.value = controlRepo.exportBackupJson()
    }

    fun importBackup(json: String) = runTask {
        val msg = controlRepo.importBackupConfig(json)
        onNotify(msg)
        loadSystemAudit()
    }

    class Factory(
        private val controlRepo: CmsControlRepository,
        private val contentRepo: CmsContentRepository,
        private val onNotify: (String) -> Unit,
        private val onSettingsUpdated: (SiteSettings) -> Unit
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CmsDataViewModel(controlRepo, contentRepo, onNotify, onSettingsUpdated) as T
        }
    }
}
