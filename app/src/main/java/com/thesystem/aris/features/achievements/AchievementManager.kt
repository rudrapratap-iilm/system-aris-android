package com.thesystem.aris.features.achievements

import android.content.Context
import com.thesystem.aris.features.player.PlayerManager
import com.thesystem.aris.storage.MemoryManager

object AchievementManager {

    data class Achievement(
        val id: String,
        val title: String,
        val description: String,
        val rewardXP: Int
    )

    private val achievements = listOf(
        Achievement("first_study", "First Step", "Complete your first study session.", 50),
        Achievement("study_5", "Focused Mind", "Complete five study sessions.", 100),
        Achievement("first_workout", "Getting Started", "Complete your first workout.", 50),
        Achievement("habit_7", "Consistency", "Maintain a seven-day habit streak.", 100),
        Achievement("level_5", "Rising System", "Reach player level 5.", 150)
    )

    private const val UNLOCKED_KEY = "unlocked_achievements"

    fun getAll(): List<Achievement> = achievements

    fun getUnlocked(context: Context): Set<String> {
        return MemoryManager.getString(context, UNLOCKED_KEY)
            .split("|")
            .filter { it.isNotBlank() }
            .toSet()
    }

    fun unlock(context: Context, achievementId: String): Boolean {
        val achievement = achievements.find { it.id == achievementId }
            ?: return false

        val unlocked = getUnlocked(context).toMutableSet()

        if (!unlocked.add(achievementId)) return false

        MemoryManager.saveString(
            context,
            UNLOCKED_KEY,
            unlocked.joinToString("|")
        )

        PlayerManager.addXP(context, achievement.rewardXP)

        return true
    }

    fun isUnlocked(context: Context, achievementId: String): Boolean {
        return achievementId in getUnlocked(context)
    }

    fun checkLevelAchievements(context: Context) {
        if (PlayerManager.getStats(context).level >= 5) {
            unlock(context, "level_5")
        }
    }
}