package com.thesystem.aris

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.*
import java.util.Calendar
import java.util.Locale
import kotlin.math.sin

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    companion object {
        private const val MIC_REQUEST = 5002
        private const val NOTIFICATION_REQUEST = 5001
        private const val REMINDER_PREF = "reminder_enabled"
        private const val PREFS = "THE_SYSTEM_MEMORY"
        private const val BG = 0xFF050D18.toInt()
        private const val PANEL = 0xFF0D1B2B.toInt()
        private const val CYAN = 0xFF55DFFF.toInt()
        private const val WHITE = 0xFFEAF6FF.toInt()
        private const val MUTED = 0xFF91A9BC.toInt()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var handsFreeEnabled = false
    private var activityResumed = false
    private var speechReady = false
    private var pendingHandsFree = false
    private var xp = 0
    private var level = 1
    private var quests = 0
    private var habits = 0
    private var dailyUsageMs = 0L
    private var studyStart = 0L
    private var workoutStart = 0L
    private var studyTotal = 0L
    private var workoutTotal = 0L

    private lateinit var statusText: TextView
    private lateinit var clockText: TextView
    private lateinit var xpText: TextView
    private lateinit var xpBar: ProgressBar
    private lateinit var micText: TextView
    private lateinit var logText: TextView
    private lateinit var studyText: TextView
    private lateinit var workoutText: TextView
    private lateinit var habitText: TextView
    private lateinit var reminderText: TextView
    private lateinit var usageText: TextView
    private lateinit var handsFreeButton: Button
    private lateinit var coreView: ArisCoreView

    private val clockUpdater = object : Runnable {
        override fun run() {
            if (::clockText.isInitialized) {
                val now = Calendar.getInstance()
                clockText.text = String.format(
                    Locale.getDefault(),
                    "%02d:%02d:%02d",
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE),
                    now.get(Calendar.SECOND)
                )
            }
            updateSessionDetails()
            handler.postDelayed(this, 1000)
        }
    }

    private val listeningRestart = Runnable {
        if (handsFreeEnabled && activityResumed) {
            beginRecognition()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility = 0

        loadProgress()
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            setBackgroundColor(BG)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(BG)
            addView(root)
        }

        val top = row()
        val brand = text("THE SYSTEM", 23f, CYAN, true)
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("● ONLINE", 11f, 0xFF65E6A5.toInt(), true))
        root.addView(top)

        root.addView(text(
            "ADAPTIVE REAL-TIME INTELLIGENCE SYSTEM",
            10f, MUTED, false
        ).apply {
            setPadding(0, dp(5), 0, dp(12))
        })

        clockText = text("00:00:00", 18f, WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(2))
        }
        root.addView(clockText)

        root.addView(text(
            "PLAYER INTERFACE  •  MAIN DASHBOARD",
            10f, MUTED, true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(8))
        })

        coreView = ArisCoreView(this)
        root.addView(coreView, LinearLayout.LayoutParams(
            -1, dp(205)
        ))

        micText = text("MICROPHONE OFF", 11f, MUTED, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(14))
        }
        root.addView(micText)

        statusText = text("", 15f, WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(5))
        }
        root.addView(statusText)

        xpText = text("", 12f, CYAN, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(7))
        }
        root.addView(xpText)

        xpBar = ProgressBar(this, null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(CYAN)
            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(0xFF20364A.toInt())
        }
        root.addView(xpBar, LinearLayout.LayoutParams(-1, dp(7)))

        root.addView(section("A.R.I.S. VOICE CONTROL"))

        val talkButton = makeButton("TAP TO TALK", true) {
            handsFreeEnabled = false
            updateMicState(false)
            startListening()
        }
        root.addView(talkButton)

        handsFreeButton = makeButton("ENABLE HANDS-FREE MODE", false) {
            toggleHandsFree()
        }
        root.addView(handsFreeButton)

        root.addView(section("SYSTEM LOG"))
        logText = info("A.R.I.S. is initializing...")
        root.addView(panel(logText))

        root.addView(section("PLAYER ACTIVITY"))

        studyText = info("")
        root.addView(panel(studyText))
        root.addView(makeButton("START / FINISH STUDY", false) {
            toggleStudy()
        })

        workoutText = info("")
        root.addView(panel(workoutText))
        root.addView(makeButton("START / FINISH WORKOUT", false) {
            toggleWorkout()
        })

        habitText = info("")
        root.addView(panel(habitText))
        root.addView(makeButton("COMPLETE DAILY HABIT  +10 XP", false) {
            completeHabit()
        })

        root.addView(section("DAILY QUESTS"))
        root.addView(panel(info(
            "Completed today: $quests\nComplete a quest to earn 20 XP."
        )))
        root.addView(makeButton("COMPLETE DAILY QUEST  +20 XP", true) {
            completeQuest()
        })

        root.addView(section("ACTIVITY INTELLIGENCE"))
        usageText = info("Screen-time estimate: checking...")
        root.addView(panel(usageText))
        root.addView(makeButton("ENABLE USAGE ACCESS", false) {
            try {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: Exception) {
                setLog("Unable to open Usage Access settings.")
            }
        })
        root.addView(makeButton("REFRESH SCREEN TIME", false) {
            refreshUsage()
        })

        root.addView(section("A.R.I.S. REMINDERS"))
        reminderText = info("")
        root.addView(panel(reminderText))
        root.addView(makeButton("ENABLE DAILY 6:00 PM REMINDER", false) {
            enableDailyReminder()
        })
        root.addView(makeButton("DISABLE DAILY REMINDER", false) {
            disableDailyReminder()
        })

        root.addView(section("SYSTEM INFORMATION"))
        root.addView(info(
            "A.R.I.S. runs voice recognition only when activated. " +
            "Hands-free mode works while this app is open. " +
            "No background microphone monitoring."
        ))

        setContentView(scroll)

        refreshDailyCounters()
        updateStatus()
        updateSessionDetails()
        updateHabitDetails()
        updateReminderDetails()
        refreshUsage()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun row(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun info(value: String): TextView =
        text(value, 13f, WHITE, false).apply {
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }

    private fun section(value: String): TextView =
        text(value, 13f, CYAN, true).apply {
            setPadding(0, dp(22), 0, dp(9))
        }

    private fun panel(content: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(5), dp(13), dp(5))
            background = rounded(PANEL, 15)
            addView(content)
        }.also {
            it.layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            }
        }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), 0xFF1C4964.toInt())
        }

    private fun makeButton(
        label: String,
        primary: Boolean,
        action: () -> Unit
    ): Button = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setTextColor(if (primary) BG else CYAN)
        background = rounded(
            if (primary) CYAN else 0xFF10263A.toInt(), 13
        )
        setPadding(dp(10), dp(5), dp(10), dp(5))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(49)).apply {
            topMargin = dp(5)
            bottomMargin = dp(5)
        }
    }

    private fun todayKey(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun refreshDailyCounters() {
        val today = todayKey()
        if (prefs.getString("habit_day", "") != today) {
            habits = 0
            prefs.edit().putInt("habits", 0)
                .putString("habit_day", today).apply()
        }
        if (prefs.getString("quest_day", "") != today) {
            quests = 0
            prefs.edit().putInt("quests", 0)
                .putString("quest_day", today).apply()
        }
        updateHabitDetails()
        updateStatus()
    }

    private fun loadProgress() {
        xp = prefs.getInt("xp", 0)
        level = prefs.getInt("level", 1).coerceAtLeast(1)
        quests = if (prefs.getString("quest_day", "") == todayKey())
            prefs.getInt("quests", 0) else 0
        habits = if (prefs.getString("habit_day", "") == todayKey())
            prefs.getInt("habits", 0) else 0
        studyTotal = prefs.getLong("study_total", 0L)
        workoutTotal = prefs.getLong("workout_total", 0L)
        studyStart = prefs.getLong("study_start", 0L)
        workoutStart = prefs.getLong("workout_start", 0L)
    }

    private fun saveProgress() {
        prefs.edit()
            .putInt("xp", xp)
            .putInt("level", level)
            .putInt("quests", quests)
            .putString("quest_day", todayKey())
            .putInt("habits", habits)
            .putString("habit_day", todayKey())
            .putLong("study_total", studyTotal)
            .putLong("workout_total", workoutTotal)
            .putLong("study_start", studyStart)
            .putLong("workout_start", workoutStart)
            .apply()
        updateStatus()
        updateHabitDetails()
    }

    private fun addXp(amount: Int) {
        xp += amount
        while (xp >= level * 100) {
            xp -= level * 100
            level++
            setLog("LEVEL UP! You reached level $level.")
        }
        saveProgress()
    }

    private fun updateStatus() {
        if (!::statusText.isInitialized) return
        statusText.text = "PLAYER LEVEL  $level"
        xpText.text = "EXPERIENCE  $xp / ${level * 100} XP"
        xpBar.progress = ((xp.toFloat() / (level * 100)) * 100)
            .toInt().coerceIn(0, 100)
    }

    private fun completeQuest() {
        refreshDailyCounters()
        quests++
        addXp(20)
        setLog("Quest completed. 20 XP awarded.")
    }

    private fun completeHabit() {
        refreshDailyCounters()
        habits++
        addXp(10)
        setLog("Habit recorded. 10 XP awarded.")
    }

    private fun elapsed(start: Long): Long =
        if (start <= 0L) 0L
        else (System.currentTimeMillis() - start).coerceAtLeast(0L)

    private fun formatDuration(ms: Long): String {
        val minutes = ms.coerceAtLeast(0L) / 60000L
        val hours = minutes / 60
        val remaining = minutes % 60
        return if (hours > 0) "${hours}h ${remaining}m"
        else "${remaining}m"
    }

    private fun toggleStudy() {
        if (studyStart == 0L) {
            studyStart = System.currentTimeMillis()
            saveProgress()
            reply("Study session started.")
        } else {
            studyTotal += elapsed(studyStart)
            studyStart = 0L
            addXp(10)
            reply("Study session completed. 10 XP awarded.")
        }
        updateSessionDetails()
    }

    private fun toggleWorkout() {
        if (workoutStart == 0L) {
            workoutStart = System.currentTimeMillis()
            saveProgress()
            reply("Workout session started.")
        } else {
            workoutTotal += elapsed(workoutStart)
            workoutStart = 0L
            addXp(10)
            reply("Workout session recorded. 10 XP awarded.")
        }
        updateSessionDetails()
    }

    private fun updateSessionDetails() {
        if (!::studyText.isInitialized) return
        studyText.text = "Study time: " +
            formatDuration(studyTotal + elapsed(studyStart)) +
            if (studyStart > 0L) "\nSTATUS: ACTIVE" else "\nSTATUS: INACTIVE"

        workoutText.text = "Workout time: " +
            formatDuration(workoutTotal + elapsed(workoutStart)) +
            if (workoutStart > 0L) "\nSTATUS: ACTIVE" else "\nSTATUS: INACTIVE"
    }

    private fun updateHabitDetails() {
        if (::habitText.isInitialized) {
            habitText.text = "Habits completed today: $habits"
        }
    }

    private fun enableDailyReminder() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_REQUEST
            )
            return
        }
        scheduleReminder()
    }

    private fun scheduleReminder() {
        try {
            ReminderManager.scheduleDailyReminder(this, 18, 0)
            prefs.edit().putBoolean(REMINDER_PREF, true).apply()
            updateReminderDetails()
            reply("Daily reminder enabled for 6 PM.")
        } catch (_: Exception) {
            setLog("Could not schedule reminder.")
        }
    }

    private fun disableDailyReminder() {
        try {
            ReminderManager.cancelDailyReminder(this)
            prefs.edit().putBoolean(REMINDER_PREF, false).apply()
            updateReminderDetails()
            reply("Daily reminder disabled.")
        } catch (_: Exception) {
            setLog("Could not disable reminder.")
        }
    }

    private fun updateReminderDetails() {
        if (!::reminderText.isInitialized) return
        val enabled = prefs.getBoolean(REMINDER_PREF, false)
        reminderText.text = if (enabled)
            "Daily reminder: ON • 6:00 PM"
        else "Daily reminder: OFF"
    }

    private fun hasUsageAccess(): Boolean {
        return try {
            val ops = getSystemService(Context.APP_OPS_SERVICE)
                as AppOpsManager
            ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                applicationInfo.uid,
                packageName
            ) == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun refreshUsage() {
        if (!::usageText.isInitialized) return
        if (!hasUsageAccess()) {
            usageText.text = "Enable Usage Access to view screen-time estimates."
            return
        }
        try {
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val manager = getSystemService(Context.USAGE_STATS_SERVICE)
                as UsageStatsManager
            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                start,
                System.currentTimeMillis()
            )

            if (stats.isNullOrEmpty()) {
                usageText.text = "No usage data available yet."
                return
            }

            val apps = stats.filter { it.totalTimeInForeground > 0 }
                .sortedByDescending { it.totalTimeInForeground }

            dailyUsageMs = apps.sumOf { it.totalTimeInForeground }
            val result = StringBuilder()
            result.append("TODAY'S ESTIMATE: ${formatDuration(dailyUsageMs)}\n")
            result.append("MOST USED APPS\n")
            for (item in apps.take(5)) {
                val name = try {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(item.packageName, 0)
                    ).toString()
                } catch (_: Exception) {
                    item.packageName
                }
                result.append("$name — ${formatDuration(item.totalTimeInForeground)}\n")
            }
            usageText.text = result.toString()
        } catch (_: Exception) {
            usageText.text = "Unable to read usage information."
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MIC_REQUEST)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech recognition is unavailable on this device.")
            return
        }
        beginRecognition()
    }

    private fun toggleHandsFree() {
        if (handsFreeEnabled) {
            handsFreeEnabled = false
            handler.removeCallbacks(listeningRestart)
            try { recognizer?.cancel() } catch (_: Exception) {}
  