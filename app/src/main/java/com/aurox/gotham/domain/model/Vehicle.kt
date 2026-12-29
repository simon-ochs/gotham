package com.aurox.gotham.domain.model

data class Vehicle(val licensePlate: String, val state: UsState) {
    val displayName: String get() = "$licensePlate ${state.code}"
}
