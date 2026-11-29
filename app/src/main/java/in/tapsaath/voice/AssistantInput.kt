package `in`.tapsaath.voice
import `in`.tapsaath.capture.ScreenContextStore
import `in`.tapsaath.data.SessionStore
import `in`.tapsaath.domain.*
object AssistantInput {
    fun handle(text:String):Boolean {
        val session=SessionStore.session.value
        val command=VoiceCommandParser.command(text)
        if(command==Command.STOP || command==Command.COMPLETE){
            if(session!=null)SessionStore.send(command)
            ScreenContextStore.stopRequests.value++
            return true
        }
        if(session?.state==AssistantState.PAUSED && command!=Command.RESUME)return true
        if(ScreenContextStore.sharing.value && text.lowercase().trim().trimEnd('?','।') in listOf("ab kya karun","अब क्या करूं","अब क्या करूँ","what now","what next","now what","what should i do next")){
            ScreenContextStore.request(text);return true
        }
        if(session==null || session.terminal){
            if(command!=null){
                if(!ScreenContextStore.sharing.value)return false
                if(command==Command.REPEAT){ScreenContextStore.repeats.value++;return true}
                if(command==Command.PAUSE){SessionStore.start(WorkflowId.UNDERSTAND);SessionStore.send(Command.PAUSE);return true}
                ScreenContextStore.request(text);return true
            }
            // Without a shared screen only the named demos exist; never swap another request for a demo.
            val task=VoiceCommandParser.task(text)
            if(task==null && !ScreenContextStore.sharing.value)return false
            SessionStore.start(task?:WorkflowId.UNDERSTAND)
            SessionStore.userTask=text.take(600)
            if(ScreenContextStore.sharing.value)ScreenContextStore.request()
            return true
        }
        when {
            command==Command.REPEAT && ScreenContextStore.sharing.value -> ScreenContextStore.repeats.value++
            command==Command.NEXT && ScreenContextStore.sharing.value -> ScreenContextStore.request()
            command!=null -> SessionStore.send(command)
            ScreenContextStore.sharing.value -> ScreenContextStore.request(text)
            else -> SessionStore.send(Command.CLARIFY)
        }
        return true
    }
}
