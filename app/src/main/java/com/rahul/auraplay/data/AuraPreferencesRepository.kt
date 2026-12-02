package com.rahul.auraplay.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.MessageDigest

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(name = "auraplay_prefs")

data class AuraUserPreferences(
    val themeMode: AuraThemeMode = AuraThemeMode.LIQUID_GLASS,
    val defaultDecoder: DecoderMode = DecoderMode.HW_PLUS,
    val seekStepSeconds: Int = 10,
    val backgroundPlayDefault: Boolean = false,
    val updateRepo: String = BuildConfig.GITHUB_REPO,
    val customBackdropPath: String = "",
    val adaptGlowToPhoto: Boolean = true,
    val adaptedGlowPrimaryArgb: Int = 0,
    val adaptedGlowSecondaryArgb: Int = 0
)

class AuraPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_DECODER = stringPreferencesKey("default_decoder")
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val BACKGROUND_PLAY_DEFAULT = booleanPreferencesKey("background_play_default")
        val UPDATE_REPO = stringPreferencesKey("update_repo")
        val CUSTOM_BACKDROP_PATH = stringPreferencesKey("custom_backdrop_path")
        val ADAPT_GLOW_TO_PHOTO = booleanPreferencesKey("adapt_glow_to_photo")
        val ADAPTED_GLOW_PRIMARY = intPreferencesKey("adapted_glow_primary")
        val ADAPTED_GLOW_SECONDARY = intPreferencesKey("adapted_glow_secondary")
        const val RESUME_PREFIX = "resume_pos_"
    }

    private val safePrefsFlow: Flow<Preferences> = context.auraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val userPreferences: Flow<AuraUserPreferences> = safePrefsFlow.map { prefs ->
        val savedRepo = prefs[Keys.UPDATE_REPO]?.trim().orEmpty()
        AuraUserPreferences(
            themeMode = AuraThemeMode.fromId(prefs[Keys.THEME_MODE]),
            defaultDecoder = DecoderMode.fromId(prefs[Keys.DEFAULT_DECODER]),
            seekStepSeconds = (prefs[Keys.SEEK_STEP_SECONDS] ?: 10).coerceIn(5, 30),
            backgroundPlayDefault = prefs[Keys.BACKGROUND_PLAY_DEFAULT] ?: false,
            updateRepo = if (savedRepo.isBlank() || savedRepo == "rahul/AuraPlay") {
                BuildConfig.GITHUB_REPO
            } else {
                savedRepo
            },
            customBackdropPath = prefs[Keys.CUSTOM_BACKDROP_PATH].orEmpty(),
            adaptGlowToPhoto = prefs[Keys.ADAPT_GLOW_TO_PHOTO] ?: true,
            adaptedGlowPrimaryArgb = prefs[Keys.ADAPTED_GLOW_PRIMARY] ?: 0,
            adaptedGlowSecondaryArgb = prefs[Keys.ADAPTED_GLOW_SECONDARY] ?: 0
        )
    }

    val themeMode: Flow<AuraThemeMode> = userPreferences.map { it.themeMode }

    val resumePositions: Flow<Map<String, Long>> = safePrefsFlow.map { prefs ->
        buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(Keys.RESUME_PREFIX) && value is Long && value > 0L) {
                    put(key.name.removePrefix(Keys.RESUME_PREFIX), value)
                }
            }
        }
    }

    suspend fun setThemeMode(mode: AuraThemeMode) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setDefaultDecoder(mode: DecoderMode) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_DECODER] = mode.id
        }
    }

    suspend fun setSeekStepSeconds(seconds: Int) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.SEEK_STEP_SECONDS] = seconds.coerceIn(5, 30)
        }
    }

    suspend fun setBackgroundPlayDefault(enabled: Boolean) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_PLAY_DEFAULT] = enabled
        }
    }

    suspend fun setUpdateRepo(repo: String) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.UPDATE_REPO] = repo.trim()
        }
    }

    suspend fun setCustomBackdrop(
        filePath: String,
        primaryGlowArgb: Int,
        secondaryGlowArgb: Int
    ) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BACKDROP_PATH] = filePath
            prefs[Keys.ADAPTED_GLOW_PRIMARY] = primaryGlowArgb
            prefs[Keys.ADAPTED_GLOW_SECONDARY] = secondaryGlowArgb
        }
    }

    suspend fun clearCustomBackdrop() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_BACKDROP_PATH)
            prefs.remove(Keys.ADAPTED_GLOW_PRIMARY)
            prefs.remove(Keys.ADAPTED_GLOW_SECONDARY)
        }
    }

    suspend fun setAdaptGlowToPhoto(enabled: Boolean) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.ADAPT_GLOW_TO_PHOTO] = enabled
        }
    }

    suspend fun saveResumePosition(uriString: String, positionMs: Long, durationMs: Long) {
        if (uriString.isBlank()) return
        val key = longPreferencesKey(Keys.RESUME_PREFIX + uriHashKey(uriString))
        context.auraDataStore.edit { prefs ->
            val finishedThreshold = if (durationMs > 10_000L) (durationMs * 0.96).toLong() else Long.MAX_VALUE
            if (positionMs < 2_000L || positionMs >= finishedThreshold) {
                prefs.remove(key)
            } else {
                prefs[key] = positionMs
            }
        }
    }

    suspend fun getResumePosition(uriString: String): Long {
        if (uriString.isBlank()) return 0L
        val key = longPreferencesKey(Keys.RESUME_PREFIX + uriHashKey(uriString))
        return safePrefsFlow.first()[key] ?: 0L
    }

    suspend fun clearAllResumePositions() {
        context.auraDataStore.edit { prefs ->
            val keysToRemove = prefs.asMap().keys.filter { it.name.startsWith(Keys.RESUME_PREFIX) }
            keysToRemove.forEach { prefs.remove(it) }
        }
    }

    companion object {
        fun uriHashKey(uriString: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray())
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
