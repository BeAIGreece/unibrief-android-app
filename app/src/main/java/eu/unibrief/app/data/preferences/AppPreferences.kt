package eu.unibrief.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * App-wide preferences backed by SharedPreferences.
 *
 * SharedPreferences (rather than DataStore) is deliberate here: the
 * WorkManager worker and the home-screen widget need synchronous reads
 * without a coroutine DataStore scope, and the values are tiny flags.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun languageFlow(): Flow<AppLanguage> = prefFlow(KEY_LANGUAGE, AppLanguage.Local)

    fun notificationsFlow(): Flow<Boolean> = prefFlow<Boolean>(KEY_NOTIFICATIONS, false)

    fun backgroundRefreshFlow(): Flow<Boolean> = prefFlow<Boolean>(KEY_BACKGROUND_REFRESH, true)

    fun readerFontSizeFlow(): Flow<Int> = intPrefFlow(KEY_READER_FONT_SIZE, DEFAULT_READER_FONT_SIZE)

    fun isEnglishPreferred(): Boolean = language == AppLanguage.English

    fun notificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS, false)

    fun backgroundRefreshEnabled(): Boolean = prefs.getBoolean(KEY_BACKGROUND_REFRESH, true)

    fun readerFontSize(): Int = prefs.getInt(KEY_READER_FONT_SIZE, DEFAULT_READER_FONT_SIZE)

    var language: AppLanguage
        get() = runCatching { AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.Local.name) ?: AppLanguage.Local.name) }
            .getOrDefault(AppLanguage.Local)
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.name).apply()
        }

    var notificationsEnabledSetting: Boolean
        get() = notificationsEnabled()
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()
        }

    var backgroundRefreshEnabledSetting: Boolean
        get() = backgroundRefreshEnabled()
        set(value) {
            prefs.edit().putBoolean(KEY_BACKGROUND_REFRESH, value).apply()
        }

    var readerFontSizeSetting: Int
        get() = readerFontSize()
        set(value) {
            prefs.edit().putInt(KEY_READER_FONT_SIZE, value.coerceIn(MIN_READER_FONT_SIZE, MAX_READER_FONT_SIZE)).apply()
        }

    private inline fun <reified T> prefFlow(key: String, default: T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == key || changedKey == null) {
                @Suppress("UNCHECKED_CAST")
                trySend(readValue(key, default) as T)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(readValue(key, default))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    private fun intPrefFlow(key: String, default: Int): Flow<Int> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == key || changedKey == null) {
                trySend(prefs.getInt(key, default))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(prefs.getInt(key, default))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    @Suppress("UNCHECKED_CAST")
    private fun <T> readValue(key: String, default: T): T {
        return when (default) {
            is AppLanguage -> runCatching {
                AppLanguage.valueOf(prefs.getString(key, default.name) ?: default.name)
            }.getOrDefault(default)
            is Boolean -> prefs.getBoolean(key, default)
            is Int -> prefs.getInt(key, default)
            else -> default
        } as T
    }

    companion object {
        private const val PREFS_NAME = "unibrief_preferences"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_BACKGROUND_REFRESH = "background_refresh_enabled"
        private const val KEY_READER_FONT_SIZE = "reader_font_size"

        const val DEFAULT_READER_FONT_SIZE = 100
        const val MIN_READER_FONT_SIZE = 80
        const val MAX_READER_FONT_SIZE = 150
        const val READER_FONT_STEP = 10
    }
}

enum class AppLanguage {
    Local,
    English
}
