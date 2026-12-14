package com.pearl.controller.presentation

import androidx.lifecycle.ViewModel
import com.pearl.controller.ui.AppUiState

class MainViewModel : ViewModel() {

    /** Shared platform-agnostic UI state. Compose screens consume this directly. */
    val uiState = AppUiState()
}
