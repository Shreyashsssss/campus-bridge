package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "campus_bridge_session")

data class SessionState(
    val userId: String? = null,
    val hasSeenOnboarding: Boolean = false
)

class SessionPreferences(private val context: Context) {
    private val keyUserId = stringPreferencesKey("active_user_id")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")

    val sessionFlow: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        SessionState(
            userId = prefs[keyUserId],
            hasSeenOnboarding = prefs[keyOnboardingDone] ?: false
        )
    }

    suspend fun saveSignedInUser(userId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyUserId] = userId
        }
    }

    suspend fun markOnboardingSeen() {
        context.sessionDataStore.edit { prefs ->
            prefs[keyOnboardingDone] = true
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(keyUserId)
        }
    }
}
