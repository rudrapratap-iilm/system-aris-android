package com.thesystem.aris.features.habits

import android.content.Context
import com.thesystem.aris.storage.MemoryManager
import java.time.LocalDate

/**
 * Manages daily habits and completion streaks.
 */
object HabitManager {

    private const val HABIT_LIST_KEY = "habit_list"
    private const val COMPLETED_PREFIX = "habit_completed_"
    private const val STREAK_PREFIX = "habit_streak_"
    private const val LAST_DATE_PREFIX = "habit_last_date_"

    private fun today(): String {
        return LocalDate.now().toString()
    }

    private fun getHabitIds(context: Context): MutableSet<String> {
        return MemoryManager.getString(
            context,
            HABIT_LIST_KEY
        ).split("|")
            .filter { it.isNotBlank() }
            .toMutableSet()
    }

    fun addHabit(context: Context, habitName: String): Boolean {
        val name = habitName.trim()

        if (name.isBlank()) return false

        val id = name.lowercase().replace(" ", "_")

        val habits = getHabitIds(context)

        if (!habits.add(id)) return false

        MemoryManager.saveString(
            context,
            HABIT_LIST_KEY,
            habits.joinToString("|")
        )

        MemoryManager.saveString(
            context,
            "habit_name_$id",
            name
        )

        return true
    }

    fun getHabits(context: Context): List<String> {
        return getHabitIds(context).map { id ->
            MemoryManager.getString(
                context,
                "habit_name_$id",
                id
            )
        }
    }

    fun completeHabit(
        context: Context,
        habitName: String
    ): Boolean {
        val id = habitName.trim()
            .lowercase()
            .replace(" ", "_")

        if (id !in getHabitIds(context)) return false

        val completionKey = COMPLETED_PREFIX + today()

        val completed = MemoryManager.getString(
            context,
            completionKey
        ).split("|").filter { it.isNotBlank() }.toMutableSet()

        if (!completed.add(id)) return false

        MemoryManager.saveString(
            context,
            completionKey,
            completed.joinToString("|")
        )

        val lastDate = MemoryManager.getString(
            context,
            LAST_DATE_PREFIX + id
        )

        val currentDate = LocalDate.now()

        val previousStreak = MemoryManager.getInt(
            context,
            STREAK_PREFIX + id,
            0
        )

        val newStreak = when {
            lastDate == currentDate.toString() -> previousStreak
            lastDate == currentDate.minusDays(1).toString() ->
                previousStreak + 1
            else -> 1
        }

        MemoryManager.saveInt(
            context,
            STREAK_PREFIX + id,
            newStreak
        )

        MemoryManager.saveString(
            context,
            LAST_DATE_PREFIX + id,
            currentDate.toString()
        )

        return true
    }

    fun isCompletedToday(
        context: Context,
        habitName: String
    ): Boolean {
        val id = habitName.trim()
            .lowercase()
            .replace(" ", "_")

        return id in MemoryManager.getString(
            context,
            COMPLETED_PREFIX + today()
        ).split("|")
    }

    fun getStreak(
        context: Context,
        habitName: String
    ): Int {
        val id = habitName.trim()
            .lowercase()
            .replace(" ", "_")

        return MemoryManager.getInt(
            context,
            STREAK_PREFIX + id,
            0
        )
    }

    fun removeHabit(
        context: Context,
        habitName: String
    ) {
        val id = habitName.trim()
            .lowercase()
            .replace(" ", "_")

        val habits = getHabitIds(context)
        habits.remove(id)

        MemoryManager.saveString(
            context,
            HABIT_LIST_KEY,
            habits.joinToString("|")
        )
    }
}