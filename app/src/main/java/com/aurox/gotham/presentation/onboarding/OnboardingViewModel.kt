package com.aurox.gotham.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.usecase.vehicle.GetVehiclesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    getVehiclesUseCase: GetVehiclesUseCase
) : ViewModel() {

    /** Whether there were vehicles at launch, or null until known. It only picks the first screen. */
    val hadVehicles: StateFlow<Boolean?> = getVehiclesUseCase()
        .take(1)
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
