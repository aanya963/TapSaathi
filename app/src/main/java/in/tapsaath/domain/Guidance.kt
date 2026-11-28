package `in`.tapsaath.domain

import java.util.UUID

enum class Language(val tag: String) { HINDI("hi"), HINGLISH("en") }
enum class AssistantState { IDLE, WAITING_FOR_USER_ACTION, NEEDS_CLARIFICATION, PAUSED, COMPLETED, CANCELLED }
enum class GuidanceMode { DEMO, LIVE }
enum class PermissionState { NOT_REQUIRED }
enum class Command { REPEAT, PAUSE, RESUME, NEXT, PREVIOUS, STOP, COMPLETE, CLARIFY, DISMISS_CLARIFICATION }
enum class WorkflowId { PHOTO, TEXT_SIZE, UNDERSTAND }

// Stable content keys keep Android resources and language out of the reducer.
data class Step(val instruction: String, val observation: String, val clarification: String)
data class Workflow(val id: WorkflowId, val title: String, val steps: List<Step>) {
    init { require(steps.isNotEmpty()) }
}
data class GuidanceSession(
    val id: String = UUID.randomUUID().toString(),
    val workflow: Workflow,
    val language: Language,
    val stepIndex: Int = 0,
    val mode: GuidanceMode = GuidanceMode.DEMO,
    val taskConfirmedByUser: Boolean = false,
    val state: AssistantState = AssistantState.WAITING_FOR_USER_ACTION,
    val currentObservation: String = workflow.steps.first().observation,
    val previousObservation: String? = null,
    val lastInstruction: String = workflow.steps.first().instruction,
    val permission: PermissionState = PermissionState.NOT_REQUIRED,
    val manuallyConfirmedSteps: Set<Int> = emptySet(),
    val repeatCount: Int = 0,
) {
    val step: Step get() = workflow.steps[stepIndex]
    val terminal: Boolean get() = state == AssistantState.COMPLETED || state == AssistantState.CANCELLED
}

/** Pure reducer. NEXT means explicit confirmation of a simulated step, never screen evidence. */
object GuidanceEngine {
    fun reduce(session: GuidanceSession, command: Command): GuidanceSession {
        if (session.terminal) return session
        if (command == Command.COMPLETE) return session.copy(state = AssistantState.COMPLETED, taskConfirmedByUser = true)
        if (command == Command.STOP) return session.copy(state = AssistantState.CANCELLED)
        if (session.state == AssistantState.PAUSED) {
            return if (command == Command.RESUME) session.copy(state = AssistantState.WAITING_FOR_USER_ACTION)
            else session
        }
        return when (command) {
            Command.REPEAT -> session.copy(lastInstruction = session.step.instruction, repeatCount = session.repeatCount + 1)
            Command.PAUSE -> session.copy(state = AssistantState.PAUSED)
            Command.CLARIFY -> session.copy(state = AssistantState.NEEDS_CLARIFICATION)
            Command.DISMISS_CLARIFICATION -> session.copy(state = AssistantState.WAITING_FOR_USER_ACTION)
            Command.NEXT -> if (session.state != AssistantState.WAITING_FOR_USER_ACTION) session else {
                val confirmed = session.manuallyConfirmedSteps + session.stepIndex
                if (session.stepIndex == session.workflow.steps.lastIndex)
                    session.copy(state = AssistantState.COMPLETED, manuallyConfirmedSteps = confirmed, taskConfirmedByUser = true)
                else move(session, session.stepIndex + 1).copy(manuallyConfirmedSteps = confirmed)
            }
            Command.PREVIOUS -> if (session.state != AssistantState.WAITING_FOR_USER_ACTION || session.stepIndex == 0) session
                else move(session, session.stepIndex - 1).copy(
                    manuallyConfirmedSteps = session.manuallyConfirmedSteps.filter { it < session.stepIndex - 1 }.toSet())
            else -> session
        }
    }
    private fun move(session: GuidanceSession, index: Int) = session.copy(
        stepIndex = index,
        previousObservation = session.currentObservation,
        currentObservation = session.workflow.steps[index].observation,
        lastInstruction = session.workflow.steps[index].instruction,
        state = AssistantState.WAITING_FOR_USER_ACTION,
    )
}
