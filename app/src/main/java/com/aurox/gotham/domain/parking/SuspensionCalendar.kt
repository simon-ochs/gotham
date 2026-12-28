package com.aurox.gotham.domain.parking

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object SuspensionCalendar {
    fun parse(ics: String): Set<LocalDate> =
        ics.replace("\r", "").split("BEGIN:VEVENT").drop(1).flatMap { event ->
            val start = date(event, "DTSTART")
            if (start == null || !event.contains("Suspended", ignoreCase = true)) {
                emptyList()
            } else {
                val end = date(event, "DTEND")?.takeIf { it > start } ?: start.plusDays(1)
                generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.toList()
            }
        }.toSet()

    private fun date(event: String, field: String): LocalDate? =
        Regex("""\n$field[^:\n]*:(\d{8})""").find(event)
            ?.let { LocalDate.parse(it.groupValues[1], DateTimeFormatter.BASIC_ISO_DATE) }
}
