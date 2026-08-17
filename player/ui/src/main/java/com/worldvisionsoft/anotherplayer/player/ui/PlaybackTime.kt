package com.worldvisionsoft.anotherplayer.player.ui

import com.worldvisionsoft.anotherplayer.player.model.UNKNOWN_TIME_MS
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * Formats a playback time for display.
 *
 * Hours are only shown once the content is long enough to need them, so a short clip reads
 * as `4:31` rather than `0:04:31`. Unknown times render as a placeholder of the same width
 * as a real value, so the layout does not shift when the duration finally arrives.
 */
internal fun formatPlaybackTime(timeMs: Long, showHours: Boolean = false): String {
    if (timeMs == UNKNOWN_TIME_MS || timeMs < 0L) return if (showHours) "--:--:--" else "--:--"

    val total = timeMs.milliseconds
    val hours = total.inWholeHours
    val minutes = total.inWholeMinutes % 60
    val seconds = total.inWholeSeconds % 60

    return if (showHours || hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/** Spoken form for screen readers, which should not be asked to read `4:31` as a time. */
internal fun describePlaybackTime(timeMs: Long): String {
    if (timeMs == UNKNOWN_TIME_MS || timeMs < 0L) return "unknown"

    val total = timeMs.milliseconds
    val hours = total.inWholeHours
    val minutes = total.inWholeMinutes % 60
    val seconds = total.inWholeSeconds % 60

    return buildList {
        if (hours > 0) add("$hours hour${plural(hours)}")
        if (minutes > 0) add("$minutes minute${plural(minutes)}")
        if (seconds > 0 || isEmpty()) add("$seconds second${plural(seconds)}")
    }.joinToString(" ")
}

private fun plural(value: Long) = if (value == 1L) "" else "s"
