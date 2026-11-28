package `in`.tapsaath.data

import `in`.tapsaath.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One process-local session shared by Activity and floating service. Never persisted. */
object SessionStore {
    private val mutable = MutableStateFlow<GuidanceSession?>(null)
    val session = mutable.asStateFlow()
    val overlayActive = MutableStateFlow(false)
    val speechEnabled = MutableStateFlow(true)
    var recognitionLocale = "hi-IN"
    var userTask = ""
    var speechSpeed = 1f
    var language = Language.HINGLISH
    fun start(id: WorkflowId) { userTask=""; mutable.value = GuidanceSession(workflow = DemoWorkflowRepository.get(id), language = language) }
    fun useLiveContext() { mutable.update { it?.copy(mode=GuidanceMode.LIVE) } }
    fun send(command: Command) { mutable.update { it?.let { session -> GuidanceEngine.reduce(session, command) } } }
    fun close() { mutable.value = null }
}
