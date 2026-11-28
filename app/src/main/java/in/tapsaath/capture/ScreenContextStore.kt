package `in`.tapsaath.capture

import `in`.tapsaath.ai.VisionGuide
import kotlinx.coroutines.flow.MutableStateFlow

object ScreenContextStore {
    val sharing=MutableStateFlow(false)
    val busy=MutableStateFlow(false)
    val overlayHidden=MutableStateFlow(false)
    val guide=MutableStateFlow<VisionGuide?>(null)
    val error=MutableStateFlow<String?>(null)
    val repeats=MutableStateFlow(0)
    val stopRequests=MutableStateFlow(0)
    val requests=MutableStateFlow(0)
    var question: String?=null
    fun request(question: String?=null) {
        if(!sharing.value||busy.value)return
        if(`in`.tapsaath.data.SessionStore.session.value?.state==`in`.tapsaath.domain.AssistantState.PAUSED){error.value="GUIDANCE_PAUSED";return}
        this.question=question
        requests.value++
    }
    fun reset(){sharing.value=false;busy.value=false;overlayHidden.value=false;guide.value=null;question=null}
}
