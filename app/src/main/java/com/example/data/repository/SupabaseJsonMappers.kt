package com.example.data.repository

import com.example.domain.model.*
import java.util.Locale
import org.json.JSONObject

object SupabaseJsonMappers {

    fun slugify(input: String): String {
        val normalized = input.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .replace(Regex("[\\s_-]+"), "-")
            .trim('-')
        return normalized.ifBlank { "item-${System.currentTimeMillis()}" }
    }

    fun toUserProfile(j: JSONObject) = UserProfile(
        id = j.optString("id"),
        email = j.optString("email"),
        displayName = j.optString("display_name"),
        avatarUrl = j.optString("avatar_url"),
        roleSlug = j.optString("role_slug", "reader"),
        isActive = j.optBoolean("is_active", true),
        lastActiveAt = j.optString("last_active_at").takeIf { it.isNotBlank() && it != "null" },
        createdAt = j.optString("created_at")
    )

    /** Penulis dari tabel authors (Nara Novel). novelCount/chapterCount diisi repository. */
    fun toAuthor(j: JSONObject) = Author(
        id = j.optString("id"),
        username = j.optString("username"),
        displayName = j.optString("display_name"),
        bio = j.optString("bio")
    )

    fun toGenre(j: JSONObject) = Genre(
        id = j.optString("id"),
        name = j.optString("name"),
        slug = j.optString("slug"),
        description = j.optString("description"),
        displayOrder = j.optInt("display_order", 0),
        isActive = j.optBoolean("is_active", true)
    )

    fun toCategory(j: JSONObject) = Category(
        id = j.optString("id"),
        name = j.optString("name"),
        slug = j.optString("slug"),
        description = j.optString("description"),
        displayOrder = j.optInt("display_order", 0),
        isActive = j.optBoolean("is_active", true)
    )

    /** Novel dari tabel novels (Nara Novel). chapterCount dari embed chapters(id). */
    fun toNovel(j: JSONObject): Novel {
        val genres = mutableListOf<String>()
        val ga = j.optJSONArray("genres")
        if (ga != null) for (i in 0 until ga.length()) genres += ga.optString(i)
        return Novel(
            id = j.optString("id"),
            title = j.optString("title"),
            authorName = j.optString("author_name"),
            authorId = j.optString("author_id").takeIf { it.isNotBlank() && it != "null" },
            genres = genres,
            novelStatus = j.optString("novel_status", "Berlanjut"),
            synopsis = j.optString("synopsis"),
            coverUrl = j.optString("cover_url"),
            readCount = j.optLong("read_count", 0L),
            chapterCount = j.optJSONArray("chapters")?.length() ?: 0,
            updatedAt = j.optString("updated_at")
        )
    }

    fun novelToJson(n: Novel): JSONObject = JSONObject().apply {
        put("title", n.title.trim())
        put("author_id", n.authorId ?: JSONObject.NULL)
        put("author_name", n.authorName.trim())
        put("genre", n.genres.firstOrNull().orEmpty())
        put("genres", org.json.JSONArray(n.genres))
        put("novel_status", n.novelStatus)
        put("synopsis", n.synopsis.trim())
        put("cover_url", n.coverUrl.trim())
        put("status", "approved")
    }

    /** Bab dari tabel chapters (Nara Novel). wordCount dihitung dari content. */
    fun toChapter(j: JSONObject): Chapter {
        val content = j.optString("content")
        return Chapter(
            id = j.optString("id"),
            novelId = j.optString("novel_id"),
            chapterNumber = j.optInt("chapter_number", 1),
            title = j.optString("title"),
            content = content,
            status = j.optString("status", "approved"),
            wordCount = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        )
    }

    fun chapterToJson(c: Chapter): JSONObject = JSONObject().apply {
        put("novel_id", c.novelId)
        put("chapter_number", c.chapterNumber)
        put("title", c.title.trim())
        put("content", c.content)
        put("status", "approved")
    }

    fun toMedia(j: JSONObject) = MediaAsset(
        id = j.optString("id"),
        bucket = j.optString("bucket", "site-assets"),
        fileName = j.optString("file_name"),
        storagePath = j.optString("storage_path"),
        publicUrl = j.optString("public_url"),
        mimeType = j.optString("mime_type"),
        sizeBytes = j.optLong("size_bytes", 0L),
        folder = j.optString("folder", "general"),
        altText = j.optString("alt_text"),
        createdAt = j.optString("created_at")
    )

    /** Banner dari tabel site_banners (Nara Novel). */
    fun toBanner(j: JSONObject) = Banner(
        id = j.optString("id"),
        badge = j.optString("badge"),
        title = j.optString("title"),
        subtitle = j.optString("subtitle"),
        imageUrl = j.optString("image_url"),
        btn1Text = j.optString("btn1_text"),
        btn1Target = j.optString("btn1_target", "tulis"),
        btn2Text = j.optString("btn2_text"),
        btn2Target = j.optString("btn2_target", "event"),
        sortOrder = j.optInt("sort_order", 0),
        isActive = j.optBoolean("is_active", true)
    )

