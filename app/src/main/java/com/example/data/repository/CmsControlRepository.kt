package com.example.data.repository

import com.example.core.auth.SessionManager
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseException
import com.example.data.repository.SupabaseJsonMappers.slugify
import com.example.data.repository.SupabaseJsonMappers.toActivityLog
import com.example.data.repository.SupabaseJsonMappers.toAd
import com.example.data.repository.SupabaseJsonMappers.toAnnouncement
import com.example.data.repository.SupabaseJsonMappers.toBanner
import com.example.data.repository.SupabaseJsonMappers.toHomepageSection
import com.example.data.repository.SupabaseJsonMappers.toMenu
import com.example.data.repository.SupabaseJsonMappers.toMenuItem
import com.example.data.repository.SupabaseJsonMappers.toSeoSettings
import com.example.data.repository.SupabaseJsonMappers.toSiteContent
import com.example.data.repository.SupabaseJsonMappers.toSiteSettings
import com.example.data.repository.SupabaseJsonMappers.toUserProfile
import com.example.domain.model.*
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

class CmsControlRepository(
    val client: SupabaseClient,
    private val sessionManager: SessionManager
) {
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    // -------------------------------------------------------------------------
    // Auth & RBAC
    // -------------------------------------------------------------------------
    suspend fun signInAndVerifyStaff(email: String, password: String): Pair<UserProfile, Set<String>> {
        val session = client.signInWithPassword(email, password)
        return loadCurrentStaffAccess(session.userId, connectRealtime = true, accessToken = session.accessToken)
    }

    suspend fun restoreSession(): Pair<UserProfile, Set<String>>? {
        val stored = sessionManager.getSession()
        if (!stored.isPresent) return null
        val refreshed = client.refreshSessionIfNeeded()
        return loadCurrentStaffAccess(refreshed.userId, connectRealtime = true, accessToken = refreshed.accessToken)
    }

    private suspend fun loadCurrentStaffAccess(
        userId: String,
        connectRealtime: Boolean,
        accessToken: String
    ): Pair<UserProfile, Set<String>> {
        val profileArr = client.getArray("profiles?id=eq.${enc(userId)}&limit=1")
        if (profileArr.length() == 0) {
            client.signOut()
            throw SupabaseException("No profile found for this user. Run 004_seed_rbac.sql and assign a CMS role.")
        }
        val profile = toUserProfile(profileArr.getJSONObject(0))
        if (!profile.isCmsStaff) {
            client.signOut()
            throw SupabaseException("Access denied. Role '${profile.roleSlug}' is not authorized for CMS access.")
        }
        val perms = fetchRolePermissions(profile.roleSlug)
        if (connectRealtime) {
            client.connectRealtime(accessToken)
        }
        return profile to perms
    }

    suspend fun fetchRolePermissions(roleSlug: String): Set<String> {
        if (roleSlug == "super_admin") {
            return CmsPermission.entries.map { it.slug }.toSet()
        }
        val arr = client.getArray("role_permissions?role_slug=eq.${enc(roleSlug)}&select=permission_slug")
        return buildSet {
            for (i in 0 until arr.length()) {
                add(arr.getJSONObject(i).optString("permission_slug"))
            }
        }
    }

    suspend fun signOut() = client.signOut()
    suspend fun sendPasswordRecovery(email: String) = client.sendPasswordRecovery(email)
    suspend fun updatePassword(newPassword: String) = client.updatePassword(newPassword)

    // -------------------------------------------------------------------------
    // Audit Trail & Revisions Helpers
    // -------------------------------------------------------------------------
    suspend fun logActivity(
        action: String,
        entityType: String,
        entityId: String,
        oldData: JSONObject? = null,
        newData: JSONObject? = null
    ) {
        val session = sessionManager.getSession()
        val payload = JSONObject().apply {
            put("user_id", session.userId.ifBlank { JSONObject.NULL })
            put("actor_email", session.email)
            put("action", action)
            put("entity_type", entityType)
            put("entity_id", entityId)
            put("old_data", oldData ?: JSONObject.NULL)
            put("new_data", newData ?: JSONObject.NULL)
        }
        runCatching { client.insertObject("activity_logs", payload) }
    }

    suspend fun saveRevision(
        entityType: String,
        entityId: String,
        snapshot: JSONObject,
        summary: String
    ) {
        val session = sessionManager.getSession()
        val existing = client.getArray(
            "revisions?entity_type=eq.${enc(entityType)}&entity_id=eq.${enc(entityId)}&order=version_number.desc&limit=1"
        )
        val nextVersion = if (existing.length() > 0) existing.getJSONObject(0).optInt("version_number", 0) + 1 else 1
        val payload = JSONObject().apply {
            put("entity_type", entityType)
            put("entity_id", entityId)
            put("version_number", nextVersion)
            put("snapshot", snapshot)
            put("change_summary", summary)
            put("created_by", session.userId.ifBlank { JSONObject.NULL })
        }
        runCatching { client.insertObject("revisions", payload) }
    }

    suspend fun bumpCacheVersion(): Long {
        val raw = client.rpc("bump_site_config_version")
        return raw.trim().toLongOrNull() ?: 1L
    }

    // -------------------------------------------------------------------------
    // Dashboard Stats (Real Supabase Queries)
    // -------------------------------------------------------------------------
    suspend fun loadDashboardStats(): DashboardStats {
        val novelsCount = client.getCount("novels")
        val chaptersCount = client.getCount("chapters")
        val authorsCount = client.getCount("authors")
        val genresCount = client.getCount("genres")
        val usersCount = client.getCount("profiles")
        val commentsCount = client.getCount("comments")
        val bannersCount = client.getCount("banners")
        val mediaCount = client.getCount("media")

        val viewsArr = client.getArray("novels?select=views")
        var totalViews = 0L
        for (i in 0 until viewsArr.length()) {
            totalViews += viewsArr.getJSONObject(i).optLong("views", 0L)
        }

        val latestNovelsArr = client.getArray("novels?order=updated_at.desc&limit=5")
        val latestNovels = (0 until latestNovelsArr.length()).map {
            SupabaseJsonMappers.toNovel(latestNovelsArr.getJSONObject(it))
        }

        val latestChapArr = client.getArray("chapters?order=updated_at.desc&limit=5")
        val latestChapters = (0 until latestChapArr.length()).map {
            SupabaseJsonMappers.toChapter(latestChapArr.getJSONObject(it))
        }

        val logsArr = client.getArray("activity_logs?order=created_at.desc&limit=8")
        val logs = (0 until logsArr.length()).map { toActivityLog(logsArr.getJSONObject(it)) }

        val growth = listOf(
            "Novels" to novelsCount,
            "Chapters" to chaptersCount,
            "Authors" to authorsCount,
            "Banners" to bannersCount,
            "Media" to mediaCount,
            "Comments" to commentsCount
        )

        return DashboardStats(
            totalNovels = novelsCount,
            totalChapters = chaptersCount,
            totalAuthors = authorsCount,
            totalGenres = genresCount,
            totalUsers = usersCount,
            totalComments = commentsCount,
            totalBanners = bannersCount,
            totalMedia = mediaCount,
            totalViews = totalViews,
            latestNovels = latestNovels,
            latestChapters = latestChapters,
            recentLogs = logs,
            growthSeries = growth
        )
    }

    // -------------------------------------------------------------------------
    // Site Settings, Theme & Custom Code
    // -------------------------------------------------------------------------
    suspend fun getSiteSettings(): SiteSettings {
        val arr = client.getArray("site_settings?singleton_key=eq.global&limit=1")
        return if (arr.length() > 0) toSiteSettings(arr.getJSONObject(0)) else SiteSettings()
    }

    suspend fun saveSiteSettings(settings: SiteSettings, summary: String = "Updated site settings"): SiteSettings {
        val payload = SupabaseJsonMappers.siteSettingsToJson(settings)
        val saved = client.insertObject("site_settings", payload, upsertOnConflict = "singleton_key")
        val result = toSiteSettings(saved)
        logActivity("update", "site_settings", result.id.ifBlank { "global" }, newData = payload)
        saveRevision("site_settings", "global", payload, summary)
        runCatching { bumpCacheVersion() }
        return getSiteSettings()
    }

    // -------------------------------------------------------------------------
    // Site Content (Key-Value)
    // -------------------------------------------------------------------------
    suspend fun getSiteContent(): List<SiteContentItem> {
        val arr = client.getArray("site_content?order=content_group.asc,content_key.asc")
        return (0 until arr.length()).map { toSiteContent(arr.getJSONObject(it)) }
    }

    suspend fun upsertSiteContent(item: SiteContentItem): SiteContentItem {
        val payload = JSONObject().apply {
            put("content_key", item.contentKey.trim())
            put("content_value", item.contentValue)
            put("content_group", item.contentGroup.trim().ifBlank { "general" })
            put("description", item.description.trim())
        }
        val saved = client.insertObject("site_content", payload, upsertOnConflict = "content_key")
        val result = toSiteContent(saved)
        logActivity("upsert", "site_content", result.contentKey, newData = payload)
        saveRevision("site_content", result.contentKey, payload, "Updated key ${result.contentKey}")
        runCatching { bumpCacheVersion() }
        return result
    }

    suspend fun deleteSiteContent(id: String, key: String) {
        client.deleteByQuery("site_content?id=eq.${enc(id)}")
        logActivity("delete", "site_content", key)
    }

    // -------------------------------------------------------------------------
    // Homepage Sections
    // -------------------------------------------------------------------------
    suspend fun getHomepageSections(): List<HomepageSection> {
        val arr = client.getArray("homepage_sections?order=display_order.asc,created_at.asc")
        return (0 until arr.length()).map { toHomepageSection(arr.getJSONObject(it)) }
    }

    suspend fun saveHomepageSection(section: HomepageSection): HomepageSection {
        val settingsObj = runCatching { JSONObject(section.settingsJson.ifBlank { "{}" }) }.getOrElse { JSONObject() }
        val payload = JSONObject().apply {
            if (section.id.isNotBlank()) put("id", section.id)
            put("section_type", section.sectionType)
            put("title", section.title.trim())
            put("subtitle", section.subtitle.trim())
            put("description", section.description.trim())
            put("is_active", section.isActive)
            put("display_order", section.displayOrder)
            put("settings", settingsObj)
        }
        val saved = if (section.id.isBlank()) {
            client.insertObject("homepage_sections", payload)
        } else {
            val arr = client.updateByQuery("homepage_sections?id=eq.${enc(section.id)}", payload)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val result = toHomepageSection(saved)
        logActivity(if (section.id.isBlank()) "create" else "update", "homepage_section", result.id, newData = payload)
        saveRevision("homepage_section", result.id, payload, "Saved homepage section: ${result.title}")
        runCatching { bumpCacheVersion() }
        return result
    }

    suspend fun reorderHomepageSections(sections: List<HomepageSection>) {
        sections.forEachIndexed { idx, s ->
            val p = JSONObject().put("display_order", idx + 1)
            client.updateByQuery("homepage_sections?id=eq.${enc(s.id)}", p)
        }
        logActivity("reorder", "homepage_section", "batch", newData = JSONObject().put("count", sections.size))
        runCatching { bumpCacheVersion() }
    }

    suspend fun deleteHomepageSection(id: String) {
        client.deleteByQuery("homepage_sections?id=eq.${enc(id)}")
        logActivity("delete", "homepage_section", id)
        runCatching { bumpCacheVersion() }
    }

    suspend fun getHomepageSectionItems(sectionId: String): List<HomepageSectionItem> {
        val arr = client.getArray("homepage_section_items?section_id=eq.${enc(sectionId)}&order=display_order.asc")
        return (0 until arr.length()).map { idx ->
            val j = arr.getJSONObject(idx)
            HomepageSectionItem(
                id = j.optString("id"),
                sectionId = j.optString("section_id"),
                novelId = j.optString("novel_id").takeIf { it.isNotBlank() && it != "null" },
                bannerId = j.optString("banner_id").takeIf { it.isNotBlank() && it != "null" },
                displayOrder = j.optInt("display_order", 0)
            )
        }
    }

    suspend fun addHomepageSectionItem(
        sectionId: String,
        novelId: String?,
        bannerId: String?,
        order: Int
    ) {
        val payload = JSONObject().apply {
            put("section_id", sectionId)
            put("novel_id", novelId ?: JSONObject.NULL)
            put("banner_id", bannerId ?: JSONObject.NULL)
            put("display_order", order)
        }
        client.insertObject("homepage_section_items", payload)
        logActivity("attach_item", "homepage_section", sectionId, newData = payload)
        runCatching { bumpCacheVersion() }
    }

    suspend fun deleteHomepageSectionItem(id: String) {
        client.deleteByQuery("homepage_section_items?id=eq.${enc(id)}")
        logActivity("detach_item", "homepage_section_item", id)
        runCatching { bumpCacheVersion() }
    }

    // -------------------------------------------------------------------------
    // Banners
    // -------------------------------------------------------------------------
    suspend fun getBanners(): List<Banner> {
        val arr = client.getArray("banners?order=display_order.asc,created_at.desc")
        return (0 until arr.length()).map { toBanner(arr.getJSONObject(it)) }
    }

    suspend fun saveBanner(banner: Banner): Banner {
        val payload = JSONObject().apply {
            put("title", banner.title.trim())
            put("image_url", banner.imageUrl.trim())
            put("mobile_image_url", banner.mobileImageUrl.trim())
            put("target_url", banner.targetUrl.trim())
            put("position", banner.position)
            put("device_target", banner.deviceTarget)
            put("display_order", banner.displayOrder)
            put("is_active", banner.isActive)
            put("start_date", banner.startDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("end_date", banner.endDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
        }
        val saved = if (banner.id.isBlank()) {
            client.insertObject("banners", payload)
        } else {
            val arr = client.updateByQuery("banners?id=eq.${enc(banner.id)}", payload)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val result = toBanner(saved)
        logActivity(if (banner.id.isBlank()) "create" else "update", "banner", result.id, newData = payload)
        return result
    }

    suspend fun reorderBanners(banners: List<Banner>) {
        banners.forEachIndexed { idx, b ->
            client.updateByQuery("banners?id=eq.${enc(b.id)}", JSONObject().put("display_order", idx + 1))
        }
        logActivity("reorder", "banner", "batch", newData = JSONObject().put("count", banners.size))
    }

    suspend fun deleteBanner(id: String) {
        client.deleteByQuery("banners?id=eq.${enc(id)}")
        logActivity("delete", "banner", id)
    }

    // -------------------------------------------------------------------------
    // Menus & Menu Items
    // -------------------------------------------------------------------------
    suspend fun getMenus(): List<CmsMenu> {
        val arr = client.getArray("menus?order=location.asc")
        return (0 until arr.length()).map { toMenu(arr.getJSONObject(it)) }
    }

    suspend fun saveMenu(menu: CmsMenu): CmsMenu {
        val payload = JSONObject()
            .put("name", menu.name.trim())
            .put("location", menu.location)
            .put("is_active", menu.isActive)
        val saved = if (menu.id.isBlank()) client.insertObject("menus", payload, upsertOnConflict = "location")
        else client.updateByQuery("menus?id=eq.${enc(menu.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        logActivity("update", "menu", menu.location, newData = payload)
        runCatching { bumpCacheVersion() }
        return toMenu(saved)
    }

    suspend fun getMenuItems(menuId: String): List<MenuItem> {
        val arr = client.getArray("menu_items?menu_id=eq.${enc(menuId)}&order=display_order.asc")
        return (0 until arr.length()).map { toMenuItem(arr.getJSONObject(it)) }
    }

    suspend fun saveMenuItem(item: MenuItem): MenuItem {
        val payload = JSONObject().apply {
            put("menu_id", item.menuId)
            put("label", item.label.trim())
            put("url", item.url.trim())
            put("icon", item.icon.trim())
            put("display_order", item.displayOrder)
            put("is_active", item.isActive)
            put("open_in_new_tab", item.openInNewTab)
        }
        val saved = if (item.id.isBlank()) {
            client.insertObject("menu_items", payload)
        } else {
            val arr = client.updateByQuery("menu_items?id=eq.${enc(item.id)}", payload)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val res = toMenuItem(saved)
        logActivity(if (item.id.isBlank()) "create" else "update", "menu_item", res.id, newData = payload)
        runCatching { bumpCacheVersion() }
        return res
    }

    suspend fun reorderMenuItems(items: List<MenuItem>) {
        items.forEachIndexed { idx, item ->
            client.updateByQuery("menu_items?id=eq.${enc(item.id)}", JSONObject().put("display_order", idx + 1))
        }
        runCatching { bumpCacheVersion() }
    }

    suspend fun deleteMenuItem(id: String) {
        client.deleteByQuery("menu_items?id=eq.${enc(id)}")
        logActivity("delete", "menu_item", id)
        runCatching { bumpCacheVersion() }
    }

    // -------------------------------------------------------------------------
    // Advertisements, Announcements & SEO
    // -------------------------------------------------------------------------
    suspend fun getAds(): List<Advertisement> {
        val arr = client.getArray("advertisements?order=created_at.desc")
        return (0 until arr.length()).map { toAd(arr.getJSONObject(it)) }
    }

    suspend fun saveAd(ad: Advertisement): Advertisement {
        val payload = JSONObject().apply {
            put("name", ad.name.trim())
            put("location", ad.location)
            put("image_url", ad.imageUrl.trim())
            put("html_code", ad.htmlCode)
            put("target_url", ad.targetUrl.trim())
            put("start_date", ad.startDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("end_date", ad.endDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("is_active", ad.isActive)
        }
        val saved = if (ad.id.isBlank()) client.insertObject("advertisements", payload)
        else client.updateByQuery("advertisements?id=eq.${enc(ad.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        val res = toAd(saved)
        logActivity(if (ad.id.isBlank()) "create" else "update", "advertisement", res.id, newData = payload)
        return res
    }

    suspend fun deleteAd(id: String) {
        client.deleteByQuery("advertisements?id=eq.${enc(id)}")
        logActivity("delete", "advertisement", id)
    }

    suspend fun getAnnouncements(): List<Announcement> {
        val arr = client.getArray("announcements?order=created_at.desc")
        return (0 until arr.length()).map { toAnnouncement(arr.getJSONObject(it)) }
    }

    suspend fun saveAnnouncement(ann: Announcement): Announcement {
        val payload = JSONObject().apply {
            put("title", ann.title.trim())
            put("message", ann.message.trim())
            put("type", ann.type)
            put("is_active", ann.isActive)
            put("start_date", ann.startDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("end_date", ann.endDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
        }
        val saved = if (ann.id.isBlank()) client.insertObject("announcements", payload)
        else client.updateByQuery("announcements?id=eq.${enc(ann.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        val res = toAnnouncement(saved)
        logActivity(if (ann.id.isBlank()) "create" else "update", "announcement", res.id, newData = payload)
        return res
    }

    suspend fun deleteAnnouncement(id: String) {
        client.deleteByQuery("announcements?id=eq.${enc(id)}")
        logActivity("delete", "announcement", id)
    }

    suspend fun getSeoSettings(): SeoSettings {
        val arr = client.getArray("seo_settings?singleton_key=eq.global&limit=1")
        return if (arr.length() > 0) toSeoSettings(arr.getJSONObject(0)) else SeoSettings()
    }

    suspend fun saveSeoSettings(seo: SeoSettings): SeoSettings {
        val payload = JSONObject().apply {
            put("singleton_key", "global")
            put("site_title", seo.siteTitle.trim())
            put("meta_description", seo.metaDescription.trim())
            put("og_image", seo.ogImage.trim())
            put("canonical_url", seo.canonicalUrl.trim())
            put("robots", seo.robots.trim())
        }
        val saved = client.insertObject("seo_settings", payload, upsertOnConflict = "singleton_key")
        logActivity("update", "seo_settings", "global", newData = payload)
        return toSeoSettings(saved)
    }

    // -------------------------------------------------------------------------
    // Users, Roles, Permissions & Activity Logs
    // -------------------------------------------------------------------------
    suspend fun getUsers(): List<UserProfile> {
        val arr = client.getArray("profiles?order=created_at.desc")
        return (0 until arr.length()).map { toUserProfile(arr.getJSONObject(it)) }
    }

    suspend fun updateUserRoleAndStatus(userId: String, roleSlug: String, isActive: Boolean) {
        val payload = JSONObject().put("role_slug", roleSlug).put("is_active", isActive)
        client.updateByQuery("profiles?id=eq.${enc(userId)}", payload)
        logActivity("update_user_access", "profile", userId, newData = payload)
    }

    suspend fun getRoles(): List<RoleDefinition> {
        val arr = client.getArray("roles?order=slug.asc")
        return (0 until arr.length()).map { idx ->
            val j = arr.getJSONObject(idx)
            RoleDefinition(
                slug = j.optString("slug"),
                name = j.optString("name"),
                description = j.optString("description"),
                isSystem = j.optBoolean("is_system", true)
            )
        }
    }

    suspend fun getPermissions(): List<PermissionDefinition> {
        val arr = client.getArray("permissions?order=category.asc,slug.asc")
        return (0 until arr.length()).map { idx ->
            val j = arr.getJSONObject(idx)
            PermissionDefinition(
                slug = j.optString("slug"),
                name = j.optString("name"),
                category = j.optString("category"),
                description = j.optString("description")
            )
        }
    }

    suspend fun toggleRolePermission(roleSlug: String, permissionSlug: String, grant: Boolean) {
        if (grant) {
            client.insertObject(
                "role_permissions",
                JSONObject().put("role_slug", roleSlug).put("permission_slug", permissionSlug),
                upsertOnConflict = "role_slug,permission_slug"
            )
        } else {
            client.deleteByQuery("role_permissions?role_slug=eq.${enc(roleSlug)}&permission_slug=eq.${enc(permissionSlug)}")
        }
        logActivity(
            if (grant) "grant_permission" else "revoke_permission",
            "role_permissions",
            "$roleSlug:$permissionSlug"
        )
    }

    suspend fun getActivityLogs(limit: Int = 60): List<ActivityLog> {
        val arr = client.getArray("activity_logs?order=created_at.desc&limit=$limit")
        return (0 until arr.length()).map { toActivityLog(arr.getJSONObject(it)) }
    }

    // -------------------------------------------------------------------------
    // Backup Export & Import (Safe Configuration Snapshot)
    // -------------------------------------------------------------------------
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("exported_at", System.currentTimeMillis())
        root.put("site_settings", client.getArray("site_settings?singleton_key=eq.global"))
        root.put("seo_settings", client.getArray("seo_settings?singleton_key=eq.global"))
        root.put("site_content", client.getArray("site_content"))
        root.put("homepage_sections", client.getArray("homepage_sections?order=display_order.asc"))
        root.put("menus", client.getArray("menus"))
        root.put("menu_items", client.getArray("menu_items?order=display_order.asc"))
        root.put("genres", client.getArray("genres?order=display_order.asc"))
        root.put("banners", client.getArray("banners?order=display_order.asc"))
        root.put("announcements", client.getArray("announcements"))
        root.put("pages", client.getArray("pages"))
        logActivity("export", "backup", "configuration_snapshot")
        return root.toString(2)
    }

    suspend fun importBackupConfig(jsonString: String): String {
        val root = JSONObject(jsonString)
        var restoredCount = 0

        root.optJSONArray("site_settings")?.let { arr ->
            if (arr.length() > 0) {
                val obj = arr.getJSONObject(0)
                obj.remove("id")
                obj.remove("created_at")
                obj.remove("updated_at")
                obj.put("singleton_key", "global")
                client.insertObject("site_settings", obj, upsertOnConflict = "singleton_key")
                restoredCount++
            }
        }
        root.optJSONArray("site_content")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                obj.remove("id")
                obj.remove("created_at")
                obj.remove("updated_at")
                client.insertObject("site_content", obj, upsertOnConflict = "content_key")
                restoredCount++
            }
        }
        root.optJSONArray("genres")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                obj.remove("id")
                obj.remove("created_at")
                obj.remove("updated_at")
                if (!obj.has("slug")) obj.put("slug", slugify(obj.optString("name")))
                client.insertObject("genres", obj, upsertOnConflict = "slug")
                restoredCount++
            }
        }
        logActivity("import", "backup", "configuration_restore", newData = JSONObject().put("items", restoredCount))
        runCatching { bumpCacheVersion() }
        return "Restored $restoredCount configuration entries to Supabase."
    }
}
