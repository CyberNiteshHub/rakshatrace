package com.rakshatrace.secure.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppSettingsDataStore(private val context: Context) {
    
    companion object {
        val THEME_KEY = stringPreferencesKey("theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_done")
        
        // User Session Keys
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHOTO = stringPreferencesKey("user_photo")
        
        // Protection Settings
        val REAL_TIME_GUARD_ENABLED = booleanPreferencesKey("real_time_guard")
        val WEB_HEURISTIC_ENABLED = booleanPreferencesKey("web_heuristic")
        val WEB_SAFE_BROWSING_ENABLED = booleanPreferencesKey("web_safe_browsing")
        val SMS_SCAM_SCAN_ENABLED = booleanPreferencesKey("sms_scam_scan")
        val AI_FEATURES_ENABLED = booleanPreferencesKey("ai_features_enabled")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
    }

    val themeFlow: Flow<String> = context.dataStore.data.map { it[THEME_KEY] ?: "SYSTEM" }
    val onboardingFlow: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }
    val loginStatusFlow: Flow<Boolean> = context.dataStore.data.map { it[IS_LOGGED_IN] ?: false }
    
    val realTimeGuardFlow: Flow<Boolean> = context.dataStore.data.map { it[REAL_TIME_GUARD_ENABLED] ?: true }
    val webHeuristicFlow: Flow<Boolean> = context.dataStore.data.map { it[WEB_HEURISTIC_ENABLED] ?: true }
    val webSafeBrowsingFlow: Flow<Boolean> = context.dataStore.data.map { it[WEB_SAFE_BROWSING_ENABLED] ?: true }
    val smsScamScanFlow: Flow<Boolean> = context.dataStore.data.map { it[SMS_SCAM_SCAN_ENABLED] ?: true }
    val aiFeaturesFlow: Flow<Boolean> = context.dataStore.data.map { it[AI_FEATURES_ENABLED] ?: true }
    val lockedPackagesFlow: Flow<Set<String>> = context.dataStore.data.map { it[LOCKED_PACKAGES] ?: emptySet() }

    val userDataFlow: Flow<UserData> = context.dataStore.data.map { prefs ->
        UserData(
            name = prefs[USER_NAME] ?: "Guest User",
            email = prefs[USER_EMAIL] ?: "",
            photoUrl = prefs[USER_PHOTO] ?: ""
        )
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[THEME_KEY] = theme }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveUserSession(name: String, email: String, photoUrl: String?) {
        context.dataStore.edit { prefs ->
            prefs[IS_LOGGED_IN] = true
            prefs[USER_NAME] = name
            prefs[USER_EMAIL] = email
            prefs[USER_PHOTO] = photoUrl ?: ""
        }
    }

    suspend fun clearUserSession() {
        context.dataStore.edit { prefs ->
            prefs[IS_LOGGED_IN] = false
            prefs.remove(USER_NAME)
            prefs.remove(USER_EMAIL)
            prefs.remove(USER_PHOTO)
        }
    }

    suspend fun setWebHeuristic(enabled: Boolean) {
        context.dataStore.edit { it[WEB_HEURISTIC_ENABLED] = enabled }
    }

    suspend fun setWebSafeBrowsing(enabled: Boolean) {
        context.dataStore.edit { it[WEB_SAFE_BROWSING_ENABLED] = enabled }
    }

    suspend fun setSmsScamScan(enabled: Boolean) {
        context.dataStore.edit { it[SMS_SCAM_SCAN_ENABLED] = enabled }
    }

    suspend fun setRealTimeGuard(enabled: Boolean) {
        context.dataStore.edit { it[REAL_TIME_GUARD_ENABLED] = enabled }
    }

    suspend fun setAiFeatures(enabled: Boolean) {
        context.dataStore.edit { it[AI_FEATURES_ENABLED] = enabled }
    }

    suspend fun setLockedPackages(packages: Set<String>) {
        context.dataStore.edit { it[LOCKED_PACKAGES] = packages }
    }

    suspend fun togglePackageLock(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[LOCKED_PACKAGES] ?: emptySet()
            if (current.contains(packageName)) {
                prefs[LOCKED_PACKAGES] = current - packageName
            } else {
                prefs[LOCKED_PACKAGES] = current + packageName
            }
        }
    }
}

data class UserData(val name: String, val email: String, val photoUrl: String)
