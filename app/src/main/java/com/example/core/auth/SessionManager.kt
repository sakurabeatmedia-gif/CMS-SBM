package com.example.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cmsDataStore: DataStore<Preferences> by preferencesDataStore(name = "novel_cms_prefs")

/**
 * Sesi pemilik CMS (BUKAN Supabase Auth / JWT).
 *
 * Login memakai Nama + Kata Sandi akun pemilik di tabel authors
 * proyek Nara Novel; yang disimpan hanya identitas pemilik.
 */
data class StoredAuthSession(
    val authorId: String = "",
    val username: String = "",
    val displayName: String = ""
) {
    val isPresent: Boolean get() = authorId.isNotBlank()
}

class SessionManager(private val context: Context) {

    private object Keys {
        val AUTHOR_ID = stringPreferencesKey("author_id")
        val USERNAME = stringPreferencesKey("username")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val DARK_MODE = booleanPreferencesKey("cms_dark_mode")
    }

    val darkModeFlow: Flow<Boolean?> = context.cmsDataStore.data.map { it[Keys.DARK_MODE] }

    val sessionFlow: Flow<StoredAuthSession> = context.cmsDataStore.data.map { prefs ->
        StoredAuthSession(
            authorId = prefs[Keys.AUTHOR_ID].orEmpty(),
            username = prefs[Keys.USERNAME].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty()
        )
    }

    suspend fun getSession(): StoredAuthSession = sessionFlow.first()

    suspend fun saveSession(session: StoredAuthSession) {
        context.cmsDataStore.edit { prefs ->
            prefs[Keys.AUTHOR_ID] = session.authorId
            prefs[Keys.USERNAME] = session.username
            prefs[Keys.DISPLAY_NAME] = session.displayName
        }
    }

    suspend fun clearSession() {
        context.cmsDataStore.edit { prefs ->
            prefs.remove(Keys.AUTHOR_ID)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.DISPLAY_NAME)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.cmsDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}
