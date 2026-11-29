package `in`.tapsaath.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.*
import android.speech.tts.*
import androidx.compose.runtime.*
import `in`.tapsaath.R
import java.util.Locale

class VoiceController(private val context: Context, private val result: (String) -> Boolean) {
    var status by mutableStateOf(R.string.voice_ready); private set
    var listening by mutableStateOf(false); private set
    var transcript by mutableStateOf(""); private set
    var audioLevel by mutableFloatStateOf(0f); private set
    var hasAudioLevels by mutableStateOf(false); private set
    var recognitionLocale by mutableStateOf("hi-IN")
    var enabled by mutableStateOf(true)
    var speed by mutableFloatStateOf(1f)
    var onListeningChanged: ((Boolean) -> Unit)? = null
    /** Called once a listen attempt ends, with the final status and whatever was heard. */
    var onOutcome: ((Int, String) -> Unit)? = null
    private fun finished() { onOutcome?.invoke(status, transcript) }
    private val owner=java.util.UUID.randomUUID().toString()
    private var recognizer: SpeechRecognizer? = null
    private var pending: String? = null
    private var ready = false
    private var closed = false
    private val main = Handler(Looper.getMainLooper())
    private var generation = 0
    private var timeout: Runnable? = null
    private val tts = TextToSpeech(context) { code ->
        ready = code == TextToSpeech.SUCCESS
        if (!ready && !closed) status = R.string.voice_no_tts
        if (ready && !closed) main.post { pending?.let { text -> pending = null; speak(text) } }
    }
    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { main.post { if (!closed && id == generation.toString()) { status = R.string.voice_speaking; AudioActivity.set(owner,true) } } }
            override fun onDone(id: String?) { main.post { if (!closed && id == generation.toString()) { status = R.string.voice_ready; AudioActivity.set(owner,false) } } }
            @Deprecated("Legacy callback") override fun onError(id: String?) { main.post { if (!closed && id == generation.toString()) { status = R.string.voice_no_tts; AudioActivity.set(owner,false) } } }
        })
    }
    fun speak(text: String) {
        if (!enabled || closed) return
        cancelRecognition()
        if (!ready) { pending = text; status = R.string.voice_no_tts; return }
        // Speak Hindi-script resources even when the displayed guidance is Roman Hinglish.
        if (tts.setLanguage(Locale.forLanguageTag("hi-IN")) < TextToSpeech.LANG_AVAILABLE) {
            status = R.string.voice_no_hindi; return
        }
        generation++
        tts.setSpeechRate(speed)
        AudioActivity.set(owner,true)
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, generation.toString()) == TextToSpeech.ERROR) { status = R.string.voice_no_tts; AudioActivity.set(owner,false) }
    }
    fun listen() {
        if (closed || listening) return
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) { status = R.string.voice_no_recognizer; transcript=""; finished(); return }
        transcript="";audioLevel=0f;hasAudioLevels=false
        AudioActivity.releaseWakeInput?.invoke()
        val current = ++generation
        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = R.string.voice_listening }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                if(current!=generation || closed)return
                hasAudioLevels=true
                audioLevel=((rmsdB+2f)/12f).coerceIn(0f,1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status = R.string.voice_processing }
            override fun onPartialResults(partialResults: Bundle?) {
                if(current!=generation || closed)return
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { transcript=it.take(600) }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                if (current != generation || closed) return
                cancelRecognition()
                status = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> R.string.voice_audio_error
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> R.string.voice_busy
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.voice_no_speech
                    SpeechRecognizer.ERROR_NO_MATCH -> R.string.voice_no_match
                    SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> R.string.voice_service_error
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.voice_denied
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> R.string.voice_no_hindi
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> R.string.voice_network
                    else -> R.string.voice_retry
                }
                finished()
            }
            override fun onResults(results: Bundle?) {
                if (current != generation || closed) return
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                cancelRecognition()
                status = R.string.voice_ready
                transcript=text?.take(600).orEmpty()
                if (text.isNullOrBlank()) status = R.string.voice_retry else if (!result(text)) status = R.string.voice_unknown
                finished()
            }
        })
        AudioActivity.setRecording(owner,true)
        listening = true
        onListeningChanged?.invoke(true)
        status = R.string.voice_listening
        try {
            sr.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, recognitionLocale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
            timeout = Runnable { if (listening) { stop(); status = R.string.voice_no_speech; finished() } }.also { main.postDelayed(it, 20000) }
        } catch (_: SecurityException) { cancelRecognition(); status = R.string.voice_denied; finished() }
        catch (_: RuntimeException) { cancelRecognition(); status = R.string.voice_retry; finished() }
    }
    fun message(id: Int) { status = id }
    private fun cancelRecognition() {
        timeout?.let(main::removeCallbacks); timeout = null
        AudioActivity.setRecording(owner,false)
        listening = false
        onListeningChanged?.invoke(false)
        recognizer?.cancel(); recognizer?.destroy(); recognizer = null
    }
    fun stop() { pending = null; generation++; cancelRecognition(); tts.stop(); AudioActivity.set(owner,false); status = R.string.voice_ready }
    fun close() { stop(); closed = true; tts.shutdown(); main.removeCallbacksAndMessages(null) }
}
