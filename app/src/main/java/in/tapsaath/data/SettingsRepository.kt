package `in`.tapsaath.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.emptyPreferences
import `in`.tapsaath.domain.Language

private val Context.settingsStore by preferencesDataStore(name = "settings")

fun recognitionLocaleOrDefault(saved: String?): String = if (saved == "en-IN") "en-IN" else "hi-IN"

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore
    private val languageKey = stringPreferencesKey("language")
    private val recognitionKey = stringPreferencesKey("recognition_locale")
    val recognitionLocale = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences -> recognitionLocaleOrDefault(preferences[recognitionKey]) }
    suspend fun setRecognitionLocale(locale: String) { store.edit { it[recognitionKey] = recognitionLocaleOrDefault(locale) } }
    val language = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences -> Language.entries.firstOrNull { it.name == preferences[languageKey] } ?: Language.HINGLISH }
    suspend fun setLanguage(language: Language) { store.edit { it[languageKey] = language.name } }
}
