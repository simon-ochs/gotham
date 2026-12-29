package com.aurox.gotham.data.parking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.util.notification.NotificationHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime

/** Posts parking alerts, and restores the alarm after a reboot, update or clock change. */
class ParkingAlertReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun alerts(): AlertScheduler
        fun notifications(): NotificationHelper
        fun spots(): ParkedSpotRepository
        fun suspensions(): SuspensionRepository
        fun clock(): Clock
    }

    override fun onReceive(context: Context, intent: Intent) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val start = intent.getStringExtra(EXTRA_START)?.let(LocalDateTime::parse)
                if (intent.action == ACTION && start != null && start > LocalDateTime.now(deps.clock())) {
                    val spot = deps.spots().spot.first()
                    // The city can suspend the rules after the alarm was set
                    if (spot != null && start.toLocalDate() !in deps.suspensions().suspendedDates()) {
                        deps.notifications().showParkingAlert(
                            spot, start, intent.getBooleanExtra(EXTRA_SOON, false)
                        )
                    }
                }
                deps.alerts().reschedule()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.aurox.gotham.PARKING_ALERT"
        const val EXTRA_START = "start"
        const val EXTRA_SOON = "soon"
    }
}
