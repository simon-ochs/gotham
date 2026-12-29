package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.Suspension
import com.aurox.gotham.testutil.createSpot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class SuspensionCheckTest {
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val sunday = LocalDateTime.of(2026, 12, 6, 12, 0)
    private val monday = LocalDate.of(2026, 12, 7)

    private fun next(
        rule: AlternateSideRule = this.rule,
        settings: AlertSettings = AlertSettings(),
        suspensions: Map<LocalDate, Suspension> = emptyMap()
    ) = SuspensionCheck.next(listOf(createSpot(1, rule)), settings, suspensions, sunday)

    @Test
    fun `asks 15 minutes before the last alert`() {
        assertEquals(monday.atTime(7, 45), next())
        assertEquals(monday.atTime(7, 15), next(settings = AlertSettings(leadMinutes = 60)))
    }

    @Test
    fun `skips days already suspended and alerts turned off`() {
        assertEquals(monday.plusDays(7).atTime(7, 45), next(suspensions = mapOf(monday to Suspension(monday, null))))
        assertNull(next(settings = AlertSettings(enabled = false)))
    }

    @Test
    fun `never asks the day before, when 311 can't know`() =
        assertNull(next(rule.copy(start = LocalTime.of(0, 30), end = LocalTime.of(2, 0))))
}
