package com.aurox.gotham.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aurox.gotham.data.local.dao.DeadlineReminderEventDao
import com.aurox.gotham.data.local.dao.ParkedSpotDao
import com.aurox.gotham.data.local.dao.TicketDao
import com.aurox.gotham.data.local.dao.VehicleDao
import com.aurox.gotham.data.local.entity.DeadlineReminderEventEntity
import com.aurox.gotham.data.local.entity.ParkedSpotEntity
import com.aurox.gotham.data.local.entity.TicketEntity
import com.aurox.gotham.data.local.entity.VehicleEntity

@Database(
    entities = [VehicleEntity::class, TicketEntity::class, DeadlineReminderEventEntity::class, ParkedSpotEntity::class],
    version = 10,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun ticketDao(): TicketDao
    abstract fun deadlineReminderEventDao(): DeadlineReminderEventDao
    abstract fun parkedSpotDao(): ParkedSpotDao
}
