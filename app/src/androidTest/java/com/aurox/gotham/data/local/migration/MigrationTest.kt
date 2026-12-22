package com.aurox.gotham.data.local.migration

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.aurox.gotham.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate7To8_addsLocationColumnsWithPendingDefault() {
        helper.createDatabase(TEST_DB, 7).apply {
            execSQL(
                "INSERT INTO vehicles (id, license_plate, state, nickname, created_at, updated_at) " +
                    "VALUES (1, 'ABC1234', 'NY', NULL, 0, 0)"
            )
            execSQL(
                "INSERT INTO tickets (summons_number, vehicle_id, plate, state, license_type, " +
                    "issue_date_time, violation, violation_location, fine_amount, amount_due, " +
                    "adjudication_status, penalty_amount, interest_amount, payment_amount, is_new, " +
                    "is_paid_override, paid_override_at, first_seen_at, last_updated_at) " +
                    "VALUES ('1234567890', 1, 'ABC1234', 'NY', 'PAS', '2026-01-15T14:30', 'NO PARKING', " +
                    "NULL, 65.0, 65.0, NULL, NULL, NULL, NULL, 1, 0, NULL, 0, 0)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 8, true, Migrations.MIGRATION_7_8)

        db.query(
            "SELECT address, latitude, longitude, location_status, fine_amount FROM tickets"
        ).use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertNull(cursor.getString(0))
            assertNull(cursor.getString(1))
            assertNull(cursor.getString(2))
            assertEquals("PENDING", cursor.getString(3))
            assertEquals(65.0, cursor.getDouble(4), 0.0)
        }
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
