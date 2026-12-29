package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import java.time.DayOfWeek
import java.time.LocalTime

/** Parses DOT street cleaning sign text. Returns null rather than guessing. */
object SignParser {
    private const val TIME = """(MIDNIGHT|NOON|\d{1,2}(?::\d{2})?\s*(?:[AP]\s?M)?)"""
    private val RANGE = Regex("""$TIME\s*(?:-|TO-?|\s(?=\d{1,2}(?::\d{2})?\s*[AP]M))\s*$TIME""")
    private const val DAY = """\b(MON|TUE|WED|THU|FRI|SAT|SUN)(?:DAY|SDAY|NESDAY|URDAY|RSDAY|RSDA|RS|S)?\b"""
    private val DAY_REGEX = Regex(DAY)
    private val DAY_SPAN = Regex("""$DAY\s*(?:-|THRU)\s*$DAY""")
    private val NOISE = Regex("""\(.*?\)|SUPE?R?SEDE.*|DATED.*""")

    fun parse(description: String): AlternateSideRule? {
        val text = description.uppercase().replace(NOISE, " ")
        val match = RANGE.find(text) ?: return null
        val (rawStart, rawEnd) = match.destructured
        val end = time(rawEnd, null) ?: return null
        val start = time(rawStart, end) ?: return null
        val days = days(text.removeRange(match.range))
        if (days.isEmpty() || start == end) return null
        return AlternateSideRule(days, start, end)
    }

    private fun days(text: String): Set<DayOfWeek> {
        val spanned = DAY_SPAN.findAll(text).flatMap { span ->
            val from = day(span.groupValues[1]).value
            val to = day(span.groupValues[2]).value
            (from..to).map(DayOfWeek::of)
        }.toSet()
        val named = DAY_REGEX.findAll(text).map { day(it.groupValues[1]) }.toSet()
        return if ("EXCEPT" in text) {
            if (named.isEmpty()) emptySet() else DayOfWeek.entries.toSet() - named
        } else {
            named + spanned
        }
    }

    private fun day(prefix: String) = DayOfWeek.entries.first { it.name.startsWith(prefix) }

    private fun time(raw: String, end: LocalTime?): LocalTime? {
        if (raw == "MIDNIGHT") return LocalTime.MIDNIGHT
        if (raw == "NOON") return LocalTime.NOON
        val compact = raw.replace(" ", "")
        val digits = compact.takeWhile { it.isDigit() || it == ':' }.split(":")
        val hour = digits[0].toInt()
        val minute = digits.getOrNull(1)?.toInt() ?: 0
        if (hour !in 1..12 || minute > 59) return null
        fun at(pm: Boolean) = LocalTime.of(hour % 12 + if (pm) 12 else 0, minute)
        return when {
            compact.endsWith("PM") -> at(true)
            compact.endsWith("AM") -> at(false)
            // "9:30-11AM" borrows the end's half of the day unless that would run backwards
            end != null -> at(end.hour >= 12).takeIf { it < end } ?: at(false)
            else -> null
        }
    }
}
