package com.smartgk.challenge.logic

import java.time.Duration
import java.time.LocalDateTime

/** Daily reminder timing. Pure rules, no Android code. */
object DailyReminder {
    const val DEFAULT_HOUR = 19
    const val DEFAULT_MINUTE = 0

    /** Milliseconds from [now] to the next [hour]:[minute]: today if still ahead, otherwise tomorrow. */
    fun delayMillis(now: LocalDateTime, hour: Int, minute: Int): Long {
        var next = now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }

    /** Clock text such as 07:05. */
    fun label(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
}