    fun bannerToJson(b: Banner): JSONObject = JSONObject().apply {
        put("badge", b.badge.trim())
        put("title", b.title.trim())
        put("subtitle", b.subtitle.trim())
        put("image_url", b.imageUrl.trim())
        put("btn1_text", b.btn1Text.trim())
        put("btn1_target", b.btn1Target)
        put("btn2_text", b.btn2Text.trim())
        put("btn2_target", b.btn2Target)
        put("sort_order", b.sortOrder)
        put("is_active", b.isActive)
    }

    /** Event dari tabel site_events (Nara Novel). */
    fun toSiteEvent(j: JSONObject) = SiteEvent(
        id = j.optString("id"),
        title = j.optString("title"),
        body = j.optString("body"),
        sortOrder = j.optInt("sort_order", 0),
        isActive = j.optBoolean("is_active", true)
    )

    fun siteEventToJson(e: SiteEvent): JSONObject = JSONObject().apply {
        put("title", e.title.trim())
        put("body", e.body)
        put("sort_order", e.sortOrder)
        put("is_active", e.isActive)
    }

    fun toHomepageSection(j: JSONObject) = HomepageSection(
        id = j.optString("id"),
        sectionType = j.optString("section_type", "custom"),
        title = j.optString("title"),
        subtitle = j.optString("subtitle"),
        description = j.optString("description"),
        isActive = j.optBoolean("is_active", true),
        displayOrder = j.optInt("display_order", 0),
        settingsJson = j.optJSONObject("settings")?.toString() ?: "{}"
    )

    fun toSiteSettings(j: JSONObject) = SiteSettings(
        id = j.optString("id"),
        siteName = j.optString("site_name", "NovelVerse"),
        tagline = j.optString("tagline"),
        siteDescription = j.optString("site_description"),
        siteUrl = j.optString("site_url"),
        logoUrl = j.optString("logo_url"),
        footerLogoUrl = j.optString("footer_logo_url"),
        faviconUrl = j.optString("favicon_url"),
        defaultOgImage = j.optString("default_og_image"),
        primaryColor = j.optString("primary_color", "#4F46E5"),
        secondaryColor = j.optString("secondary_color", "#F59E0B"),
        backgroundColor = j.optString("background_color", "#FFFFFF"),
        surfaceColor = j.optString("surface_color", "#F8FAFC"),
        textColor = j.optString("text_color", "#0F172A"),
        mutedTextColor = j.optString("muted_text_color", "#64748B"),
        borderColor = j.optString("border_color", "#E2E8F0"),
        buttonRadius = j.optString("button_radius", "10px"),
        cardRadius = j.optString("card_radius", "14px"),
        fontFamily = j.optString("font_family", "Plus Jakarta Sans"),
        maintenanceMode = j.optBoolean("maintenance_mode", false),
        maintenanceMessage = j.optString("maintenance_message"),
        contactEmail = j.optString("contact_email"),
        facebookUrl = j.optString("facebook_url"),
        instagramUrl = j.optString("instagram_url"),
        twitterUrl = j.optString("twitter_url"),
        telegramUrl = j.optString("telegram_url"),
        discordUrl = j.optString("discord_url"),
        headerShowSearch = j.optBoolean("header_show_search", true),
        headerShowThemeToggle = j.optBoolean("header_show_theme_toggle", true),
        footerDescription = j.optString("footer_description"),
        copyrightText = j.optString("copyright_text"),
        customCss = j.optString("custom_css"),
        customHeaderCode = j.optString("custom_header_code"),
        customFooterCode = j.optString("custom_footer_code"),
        configVersion = j.optLong("config_version", 1L),
        updatedAt = j.optString("updated_at")
    )

    fun siteSettingsToJson(s: SiteSettings): JSONObject = JSONObject().apply {
        put("singleton_key", "global")
        put("site_name", s.siteName)
        put("tagline", s.tagline)
        put("site_description", s.siteDescription)
        put("site_url", s.siteUrl)
        put("logo_url", s.logoUrl)
        put("footer_logo_url", s.footerLogoUrl)
        put("favicon_url", s.faviconUrl)
        put("default_og_image", s.defaultOgImage)
        put("primary_color", s.primaryColor)
        put("secondary_color", s.secondaryColor)
        put("background_color", s.backgroundColor)
        put("surface_color", s.surfaceColor)
        put("text_color", s.textColor)
        put("muted_text_color", s.mutedTextColor)
        put("border_color", s.borderColor)
        put("button_radius", s.buttonRadius)
        put("card_radius", s.cardRadius)
        put("font_family", s.fontFamily)
        put("maintenance_mode", s.maintenanceMode)
        put("maintenance_message", s.maintenanceMessage)
        put("contact_email", s.contactEmail)
        put("facebook_url", s.facebookUrl)
        put("instagram_url", s.instagramUrl)
        put("twitter_url", s.twitterUrl)
        put("telegram_url", s.telegramUrl)
        put("discord_url", s.discordUrl)
        put("header_show_search", s.headerShowSearch)
        put("header_show_theme_toggle", s.headerShowThemeToggle)
        put("footer_description", s.footerDescription)
        put("copyright_text", s.copyrightText)
        put("custom_css", s.customCss)
        put("custom_header_code", s.customHeaderCode)
        put("custom_footer_code", s.customFooterCode)
    }

