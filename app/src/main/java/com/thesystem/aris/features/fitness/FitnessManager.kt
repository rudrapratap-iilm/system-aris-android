package com.thesystem.aris.features.fitness

import android.content.Context
import com.thesystem.aris.storage.MemoryManager
import java.time.LocalDate

object FitnessManager {

    private const val START_KEY = "fitness_session_start"
    private const val GOAL_KEY = "daily_workout_goal"
    private const val TIME_PREFIX = "workout_seconds_"
    private const val COUNT_PREFIX = "workout_sessions_"

    private fun today() = LocalDate.now().toString()

    fun startSession(context: Context): Boolean {
        if (MemoryManager.getString(context, START_KEY).isNotBlank()) {
            return false
        }

        MemoryManager.saveString(
            context,
            START_KEY,
            System.currentTimeMillis().toString()
        )
        return true
    }

    fun finishSession(context: Context): Int {
        val start = MemoryManager.getString(context, START_KEY)
            .toLongOrNull() ?: return 0

        val seconds = (
            (System.currentTimeMillis() - start) / 1000L
        ).coerceAtLeast(0L)

        val timeKey = TIME_PREFIX + today()
        val countKey = COUNT_PREFIX + today()

        val previous = MemoryManager.getString(
            context,
            timeKey,
            "0"
        ).toLongOrNull() ?: 0L

        MemoryManager.saveString(
            context,
            timeKey,
            (previous + seconds).toString()
        )

        MemoryManager.saveInt(
            context,
            countKey,
            MemoryManager.getInt(context, countKey) + 1
        )

        MemoryManager.remove(context, START_KEY)

        return (seconds / 60L).toInt()
    }

    fun cancelSession(context: Context) {
        MemoryManager.remove(context, START_KEY)
    }

    fun getTodayMinutes(context: Context): Int {
        val seconds = MemoryManager.getString(
            context,
            TIME_PREFIX + today(),
            "0"
        ).toLongOrNull() ?: 0L

        return (seconds / 60L).toInt()
    }

    fun getTodaySessions(context: Context): Int {
        return MemoryManager.getInt(
            context,
            COUNT_PREFIX + today(),
            0
        )
    }

    fun setDailyGoal(context: Context, minutes: Int) {
        MemoryManager.saveInt(
            context,
            GOAL_KEY,
            minutes.coerceAtLeast(1)
        )
    }

    fun getDailyGoal(context: Context): Int {
        return MemoryManager.getInt(context, GOAL_KEY, 30)
    }

    fun getGoalProgress(context: Context): Float {
        return (
            getTodayMinutes(context).toFloat() /
                getDailyGoal(context)
        ).coerceIn(0f, 1f)
    }
}