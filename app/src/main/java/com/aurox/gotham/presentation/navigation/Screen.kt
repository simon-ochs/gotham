package com.aurox.gotham.presentation.navigation

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Home : Screen("home")
    data object TicketList : Screen("ticket_list?vehicleId={vehicleId}&statusFilter={statusFilter}&viewMode={viewMode}&focus={focus}") {
        fun createRoute(
            vehicleId: Long? = null,
            statusFilter: String? = null,
            viewMode: String? = null,
            focus: String? = null
        ): String {
            val params = mutableListOf<String>()
            if (vehicleId != null) params.add("vehicleId=$vehicleId")
            if (statusFilter != null) params.add("statusFilter=$statusFilter")
            if (viewMode != null) params.add("viewMode=$viewMode")
            if (focus != null) params.add("focus=$focus")
            return if (params.isNotEmpty()) {
                "ticket_list?${params.joinToString("&")}"
            } else {
                "ticket_list"
            }
        }

        const val ARG_VEHICLE_ID = "vehicleId"
        const val ARG_STATUS_FILTER = "statusFilter"
        const val ARG_VIEW_MODE = "viewMode"
        const val ARG_FOCUS = "focus"
    }
    data object Spot : Screen("spot/{vehicleId}") {
        fun createRoute(vehicleId: Long): String = "spot/$vehicleId"

        const val ARG_VEHICLE_ID = "vehicleId"
    }

    data object SaveSpot : Screen("save_spot/{vehicleId}") {
        fun createRoute(vehicleId: Long): String = "save_spot/$vehicleId"

        const val ARG_VEHICLE_ID = "vehicleId"
    }

    data object Settings : Screen("settings")

    data object AddEditVehicle : Screen("add_edit_vehicle/{vehicleId}") {
        fun createRoute(vehicleId: Long? = null): String {
            return "add_edit_vehicle/${vehicleId ?: "new"}"
        }

        const val ARG_VEHICLE_ID = "vehicleId"
    }

    data object TicketDetail : Screen("ticket_detail/{summonsNumber}") {
        fun createRoute(summonsNumber: String): String {
            return "ticket_detail/$summonsNumber"
        }

        const val ARG_SUMMONS_NUMBER = "summonsNumber"
    }
}