    fun toSiteContent(j: JSONObject) = SiteContentItem(
        id = j.optString("id"),
        contentKey = j.optString("content_key"),
        contentValue = j.optString("content_value"),
        contentGroup = j.optString("content_group", "general"),
        description = j.optString("description"),
        updatedAt = j.optString("updated_at")
    )

    fun toMenu(j: JSONObject) = CmsMenu(
        id = j.optString("id"),
        name = j.optString("name"),
        location = j.optString("location", "header"),
        isActive = j.optBoolean("is_active", true)
    )

    fun toMenuItem(j: JSONObject) = MenuItem(
        id = j.optString("id"),
        menuId = j.optString("menu_id"),
        label = j.optString("label"),
        url = j.optString("url"),
        icon = j.optString("icon"),
        displayOrder = j.optInt("display_order", 0),
        isActive = j.optBoolean("is_active", true),
        openInNewTab = j.optBoolean("open_in_new_tab", false)
    )

    fun toPage(j: JSONObject) = CmsPage(
        id = j.optString("id"),
        title = j.optString("title"),
        slug = j.optString("slug"),
        content = j.optString("content"),
        featuredImage = j.optString("featured_image"),
        seoTitle = j.optString("seo_title"),
        seoDescription = j.optString("seo_description"),
        status = j.optString("status", "draft"),
        updatedAt = j.optString("updated_at")
    )

    fun toAd(j: JSONObject) = Advertisement(
        id = j.optString("id"),
        name = j.optString("name"),
        location = j.optString("location", "header"),
        imageUrl = j.optString("image_url"),
        htmlCode = j.optString("html_code"),
        targetUrl = j.optString("target_url"),
        startDate = j.optString("start_date").takeIf { it.isNotBlank() && it != "null" },
        endDate = j.optString("end_date").takeIf { it.isNotBlank() && it != "null" },
        isActive = j.optBoolean("is_active", true)
    )

    fun toAnnouncement(j: JSONObject) = Announcement(
        id = j.optString("id"),
        title = j.optString("title"),
        message = j.optString("message"),
        type = j.optString("type", "info"),
        isActive = j.optBoolean("is_active", true),
        startDate = j.optString("start_date").takeIf { it.isNotBlank() && it != "null" },
        endDate = j.optString("end_date").takeIf { it.isNotBlank() && it != "null" }
    )

    fun toComment(j: JSONObject) = NovelComment(
        id = j.optString("id"),
        novelId = j.optString("novel_id").takeIf { it.isNotBlank() && it != "null" },
        chapterId = j.optString("chapter_id").takeIf { it.isNotBlank() && it != "null" },
        authorName = j.optString("author_name", "Reader"),
        body = j.optString("body"),
        status = j.optString("status", "pending"),
        createdAt = j.optString("created_at")
    )

    fun toSeoSettings(j: JSONObject) = SeoSettings(
        id = j.optString("id"),
        siteTitle = j.optString("site_title"),
        metaDescription = j.optString("meta_description"),
        ogImage = j.optString("og_image"),
        canonicalUrl = j.optString("canonical_url"),
        robots = j.optString("robots", "index, follow")
    )

    fun toActivityLog(j: JSONObject) = ActivityLog(
        id = j.optString("id"),
        userId = j.optString("user_id").takeIf { it.isNotBlank() && it != "null" },
        actorEmail = j.optString("actor_email"),
        action = j.optString("action"),
        entityType = j.optString("entity_type"),
        entityId = j.optString("entity_id"),
        oldDataJson = j.opt("old_data")?.takeIf { it != JSONObject.NULL }?.toString(),
        newDataJson = j.opt("new_data")?.takeIf { it != JSONObject.NULL }?.toString(),
        createdAt = j.optString("created_at")
    )

    fun toRevision(j: JSONObject) = ContentRevision(
        id = j.optString("id"),
        entityType = j.optString("entity_type"),
        entityId = j.optString("entity_id"),
        versionNumber = j.optInt("version_number", 1),
        snapshotJson = j.optJSONObject("snapshot")?.toString() ?: "{}",
        changeSummary = j.optString("change_summary"),
        createdAt = j.optString("created_at")
    )
}
