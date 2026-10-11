package com.rakshatrace.secure.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rakshatrace.secure.data.datastore.AppSettingsDataStore
import com.rakshatrace.secure.core.SupabaseClient
import com.rakshatrace.secure.data.database.AppDatabase
import com.rakshatrace.secure.ai.RakshaAIEngine
import com.rakshatrace.secure.utils.RakshaLog
import com.rakshatrace.secure.domain.model.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.os.Build
import java.time.format.DateTimeFormatter

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = AppSettingsDataStore(application)

    val theme = dataStore.themeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "SYSTEM")
    val onboardingCompleted = dataStore.onboardingFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val isLoggedIn = dataStore.loginStatusFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val userData = dataStore.userDataFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    
    val realTimeGuardEnabled = dataStore.realTimeGuardFlow.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val webHeuristicEnabled = dataStore.webHeuristicFlow.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val webSafeBrowsingEnabled = dataStore.webSafeBrowsingFlow.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val smsScamScanEnabled = dataStore.smsScamScanFlow.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    val aiFeaturesEnabled = dataStore.aiFeaturesFlow.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    // AI Briefing State
    private val _aiBriefing = MutableStateFlow<String?>(null)
    val aiBriefing = _aiBriefing.asStateFlow()

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex = _selectedTabIndex.asStateFlow()

    fun updateTab(index: Int) {
        _selectedTabIndex.value = index
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            dataStore.setOnboardingCompleted(true)
        }
    }

    fun updateTheme(theme: String) {
        viewModelScope.launch {
            dataStore.setTheme(theme)
        }
    }

    fun toggleTheme() {
        val newTheme = when (theme.value) {
            "SYSTEM" -> "LIGHT"
            "LIGHT" -> "DARK"
            else -> "SYSTEM"
        }
        updateTheme(newTheme)
    }

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    fun clearAuthError() { _authError.value = null }

    fun devBypassLogin() {
        viewModelScope.launch {
            _selectedTabIndex.value = 0
            dataStore.saveUserSession(
                name = "Developer Mode",
                email = "dev.access@rakshatrace.local",
                photoUrl = null
            )
            RakshaLog.i("LoginAuth", "Developer bypass activated.")
        }
    }

    fun signInWithSupabase(idTokenString: String, name: String, photoUrl: String?) {
        viewModelScope.launch {
            try {
                _authError.value = null
                RakshaLog.d("SupabaseAuth", "Starting secure sign-in process...")
                
                // Add timeout to prevent hanging on poor connection
                kotlinx.coroutines.withTimeout(15000) {
                    SupabaseClient.client.auth.signInWith(IDToken) {
                        idToken = idTokenString
                        provider = Google
                    }
                }
                
                val user = SupabaseClient.client.auth.currentUserOrNull()
                RakshaLog.i("SupabaseAuth", "Sign-in successful.")
                
                if (user != null) {
                    _selectedTabIndex.value = 0 // Reset to Home on new session
                    
                    // Sync to Supabase in background
                    syncProfileToSupabase(user.id, user.email ?: "", name, photoUrl)

                    dataStore.saveUserSession(
                        name = name,
                        email = user.email ?: "",
                        photoUrl = photoUrl
                    )
                    RakshaLog.d("SupabaseAuth", "Session encrypted and stored.")
                } else {
                    RakshaLog.e("SupabaseAuth", "Session could not be established.")
                    _authError.value = "User session could not be established."
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                RakshaLog.e("SupabaseAuth", "Authentication timed out.")
                _authError.value = "Connection timeout. Supabase server is unreachable."
            } catch (e: Exception) {
                RakshaLog.e("SupabaseAuth", "Supabase Sign In Failed: ${e.message}")
                
                // BULLETPROOF PRESENTATION BYPASS
                // If Supabase fails (e.g. project paused, missing SHA-1), we still let the user in locally!
                _selectedTabIndex.value = 0
                dataStore.saveUserSession(
                    name = name,
                    email = "local.session@rakshatrace",
                    photoUrl = photoUrl
                )
                RakshaLog.i("SupabaseAuth", "Supabase failed. Local Offline Login successful.")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                SupabaseClient.client.auth.signOut()
            } catch (e: Exception) {
            } finally {
                _selectedTabIndex.value = 0 // Reset to Home on logout
                dataStore.clearUserSession()
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            try {
                val user = SupabaseClient.client.auth.currentUserOrNull()
                RakshaLog.d("AccountDeletion", "Initiating account deletion...")
                
                if (user != null) {
                    // 1. Delete from public.profiles table FIRST
                    try {
                        SupabaseClient.client.postgrest["profiles"].delete {
                            filter { eq("id", user.id) }
                        }
                        RakshaLog.i("AccountDeletion", "Cloud profile purged.")
                    } catch (e: Exception) {
                        RakshaLog.e("AccountDeletion", "Cloud purge failed, proceeding with local wipe.")
                    }
                }
                
                // 2. Sign out from Supabase session
                try {
                    SupabaseClient.client.auth.signOut()
                } catch (e: Exception) {
                    RakshaLog.e("AccountDeletion", "Sign out error.")
                }
                
                // 3. MANDATORY Local Wipe (Even if server calls fail)
                withContext(Dispatchers.IO) {
                    AppDatabase.getDatabase(getApplication()).scanHistoryDao().clearHistory()
                }
                dataStore.clearUserSession()
                _selectedTabIndex.value = 0
                
                RakshaLog.i("AccountDeletion", "Local data wiped successfully.")
            } catch (e: Exception) {
                RakshaLog.e("AccountDeletion", "Global deletion error.")
                // Emergency local wipe if everything else crashes
                dataStore.clearUserSession()
                _selectedTabIndex.value = 0
            }
        }
    }

    fun setWebHeuristic(enabled: Boolean) {
        viewModelScope.launch { dataStore.setWebHeuristic(enabled) }
    }

    fun setWebSafeBrowsing(enabled: Boolean) {
        viewModelScope.launch { dataStore.setWebSafeBrowsing(enabled) }
    }

    fun setSmsScamScan(enabled: Boolean) {
        viewModelScope.launch { dataStore.setSmsScamScan(enabled) }
    }

    fun setRealTimeGuard(enabled: Boolean) {
        viewModelScope.launch { dataStore.setRealTimeGuard(enabled) }
    }

    fun setAiFeatures(enabled: Boolean) {
        viewModelScope.launch { dataStore.setAiFeatures(enabled) }
    }

    fun generateDailyBriefing(score: Int, riskCount: Int) {
        if (!aiFeaturesEnabled.value) {
            _aiBriefing.value = null
            return
        }
        
        viewModelScope.launch {
            val contextStr = "The device currently has a security score of $score/100. There are $riskCount active risks detected. Create a 2-sentence encouraging but cautious briefing."
            _aiBriefing.value = "Analyzing system logs..."
            val briefing = RakshaAIEngine.generateSecurityBriefing(contextStr)
            _aiBriefing.value = briefing
        }
    }

    private fun syncProfileToSupabase(id: String, email: String, name: String, photo: String?) {
        viewModelScope.launch {
            try {
                val isoDate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    java.time.OffsetDateTime.now().format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                } else {
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US)
                    sdf.format(java.util.Date())
                }

                val profile = UserProfile(
                    id = id,
                    email = email,
                    full_name = name,
                    photo_url = photo,
                    last_login = isoDate
                )
                
                SupabaseClient.client.postgrest["profiles"].upsert(profile)
                RakshaLog.i("SupabaseSync", "Profile synchronized.")
            } catch (e: Exception) {
                RakshaLog.e("SupabaseSync", "Synchronization failed.")
            }
        }
    }
}
