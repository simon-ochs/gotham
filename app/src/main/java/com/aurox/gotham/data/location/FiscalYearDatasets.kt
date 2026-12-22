package com.aurox.gotham.data.location

import java.time.LocalDate

object FiscalYearDatasets {
    // Update each July with the new fiscal year's "Parking Violations Issued" dataset ID.
    private val DATASET_IDS = mapOf(
        2026 to "9mwx-gamw",
        2027 to "pvqr-7yc4"
    )

    fun fiscalYearOf(date: LocalDate): Int =
        if (date.monthValue >= 7) date.year + 1 else date.year

    fun datasetIdFor(date: LocalDate): String? = DATASET_IDS[fiscalYearOf(date)]
}
