package com.example.core.config

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("your-project-id") &&
            anonKey.isNotBlank() &&
            anonKey != "your-supabase-anon-key"

    fun restUrl(path: String): String = "$url/rest/v1/${path.trimStart('/')}"
    fun authUrl(path: String): String = "$url/auth/v1/${path.trimStart('/')}"
    fun storageUrl(path: String): String = "$url/storage/v1/${path.trimStart('/')}"
    fun publicStorageObjectUrl(bucket: String, objectPath: String): String {
        val cleanPath = objectPath.trimStart('/')
        return "$url/storage/v1/object/public/$bucket/$cleanPath"
    }

    fun realtimeWebSocketUrl(): String {
        val wsBase = url.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
        return "$wsBase/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
    }
}
