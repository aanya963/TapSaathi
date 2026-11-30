package `in`.tapsaath.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import `in`.tapsaath.data.*
import `in`.tapsaath.domain.*

class TapSaathViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = SettingsRepository(application)
    val language = settings.language.stateIn(viewModelScope, SharingStarted.Eagerly, Language.HINGLISH)
    val session = SessionStore.session
    private val mutableSettingsError = MutableStateFlow(false)
    val settingsError = mutableSettingsError.asStateFlow()
    val recognitionLocale = settings.recognitionLocale
        .onEach { SessionStore.recognitionLocale = it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionStore.recognitionLocale)
    fun setRecognitionLocale(locale: String) {
        SessionStore.recognitionLocale = locale
        viewModelScope.launch {
            try { settings.setRecognitionLocale(locale); mutableSettingsError.value = false }
            catch (_: java.io.IOException) { mutableSettingsError.value = true }
        }
    }
    fun start(id: WorkflowId) { SessionStore.language = language.value; SessionStore.start(id) }
    fun send(command: Command) { SessionStore.send(command) }
    fun close() { SessionStore.close() }
    fun setLanguage(language: Language) {
        viewModelScope.launch {
            try { settings.setLanguage(language); mutableSettingsError.value = false }
            catch (_: java.io.IOException) { mutableSettingsError.value = true }
        }
    }
}
