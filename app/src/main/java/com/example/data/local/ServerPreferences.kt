package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "netpulse_prefs")

enum class ThemeMode {
  SYSTEM,
  DARK,
  LIGHT,
}

data class ServerConfig(
  val serverUrl: String = "",
  val bearerToken: String = "",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
  val isConfigured: Boolean
    get() = serverUrl.isNotBlank() && bearerToken.isNotBlank()
}

class ServerPreferences(private val context: Context) {

  private object Keys {
    val SERVER_URL = stringPreferencesKey("server_url")
    val BEARER_TOKEN = stringPreferencesKey("bearer_token")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val serverConfigFlow: Flow<ServerConfig> =
    context.dataStore.data.map { prefs ->
      val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
      val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
      ServerConfig(
        serverUrl = prefs[Keys.SERVER_URL].orEmpty(),
        bearerToken = prefs[Keys.BEARER_TOKEN].orEmpty(),
        themeMode = themeMode,
      )
    }

  suspend fun saveConnection(serverUrl: String, bearerToken: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SERVER_URL] = serverUrl.trim().trimEnd('/')
      prefs[Keys.BEARER_TOKEN] = bearerToken.trim()
    }
  }

  suspend fun saveThemeMode(themeMode: ThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = themeMode.name }
  }
}
