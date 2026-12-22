package com.thesystem.aris.features.study

import android.content.Context
import com.thesystem.aris.storage.MemoryManager
import java.time.LocalDate

/**
 * Manages study sessions and daily study goals.
 */
object StudyManager {

    private const val START_TIME_KEY = "study_session_start"
    private const val GOAL_KEY = "daily_study_goal"
    private const val TOTAL_PREFIX = "study_seconds_"
    private const val COUNT_PREFIX = "study_sessions_"

    private fun today(): String {
        return LocalDate.now().toString()
    }

    fun startSession(context: Context): Boolean {
        val existing = MemoryManager.getString(
            context,
            START_TIME_KEY
        )

        if (existing.isNotBlank()) return false

        MemoryManager.saveString(
            context,
            START_TIME_KEY,
            System.currentTimeMillis().toString()
        )

        return true
    }

    fun finishSession(context: Context): Int {
        val startTime = MemoryManager.getString(
            context,
            START_TIME_KEY
        ).toLongOrNull() ?: return 0

        val elapsedSeconds =
            ((System.currentTimeMillis() - startTime) / 1000L)
                .coerceAtLeast(0L)

        val date = today()

        val totalKey = TOTAL_PREFIX + date
        val countKey = COUNT_PREFIX + date

        val previousSeconds = MemoryManager.getString(
            context,
            totalKey,
            "0"
        ).toLongOrNull() ?: 0L

        MemoryManager.saveString(
            context,
            totalKey,
            (previousSeconds + elapsedSeconds).toString()
        )

        MemoryManager.saveInt(
            context,
            countKey,
            MemoryManager.getInt(context, countKey) + 1
        )

        MemoryManager.remove(context, START_TIME_KEY)

        return (elapsedSeconds / 60L).toInt()
    }

    fun cancelSession(context: Context) {
        MemoryManager.remove(context, START_TIME_KEY)
    }

    fun isSessionActive(context: Context): Boolean {
        return MemoryManager.getString(
            context,
            START_TIME_KEY
        ).isNotBlank()
    }

    fun getTodayStudyMinutes(context: Context): Int {
        val seconds = MemoryManager.getString(
            context,
            TOTAL_PREFIX + today(),
            "0"
        ).toLongOrNull() ?: 0L

        return (seconds / 60L).toInt()
    }

    fun getCompletedSessionsToday(context: Context): Int {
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
        return MemoryManager.getInt(
            context,
            GOAL_KEY,
            120
        )
    }

    fun getGoalProgress(context: Context): Float {
        return (
            getTodayStudyMinutes(context).toFloat() /
                getDailyGoal(context)
            ).coerceIn(0f, 1f)
    }
}