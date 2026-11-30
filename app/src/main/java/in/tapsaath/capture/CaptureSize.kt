package `in`.tapsaath.capture

/** Size of the capture buffer, with the longest side limited to 1280 px. */
data class CaptureSize(val width: Int, val height: Int) {
    companion object {
        /** Returns the size to switch to, or null if the capture surface must be left alone. */
        fun next(rawWidth: Int, rawHeight: Int, current: CaptureSize?): CaptureSize? {
            if (rawWidth <= 0 || rawHeight <= 0) return null
            val scale = minOf(1.0, 1280.0 / maxOf(rawWidth, rawHeight))
            val size = CaptureSize(
                (rawWidth * scale).toInt().coerceAtLeast(32),
                (rawHeight * scale).toInt().coerceAtLeast(32),
            )
            return size.takeIf { it != current }
        }
    }
}
