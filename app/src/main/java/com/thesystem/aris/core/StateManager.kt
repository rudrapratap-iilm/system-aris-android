package com.thesystem.aris.core

/**
 * Stores the current operational state of A.R.I.S.
 */
object StateManager {

    enum class SystemState {
        IDLE,
        INITIALIZING,
        LISTENING,
        THINKING,
        SPEAKING,
        ERROR
    }

    private var currentState = SystemState.IDLE

    private val listeners =
        mutableSetOf<(SystemState) -> Unit>()

    fun getState(): SystemState {
        return currentState
    }

    fun setState(newState: SystemState) {
        if (currentState == newState) return

        currentState = newState
        listeners.toList().forEach { listener ->
            listener(newState)
        }
    }

    fun addListener(listener: (SystemState) -> Unit) {
        listeners.add(listener)
        listener(currentState)
    }

    fun removeListener(listener: (SystemState) -> Unit) {
        listeners.remove(listener)
    }

    fun clearListeners() {
        listeners.clear()
    }
}