package com.aurox.gotham.presentation.spot

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.parking.TicketWindows
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object SpotFormat {
    val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val TIME_ONLY = DateTimeFormatter.ofPattern("h:mm", Locale.US)

    private val NUMBERED = Regex("""^(?:[EWNS] )?(\d+(?:st|nd|rd|th)) (\w+)$""")
    private val DIRECTIONS = setOf("EAST", "WEST", "NORTH", "SOUTH")
    private val SUFFIXES = mapOf(
        "AVENUE" to "Ave", "STREET" to "St", "BOULEVARD" to "Blvd", "PLACE" to "Pl", "ROAD" to "Rd",
        "DRIVE" to "Dr", "PARKWAY" to "Pkwy", "LANE" to "Ln", "COURT" to "Ct", "TERRACE" to "Ter"
    )

    /** Answers "do I need to move?" */
    fun answer(status: SpotStatus): String = answerParts(status).let { (lead, time) -> listOfNotNull(lead, time) }.joinToString(" ")

    /** [answer] split into its opening words and the time that matters, which is null when nothing is coming up. */
    fun answerParts(status: SpotStatus): Pair<String, String?> {
        val window = status.window ?: return "No alternate side coming up" to null
        if (status.underWay) return "Parking restrictions end at" to time(window.end.toLocalTime())
        val days = ChronoUnit.DAYS.between(status.now.toLocalDate(), window.start.toLocalDate())
        val minutes = ChronoUnit.MINUTES.between(status.now, window.start).coerceAtLeast(1)
        return "Parking restrictions begin" to when {
            days > 1 -> "in $days days"
            days == 1L -> "tomorrow"
            minutes >= 60 -> "in ${count(minutes / 60, "hour")}"
            else -> "in ${count(minutes, "minute")}"
        }
    }

    /** When the next restrictions begin, or null if there are none or they already have. */
    fun begins(status: SpotStatus): String? = status.window?.takeUnless { status.underWay }?.start?.let {
        "${it.format(DATE)}, ${time(it.toLocalTime())}"
    }

    private fun count(number: Long, unit: String) = "$number $unit${if (number == 1L) "" else "s"}"

    /** When tickets are written during a posted window, or why that isn't known. */
    fun ticketTimes(spot: ParkedSpot, history: DayHistory, risk: RiskLevel, failed: Boolean): String {
        val window = TicketWindows.find(history, risk)
        return when {
            window != null -> "Tickets are typically issued between ${hours(window.start, window.end, " and ")}"
            spot.address == null -> "Ticket history isn't available for this spot."
            spot.historyFetchedAt != null -> "Too few tickets on record to say when they're typically issued."
            failed -> "Couldn't load ticket history."
            else -> "Loading ticket history…"
        }
    }

    fun describe(rule: AlternateSideRule) = "${days(rule)} ${hours(rule.start, rule.end)}"

    fun days(rule: AlternateSideRule) =
        rule.days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.US) }

    fun time(time: LocalTime): String = time.format(TIME)

    fun side(side: String) = when (side) {
        "N" -> "North side"
        "S" -> "South side"
        "E" -> "East side"
        "W" -> "West side"
        else -> "$side side"
    }

    /** Shortens a street from a sign, such as "EAST 10 STREET", to "E 10th St". */
    fun street(street: String): String {
        val words = street.uppercase().split(" ").filter { it.isNotEmpty() }
        val suffix = words.indexOfLast { it in SUFFIXES }.takeIf { index ->
            index > 0 && (index == words.lastIndex || index == words.lastIndex - 1 && words.last() in DIRECTIONS)
        } ?: return words.joinToString(" ", transform = ::capitalize)
        return words.mapIndexed { index, word ->
            when {
                index == suffix -> SUFFIXES.getValue(word)
                index > suffix -> word.take(1)
                index == 0 && suffix > 1 && word in DIRECTIONS && words[1] != "END" -> word.take(1)
                else -> word.toIntOrNull()?.let { TicketQuery.ordinal(it).lowercase() } ?: capitalize(word)
            }
        }.joinToString(" ")
    }

    /** The block's cross streets, such as "Between 10th and 11th". */
    fun between(from: String, to: String): String {
        val short = listOf(from, to).map { street(it) }
        val numbers = short.map { NUMBERED.find(it) }
        val sameKind = numbers.all { it != null } && numbers[0]?.groupValues?.get(2) == numbers[1]?.groupValues?.get(2)
        val names = if (sameKind) numbers.map { it?.groupValues?.get(1) } else short
        return "Between ${names[0]} and ${names[1]}"
    }

    private fun capitalize(word: String) = word.lowercase().replaceFirstChar { it.titlecase(Locale.US) }

    fun hours(start: LocalTime, end: LocalTime, separator: String = " – "): String {
        val sameHalf = (start.hour < 12) == (end.hour < 12)
        return "${if (sameHalf) start.format(TIME_ONLY) else time(start)}$separator${time(end)}"
    }
}
