package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.PostedWindow
import java.time.LocalDate
import java.time.LocalDateTime

object PostedWindows {
    private const val HORIZON_DAYS = 35L

    /** Posted windows that have not ended by [now], in order, starting with any already under way. */
    fun upcoming(rules: List<AlternateSideRule>, now: LocalDateTime, suspended: Set<LocalDate>): Sequence<PostedWindow> =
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
            .filter { it.end > now }

    fun find(rules: List<AlternateSideRule>, now: LocalDateTime, suspended: Set<LocalDate>): PostedWindow? =
        upcoming(rules, now, suspended).firstOrNull()

    /** Dates that had a posted window before [window] but are suspended. */
    fun skipped(
        rules: List<AlternateSideRule>,
        now: LocalDateTime,
        window: PostedWindow,
        suspended: Set<LocalDate>
    ): List<LocalDate> =
        generateSequence(now.toLocalDate()) { it.plusDays(1) }
            .takeWhile { it < window.start.toLocalDate() }
            .filter { date -> date in suspended && rules.any { date.dayOfWeek in it.days } }
            .toList()
}
