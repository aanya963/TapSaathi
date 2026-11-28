package `in`.tapsaath.domain

import org.junit.Assert.*
import org.junit.Test
import `in`.tapsaath.data.DemoWorkflowRepository

class GuidanceEngineTest {
    private fun start(id: WorkflowId = WorkflowId.PHOTO) = GuidanceSession(
        workflow = DemoWorkflowRepository.get(id), language = Language.HINGLISH,
    )
    @Test fun explicitTaskConfirmationIsEvidenceWithoutInventingStepHistory() {
        val paused=GuidanceEngine.reduce(start(),Command.PAUSE)
        val completed=GuidanceEngine.reduce(paused,Command.COMPLETE)
        assertEquals(AssistantState.COMPLETED,completed.state)
        assertTrue(completed.taskConfirmedByUser)
        assertTrue(completed.manuallyConfirmedSteps.isEmpty())
        assertEquals(completed,GuidanceEngine.reduce(completed,Command.NEXT))
    }
    @Test fun startsOnFirstSampleWithoutClaimingProgress() {
        val s = start()
        assertEquals(0, s.stepIndex)
        assertEquals(AssistantState.WAITING_FOR_USER_ACTION, s.state)
        assertTrue(s.manuallyConfirmedSteps.isEmpty())
        assertNull(s.previousObservation)
        assertEquals(PermissionState.NOT_REQUIRED, s.permission)
    }
    @Test fun nextRequiresExplicitCommandAndTracksObservation() {
        val before = start()
        val after = GuidanceEngine.reduce(before, Command.NEXT)
        assertEquals(1, after.stepIndex)
        assertEquals(setOf(0), after.manuallyConfirmedSteps)
        assertEquals(before.currentObservation, after.previousObservation)
        assertEquals(after.step.instruction, after.lastInstruction)
        assertEquals(before.id, after.id)
    }
    @Test fun pauseBlocksProgressAndRepeatedPauseIsSafe() {
        val paused = GuidanceEngine.reduce(start(), Command.PAUSE)
        for (command in listOf(Command.NEXT, Command.PREVIOUS, Command.CLARIFY, Command.REPEAT, Command.PAUSE))
            assertEquals(paused, GuidanceEngine.reduce(paused, command))
        val resumed = GuidanceEngine.reduce(paused, Command.RESUME)
        assertEquals(AssistantState.WAITING_FOR_USER_ACTION, resumed.state)
        assertEquals(paused.stepIndex, resumed.stepIndex)
    }
    @Test fun repeatDoesNotAdvanceOrConfirm() {
        var s = start()
        repeat(3) { s = GuidanceEngine.reduce(s, Command.REPEAT) }
        assertEquals(3, s.repeatCount)
        assertEquals(0, s.stepIndex)
        assertTrue(s.manuallyConfirmedSteps.isEmpty())
        assertEquals(s.step.instruction, s.lastInstruction)
    }
    @Test fun clarificationRetainsTaskAndRejectsNextUntilDismissed() {
        val current = GuidanceEngine.reduce(start(), Command.NEXT)
        val clarification = GuidanceEngine.reduce(current, Command.CLARIFY)
        assertEquals(current.id, clarification.id)
        assertEquals(current.stepIndex, clarification.stepIndex)
        assertEquals(clarification, GuidanceEngine.reduce(clarification, Command.NEXT))
        assertEquals(current, GuidanceEngine.reduce(clarification, Command.DISMISS_CLARIFICATION))
    }
    @Test fun backCannotUnderflowAndInvalidatesLaterConfirmations() {
        val first = start()
        assertEquals(first, GuidanceEngine.reduce(first, Command.PREVIOUS))
        val second = GuidanceEngine.reduce(first, Command.NEXT)
        val third = GuidanceEngine.reduce(second, Command.NEXT)
        val back = GuidanceEngine.reduce(third, Command.PREVIOUS)
        assertEquals(1, back.stepIndex)
        assertEquals(setOf(0), back.manuallyConfirmedSteps)
    }
    @Test fun everyWorkflowNeedsConfirmationOfItsFinalStep() {
        for (workflow in DemoWorkflowRepository.workflows) {
            var s = start(workflow.id)
            repeat(workflow.steps.size - 1) { s = GuidanceEngine.reduce(s, Command.NEXT) }
            assertFalse(s.terminal)
            s = GuidanceEngine.reduce(s, Command.NEXT)
            assertEquals(AssistantState.COMPLETED, s.state)
            assertEquals(workflow.steps.indices.toSet(), s.manuallyConfirmedSteps)
            for (command in Command.entries) assertEquals(s, GuidanceEngine.reduce(s, command))
        }
    }
    @Test fun stopWorksFromPausedOrClarificationAndIsTerminal() {
        for (command in listOf(Command.PAUSE, Command.CLARIFY)) {
            val s = GuidanceEngine.reduce(GuidanceEngine.reduce(start(), command), Command.STOP)
            assertEquals(AssistantState.CANCELLED, s.state)
            for (next in Command.entries) assertEquals(s, GuidanceEngine.reduce(s, next))
        }
    }
    @Test fun resumeWhileWaitingDoesNotChangeSession() {
        val s = start()
        assertEquals(s, GuidanceEngine.reduce(s, Command.RESUME))
    }
    @Test fun emptyWorkflowIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Workflow(WorkflowId.PHOTO, "empty", emptyList()) }
    }
    @Test fun sessionsHaveIndependentIdentityAndLanguage() {
        val first = start()
        val second = GuidanceSession(workflow = first.workflow, language = Language.HINDI)
        assertNotEquals(first.id, second.id)
        assertEquals(Language.HINGLISH, first.language)
        assertEquals(Language.HINDI, second.language)
    }
}
