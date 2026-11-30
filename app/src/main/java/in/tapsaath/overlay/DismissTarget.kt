package `in`.tapsaath.overlay

/** The circular drop area around the close cross, in screen pixels. */
object DismissTarget {
    fun contains(x: Float, y: Float, centerX: Float, centerY: Float, radius: Float): Boolean {
        val dx = x - centerX
        val dy = y - centerY
        return dx * dx + dy * dy <= radius * radius
    }
}
