package com.thesystem.aris.core

/**
 * Common contract for every A.R.I.S. feature.
 */
interface ArisFeature {
    val id: String
    val displayName: String

    fun initialize()
    fun shutdown()
}

/**
 * Central registry for all app features.
 */
object ArisFeatureManager {

    private val features = linkedMapOf<String, ArisFeature>()
    private val activeFeatures = mutableSetOf<String>()

    fun register(feature: ArisFeature) {
        features[feature.id] = feature
    }

    fun initializeAll() {
        features.values.forEach { feature ->
            if (activeFeatures.add(feature.id)) {
                feature.initialize()
            }
        }
    }

    fun enable(featureId: String): Boolean {
        val feature = features[featureId] ?: return false

        if (activeFeatures.add(featureId)) {
            feature.initialize()
        }

        return true
    }

    fun disable(featureId: String): Boolean {
        val feature = features[featureId] ?: return false

        if (activeFeatures.remove(featureId)) {
            feature.shutdown()
        }

        return true
    }

    fun isEnabled(featureId: String): Boolean {
        return activeFeatures.contains(featureId)
    }

    fun getRegisteredFeatures(): List<String> {
        return features.values.map { it.displayName }
    }

    fun shutdownAll() {
        activeFeatures.toList().forEach { id ->
            features[id]?.shutdown()
        }

        activeFeatures.clear()
    }
}