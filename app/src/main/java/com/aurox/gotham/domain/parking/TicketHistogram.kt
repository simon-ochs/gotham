package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

object TicketHistogram {
    const val BINS = 10
    private val TICKET_TIME = Regex("""(\d{2})(\d{2})([AP])""")

    fun parseTime(raw: String?): LocalTime? {
        val (hour, minute, half) = TICKET_TIME.matchEntire(raw?.trim().orEmpty())?.destructured ?: return null
        if (hour.toInt() > 12 || minute.toInt() > 59) return null
        return LocalTime.of(hour.toInt() % 12 + if (half == "P") 12 else 0, minute.toInt())
    }

    fun windowMinutes(rule: AlternateSideRule): Long =
        (Duration.between(rule.start, rule.end).toMinutes() + 24 * 60) % (24 * 60)

    /** One histogram per posted day, of every ticket written inside the window. */
    fun build(rule: AlternateSideRule, tickets: List<Pair<LocalDate, LocalTime>>): List<DayHistory> {
        val length = windowMinutes(rule)
        return rule.days.sorted().map { day ->
            val bins = IntArray(BINS)
            val dates = mutableSetOf<LocalDate>()
            tickets.filter { it.first.dayOfWeek == day }.forEach { (date, time) ->
                val offset = (Duration.between(rule.start, time).toMinutes() + 24 * 60) % (24 * 60)
                if (offset < length) {
                    bins[(offset * BINS / length).toInt()]++
                    dates += date
                }
            }
            DayHistory(day, bins.toList(), dates.size)
        }
    }
}
