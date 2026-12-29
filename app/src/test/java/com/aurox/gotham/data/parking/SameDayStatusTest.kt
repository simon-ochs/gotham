package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.dto.CityStatusDto
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SameDayStatusTest {
    private val adapter = Moshi.Builder().build().adapter(CityStatusDto::class.java)
    private val today = LocalDate.of(2026, 12, 29)

    private fun feed(status: String, name: String = "", date: String = "12/29/2026 8:30:32 PM") = """
        { "totalcount": "2", "date" : "$date", "results": [
          { "CalendarName" : "Schools", "CalendarDetailName" : "Snow", "CalendarDetailStatus" : "SUSPENDED" },
          { "CalendarName" : "Alternate Side Parking", "WeekDayRecordName" : "IN EFFECT",
            "CalendarDetailName" : "$name", "CalendarDetailStatus" : "$status" } ] }
    """

    private fun read(json: String) = SameDayStatus.read(json, adapter, today, ZoneId.of("America/New_York"))

    @Test
    fun `a blank status means the rules are in effect`() = assertEquals(SameDayStatus.InEffect, read(feed("")))

    @Test
    fun `reads an explicit suspension`() {
        assertEquals(SameDayStatus.Suspended("Snow"), read(feed("Suspended", "Snow")))
        assertEquals(SameDayStatus.Suspended(null), read(feed("SUSPENDED")))
    }

    @Test
    fun `the timestamp is in utc`() {
        assertEquals(SameDayStatus.Suspended(null), read(feed("SUSPENDED", date = "12/30/2026 4:59:00 AM")))
        assertTrue(read(feed("SUSPENDED", date = "12/30/2026 5:01:00 AM")) is SameDayStatus.Unknown)
    }

    @Test
    fun `anything unclear is not a suspension`() {
        listOf(
            feed("SUSPENDED", date = "12/28/2026 8:30:32 PM"),
            feed("SUSPENDED", date = ""),
            feed("NOT SUSPENDED"),
            "<html>Down for maintenance</html>",
            "",
            "{}",
            """{ "date": "12/29/2026 8:30:32 PM", "results": "none" }"""
        ).forEach { assertTrue(it, read(it) is SameDayStatus.Unknown) }
    }
}
