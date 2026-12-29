package com.aurox.gotham.presentation.spot

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.PostedWindow
import com.aurox.gotham.domain.model.SpotStatus
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object SpotFormat {
    val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val TIME_ONLY = DateTimeFormatter.ofPattern("h:mm", Locale.US)

    /** Answers "do I need to move?" */
    fun answer(status: SpotStatus): String {
        val window = status.window ?: return "No alternate side coming up"
        val today = status.now.toLocalDate()
        if (status.underWay) return "Now, until ${time(window.end.toLocalTime())}"
        return when (window.start.toLocalDate()) {
            today -> "Today, ${hours(window)}"
            today.plusDays(1) -> "Tomorrow, ${hours(window)}"
            else -> "Not until ${window.start.format(DATE)}, ${time(window.start.toLocalTime())}"
        }
    }

    fun hours(window: PostedWindow) = hours(window.start.toLocalTime(), window.end.toLocalTime())

    fun describe(rule: AlternateSideRule) =
        rule.days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.US) } +
            " ${hours(rule.start, rule.end)}"

    fun time(time: LocalTime): String = time.format(TIME)

    fun side(side: String) = when (side) {
        "N" -> "North side"
        "S" -> "South side"
        "E" -> "East side"
        "W" -> "West side"
        else -> "$side side"
    }

    /** Signs list streets in capitals. */
    fun street(street: String) = street.lowercase().split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase(Locale.US) }
    }

    private fun hours(start: LocalTime, end: LocalTime): String {
        val sameHalf = (start.hour < 12) == (end.hour < 12)
        return "${if (sameHalf) start.format(TIME_ONLY) else time(start)} – ${time(end)}"
    }
}
