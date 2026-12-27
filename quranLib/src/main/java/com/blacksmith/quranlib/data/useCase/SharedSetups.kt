package com.blacksmith.quranlib.data.useCase

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Setups that belong to the app and not to a screen. A screen that is left does not stop its
 * download, and one that is opened again finds it where it is.
 */
internal class SharedSetups<K>(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val setups = mutableMapOf<K, MutableStateFlow<QuranSetupState>>()

    /**
     * The setup of [key]: the one that is running, or else a new one that runs [setup].
     *
     * @param errorMessage Of an exception that has no message.
     */
    @Synchronized
    fun start(
        key: K,
        errorMessage: String,
        setup: suspend (publish: (QuranSetupState) -> Unit) -> Unit,
    ): StateFlow<QuranSetupState> {
        setups[key]?.let {
            if (it.value !is QuranSetupState.Done && it.value !is QuranSetupState.Error) return it
        }
        val state = MutableStateFlow<QuranSetupState>(QuranSetupState.Idle)
        setups[key] = state
        scope.launch {
            state.value = try {
                setup { state.value = it }
                QuranSetupState.Done
            } catch (e: Exception) {
                QuranSetupState.Error(e.message ?: errorMessage)
            }
        }
        return state
    }
}
