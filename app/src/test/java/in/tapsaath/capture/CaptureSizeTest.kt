package `in`.tapsaath.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureSizeTest {
    @Test fun firstConfigurationScalesLongestSideTo1280() {
        assertEquals(CaptureSize(590, 1280), CaptureSize.next(1080, 2340, null))
    }

    // Replacing the surface for an unchanged size re-triggers onCapturedContentResize,
    // which looped tens of thousands of times on a Samsung phone and froze it.
    @Test fun repeatedResizeCallbackWithSameSizeDoesNothing() {
        assertNull(CaptureSize.next(1080, 2340, CaptureSize(590, 1280)))
    }

    @Test fun rotationProducesNewSize() {
        assertEquals(CaptureSize(1280, 590), CaptureSize.next(2340, 1080, CaptureSize(590, 1280)))
    }

    @Test fun invalidSizeIsIgnored() {
        assertNull(CaptureSize.next(0, 2340, null))
    }
}
