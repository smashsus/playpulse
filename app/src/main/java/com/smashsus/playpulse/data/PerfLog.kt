package com.smashsus.playpulse.data

/**
 * Debug builds only: how long things take, in logcat (`adb logcat -s PlayPulse-Perf`). Every page and
 * fetch that matters writes here, one stream, so a slow open can be read off the phone as a
 * timeline instead of guessed at. Free in release builds.
 */
object PerfLog {
    fun log(message: String) {
        if (!com.smashsus.playpulse.BuildConfig.DEBUG) return
        // JVM unit tests run the data layer without Android: there is no Log to write to.
        try { android.util.Log.i("PlayPulse-Perf", message) } catch (_: RuntimeException) { }
    }

    /** A clock that works in unit tests too (android.os.SystemClock doesn't). */
    fun now(): Long = System.nanoTime() / 1_000_000L
}
