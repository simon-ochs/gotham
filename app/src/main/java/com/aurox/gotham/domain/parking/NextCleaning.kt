package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Cleaning
import com.aurox.gotham.domain.model.CleaningRule
import java.time.LocalDate
import java.time.LocalDateTime

object NextCleaning {
    private const val HORIZON_DAYS = 35L

    /** The first cleaning that has not ended by [now], including one already under way. */
    fun find(rules: List<CleaningRule>, now: LocalDateTime, suspended: Set<LocalDate>): Cleaning? =
        (-1L..HORIZON_DAYS).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filterNot { it in suspended }
            .flatMap { date ->
                rules.asSequence().filter { date.dayOfWeek in it.days }.map { rule ->
                    val start = date.atTime(rule.start)
                    val end = date.atTime(rule.end)
                    Cleaning(start, if (end > start) end else end.plusDays(1), rule)
                }.sortedBy { it.start }
            }
            .firstOrNull { it.end > now }

    /** Weekdays that would have been cleaned before [cleaning] but are suspended. */
    fun skipped(rules: List<CleaningRule>, now: LocalDateTime, cleaning: Cleaning, suspended: Set<LocalDate>): List<LocalDate> =
        generateSequence(now.toLocalDate()) { it.plusDays(1) }
            .takeWhile { it < cleaning.start.toLocalDate() }
            .filter { date -> date in suspended && rules.any { date.dayOfWeek in it.days } }
            .toList()
}
