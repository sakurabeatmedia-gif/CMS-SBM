package com.example.data.repository

import com.example.core.network.SupabaseClient
import com.example.data.repository.SupabaseJsonMappers.bannerToJson
import com.example.data.repository.SupabaseJsonMappers.chapterToJson
import com.example.data.repository.SupabaseJsonMappers.novelToJson
import com.example.data.repository.SupabaseJsonMappers.siteEventToJson
import com.example.data.repository.SupabaseJsonMappers.slugify
import com.example.data.repository.SupabaseJsonMappers.toAuthor
import com.example.data.repository.SupabaseJsonMappers.toBanner
import com.example.data.repository.SupabaseJsonMappers.toCategory
import com.example.data.repository.SupabaseJsonMappers.toChapter
import com.example.data.repository.SupabaseJsonMappers.toComment
import com.example.data.repository.SupabaseJsonMappers.toGenre
import com.example.data.repository.SupabaseJsonMappers.toMedia
import com.example.data.repository.SupabaseJsonMappers.toNovel
import com.example.data.repository.SupabaseJsonMappers.toPage
import com.example.data.repository.SupabaseJsonMappers.toRevision
import com.example.data.repository.SupabaseJsonMappers.toSiteEvent
import com.example.domain.model.*
import java.net.URLEncoder
import org.json.JSONObject

