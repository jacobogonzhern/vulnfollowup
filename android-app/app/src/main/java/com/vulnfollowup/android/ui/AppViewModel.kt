package com.vulnfollowup.android.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppUiState(val backendConfigured: Boolean = false)

/**
 * Uso este ViewModel para separar el estado de la interfaz de los composables.
 * Lo comparto entre los destinos con alcance de Activity y lo conservo al recrearla.
 * No guardo datos en disco ni implemento funcionalidades de semanas posteriores.
 */
class AppViewModel : ViewModel() {
    // Mantengo la versión modificable dentro del ViewModel y expongo solo lectura a la UI.
    private val mutableUiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = mutableUiState.asStateFlow()
}
