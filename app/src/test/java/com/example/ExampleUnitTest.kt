package com.example

import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.Chapter
import com.example.domain.model.CmsPermission
import com.example.domain.model.Novel
import com.example.domain.model.SiteSettings
import com.example.domain.model.UserProfile
import com.example.ui.navigation.CmsDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun slugify_normalizesTitlesCleanly() {
        assertEquals("shadow-monarch-returns", SupabaseJsonMappers.slugify("Shadow Monarch Returns!"))
        assertEquals("chapter-1-awakening", SupabaseJsonMappers.slugify("  Chapter 1: Awakening  "))
        assertTrue(SupabaseJsonMappers.slugify("!!!").startsWith("item-"))
    }

    @Test
    fun rbac_staffVerification_rejectsInactiveOrReaders() {
        val admin = UserProfile("1", "a@test.com", "Admin", "", "super_admin", isActive = true)
        val disabledAdmin = admin.copy(isActive = false)
        val reader = admin.copy(roleSlug = "reader")
        val editor = admin.copy(roleSlug = "editor")

        assertTrue(admin.isCmsStaff)
        assertTrue(editor.isCmsStaff)
        assertFalse(disabledAdmin.isCmsStaff)
        assertFalse(reader.isCmsStaff)
        assertEquals(16, CmsPermission.entries.size)
        assertTrue(CmsDestination.all.isNotEmpty())
    }

    @Test
    fun navigationAndModels_preserveDefaultsAndSearchMappings() {
        val settings = SiteSettings()
        val novel = Novel(title = "Chronicles of Dawn")
        val chapter = Chapter(novelId = "n1", chapterNumber = 3, title = "Sunrise")

        assertEquals(1L, settings.configVersion)
        assertFalse(settings.maintenanceMode)
        assertEquals("draft", novel.publicationState)
        assertEquals("draft", chapter.status)
        assertEquals(CmsDestination.Novels.route, CmsDestination.searchRouteMap["novels"])
        assertEquals(CmsDestination.SiteContent.route, CmsDestination.searchRouteMap["site_content"])
    }
}
