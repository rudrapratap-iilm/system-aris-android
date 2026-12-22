package com.thesystem.aris.core

/**
 * Controls the overall lifecycle of A.R.I.S.
 */
object SystemManager {

    private var initialized = false

    fun initialize() {
        if (initialized) return

        ArisFeatureManager.initializeAll()
        initialized = true
    }

    fun shutdown() {
        if (!initialized) return

        ArisFeatureManager.shutdownAll()
        initialized = false
    }

    fun isInitialized(): Boolean {
        return initialized
    }

    fun enableFeature(featureId: String): Boolean {
        return ArisFeatureManager.enable(featureId)
    }

    fun disableFeature(featureId: String): Boolean {
        return ArisFeatureManager.disable(featureId)
    }

    fun getAvailableFeatures(): List<String> {
        return ArisFeatureManager.getRegisteredFeatures()
    }
}