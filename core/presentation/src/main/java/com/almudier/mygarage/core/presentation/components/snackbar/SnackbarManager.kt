package com.almudier.mygarage.core.presentation.components.snackbar

import androidx.annotation.StringRes
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SnackbarManager @Inject constructor() {
    private val _events = MutableSharedFlow<SnackbarEvent>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    fun showError(@StringRes messageRes: Int) = show(messageRes, GarageSnackbarType.ERROR)

    fun showSuccess(@StringRes messageRes: Int) = show(messageRes, GarageSnackbarType.SUCCESS)

    fun showInfo(@StringRes messageRes: Int) = show(messageRes, GarageSnackbarType.INFO)

    private fun show(@StringRes messageRes: Int, type: GarageSnackbarType) {
        _events.tryEmit(SnackbarEvent(messageRes, type))
    }
}

data class SnackbarEvent(
    @param:StringRes val messageRes: Int,
    val type: GarageSnackbarType,
)
