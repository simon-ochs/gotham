package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.PostedWindow
import java.time.LocalDate
import java.time.LocalDateTime

object PostedWindows {
    private const val HORIZON_DAYS = 35L

    /** The first posted window that has not ended by [now], including one already under way. */
    fun find(rules: List<AlternateSideRule>, now: LocalDateTime, suspended: Set<LocalDate>): PostedWindow? =
        (-1L..HORIZON_DAYS).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filterNot { it in suspended }
            .flatMap { date ->
                rules.asSequence().filter { date.dayOfWeek in it.days }.map { rule ->
                    val start = date.atTime(rule.start)
                    val end = date.atTime(rule.end)
                    PostedWindow(start, if (end > start) end else end.plusDays(1), rule)
                }.sortedBy { it.start }
            }
            .firstOrNull { it.end > now }

    /** Weekdays that had a posted window before [window] but are suspended. */
    fun skipped(rules: List<AlternateSideRule>, now: LocalDateTime, window: PostedWindow, suspended: Set<LocalDate>): List<LocalDate> =
        generateSequence(now.toLocalDate()) { it.plusDays(1) }
            .takeWhile { it < window.start.toLocalDate() }
            .filter { date -> date in suspended && rules.any { date.dayOfWeek in it.days } }
            .toList()
}
