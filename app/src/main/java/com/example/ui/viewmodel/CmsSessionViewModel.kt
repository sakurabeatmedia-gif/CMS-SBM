package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.auth.SessionManager
import com.example.core.config.SupabaseConfig
import com.example.core.network.SupabaseClient
import com.example.data.repository.CmsContentRepository
import com.example.data.repository.CmsControlRepository
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.SiteSettings
import com.example.domain.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data class Unauthenticated(val message: String? = null) : AuthUiState
    data class Authenticated(
        val profile: UserProfile,
        val permissions: Set<String>
    ) : AuthUiState {
        fun hasPermission(slug: String): Boolean =
            profile.roleSlug == "super_admin" || slug in permissions
    }
}

class CmsSessionViewModel(application: Application) : AndroidViewModel(application) {
    val sessionManager = SessionManager(application.applicationContext)
    val supabaseClient = SupabaseClient(sessionManager)
    val controlRepo = CmsControlRepository(supabaseClient, sessionManager)
    val contentRepo = CmsContentRepository(supabaseClient, controlRepo)

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _siteSettings = MutableStateFlow(SiteSettings())
    val siteSettings: StateFlow<SiteSettings> = _siteSettings.asStateFlow()

    private val _darkModeOverride = MutableStateFlow<Boolean?>(null)
    val darkModeOverride: StateFlow<Boolean?> = _darkModeOverride.asStateFlow()

    val realtimeConnected: StateFlow<Boolean> = supabaseClient.realtimeConnected

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _searchResults = MutableStateFlow<List<GlobalSearchResult>>(emptyList())
    val searchResults: StateFlow<List<GlobalSearchResult>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            sessionManager.darkModeFlow.collect { _darkModeOverride.value = it }
        }
        viewModelScope.launch {
            supabaseClient.realtimeEvents.collect { evt ->
                _toastMessages.tryEmit("Live sync: ${evt.table} (${evt.eventType})")
            }
        }
        checkExistingSession()
    }

    fun checkExistingSession() {
        viewModelScope.launch {
            if (!SupabaseConfig.isConfigured) {
                _authState.value = AuthUiState.Unauthenticated(null)
                return@launch
            }
            _authState.value = AuthUiState.Checking
            runCatching {
                controlRepo.restoreSession()
            }.onSuccess { result ->
                if (result == null) {
                    _authState.value = AuthUiState.Unauthenticated(null)
                } else {
                    _authState.value = AuthUiState.Authenticated(result.first, result.second)
                    refreshGlobalSettings()
                }
            }.onFailure { err ->
                _authState.value = AuthUiState.Unauthenticated(err.message)
            }
        }
    }

    /** Masuk sebagai pemilik: Nama + Kata Sandi (tanpa email). */
    fun signIn(name: String, password: String) {
        if (name.isBlank() || password.isBlank()) {
            _toastMessages.tryEmit("Nama dan kata sandi wajib diisi.")
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            runCatching {
                controlRepo.signInAsOwner(name, password)
            }.onSuccess { (profile, perms) ->
                _authState.value = AuthUiState.Authenticated(profile, perms)
                refreshGlobalSettings()
                _toastMessages.tryEmit("Selamat datang, ${profile.displayName}")
            }.onFailure { err ->
                _authState.value = AuthUiState.Unauthenticated(err.message ?: "Sign in failed.")
            }
            _authBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            controlRepo.signOut()
            _authState.value = AuthUiState.Unauthenticated(null)
        }
    }

    fun toggleDarkMode(currentDark: Boolean) {
        viewModelScope.launch {
            sessionManager.setDarkMode(!currentDark)
        }
    }

    fun notify(msg: String) {
        _toastMessages.tryEmit(msg)
    }

    /** Pengaturan situs adalah konstanta (tidak ada tabel site_settings di Nara Novel). */
    fun refreshGlobalSettings() {
        _siteSettings.value = SiteSettings(siteName = "Nara Novel", configVersion = 1)
    }

    fun updateCachedSettings(settings: SiteSettings) {
        _siteSettings.value = settings
    }

    fun performGlobalSearch(query: String, routeMap: Map<String, String>) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _searchResults.value = emptyList()
            _searchLoading.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(250)
            _searchLoading.value = true
            runCatching { contentRepo.globalSearch(query, routeMap) }
                .onSuccess { _searchResults.value = it }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Search failed") }
            _searchLoading.value = false
        }
    }

    override fun onCleared() {
        supabaseClient.disconnectRealtime()
        super.onCleared()
    }
}
