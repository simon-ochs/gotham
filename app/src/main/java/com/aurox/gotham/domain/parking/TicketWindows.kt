package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.TicketWindow
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

object TicketWindows {
    const val MIN_DAYS = 10
    private val TICKET_TIME = Regex("""(\d{2})(\d{2})([AP])""")

    fun parseTime(raw: String?): LocalTime? {
        val (hour, minute, half) = TICKET_TIME.matchEntire(raw?.trim().orEmpty())?.destructured ?: return null
        if (hour.toInt() > 12 || minute.toInt() > 59) return null
        return LocalTime.of(hour.toInt() % 12 + if (half == "P") 12 else 0, minute.toInt())
    }

    /** One entry per posted day of each rule, in week order. */
    fun history(rules: List<AlternateSideRule>, tickets: List<LocalDateTime>): List<DayHistory> =
        rules.flatMap { rule ->
            val byDate = tickets.mapNotNull { ticket ->
                val offset = Math.floorMod(Duration.between(rule.start, ticket.toLocalTime()).toMinutes().toInt(), 24 * 60)
                // A ticket after midnight belongs to the day its window started.
                if (offset < rule.minutes) ticket.minusMinutes(offset.toLong()).toLocalDate() to offset else null
            }.groupBy({ it.first }, { it.second })
            rule.days.map { day -> DayHistory(rule, day, byDate.filterKeys { it.dayOfWeek == day }.values.toList()) }
        }.sortedWith(compareBy({ it.day }, { it.rule.start }))

    /** Null when there are too few ticketed days to say. */
    fun find(history: DayHistory, risk: RiskLevel): TicketWindow? = minutes(history, risk)?.let {
        TicketWindow(
            history.rule.start.plusMinutes(it.first.toLong()),
            history.rule.start.plusMinutes(it.last.toLong())
        )
    }

    /** The ticket window in minutes after the posted start. */
    fun minutes(history: DayHistory, risk: RiskLevel): IntRange? {
        if (history.days.size < MIN_DAYS) return null
        val first = percentileHundredths(history.days.map { it.min() }, risk.percent)
        val last = percentileHundredths(history.days.map { it.max() }, 100 - risk.percent)
        return first / 100..(last + 99) / 100
    }

    /** Linear interpolation in whole hundredths, so rounding up never adds a minute by floating point error. */
    private fun percentileHundredths(values: List<Int>, percent: Int): Int {
        val sorted = values.sorted()
        val rank = percent * (sorted.size - 1)
        val low = sorted[rank / 100]
        val high = sorted[minOf(rank / 100 + 1, sorted.lastIndex)]
        return low * 100 + (high - low) * (rank % 100)
    }
}
