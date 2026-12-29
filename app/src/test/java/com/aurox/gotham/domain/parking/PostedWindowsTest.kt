package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PostedWindowsTest {
    private fun time(hour: Int, minute: Int = 0) = LocalTime.of(hour, minute)

    @Test
    fun `next window skips suspended days`() {
        val rules = listOf(AlternateSideRule(setOf(MONDAY, FRIDAY), time(8, 30), time(9)))
        val now = LocalDateTime.of(2026, 12, 25, 7, 0)
        val suspended = setOf(LocalDate.of(2026, 12, 25))
        val next = PostedWindows.find(rules, now, suspended)!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 8, 30), next.start)
        assertEquals(listOf(LocalDate.of(2026, 12, 25)), PostedWindows.skipped(rules, now, next, suspended))
    }
}
