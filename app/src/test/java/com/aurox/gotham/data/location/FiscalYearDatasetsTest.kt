package com.aurox.gotham.data.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FiscalYearDatasetsTest {

    @Test
    fun `fiscal year starts in july`() {
        assertEquals(2026, FiscalYearDatasets.fiscalYearOf(LocalDate.of(2026, 6, 30)))
        assertEquals(2027, FiscalYearDatasets.fiscalYearOf(LocalDate.of(2026, 7, 1)))
        assertEquals(2026, FiscalYearDatasets.fiscalYearOf(LocalDate.of(2025, 12, 31)))
    }

    @Test
    fun `resolves known dataset ids`() {
        assertEquals("9mwx-gamw", FiscalYearDatasets.datasetIdFor(LocalDate.of(2026, 1, 15)))
        assertEquals("pvqr-7yc4", FiscalYearDatasets.datasetIdFor(LocalDate.of(2026, 8, 1)))
    }

    @Test
    fun `unknown fiscal year has no dataset`() {
        assertNull(FiscalYearDatasets.datasetIdFor(LocalDate.of(2023, 6, 30)))
        assertNull(FiscalYearDatasets.datasetIdFor(LocalDate.of(2027, 7, 1)))
    }

    @Test
    fun `lists every dataset in a range, skipping unknown years`() {
        assertEquals(
            listOf("8zf9-spf8", "m5vz-tzqv", "9mwx-gamw", "pvqr-7yc4"),
            FiscalYearDatasets.datasetsBetween(LocalDate.of(2023, 12, 29), LocalDate.of(2026, 12, 29))
        )
        assertEquals(
            listOf("pvqr-7yc4"),
            FiscalYearDatasets.datasetsBetween(LocalDate.of(2026, 7, 1), LocalDate.of(2027, 7, 1))
        )
    }
}
