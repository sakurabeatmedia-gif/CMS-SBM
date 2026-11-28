package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SupabaseJsonMappers
import com.example.domain.model.Chapter
import com.example.domain.model.Novel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NovelCMS", appName)
    }

    @Test
    fun `slugify and chapter word count serialization work`() {
        assertEquals("shadow-monarch-returns", SupabaseJsonMappers.slugify("Shadow Monarch Returns!"))
        val chapterJson = SupabaseJsonMappers.chapterToJson(
            Chapter(novelId = "n1", chapterNumber = 3, title = "First Trial", content = "One two three four five")
        )
        assertEquals(5, chapterJson.getInt("word_count"))
        assertEquals("chapter-3-first-trial", chapterJson.getString("slug"))

        val novelJson = SupabaseJsonMappers.novelToJson(Novel(title = "Starlight Guild"))
        assertTrue(novelJson.getString("slug") == "starlight-guild")
    }
}
