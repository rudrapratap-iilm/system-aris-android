package com.thesystem.aris.features.player

import android.content.Context
import com.thesystem.aris.storage.MemoryManager

object PlayerManager {

    private const val XP_KEY = "player_xp"
    private const val LEVEL_KEY = "player_level"

    data class PlayerStats(
        val xp: Int,
        val level: Int,
        val xpForNextLevel: Int,
        val progress: Float
    )

    fun addXP(context: Context, amount: Int) {
        if (amount <= 0) return

        val totalXP = MemoryManager.getInt(context, XP_KEY) + amount
        MemoryManager.saveInt(context, XP_KEY, totalXP)

        val newLevel = (totalXP / 100) + 1
        MemoryManager.saveInt(context, LEVEL_KEY, newLevel)
    }

    fun getStats(context: Context): PlayerStats {
        val xp = MemoryManager.getInt(context, XP_KEY)
        val level = (xp / 100) + 1
        val progressXP = xp % 100

        return PlayerStats(
            xp = xp,
            level = level,
            xpForNextLevel = 100 - progressXP,
            progress = progressXP / 100f
        )
    }

    fun resetProgress(context: Context) {
        MemoryManager.saveInt(context, XP_KEY, 0)
        MemoryManager.saveInt(context, LEVEL_KEY, 1)
    }
}