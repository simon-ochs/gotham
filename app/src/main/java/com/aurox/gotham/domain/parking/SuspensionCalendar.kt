package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Suspension
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object SuspensionCalendar {
    private val REASON = Regex("""suspended for (.+?)\.?\s*(?:Parking meters|$)""", RegexOption.IGNORE_CASE)

    fun parse(ics: String): List<Suspension> =
        unfold(ics).split("BEGIN:VEVENT").drop(1).flatMap { event ->
            val start = date(event, "DTSTART")
            if (start == null || !event.contains("Suspended", ignoreCase = true)) {
                emptyList()
            } else {
                val end = date(event, "DTEND")?.takeIf { it > start } ?: start.plusDays(1)
                val reason = value(event, "DESCRIPTION")?.let { REASON.find(it) }?.groupValues?.get(1)
                generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.map { Suspension(it, reason) }.toList()
            }
        }.groupBy { it.date }.map { (date, sameDate) ->
            Suspension(date, sameDate.mapNotNull { it.reason }.distinct().joinToString(" and ").ifEmpty { null })
        }

    /** Calendar files wrap long lines by starting the next one with a space or tab. */
    private fun unfold(ics: String) = ics.replace("\r", "").replace(Regex("\n[ \t]"), "")

    private fun value(event: String, field: String): String? =
        Regex("""\n$field[^:\n]*:([^\n]*)""").find(event)?.groupValues?.get(1)?.replace(Regex("""\\(.)"""), "$1")

    private fun date(event: String, field: String): LocalDate? =
        value(event, field)?.take(8)?.takeIf { it.matches(Regex("\\d{8}")) }
            ?.let { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }
}
