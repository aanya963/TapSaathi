package `in`.tapsaath.voice
import kotlinx.coroutines.flow.MutableStateFlow
/** Main-thread ledger prevents the wake recognizer from hearing the app's TTS. */
object AudioActivity {
    // Main-thread handoff: release local wake AudioRecord before platform ASR starts.
    var releaseWakeInput: (() -> Unit)? = null
    private val speakers=mutableSetOf<String>()
    private val recorders=mutableSetOf<String>()
    val recording=MutableStateFlow(false)
    fun setRecording(owner:String,active:Boolean){if(active)recorders.add(owner)else recorders.remove(owner);recording.value=recorders.isNotEmpty()}
    val speaking=MutableStateFlow(false)
    fun set(owner:String,active:Boolean){if(active)speakers.add(owner) else speakers.remove(owner);speaking.value=speakers.isNotEmpty()}
}
