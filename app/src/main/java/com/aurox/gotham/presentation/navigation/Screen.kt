package com.aurox.gotham.presentation.navigation

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Parking : Screen("parking")
    data object SaveSpot : Screen("save_spot")
    data object Vehicle : Screen("vehicle")
    data object TicketList : Screen("ticket_list?statusFilter={statusFilter}&viewMode={viewMode}&focus={focus}") {
        fun createRoute(
            statusFilter: String? = null,
            viewMode: String? = null,
            focus: String? = null
        ): String {
            val params = mutableListOf<String>()
            if (statusFilter != null) params.add("statusFilter=$statusFilter")
            if (viewMode != null) params.add("viewMode=$viewMode")
            if (focus != null) params.add("focus=$focus")
            return if (params.isNotEmpty()) {
                "ticket_list?${params.joinToString("&")}"
            } else {
                "ticket_list"
            }
        }

        const val ARG_STATUS_FILTER = "statusFilter"
        const val ARG_VIEW_MODE = "viewMode"
        const val ARG_FOCUS = "focus"
    }
    data object Settings : Screen("settings")

    data object TicketDetail : Screen("ticket_detail/{summonsNumber}") {
        fun createRoute(summonsNumber: String): String {
            return "ticket_detail/$summonsNumber"
        }

        const val ARG_SUMMONS_NUMBER = "summonsNumber"
    }
}
