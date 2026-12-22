package com.thesystem.aris.storage

import android.content.Context

/**
 * Stores A.R.I.S. settings and user-created preferences locally.
 * Data stays on this device.
 */
object MemoryManager {

    private const val PREFS_NAME = "ARIS_LOCAL_MEMORY"

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun saveString(
        context: Context,
        key: String,
        value: String
    ) {
        preferences(context).edit()
            .putString(key, value)
            .apply()
    }

    fun getString(
        context: Context,
        key: String,
        defaultValue: String = ""
    ): String {
        return preferences(context)
            .getString(key, defaultValue) ?: defaultValue
    }

    fun saveBoolean(
        context: Context,
        key: String,
        value: Boolean
    ) {
        preferences(context).edit()
            .putBoolean(key, value)
            .apply()
    }

    fun getBoolean(
        context: Context,
        key: String,
        defaultValue: Boolean = false
    ): Boolean {
        return preferences(context)
            .getBoolean(key, defaultValue)
    }

    fun saveInt(
        context: Context,
        key: String,
        value: Int
    ) {
        preferences(context).edit()
            .putInt(key, value)
            .apply()
    }

    fun getInt(
        context: Context,
        key: String,
        defaultValue: Int = 0
    ): Int {
        return preferences(context)
            .getInt(key, defaultValue)
    }

    fun remove(
        context: Context,
        key: String
    ) {
        preferences(context).edit()
            .remove(key)
            .apply()
    }

    fun clearAll(context: Context) {
        preferences(context).edit()
            .clear()
            .apply()
    }
}