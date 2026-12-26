package org.esncy.omnia.library.core.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI state representing the lifecycle of an in-app update check.
 */
sealed interface UpdateUIState {
    /** No update check has been triggered yet. */
    data object Idle : UpdateUIState

    /** An update check is currently in flight. */
    data object Loading : UpdateUIState

    /** Update check completed with [result]. */
    data class Success(val result: UpdateResult) : UpdateUIState

    /** Update check failed with [message]. */
    data class Error(val message: String) : UpdateUIState
}

/**
 * Shared [ViewModel] that coordinates checking for and launching platform app updates via
 * [UpdateChecker].
 */
class UpdateViewModel(
    private val updateChecker: UpdateChecker = UpdateChecker(),
) : ViewModel() {
    private val _state = MutableStateFlow<UpdateUIState>(UpdateUIState.Idle)

    /** Observable state of the latest update check. */
    val state: StateFlow<UpdateUIState> = _state.asStateFlow()

    /**
     * Checks whether a newer app version is available on the platform store.
     *
     * @param context Android `Context` (unused on iOS and `wasmJs`).
     */
    fun checkForUpdate(context: Any? = null) {
        if (_state.value is UpdateUIState.Loading) return

        _state.value = UpdateUIState.Loading
        viewModelScope.launch {
            try {
                val result = updateChecker.checkForUpdate(context)
                _state.value = UpdateUIState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UpdateUIState.Error(
                    e.message ?: "An error occurred while checking for updates."
                )
            }
        }
    }

    /**
     * Starts the platform update flow if [state] is [UpdateUIState.Success] with an available update.
     *
     * @param context Android `Activity` (unused on iOS and `wasmJs`).
     */
    fun startUpdateFlow(context: Any? = null) {
        val result = (_state.value as? UpdateUIState.Success)?.result ?: return
        if (!result.isUpdateAvailable) return

        updateChecker.startUpdateFlow(result, context)
    }
}
