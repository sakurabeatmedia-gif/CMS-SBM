package com.example.core.network

import com.example.core.auth.SessionManager
import com.example.core.auth.StoredAuthSession
import com.example.core.config.SupabaseConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject

data class RealtimeEvent(
    val table: String,
    val eventType: String,
    val timestampMs: Long = System.currentTimeMillis()
)

class SupabaseException(message: String, val code: Int = 0) : Exception(message)

class SupabaseClient(private val sessionManager: SessionManager) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    private val _realtimeConnected = MutableStateFlow(false)
    val realtimeConnected: StateFlow<Boolean> = _realtimeConnected.asStateFlow()

    private val _realtimeEvents = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 32)
    val realtimeEvents: SharedFlow<RealtimeEvent> = _realtimeEvents.asSharedFlow()

    private fun requireConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseException(
                "Supabase is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }
    }

    // -------------------------------------------------------------------------
    // Authentication (/auth/v1/*)
    // -------------------------------------------------------------------------
    suspend fun signInWithPassword(email: String, password: String): StoredAuthSession =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
            val req = Request.Builder()
                .url(SupabaseConfig.authUrl("token?grant_type=password"))
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val bodyStr = executeOrThrow(req)
            val json = JSONObject(bodyStr)
            val user = json.optJSONObject("user")
            val session = StoredAuthSession(
                accessToken = json.optString("access_token"),
                refreshToken = json.optString("refresh_token"),
                expiresAtSec = json.optLong("expires_at", System.currentTimeMillis() / 1000 + 3600),
                userId = user?.optString("id").orEmpty(),
                email = user?.optString("email").orEmpty()
            )
            if (!session.isPresent) throw SupabaseException("Invalid auth response from Supabase.")
            sessionManager.saveSession(session)
            session
        }

    suspend fun refreshSessionIfNeeded(force: Boolean = false): StoredAuthSession =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val current = sessionManager.getSession()
            if (!current.isPresent) throw SupabaseException("Not authenticated.", 401)
            val nowSec = System.currentTimeMillis() / 1000
            if (!force && current.expiresAtSec > nowSec + 60) {
                return@withContext current
            }
            if (current.refreshToken.isBlank()) {
                sessionManager.clearSession()
                throw SupabaseException("Session expired. Please sign in again.", 401)
            }
            val payload = JSONObject().put("refresh_token", current.refreshToken)
            val req = Request.Builder()
                .url(SupabaseConfig.authUrl("token?grant_type=refresh_token"))
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val bodyStr = executeOrThrow(req)
            val json = JSONObject(bodyStr)
            val user = json.optJSONObject("user")
            val updated = StoredAuthSession(
                accessToken = json.optString("access_token"),
                refreshToken = json.optString("refresh_token", current.refreshToken),
                expiresAtSec = json.optLong("expires_at", nowSec + 3600),
                userId = user?.optString("id")?.ifBlank { current.userId } ?: current.userId,
                email = user?.optString("email")?.ifBlank { current.email } ?: current.email
            )
            sessionManager.saveSession(updated)
            updated
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val current = sessionManager.getSession()
        if (SupabaseConfig.isConfigured && current.accessToken.isNotBlank()) {
            runCatching {
                val req = Request.Builder()
                    .url(SupabaseConfig.authUrl("logout"))
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Authorization", "Bearer ${current.accessToken}")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().close()
            }
        }
        disconnectRealtime()
        sessionManager.clearSession()
    }

    suspend fun sendPasswordRecovery(email: String) = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = JSONObject().put("email", email.trim())
        val req = Request.Builder()
            .url(SupabaseConfig.authUrl("recover"))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeOrThrow(req)
        Unit
    }

    suspend fun updatePassword(newPassword: String) = withContext(Dispatchers.IO) {
        val session = refreshSessionIfNeeded()
        val payload = JSONObject().put("password", newPassword)
        val req = Request.Builder()
            .url(SupabaseConfig.authUrl("user"))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .addHeader("Content-Type", "application/json")
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeOrThrow(req)
        Unit
    }

    // -------------------------------------------------------------------------
    // PostgREST CRUD (/rest/v1/*)
    // -------------------------------------------------------------------------
    suspend fun getArray(tableAndQuery: String): JSONArray = withContext(Dispatchers.IO) {
        val body = authorizedRestCall("GET", tableAndQuery, null)
        if (body.isBlank()) JSONArray() else JSONArray(body)
    }

    suspend fun getCount(table: String, filterQuery: String = ""): Int = withContext(Dispatchers.IO) {
        requireConfigured()
        val session = refreshSessionIfNeeded()
        val query = if (filterQuery.isBlank()) "$table?select=id" else "$table?select=id&$filterQuery"
        val req = Request.Builder()
            .url(SupabaseConfig.restUrl(query))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .addHeader("Prefer", "count=exact")
            .addHeader("Range", "0-0")
            .head()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 416) {
                throw SupabaseException(parseError(resp), resp.code)
            }
            val contentRange = resp.header("Content-Range") ?: return@use 0
            val totalPart = contentRange.substringAfter("/", "0")
            totalPart.toIntOrNull() ?: 0
        }
    }

    suspend fun insertObject(table: String, payload: JSONObject, upsertOnConflict: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val path = if (upsertOnConflict.isNullOrBlank()) table else "$table?on_conflict=$upsertOnConflict"
            val prefer = if (upsertOnConflict.isNullOrBlank()) {
                "return=representation"
            } else {
                "resolution=merge-duplicates,return=representation"
            }
            val body = authorizedRestCall("POST", path, payload.toString(), prefer)
            val arr = JSONArray(body)
            if (arr.length() > 0) arr.getJSONObject(0) else JSONObject()
        }

    suspend fun updateByQuery(tableAndFilter: String, payload: JSONObject): JSONArray =
        withContext(Dispatchers.IO) {
            val body = authorizedRestCall("PATCH", tableAndFilter, payload.toString(), "return=representation")
            if (body.isBlank()) JSONArray() else JSONArray(body)
        }

    suspend fun deleteByQuery(tableAndFilter: String) = withContext(Dispatchers.IO) {
        authorizedRestCall("DELETE", tableAndFilter, null, "return=minimal")
        Unit
    }

    suspend fun rpc(functionName: String, params: JSONObject = JSONObject()): String =
        withContext(Dispatchers.IO) {
            authorizedRestCall("POST", "rpc/$functionName", params.toString(), null)
        }

    // -------------------------------------------------------------------------
    // Storage (/storage/v1/object/*)
    // -------------------------------------------------------------------------
    suspend fun uploadStorageObject(
        bucket: String,
        objectPath: String,
        bytes: ByteArray,
        mimeType: String,
        upsert: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        requireConfigured()
        val session = refreshSessionIfNeeded()
        val cleanPath = objectPath.trimStart('/')
        val req = Request.Builder()
            .url(SupabaseConfig.storageUrl("object/$bucket/$cleanPath"))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .addHeader("x-upsert", upsert.toString())
            .addHeader("Content-Type", mimeType)
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        executeOrThrow(req)
        SupabaseConfig.publicStorageObjectUrl(bucket, cleanPath)
    }

    suspend fun deleteStorageObject(bucket: String, objectPath: String) = withContext(Dispatchers.IO) {
        requireConfigured()
        val session = refreshSessionIfNeeded()
        val cleanPath = objectPath.trimStart('/')
        val req = Request.Builder()
            .url(SupabaseConfig.storageUrl("object/$bucket/$cleanPath"))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .delete()
            .build()
        executeOrThrow(req)
        Unit
    }

    // -------------------------------------------------------------------------
    // Realtime (Phoenix WebSocket)
    // -------------------------------------------------------------------------
    fun connectRealtime(accessToken: String) {
        if (!SupabaseConfig.isConfigured || accessToken.isBlank()) return
        disconnectRealtime()
        val req = Request.Builder().url(SupabaseConfig.realtimeWebSocketUrl()).build()
        webSocket = httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _realtimeConnected.value = true
                val joinMsg = JSONObject()
                    .put("topic", "realtime:public")
                    .put("event", "phx_join")
                    .put(
                        "payload",
                        JSONObject().put(
                            "config",
                            JSONObject().put(
                                "postgres_changes",
                                JSONArray()
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "banners"))
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "site_settings"))
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "announcements"))
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "homepage_sections"))
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "novels"))
                                    .put(JSONObject().put("event", "*").put("schema", "public").put("table", "chapters"))
                            )
                        ).put("access_token", accessToken)
                    )
                    .put("ref", "1")
                webSocket.send(joinMsg.toString())

                heartbeatJob?.cancel()
                heartbeatJob = scope.launch {
                    var ref = 2
                    while (_realtimeConnected.value) {
                        delay(25_000)
                        val hb = JSONObject()
                            .put("topic", "phoenix")
                            .put("event", "heartbeat")
                            .put("payload", JSONObject())
                            .put("ref", (ref++).toString())
                        webSocket.send(hb.toString())
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val json = JSONObject(text)
                    if (json.optString("event") == "postgres_changes") {
                        val data = json.optJSONObject("payload")?.optJSONObject("data")
                        val table = data?.optString("table").orEmpty()
                        val type = data?.optString("type").orEmpty()
                        if (table.isNotBlank()) {
                            _realtimeEvents.tryEmit(RealtimeEvent(table = table, eventType = type))
                        }
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _realtimeConnected.value = false
                heartbeatJob?.cancel()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _realtimeConnected.value = false
                heartbeatJob?.cancel()
            }
        })
    }

    fun disconnectRealtime() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.close(1000, "CMS closing")
        webSocket = null
        _realtimeConnected.value = false
    }

    private suspend fun authorizedRestCall(
        method: String,
        path: String,
        jsonBody: String?,
        prefer: String? = null,
        retryOn401: Boolean = true
    ): String {
        requireConfigured()
        val session = refreshSessionIfNeeded()
        val builder = Request.Builder()
            .url(SupabaseConfig.restUrl(path))
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .addHeader("Content-Type", "application/json")
        if (!prefer.isNullOrBlank()) {
            builder.addHeader("Prefer", prefer)
        }
        val body = jsonBody?.toRequestBody(jsonMediaType)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(body ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch(body ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> builder.delete(body)
        }

        httpClient.newCall(builder.build()).execute().use { resp ->
            if (resp.code == 401 && retryOn401) {
                refreshSessionIfNeeded(force = true)
                return authorizedRestCall(method, path, jsonBody, prefer, retryOn401 = false)
            }
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(parseErrorText(text, resp.code), resp.code)
            }
            return text
        }
    }

    private fun executeOrThrow(request: Request): String {
        httpClient.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(parseErrorText(text, resp.code), resp.code)
            }
            return text
        }
    }

    private fun parseError(resp: Response): String =
        parseErrorText(resp.body?.string().orEmpty(), resp.code)

    private fun parseErrorText(body: String, code: Int): String {
        if (body.isBlank()) return "Supabase request failed (HTTP $code)."
        return runCatching {
            val json = JSONObject(body)
            json.optString("error_description").ifBlank {
                json.optString("message").ifBlank {
                    json.optString("msg").ifBlank {
                        json.optString("error").ifBlank { "HTTP $code: $body" }
                    }
                }
            }
        }.getOrDefault("HTTP $code: $body")
    }
}
