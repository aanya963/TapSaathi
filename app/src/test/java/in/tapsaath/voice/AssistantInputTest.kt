package `in`.tapsaath.voice

import `in`.tapsaath.capture.ScreenContextStore
import `in`.tapsaath.data.SessionStore
import `in`.tapsaath.domain.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AssistantInputTest {
    @Before fun reset() {
        SessionStore.close()
        ScreenContextStore.reset()
    }

    @Test fun unrelatedRequestWithoutSharingDoesNotOpenADemo() {
        assertFalse(AssistantInput.handle("mujhe mobile recharge karna hai"))
        assertNull(SessionStore.session.value)
    }

    @Test fun namedDemoTaskStillOpensWithoutSharing() {
        assertTrue(AssistantInput.handle("send a photo"))
        assertEquals(WorkflowId.PHOTO, SessionStore.session.value?.workflow?.id)
    }

    @Test fun anyRequestIsAcceptedWhileSharing() {
        ScreenContextStore.sharing.value = true
        assertTrue(AssistantInput.handle("mujhe mobile recharge karna hai"))
        assertEquals("mujhe mobile recharge karna hai", SessionStore.userTask)
        assertNotNull(SessionStore.session.value)
    }

    @Test fun endingScreenSharingClosesTheLiveSession() {
        SessionStore.start(WorkflowId.UNDERSTAND)
        SessionStore.useLiveContext()
        SessionStore.endLiveSession()
        assertNull(SessionStore.session.value)
    }

    @Test fun endingScreenSharingKeepsDemoAndFinishedSessions() {
        SessionStore.start(WorkflowId.PHOTO)
        SessionStore.endLiveSession()
        assertNotNull(SessionStore.session.value)
        SessionStore.useLiveContext()
        SessionStore.send(Command.COMPLETE)
        SessionStore.endLiveSession()
        assertEquals(AssistantState.COMPLETED, SessionStore.session.value?.state)
    }
}
