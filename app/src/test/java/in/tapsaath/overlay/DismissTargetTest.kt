package `in`.tapsaath.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissTargetTest {
    @Test fun fingerOnOrNearTheCrossCloses() {
        assertTrue(DismissTarget.contains(540f, 2100f, 540f, 2100f, 150f))
        assertTrue(DismissTarget.contains(630f, 2190f, 540f, 2100f, 150f))
    }

    @Test fun fingerAwayFromTheCrossDoesNotClose() {
        assertFalse(DismissTarget.contains(540f, 1800f, 540f, 2100f, 150f))
        // Inside the surrounding square, but outside the circle.
        assertFalse(DismissTarget.contains(660f, 2220f, 540f, 2100f, 150f))
    }
}