class CmsContentRepository(
    private val client: SupabaseClient,
    private val controlRepo: CmsControlRepository
) {
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    // -------------------------------------------------------------------------
    // Novels (tabel novels proyek Nara Novel)
    // -------------------------------------------------------------------------
    suspend fun getNovels(): List<Novel> {
        val arr = client.getArray("novels?select=*,chapters(id)&status=eq.approved&order=created_at.desc")
        return (0 until arr.length()).map { toNovel(arr.getJSONObject(it)) }
    }

    /** Hanya UPDATE. Novel baru dibuat lewat website, bukan dari CMS. */
    suspend fun saveNovel(novel: Novel): Novel {
        if (novel.id.isBlank()) {
            throw IllegalArgumentException("Novel baru dibuat lewat website, bukan dari CMS.")
        }
        val payload = novelToJson(novel)
        val arr = client.updateByQuery("novels?id=eq.${enc(novel.id)}", payload)
        val saved = if (arr.length() > 0) arr.getJSONObject(0) else payload
        val res = toNovel(saved)
        controlRepo.logActivity("update", "novel", res.id, newData = payload)
        controlRepo.saveRevision("novel", res.id, payload, "Saved novel: ${res.title}")
        return res
    }

    suspend fun deleteNovel(id: String) {
        // Bersihkan anak (komentar/bookmark/like) dulu supaya hapus tidak
        // gagal karena foreign key; abaikan bila gagal.
        for (table in listOf("comments", "bookmarks", "likes")) {
            runCatching { client.deleteByQuery("$table?novel_id=eq.${enc(id)}") }
        }
        client.deleteByQuery("novels?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "novel", id)
    }

    // -------------------------------------------------------------------------
    // Chapters (tabel chapters proyek Nara Novel)
    // -------------------------------------------------------------------------
    suspend fun getChapters(novelId: String? = null): List<Chapter> {
        val query = if (novelId.isNullOrBlank()) {
            "chapters?order=created_at.desc&limit=100"
        } else {
            "chapters?novel_id=eq.${enc(novelId)}&order=chapter_number.asc"
        }
        val arr = client.getArray(query)
        return (0 until arr.length()).map { toChapter(arr.getJSONObject(it)) }
    }

    suspend fun saveChapter(chapter: Chapter): Chapter {
        val words = chapter.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        if (words < 1000) {
            throw IllegalArgumentException("Isi bab minimal 1.000 kata.")
        }
        val payload = chapterToJson(chapter)
        val saved = if (chapter.id.isBlank()) {
            val existing = getChapters(chapter.novelId)
            val nextNumber = (existing.maxOfOrNull { it.chapterNumber } ?: 0) + 1
            payload.put("chapter_number", nextNumber)
            client.insertObject("chapters", payload)
        } else {
            // Update hanya judul + isi.
            val update = JSONObject()
                .put("title", chapter.title.trim())
                .put("content", chapter.content)
            val arr = client.updateByQuery("chapters?id=eq.${enc(chapter.id)}", update)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val res = toChapter(saved)
        controlRepo.logActivity(if (chapter.id.isBlank()) "create" else "update", "chapter", res.id, newData = payload)
        controlRepo.saveRevision("chapter", res.id, payload, "Ch.${res.chapterNumber}: ${res.title}")
        return res
    }

    suspend fun deleteChapter(id: String) {
        client.deleteByQuery("chapters?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "chapter", id)
    }

    // -------------------------------------------------------------------------
    // Authors (tabel authors proyek Nara Novel)
    // -------------------------------------------------------------------------
    suspend fun getAuthors(): List<Author> {
        val arr = client.getArray("authors?select=id,username,display_name,bio&order=display_name.asc")
        val novels = getNovels()
        val counts = mutableMapOf<String, Pair<Int, Int>>()
        for (n in novels) {
            val key = n.authorId.orEmpty()
            val cur = counts[key] ?: (0 to 0)
            counts[key] = (cur.first + 1) to (cur.second + n.chapterCount)
        }
        return (0 until arr.length()).map { idx ->
            val a = toAuthor(arr.getJSONObject(idx))
            val c = counts[a.id] ?: (0 to 0)
            a.copy(novelCount = c.first, chapterCount = c.second)
        }
    }

    /** Hanya UPDATE lewat API admin Edge Function (tabel authors tidak punya policy tulis langsung). */
    suspend fun saveAuthor(author: Author): Author {
        if (author.id.isBlank()) {
            throw IllegalArgumentException("Penulis baru dibuat lewat pendaftaran di website.")
        }
        val adminId = controlRepo.currentAdminAuthorId()
        client.adminAuthorUpdate(adminId, author.id, author.displayName, author.bio)
        val res = author.copy()
        controlRepo.logActivity("update", "author", res.id)
        return res
    }

    suspend fun deleteAuthor(id: String) {
        val adminId = controlRepo.currentAdminAuthorId()
        client.adminAuthorDelete(adminId, id)
        controlRepo.logActivity("delete", "author", id)
    }

    // -------------------------------------------------------------------------
    // Banners & Events (tabel site_banners / site_events proyek Nara Novel)
    // -------------------------------------------------------------------------
    suspend fun getBanners(): List<Banner> {
        val arr = client.getArray("site_banners?order=sort_order.asc")
        return (0 until arr.length()).map { toBanner(arr.getJSONObject(it)) }
    }

    suspend fun saveBanner(banner: Banner): Banner {
        val payload = bannerToJson(banner)
        val saved = if (banner.id.isBlank()) {
            client.insertObject("site_banners", payload)
        } else {
            val arr = client.updateByQuery("site_banners?id=eq.${enc(banner.id)}", payload)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val res = toBanner(saved)
        controlRepo.logActivity(if (banner.id.isBlank()) "create" else "update", "banner", res.id, newData = payload)
        return res
    }

    suspend fun reorderBanners(banners: List<Banner>) {
        banners.forEachIndexed { idx, b ->
            client.updateByQuery("site_banners?id=eq.${enc(b.id)}", JSONObject().put("sort_order", idx + 1))
        }
        controlRepo.logActivity("reorder", "banner", "batch", newData = JSONObject().put("count", banners.size))
    }

    suspend fun deleteBanner(id: String) {
        client.deleteByQuery("site_banners?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "banner", id)
    }

    suspend fun getEvents(): List<SiteEvent> {
        val arr = client.getArray("site_events?order=sort_order.asc")
        return (0 until arr.length()).map { toSiteEvent(arr.getJSONObject(it)) }
    }

    suspend fun saveEvent(event: SiteEvent): SiteEvent {
        val payload = siteEventToJson(event)
        val saved = if (event.id.isBlank()) {
            client.insertObject("site_events", payload)
        } else {
            val arr = client.updateByQuery("site_events?id=eq.${enc(event.id)}", payload)
            if (arr.length() > 0) arr.getJSONObject(0) else payload
        }
        val res = toSiteEvent(saved)
        controlRepo.logActivity(if (event.id.isBlank()) "create" else "update", "event", res.id, newData = payload)
        return res
    }

    suspend fun deleteEvent(id: String) {
        client.deleteByQuery("site_events?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "event", id)
    }

    /** Unggah gambar langsung ke bucket Storage "covers" (Nara Novel). */
    suspend fun uploadCoverImage(fileName: String, mimeType: String, bytes: ByteArray): String {
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val storagePath = "${System.currentTimeMillis()}_$cleanName"
        return client.uploadStorageObject("covers", storagePath, bytes, mimeType, upsert = true)
    }

    suspend fun getGenres(): List<Genre> {
        val arr = client.getArray("genres?order=display_order.asc,name.asc")
        return (0 until arr.length()).map { toGenre(arr.getJSONObject(it)) }
    }

    suspend fun saveGenre(genre: Genre): Genre {
        val payload = JSONObject().apply {
            put("name", genre.name.trim())
            put("slug", genre.slug.ifBlank { slugify(genre.name) })
            put("description", genre.description.trim())
            put("display_order", genre.displayOrder)
            put("is_active", genre.isActive)
        }
        val saved = if (genre.id.isBlank()) client.insertObject("genres", payload)
        else client.updateByQuery("genres?id=eq.${enc(genre.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        val res = toGenre(saved)
        controlRepo.logActivity(if (genre.id.isBlank()) "create" else "update", "genre", res.id, newData = payload)
        return res
    }

    suspend fun reorderGenres(genres: List<Genre>) {
        genres.forEachIndexed { idx, g ->
            client.updateByQuery("genres?id=eq.${enc(g.id)}", JSONObject().put("display_order", idx + 1))
        }
    }

    suspend fun deleteGenre(id: String) {
        client.deleteByQuery("genres?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "genre", id)
    }

    suspend fun getCategories(): List<Category> {
        val arr = client.getArray("categories?order=display_order.asc,name.asc")
        return (0 until arr.length()).map { toCategory(arr.getJSONObject(it)) }
    }

    suspend fun saveCategory(category: Category): Category {
        val payload = JSONObject().apply {
            put("name", category.name.trim())
            put("slug", category.slug.ifBlank { slugify(category.name) })
            put("description", category.description.trim())
            put("display_order", category.displayOrder)
            put("is_active", category.isActive)
        }
        val saved = if (category.id.isBlank()) client.insertObject("categories", payload)
        else client.updateByQuery("categories?id=eq.${enc(category.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        val res = toCategory(saved)
        controlRepo.logActivity(if (category.id.isBlank()) "create" else "update", "category", res.id, newData = payload)
        return res
    }

    suspend fun deleteCategory(id: String) {
        client.deleteByQuery("categories?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "category", id)
    }

    // -------------------------------------------------------------------------
    // Media Library (Supabase Storage + media metadata table)
    // -------------------------------------------------------------------------
    suspend fun getMedia(bucketFilter: String? = null): List<MediaAsset> {
        val query = if (bucketFilter.isNullOrBlank() || bucketFilter == "all") {
            "media?order=created_at.desc"
        } else {
            "media?bucket=eq.${enc(bucketFilter)}&order=created_at.desc"
        }
        val arr = client.getArray(query)
        return (0 until arr.length()).map { toMedia(arr.getJSONObject(it)) }
    }

    suspend fun uploadMedia(
        bucket: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        altText: String = ""
    ): MediaAsset {
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val storagePath = "${folder.trim('/')}/${System.currentTimeMillis()}_$cleanName"
        val publicUrl = client.uploadStorageObject(bucket, storagePath, bytes, mimeType, upsert = true)
        val payload = JSONObject().apply {
            put("bucket", bucket)
            put("file_name", cleanName)
            put("storage_path", storagePath)
            put("public_url", publicUrl)
            put("mime_type", mimeType)
            put("size_bytes", bytes.size)
            put("folder", folder)
            put("alt_text", altText)
        }
        val saved = client.insertObject("media", payload)
        val res = toMedia(saved)
        controlRepo.logActivity("upload", "media", res.id, newData = payload)
        return res
    }

    suspend fun renameMedia(media: MediaAsset, newName: String, newAltText: String) {
        val payload = JSONObject().put("file_name", newName.trim()).put("alt_text", newAltText.trim())
        client.updateByQuery("media?id=eq.${enc(media.id)}", payload)
        controlRepo.logActivity("rename", "media", media.id, newData = payload)
    }

    suspend fun replaceMediaFile(media: MediaAsset, bytes: ByteArray, mimeType: String): MediaAsset {
        val publicUrl = client.uploadStorageObject(media.bucket, media.storagePath, bytes, mimeType, upsert = true)
        val payload = JSONObject()
            .put("public_url", publicUrl)
            .put("mime_type", mimeType)
            .put("size_bytes", bytes.size)
        val arr = client.updateByQuery("media?id=eq.${enc(media.id)}", payload)
        controlRepo.logActivity("replace", "media", media.id, newData = payload)
        return if (arr.length() > 0) toMedia(arr.getJSONObject(0)) else media
    }

    suspend fun deleteMedia(media: MediaAsset) {
        runCatching { client.deleteStorageObject(media.bucket, media.storagePath) }
        client.deleteByQuery("media?id=eq.${enc(media.id)}")
        controlRepo.logActivity("delete", "media", media.id)
    }

    // -------------------------------------------------------------------------
    // Pages & Comments
    // -------------------------------------------------------------------------
    suspend fun getPages(): List<CmsPage> {
        val arr = client.getArray("pages?order=updated_at.desc")
        return (0 until arr.length()).map { toPage(arr.getJSONObject(it)) }
    }

    suspend fun savePage(page: CmsPage): CmsPage {
        val payload = JSONObject().apply {
            put("title", page.title.trim())
            put("slug", page.slug.ifBlank { slugify(page.title) })
            put("content", page.content)
            put("featured_image", page.featuredImage.trim())
            put("seo_title", page.seoTitle.trim())
            put("seo_description", page.seoDescription.trim())
            put("status", page.status)
        }
        val saved = if (page.id.isBlank()) client.insertObject("pages", payload)
        else client.updateByQuery("pages?id=eq.${enc(page.id)}", payload).let {
            if (it.length() > 0) it.getJSONObject(0) else payload
        }
        val res = toPage(saved)
        controlRepo.logActivity(if (page.id.isBlank()) "create" else "update", "page", res.id, newData = payload)
        controlRepo.saveRevision("page", res.id, payload, "Saved page: ${res.title}")
        return res
    }

    suspend fun deletePage(id: String) {
        client.deleteByQuery("pages?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "page", id)
    }

    suspend fun getComments(statusFilter: String? = null): List<NovelComment> {
        val q = if (statusFilter.isNullOrBlank() || statusFilter == "all") {
            "comments?order=created_at.desc"
        } else {
            "comments?status=eq.${enc(statusFilter)}&order=created_at.desc"
        }
        val arr = client.getArray(q)
        return (0 until arr.length()).map { toComment(arr.getJSONObject(it)) }
    }

    suspend fun moderateComment(id: String, newStatus: String) {
        client.updateByQuery("comments?id=eq.${enc(id)}", JSONObject().put("status", newStatus))
        controlRepo.logActivity("moderate", "comment", id, newData = JSONObject().put("status", newStatus))
    }

    suspend fun deleteComment(id: String) {
        client.deleteByQuery("comments?id=eq.${enc(id)}")
        controlRepo.logActivity("delete", "comment", id)
    }

    // -------------------------------------------------------------------------
    // Revisions & Global Search
    // -------------------------------------------------------------------------
    suspend fun getRevisions(entityType: String? = null): List<ContentRevision> {
        val q = if (entityType.isNullOrBlank() || entityType == "all") {
            "revisions?order=created_at.desc&limit=50"
        } else {
            "revisions?entity_type=eq.${enc(entityType)}&order=created_at.desc&limit=50"
        }
        val arr = client.getArray(q)
        return (0 until arr.length()).map { toRevision(arr.getJSONObject(it)) }
    }

    suspend fun getRevisionsForEntity(entityType: String, entityId: String): List<ContentRevision> {
        val arr = client.getArray(
            "revisions?entity_type=eq.${enc(entityType)}&entity_id=eq.${enc(entityId)}&order=version_number.desc&limit=25"
        )
        return (0 until arr.length()).map { toRevision(arr.getJSONObject(it)) }
    }

    suspend fun restoreRevision(revision: ContentRevision) {
        val snap = JSONObject(revision.snapshotJson)
        snap.remove("id")
        snap.remove("created_at")
        snap.remove("updated_at")
        when (revision.entityType) {
            "novel" -> client.updateByQuery("novels?id=eq.${enc(revision.entityId)}", snap)
            "chapter" -> client.updateByQuery("chapters?id=eq.${enc(revision.entityId)}", snap)
            "page" -> client.updateByQuery("pages?id=eq.${enc(revision.entityId)}", snap)
            "homepage_section" -> client.updateByQuery("homepage_sections?id=eq.${enc(revision.entityId)}", snap)
            "site_content" -> client.updateByQuery("site_content?content_key=eq.${enc(revision.entityId)}", snap)
            "site_settings" -> client.updateByQuery("site_settings?singleton_key=eq.global", snap)
        }
        controlRepo.logActivity("restore_revision", revision.entityType, revision.entityId, newData = snap)
    }

    /** Pencarian global hanya di tabel asli Nara Novel. */
    suspend fun globalSearch(query: String, routeMap: Map<String, String>): List<GlobalSearchResult> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val pattern = enc("*$q*")
        val results = mutableListOf<GlobalSearchResult>()

        runCatching {
            val novels = client.getArray("novels?title=ilike.$pattern&status=eq.approved&limit=5")
            for (i in 0 until novels.length()) {
                val n = toNovel(novels.getJSONObject(i))
                results += GlobalSearchResult("Novel", n.id, n.title, "${n.novelStatus} • ${n.readCount} baca", routeMap["novels"] ?: "novels")
            }
        }
        runCatching {
            val chapters = client.getArray("chapters?title=ilike.$pattern&limit=5")
            for (i in 0 until chapters.length()) {
                val c = toChapter(chapters.getJSONObject(i))
                results += GlobalSearchResult("Chapter", c.id, "Bab ${c.chapterNumber}: ${c.title}", c.status, "chapters/${c.novelId}")
            }
        }
        runCatching {
            val authors = client.getArray("authors?display_name=ilike.$pattern&limit=4")
            for (i in 0 until authors.length()) {
                val a = toAuthor(authors.getJSONObject(i))
                results += GlobalSearchResult("Author", a.id, a.displayName, "@${a.username}", routeMap["authors"] ?: "authors")
            }
        }
        runCatching {
            val banners = client.getArray("site_banners?title=ilike.$pattern&limit=4")
            for (i in 0 until banners.length()) {
                val b = toBanner(banners.getJSONObject(i))
                results += GlobalSearchResult("Banner", b.id, b.title, b.badge, routeMap["banners"] ?: "banners")
            }
        }
        runCatching {
            val events = client.getArray("site_events?title=ilike.$pattern&limit=4")
            for (i in 0 until events.length()) {
                val e = toSiteEvent(events.getJSONObject(i))
                results += GlobalSearchResult("Event", e.id, e.title, e.body.take(80), routeMap["events"] ?: "events")
            }
        }
        return results
    }
}
