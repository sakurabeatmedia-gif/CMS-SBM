package com.example.core.config

import com.example.BuildConfig

/**
 * Konfigurasi Supabase untuk proyek Nara Novel yang SUDAH ADA.
 *
 * Nilai utama diambil dari BuildConfig (Secrets Gradle Plugin membaca
 * SUPABASE_URL / SUPABASE_ANON_KEY dari file .env). Bila belum
 * dikonfigurasi (masih placeholder dari .env.example), dipakai nilai
 * fallback proyek Nara Novel, sehingga isConfigured tetap true.
 */
object SupabaseConfig {
    private const val FALLBACK_URL = "https://omjfsrkzhmmfwxhrpvww.supabase.co"
    private const val FALLBACK_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im9tamZzcmt6aG1tZnd4aHJwdnd3Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTU4MDUxMTEsImV4cCI6MjExMTM4MTExMX0.c5A7y50fWWAmv_xnHyautAT37VWCkkqFE1-CKZtv51k"

    val url: String
        get() {
            val configured = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            return if (configured.startsWith("https://") && !configured.contains("your-project-id")) {
                configured
            } else {
                FALLBACK_URL
            }
        }

    val anonKey: String
        get() {
            val configured = BuildConfig.SUPABASE_ANON_KEY.trim()
            return if (configured.isNotBlank() && configured != "your-supabase-anon-key") {
                configured
            } else {
                FALLBACK_ANON_KEY
            }
        }

    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.isNotBlank()

    fun restUrl(path: String): String = "$url/rest/v1/${path.trimStart('/')}"
    fun authUrl(path: String): String = "$url/auth/v1/${path.trimStart('/')}"
    fun functionsUrl(path: String): String = "$url/functions/v1/api/${path.trimStart('/')}"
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
