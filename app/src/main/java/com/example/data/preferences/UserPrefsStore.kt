package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dardeshDataStore by preferencesDataStore(name = "dardesh_prefs")

data class ClientPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val darkMode: Boolean = true,
    val ignoredUids: Set<String> = emptySet(),
    val recentRoomIds: Set<String> = emptySet(),
)

class UserPrefsStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val IGNORED_UIDS = stringSetPreferencesKey("ignored_uids")
        val RECENT_ROOM_IDS = stringSetPreferencesKey("recent_room_ids")
    }

    val preferencesFlow: Flow<ClientPreferences> = context.dardeshDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.EN.code
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.EN
        ClientPreferences(
            language = lang,
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            ignoredUids = prefs[Keys.IGNORED_UIDS] ?: emptySet(),
            recentRoomIds = prefs[Keys.RECENT_ROOM_IDS] ?: emptySet(),
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dardeshDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dardeshDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun toggleIgnoreUser(targetUid: String) {
        context.dardeshDataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_UIDS] ?: emptySet()
            prefs[Keys.IGNORED_UIDS] = if (targetUid in current) current - targetUid else current + targetUid
        }
    }

    suspend fun addRecentRoom(roomId: String) {
        context.dardeshDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_ROOM_IDS] ?: emptySet()
            prefs[Keys.RECENT_ROOM_IDS] = (current + roomId).take(20).toSet()
        }
    }
}
