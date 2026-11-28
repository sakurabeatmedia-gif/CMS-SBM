package com.example.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cmsDataStore: DataStore<Preferences> by preferencesDataStore(name = "novel_cms_prefs")

data class StoredAuthSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtSec: Long = 0L,
    val userId: String = "",
    val email: String = ""
) {
    val isPresent: Boolean get() = accessToken.isNotBlank() && userId.isNotBlank()
}

class SessionManager(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val EXPIRES_AT = longPreferencesKey("sb_expires_at")
        val USER_ID = stringPreferencesKey("sb_user_id")
        val USER_EMAIL = stringPreferencesKey("sb_user_email")
        val DARK_MODE = booleanPreferencesKey("cms_dark_mode")
    }

    val darkModeFlow: Flow<Boolean?> = context.cmsDataStore.data.map { it[Keys.DARK_MODE] }

    val sessionFlow: Flow<StoredAuthSession> = context.cmsDataStore.data.map { prefs ->
        StoredAuthSession(
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            expiresAtSec = prefs[Keys.EXPIRES_AT] ?: 0L,
            userId = prefs[Keys.USER_ID].orEmpty(),
            email = prefs[Keys.USER_EMAIL].orEmpty()
        )
    }

    suspend fun getSession(): StoredAuthSession = sessionFlow.first()

    suspend fun saveSession(session: StoredAuthSession) {
        context.cmsDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.EXPIRES_AT] = session.expiresAtSec
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
        }
    }

    suspend fun clearSession() {
        context.cmsDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.cmsDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}
