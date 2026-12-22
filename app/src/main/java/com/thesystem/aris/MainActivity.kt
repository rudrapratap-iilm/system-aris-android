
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
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    companion object {
        private const val MIC_REQUEST = 5002
        private const val NOTIFICATION_REQUEST = 5001
        private const val PREFS = "THE_SYSTEM_MEMORY"
        private const val REMINDER_PREF = "reminder_enabled"

        private const val BG = 0xFF050D18.toInt()
        private const val PANEL = 0xFF0D1B2B.toInt()
        private const val CYAN = 0xFF55DFFF.toInt()
        private const val WHITE = 0xFFEAF6FF.toInt()
        private const val MUTED = 0xFF91A9BC.toInt()
        private const val GREEN = 0xFF65E6A5.toInt()
    }

    private val handler = Handler(Looper.getMainLooper())

    private val prefs by lazy {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    private var speechReady = false
    private var handsFreeEnabled = false
    private var activityResumed = false
    private var pendingHandsFree = false
    private var pendingTalk = false

    private var xp = 0
    private var level = 1
    private var quests = 0
    private var habits = 0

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
    private lateinit var questText: TextView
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

        top.addView(
            text("THE SYSTEM", 24f, CYAN, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        top.addView(text("● ONLINE", 11f, GREEN, true))
        root.addView(top)

        root.addView(
            text(
                "ADAPTIVE REAL-TIME INTELLIGENCE SYSTEM",
                10f,
                MUTED,
                false
            ).apply {
                setPadding(0, dp(5), 0, dp(12))
            }
        )

        clockText = text("00:00:00", 22f, WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(3))
        }
        root.addView(clockText)

        root.addView(
            text(
                "PLAYER INTERFACE  •  MAIN DASHBOARD",
                10f,
                MUTED,
                true
            ).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, dp(8))
            }
        )

        coreView = ArisCoreView(this)

        root.addView(
            coreView,
            LinearLayout.LayoutParams(-1, dp(220))
        )

        micText = text("MICROPHONE OFF", 11f, MUTED, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(15))
        }
        root.addView(micText)

        statusText = text("", 16f, WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(5))
        }
        root.addView(statusText)

        xpText = text("", 12f, CYAN, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(8))
        }
        root.addView(xpText)

        xpBar = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            progressTintList =
                android.content.res.ColorStateList.valueOf(CYAN)
            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    0xFF20364A.toInt()
                )
        }

        root.addView(
            xpBar,
            LinearLayout.LayoutParams(-1, dp(7))
        )

        root.addView(section("A.R.I.S. VOICE CONTROL"))

        root.addView(
            makeButton("TAP TO TALK", true) {
                stopHandsFree()
                startListening()
            }
        )

        handsFreeButton = makeButton(
            "ENABLE HANDS-FREE MODE",
            false
        ) {
            toggleHandsFree()
        }
        root.addView(handsFreeButton)

        root.addView(section("SYSTEM LOG"))

        logText = info("A.R.I.S. is initializing...")
        root.addView(panel(logText))

        root.addView(section("PLAYER ACTIVITY"))

        studyText = info("")
        root.addView(panel(studyText))

        root.addView(
            makeButton("START / FINISH STUDY", false) {
                toggleStudy()
            }
        )

        workoutText = info("")
        root.addView(panel(workoutText))

        root.addView(
            makeButton("START / FINISH WORKOUT", false) {
                toggleWorkout()
            }
        )

        habitText = info("")
        root.addView(panel(habitText))

        root.addView(
            makeButton("COMPLETE DAILY HABIT  +10 XP", false) {
                completeHabit()
            }
        )

        root.addView(section("DAILY QUESTS"))

        questText = info("")
        root.addView(panel(questText))

        root.addView(
            makeButton("COMPLETE DAILY QUEST  +20 XP", true) {
                completeQuest()
            }
        )

        root.addView(section("ACTIVITY INTELLIGENCE"))

        usageText = info("Screen-time estimate: checking...")
        root.addView(panel(usageText))

        root.addView(
            makeButton("ENABLE USAGE ACCESS", false) {
                try {
                    startActivity(
                        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    )
                } catch (_: Exception) {
                    setLog("Unable to open Usage Access settings.")
                }
            }
        )

        root.addView(
            makeButton("REFRESH SCREEN TIME", false) {
                refreshUsage()
            }
        )

        root.addView(section("A.R.I.S. REMINDERS"))

        reminderText = info("")
        root.addView(panel(reminderText))

        root.addView(
            makeButton("ENABLE DAILY 6:00 PM REMINDER", false) {
                enableDailyReminder()
            }
        )

        root.addView(
            makeButton("DISABLE DAILY REMINDER", false) {
                disableDailyReminder()
            }
        )

        root.addView(section("SYSTEM INFORMATION"))

        root.addView(
            panel(
                info(
                    "A.R.I.S. voice recognition starts only when activated. " +
                    "Hands-free mode works while this app is open. " +
                    "The microphone is not monitored in the background."
                )
            )
        )

        setContentView(scroll)

        refreshDailyCounters()
        updateStatus()
        updateSessionDetails()
        updateHabitDetails()
        updateQuestDetails()
        updateReminderDetails()
        refreshUsage()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun row(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun info(value: String): TextView {
        return text(value, 13f, WHITE, false).apply {
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
    }

    private fun section(value: String): TextView {
        return text(value, 13f, CYAN, true).apply {
            setPadding(0, dp(22), 0, dp(9))
        }
    }

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), 0xFF1C4964.toInt())
        }
    }

    private fun panel(content: View): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(5), dp(13), dp(5))
            background = rounded(PANEL, 15)
            addView(content)

            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            }
        }
    }

    private fun makeButton(
        label: String,
        primary: Boolean,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false

            setTextColor(
                if (primary) BG else CYAN
            )

            background = rounded(
                if (primary) CYAN else 0xFF10263A.toInt(),
                13
            )

            setPadding(dp(10), dp(5), dp(10), dp(5))

            setOnClickListener {
                action()
            }

            layoutParams = LinearLayout.LayoutParams(
                -1,
                dp(49)
            ).apply {
                topMargin = dp(5)
                bottomMargin = dp(5)
            }
        }
    }

    private fun todayKey(): String {
        val calendar = Calendar.getInstance()
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun refreshDailyCounters() {
        val today = todayKey()

        if (prefs.getString("habit_day", "") != today) {
            habits = 0
            prefs.edit()
                .putInt("habits", 0)
                .putString("habit_day", today)
                .apply()
        }

        if (prefs.getString("quest_day", "") != today) {
            quests = 0
            prefs.edit()
                .putInt("quests", 0)
                .putString("quest_day", today)
                .apply()
        }

        updateHabitDetails()
        updateQuestDetails()
        updateStatus()
    }

    private fun loadProgress() {
        xp = prefs.getInt("xp", 0)
        level = prefs.getInt("level", 1).coerceAtLeast(1)

        quests =
            if (prefs.getString("quest_day", "") == todayKey()) {
                prefs.getInt("quests", 0)
            } else {
                0
            }

        habits =
            if (prefs.getString("habit_day", "") == todayKey()) {
                prefs.getInt("habits", 0)
            } else {
                0
            }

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
        updateQuestDetails()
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

        xpBar.progress = (
            xp.toFloat() / (level * 100) * 100
        ).toInt().coerceIn(0, 100)
    }

    private fun completeQuest() {
        refreshDailyCounters()
        quests++
        addXp(20)
        updateQuestDetails()
        setLog("Quest completed. 20 XP awarded.")
    }

    private fun completeHabit() {
        refreshDailyCounters()
        habits++
        addXp(10)
        updateHabitDetails()
        setLog("Habit recorded. 10 XP awarded.")
    }

    private fun updateQuestDetails() {
        if (::questText.isInitialized) {
            questText.text =
                "Completed today: $quests\n" +
                "Complete a quest to earn 20 XP."
        }
    }

    private fun updateHabitDetails() {
        if (::habitText.isInitialized) {
            habitText.text = "Habits completed today: $habits"
        }
    }

    private fun elapsed(start: Long): Long {
        return if (start <= 0L) {
            0L
        } else {
            (System.currentTimeMillis() - start).coerceAtLeast(0L)
        }
    }

    private fun formatDuration(ms: Long): String {
        val minutes = ms.coerceAtLeast(0L) / 60000L
        val hours = minutes / 60
        val remaining = minutes % 60

        return if (hours > 0) {
            "${hours}h ${remaining}m"
        } else {
            "${remaining}m"
        }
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

        studyText.text =
            "Study time: " +
            formatDuration(studyTotal + elapsed(studyStart)) +
            if (studyStart > 0L) {
                "\nSTATUS: ACTIVE"
            } else {
                "\nSTATUS: INACTIVE"
            }

        workoutText.text =
            "Workout time: " +
            formatDuration(workoutTotal + elapsed(workoutStart)) +
            if (workoutStart > 0L) {
                "\nSTATUS: ACTIVE"
            } else {
                "\nSTATUS: INACTIVE"
            }
    }

    private fun enableDailyReminder() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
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

            prefs.edit()
                .putBoolean(REMINDER_PREF, true)
                .apply()

            updateReminderDetails()
            reply("Daily reminder enabled for 6 PM.")
        } catch (_: Exception) {
            setLog("Could not schedule reminder.")
        }
    }

    private fun disableDailyReminder() {
        try {
            ReminderManager.cancelDailyReminder(this)

            prefs.edit()
                .putBoolean(REMINDER_PREF, false)
                .apply()

            updateReminderDetails()
            reply("Daily reminder disabled.")
        } catch (_: Exception) {
            setLog("Could not disable reminder.")
        }
    }

    private fun updateReminderDetails() {
        if (!::reminderText.isInitialized) return

        val enabled = prefs.getBoolean(REMINDER_PREF, false)

        reminderText.text = if (enabled) {
            "Daily reminder: ON • 6:00 PM"
        } else {
            "Daily reminder: OFF"
        }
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
            usageText.text =
                "Enable Usage Access to view screen-time estimates."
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

            val apps = stats
                .filter { it.totalTimeInForeground > 0 }
                .sortedByDescending { it.totalTimeInForeground }

            val result = StringBuilder()

            result.append("TODAY'S SCREEN-TIME ESTIMATE\n")
            result.append("MOST USED APPS\n")

            for (item in apps.take(5)) {
                val name = try {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(
                            item.packageName,
                            0
                        )
                    ).toString()
                } catch (_: Exception) {
                    item.packageName
                }

                result.append(
                    "$name — ${formatDuration(item.totalTimeInForeground)}\n"
                )
            }

            usageText.text = result.toString()
        } catch (_: Exception) {
            usageText.text = "Unable to read usage information."
        }
    }

    private fun startListening() {
        if (
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingTalk = true

            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                MIC_REQUEST
            )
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
            stopHandsFree()
            return
        }

        if (
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingHandsFree = true

            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                MIC_REQUEST
            )
            return
        }

        handsFreeEnabled = true
        handsFreeButton.text = "STOP HANDS-FREE MODE"

        updateMicState(true)
        setLog("Hands-free mode activated.")
        beginRecognition()
    }

    private fun stopHandsFree() {
        handsFreeEnabled = false
        handler.removeCallbacks(listeningRestart)

        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }

        updateMicState(false)

        if (::handsFreeButton.isInitialized) {
            handsFreeButton.text = "ENABLE HANDS-FREE MODE"
        }

        setLog("Hands-free mode stopped.")
    }

    private fun beginRecognition() {
        if (!activityResumed) return

        if (
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            updateMicState(false)
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setLog("Speech recognition is unavailable.")
            stopHandsFree()
            return
        }

        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this)

                recognizer?.setRecognitionListener(
                    object : RecognitionListener {

                        override fun onReadyForSpeech(params: Bundle?) {
                            updateMicState(true)
                            setLog("A.R.I.S. is listening...")
                        }

                        override fun onBeginningOfSpeech() {
                            setLog("Voice detected...")
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            if (::coreView.isInitialized) {
                                coreView.setAudioLevel(rmsdB)
                            }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {
                        }

                        override fun onEndOfSpeech() {
                            updateMicState(false)
                        }

                        override fun onError(error: Int) {
                            updateMicState(false)

                            if (handsFreeEnabled && activityResumed) {
                                handler.removeCallbacks(listeningRestart)
                                handler.postDelayed(
                                    listeningRestart,
                                    1200
                                )
                            } else {
                                setLog("Listening ended. Tap to talk again.")
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            updateMicState(false)

                            val matches = results?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )

                            val command = matches?.firstOrNull()

                            if (!command.isNullOrBlank()) {
                                handleCommand(command)
                            } else if (handsFreeEnabled) {
                                handler.postDelayed(
                                    listeningRestart,
                                    1000
                                )
                            }
                        }

                        override fun onPartialResults(
                            partialResults: Bundle?
                        ) {
                        }

                        override fun onEvent(
                            eventType: Int,
                            params: Bundle?
                        ) {
                        }
                    }
                )
            }

            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    Locale.getDefault()
                )

                putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    false
                )

                putExtra(
                    RecognizerIntent.EXTRA_MAX_RESULTS,
                    3
                )
            }

            recognizer?.startListening(intent)

        } catch (_: Exception) {
            updateMicState(false)
            setLog("Unable to start voice recognition.")

            if (handsFreeEnabled) {
                handler.postDelayed(listeningRestart, 1500)
            }
        }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.getDefault())

        setLog("YOU: $raw")

        when {
            command.contains("hello") ||
            command.contains("hi aris") -> {
                reply("Hello. A.R.I.S. systems are online.")
            }

            command.contains("time") -> {
                val time = Calendar.getInstance().let {
                    String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        it.get(Calendar.HOUR_OF_DAY),
                        it.get(Calendar.MINUTE)
                    )
                }

                reply("The current time is $time.")
            }

            command.contains("level") ||
            command.contains("experience") -> {
                reply(
                    "Your current player level is $level. " +
                    "You have $xp experience points."
                )
            }

            command.contains("start study") -> {
                if (studyStart == 0L) {
                    toggleStudy()
                } else {
                    reply("Your study session is already active.")
                }
            }

            command.contains("stop study") ||
            command.contains("finish study") -> {
                if (studyStart > 0L) {
                    toggleStudy()
                } else {
                    reply("There is no active study session.")
                }
            }

            command.contains("start workout") -> {
                if (workoutStart == 0L) {
                    toggleWorkout()
                } else {
                    reply("Your workout session is already active.")
                }
            }

            command.contains("stop workout") ||
            command.contains("finish workout") -> {
                if (workoutStart > 0L) {
                    toggleWorkout()
                } else {
                    reply("There is no active workout session.")
                }
            }

            command.contains("complete habit") -> {
                completeHabit()
                reply("Daily habit recorded.")
            }

            command.contains("complete quest") -> {
                completeQuest()
                reply("Daily quest recorded.")
            }

            command.contains("refresh screen time") -> {
                refreshUsage()
                reply("Screen-time information refreshed.")
            }

            command.contains("stop listening") ||
            command.contains("stop hands free") -> {
                stopHandsFree()
                reply("Hands-free mode stopped.")
            }

            command.contains("help") ||
            command.contains("commands") -> {
                reply(
                    "You can ask for the time, player level, " +
                    "start or stop study, start or stop workout, " +
                    "complete a habit, or complete a quest."
                )
            }

            else -> {
                reply(
                    "I heard you say: $raw. " +
                    "That command is not available yet."
                )
            }
        }
    }

    private fun updateMicState(active: Boolean) {
        if (!::micText.isInitialized) return

        micText.text = if (active) {
            "● MICROPHONE ACTIVE"
        } else {
            "MICROPHONE OFF"
        }

        micText.setTextColor(
            if (active) GREEN else MUTED
        )

        if (::coreView.isInitialized) {
            coreView.setListening(active)
        }
    }

    private fun setLog(message: String) {
        if (::logText.isInitialized) {
            logText.text = message
        }
    }

    private fun reply(message: String) {
        setLog("A.R.I.S.: $message")

        if (speechReady) {
            try {
                tts?.speak(
                    message,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "aris_reply"
                )
            } catch (_: Exception) {
            }
        }

        if (handsFreeEnabled && activityResumed) {
            handler.removeCallbacks(listeningRestart)
            handler.postDelayed(listeningRestart, 2800)
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            speechReady = true

            tts?.language = Locale.getDefault()
            tts?.setSpeechRate(1.0f)
            tts?.setPitch(0.95f)

            setLog("A.R.I.S. voice system ready.")
        } else {
            speechReady = false
            setLog("Voice output is unavailable.")
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == MIC_REQUEST) {
            val granted =
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED

            if (granted) {
                when {
                    pendingHandsFree -> {
                        pendingHandsFree = false
                        pendingTalk = false

                        handsFreeEnabled = true
                        handsFreeButton.text = "STOP HANDS-FREE MODE"

                        updateMicState(true)
                        beginRecognition()
                    }

                    pendingTalk -> {
                        pendingTalk = false
                        startListening()
                    }
                }
            } else {
                pendingHandsFree = false
                pendingTalk = false
                stopHandsFree()
                setLog("Microphone permission was not granted.")
            }
        }

        if (requestCode == NOTIFICATION_REQUEST) {
            if (
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                scheduleReminder()
            } else {
                setLog("Notification permission was not granted.")
            }
        }
    }

    override fun onResume() {
        super.onResume()

        activityResumed = true

        handler.removeCallbacks(clockUpdater)
        handler.post(clockUpdater)

        if (handsFreeEnabled) {
            handler.removeCallbacks(listeningRestart)
            handler.postDelayed(listeningRestart, 700)
        }

        refreshUsage()
    }

    override fun onPause() {
        activityResumed = false

        handler.removeCallbacks(clockUpdater)
        handler.removeCallbacks(listeningRestart)

        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }

        updateMicState(false)

        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }

        recognizer = null

        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }

        tts = null

        super.onDestroy()
    }

    private inner class ArisCoreView(
        context: Context
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var rotation = 0f
        private var listening = false
        private var audioLevel = 0f
        private var pulse = 0f

        private val animator =
            android.animation.ValueAnimator.ofFloat(0f, 360f).apply {

                duration = 8000L
                repeatCount =
                    android.animation.ValueAnimator.INFINITE

                interpolator = LinearInterpolator()

                addUpdateListener {
                    rotation = it.animatedValue as Float
                    pulse += 0.045f

                    invalidate()
                }
            }

        init {
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }

        fun setListening(active: Boolean) {
            listening = active
            invalidate()
        }

        fun setAudioLevel(level: Float) {
            audioLevel = level.coerceIn(0f, 12f)
            invalidate()
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()

            if (!animator.isStarted) {
                animator.start()
            }
        }

        override fun onDetachedFromWindow() {
            animator.cancel()
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cx = width / 2f
            val cy = height / 2f

            val base = minOf(width, height) * 0.31f
            val glow = if (listening) {
                1.25f
            } else {
                1f
            }

            val radius = base * (
                1f + sin(pulse.toDouble()).toFloat() * 0.035f
            ) * glow

            paint.style = Paint.Style.FILL

            paint.shader = RadialGradient(
                cx,
                cy,
                radius * 1.8f,
                intArrayOf(
                    0x6655DFFF,
                    0x2255DFFF,
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )

            canvas.drawCircle(
                cx,
                cy,
                radius * 1.8f,
                paint
            )

            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1.5f).toFloat()
            paint.color = CYAN

            canvas.drawCircle(cx, cy, radius, paint)

            paint.color = 0xFF277A9E.toInt()
            paint.strokeWidth = dp(1f).toFloat()

            canvas.drawCircle(
                cx,
                cy,
                radius * 0.78f,
                paint
            )

            canvas.save()
            canvas.rotate(rotation, cx, cy)

            paint.color = CYAN
            paint.strokeWidth = dp(2f).toFloat()

            val outer = radius * 1.18f

            canvas.drawArc(
                cx - outer,
                cy - outer,
                cx + outer,
                cy + outer,
                25f,
                80f,
                false,
                paint
            )

            canvas.drawArc(
                cx - outer,
                cy - outer,
                cx + outer,
                cy + outer,
                205f,
                80f,
                false,
                paint
            )

            paint.style = Paint.Style.FILL

            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0)

                val x = cx + cos(angle).toFloat() * outer
                val y = cy + sin(angle).toFloat() * outer

                canvas.drawCircle(
                    x,
                    y,
                    dp(2).toFloat(),
                    paint
                )
            }

            canvas.restore()

            val innerRadius = radius * 0.62f

            paint.style = Paint.Style.FILL

            paint.shader = RadialGradient(
                cx,
                cy,
                innerRadius,
                intArrayOf(
                    0xFF1B719A.toInt(),
                    0xFF0B2941.toInt(),
                    0xFF071522.toInt()
                ),
                null,
                Shader.TileMode.CLAMP
            )

            canvas.drawCircle(
                cx,
                cy,
                innerRadius,
                paint
            )

            paint.shader = null

            paint.color = CYAN
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = dp(24).toFloat()
            paint.style = Paint.Style.FILL

            canvas.drawText(
                "A.R.I.S.",
                cx,
                cy + dp(7),
                paint
            )

            paint.textSize = dp(9).toFloat()
            paint.color = WHITE

            canvas.drawText(
                if (listening) "LISTENING" else "SYSTEM ONLINE",
                cx,
                cy + dp(27),
                paint
            )

            if (listening) {
                paint.color = GREEN
                paint.textSize = dp(10).toFloat()

                canvas.drawText(
                    "VOICE ACTIVE",
                    cx,
                    cy + radius + dp(30),
                    paint
                )
            }

            paint.color = CYAN
            paint.textSize = dp(10).toFloat()

            val bars = 19
            val barWidth = dp(3).toFloat()
            val spacing = dp(6).toFloat()
            val totalWidth = (bars - 1) * spacing

            for (i in 0 until bars) {
                val wave = sin(
                    (pulse * 2 + i * 0.45).toDouble()
                ).toFloat()

                val heightFactor =
                    if (listening) {
                        0.35f +
                        (wave + 1f) * 0.22f +
                        audioLevel * 0.035f
                    } else {
                        0.2f + (wave + 1f) * 0.13f
                    }

                val barHeight = dp(22) * heightFactor

                val x = cx - totalWidth / 2 + i * spacing

                canvas.drawRoundRect(
                    x,
                    cy + radius + dp(39) - barHeight,
                    x + barWidth,
                    cy + radius + dp(39),
                    dp(2).toFloat(),
                    dp(2).toFloat(),
                    paint
                )
            }
        }
    }
}
