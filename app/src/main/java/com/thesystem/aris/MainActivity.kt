package com.thesystem.aris

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    companion object {
        private const val MICROPHONE_PERMISSION_REQUEST = 5002
        private const val NOTIFICATION_PERMISSION_REQUEST = 5001
        private const val REMINDER_PREF = "reminder_enabled"
    }

    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    private val handler = Handler(Looper.getMainLooper())

    private val sessionUpdater = object : Runnable {
        override fun run() {
            updateSessionDetails()
            handler.postDelayed(this, 1000)
        }
    }

    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var usageDetails: TextView
    private lateinit var studyDetails: TextView
    private lateinit var workoutDetails: TextView
    private lateinit var habitDetails: TextView
    private lateinit var reminderDetails: TextView

    private var xp = 0
    private var level = 1
    private var quests = 0
    private var dailyUsageMs = 0L

    private var studyStart = 0L
    private var workoutStart = 0L
    private var studyTotal = 0L
    private var workoutTotal = 0L
    private var habits = 0

    private val prefs by lazy {
        getSharedPreferences("THE_SYSTEM_MEMORY", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadProgress()
        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFF07111F.toInt())
        }

        fun heading(text: String): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = 19f
                setTextColor(0xFF62D9FF.toInt())
                setPadding(0, 24, 0, 10)
            }
        }

        fun info(text: String): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = 15f
                setTextColor(0xFFE3EDF7.toInt())
                setPadding(4, 8, 4, 12)
            }
        }

        fun button(text: String, action: () -> Unit): Button {
            return Button(this).apply {
                this.text = text
                setOnClickListener { action() }
            }
        }

        val title = TextView(this).apply {
            text = "THE SYSTEM"
            textSize = 30f
            setTextColor(0xFF62D9FF.toInt())
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "A.R.I.S. • Adaptive Real-time Intelligence System"
            textSize = 13f
            setTextColor(0xFFB8C9D9.toInt())
            gravity = Gravity.CENTER
        }

        status = info("")
        status.gravity = Gravity.CENTER

        usageDetails = info("Screen time: Checking...")
        studyDetails = info("Study time: 0 minutes")
        workoutDetails = info("Workout time: 0 minutes")
        habitDetails = info("Habits completed today: 0")
        reminderDetails = info("Daily reminder: Checking...")
        log = info("ARIS online.")

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(status)

        layout.addView(button("TAP TO TALK TO ARIS") {
            startListening()
        })

        layout.addView(button("COMPLETE DAILY QUEST (+20 XP)") {
            refreshDailyCounters()
            xp += 20
            quests++
            checkLevel()
            saveProgress()
            updateStatus()
            reply("Quest recorded. Twenty experience points awarded.")
        })

        layout.addView(heading("ACTIVITY INTELLIGENCE"))
        layout.addView(usageDetails)

        layout.addView(button("ENABLE USAGE ACCESS") {
            try {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (e: Exception) {
                log.text = "Unable to open Usage Access settings."
            }
        })

        layout.addView(button("REFRESH SCREEN TIME") {
            refreshUsage()
        })

        layout.addView(heading("STUDY INTELLIGENCE"))
        layout.addView(studyDetails)

        layout.addView(button("START / FINISH STUDY SESSION") {
            toggleStudy()
        })

        layout.addView(heading("WORKOUT INTELLIGENCE"))
        layout.addView(workoutDetails)

        layout.addView(button("START / FINISH WORKOUT SESSION") {
            toggleWorkout()
        })

        layout.addView(heading("DAILY HABITS"))
        layout.addView(habitDetails)

        layout.addView(button("COMPLETE A DAILY HABIT (+10 XP)") {
            refreshDailyCounters()
            habits++
            xp += 10
            checkLevel()
            saveProgress()
            updateStatus()
            updateHabitDetails()
            reply("Habit recorded. Ten experience points awarded.")
        })

        layout.addView(heading("A.R.I.S. REMINDERS"))
        layout.addView(reminderDetails)

        layout.addView(button("ENABLE DAILY 6:00 PM REMINDER") {
            enableDailyReminder()
        })

        layout.addView(button("DISABLE DAILY REMINDER") {
            disableDailyReminder()
        })

        layout.addView(heading("SYSTEM LOG"))
        layout.addView(log)

        setContentView(
            ScrollView(this).apply {
                addView(layout)
                setBackgroundColor(0xFF07111F.toInt())
            }
        )

        updateStatus()
        updateSessionDetails()
        updateHabitDetails()
        updateReminderDetails()
        refreshUsage()
    }

    private fun todayKey(): String {
        val calendar = Calendar.getInstance()
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun refreshDailyCounters() {
        val today = todayKey()

        if (prefs.getString("habit_day", "") != today) {
            habits = 0
        }

        if (prefs.getString("quest_day", "") != today) {
            quests = 0
        }

        prefs.edit()
            .putString("habit_day", today)
            .putString("quest_day", today)
            .apply()

        updateHabitDetails()
        updateStatus()
    }

    private fun loadProgress() {
        xp = prefs.getInt("xp", 0)
        level = prefs.getInt("level", 1)

        val today = todayKey()

        quests = if (prefs.getString("quest_day", "") == today) {
            prefs.getInt("quests", 0)
        } else {
            0
        }

        habits = if (prefs.getString("habit_day", "") == today) {
            prefs.getInt("habits", 0)
        } else {
            0
        }

        studyTotal = prefs.getLong("study_total", 0L)
        workoutTotal = prefs.getLong("workout_total", 0L)

        studyStart = prefs.getLong("study_start", 0L)
        workoutStart = prefs.getLong("workout_start", 0L)

        refreshDailyCounters()
    }

    private fun saveProgress() {
        prefs.edit()
            .putInt("xp", xp)
            .putInt("level", level)
            .putInt("quests", quests)
            .putString("quest_day", todayKey())
            .putLong("study_total", studyTotal)
            .putLong("workout_total", workoutTotal)
            .putLong("study_start", studyStart)
            .putLong("workout_start", workoutStart)
            .putString("habit_day", todayKey())
            .putInt("habits", habits)
            .apply()
    }

    private fun checkLevel() {
        while (xp >= level * 100) {
            xp -= level * 100
            level++
        }
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        status.text = "LEVEL $level • XP $xp • QUESTS TODAY $quests"
    }

    private fun elapsedSince(start: Long): Long {
        if (start <= 0L) return 0L
        return (System.currentTimeMillis() - start).coerceAtLeast(0L)
    }

    private fun toggleStudy() {
        if (studyStart == 0L) {
            studyStart = System.currentTimeMillis()
            saveProgress()
            reply("Study session started.")
        } else {
            studyTotal += elapsedSince(studyStart)
            studyStart = 0L

            xp += 10
            checkLevel()
            saveProgress()
            updateStatus()
            reply("Study session completed. Ten experience points awarded.")
        }

        updateSessionDetails()
    }

    private fun toggleWorkout() {
        if (workoutStart == 0L) {
            workoutStart = System.currentTimeMillis()
            saveProgress()
            reply("Workout session started. Have a safe session.")
        } else {
            workoutTotal += elapsedSince(workoutStart)
            workoutStart = 0L

            xp += 10
            checkLevel()
            saveProgress()
            updateStatus()
            reply("Workout session recorded. Ten experience points awarded.")
        }

        updateSessionDetails()
    }

    private fun updateSessionDetails() {
        if (!::studyDetails.isInitialized) return

        val studyRunning = elapsedSince(studyStart)
        val workoutRunning = elapsedSince(workoutStart)

        studyDetails.text =
            "Total study time: ${formatDuration(studyTotal + studyRunning)}" +
            if (studyStart > 0L) "\nStatus: Session running" else "\nStatus: Inactive"

        workoutDetails.text =
            "Total workout time: ${formatDuration(workoutTotal + workoutRunning)}" +
            if (workoutStart > 0L) "\nStatus: Session running" else "\nStatus: Inactive"
    }

    private fun updateHabitDetails() {
        if (!::habitDetails.isInitialized) return
        habitDetails.text = "Habits completed today: $habits"
    }

    private fun formatDuration(milliseconds: Long): String {
        val minutes = milliseconds.coerceAtLeast(0L) / 60000
        val hours = minutes / 60
        val remaining = minutes % 60

        return if (hours > 0) {
            "${hours}h ${remaining}m"
        } else {
            "${remaining}m"
        }
    }

    private fun enableDailyReminder() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST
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
        } catch (e: Exception) {
            log.text = "Could not schedule the reminder."
        }
    }

    private fun disableDailyReminder() {
        try {
            ReminderManager.cancelDailyReminder(this)
            prefs.edit().putBoolean(REMINDER_PREF, false).apply()
            updateReminderDetails()
            reply("Daily reminder disabled.")
        } catch (e: Exception) {
            log.text = "Could not disable the reminder."
        }
    }

    private fun updateReminderDetails() {
        if (!::reminderDetails.isInitialized) return

        val enabled = prefs.getBoolean(REMINDER_PREF, false)

        reminderDetails.text = if (enabled) {
            "Daily reminder: ON • 6:00 PM"
        } else {
            "Daily reminder: OFF"
        }
    }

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

        when (requestCode) {
            MICROPHONE_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
                ) {
                    startListening()
                } else {
                    reply("Microphone permission is required for voice commands.")
                }
            }

            NOTIFICATION_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
                ) {
                    scheduleReminder()
                } else {
                    reply("Notification permission was not granted. Reminders are off.")
                }
            }
        }
    }

    private fun hasUsageAccess(): Boolean {
        return try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE)
                as AppOpsManager

            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                applicationInfo.uid,
                packageName
            ) == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    private fun refreshUsage() {
        if (!::usageDetails.isInitialized) return

        if (!hasUsageAccess()) {
            usageDetails.text =
                "Enable Usage Access to view your screen-time estimate."
            return
        }

        try {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val manager = getSystemService(Context.USAGE_STATS_SERVICE)
                as UsageStatsManager

            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                calendar.timeInMillis,
                System.currentTimeMillis()
            )

            if (stats.isNullOrEmpty()) {
                usageDetails.text = "No usage data available yet."
                return
            }

            val appUsage = stats
                .filter { it.totalTimeInForeground > 0L }
                .sortedByDescending { it.totalTimeInForeground }

            dailyUsageMs = appUsage.sumOf {
                it.totalTimeInForeground
            }

            val details = StringBuilder()
            details.append("TODAY (ESTIMATE): ${formatDuration(dailyUsageMs)}\n")
            details.append("TOP USED APPS\n")

            for (item in appUsage.take(5)) {
                val appName = try {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(
                            item.packageName,
                            0
                        )
                    ).toString()
                } catch (e: Exception) {
                    item.packageName
                }

                details.append(
                    "$appName — ${formatDuration(item.totalTimeInForeground)}\n"
                )
            }

            usageDetails.text = details.toString()

        } catch (e: Exception) {
            usageDetails.text = "Unable to read usage information."
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                MICROPHONE_PERMISSION_REQUEST
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech recognition is unavailable.")
            return
        }

        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)

            recognizer?.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(params: Bundle?) {
                        log.text = "Listening..."
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        log.text = "Couldn't hear you. Please try again."
                    }

                    override fun onResults(results: Bundle?) {
                        val words = results?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )?.firstOrNull().orEmpty()

                        if (words.isNotBlank()) {
                            handleCommand(words)
                        } else {
                            reply("I couldn't understand that. Please try again.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                }
            )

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
                    RecognizerIntent.EXTRA_PROMPT,
                    "Speak to ARIS"
                )
            }

            recognizer?.startListening(intent)

        } catch (e: Exception) {
            reply("Unable to start voice recognition. Please try again.")
        }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.getDefault())

        when {
            command.contains("reminder") -> {
                val enabled = prefs.getBoolean(REMINDER_PREF, false)
                reply(
                    if (enabled) {
                        "Your daily reminder is enabled for 6 PM."
                    } else {
                        "Your daily reminder is currently disabled."
                    }
                )
            }

            command.contains("screen time") ||
            command.contains("phone usage") ||
            command.contains("usage") -> {
                refreshUsage()
                reply(
                    if (hasUsageAccess()) {
                        "Your recorded screen time estimate is ${formatDuration(dailyUsageMs)}."
                    } else {
                        "Please enable Usage Access first."
                    }
                )
            }

            command.contains("study") -> {
                reply(
                    if (studyStart > 0L) {
                        "Your study session is running."
                    } else {
                        "Your recorded study time is ${formatDuration(studyTotal)}."
                    }
                )
            }

            command.contains("workout") ||
            command.contains("exercise") -> {
                reply(
                    if (workoutStart > 0L) {
                        "Your workout session is running."
                    } else {
                        "Your recorded workout time is ${formatDuration(workoutTotal)}."
                    }
                )
            }

            command.contains("habit") -> {
                refreshDailyCounters()
                reply("You have completed $habits habits today.")
            }

            command.contains("status") ||
            command.contains("level") -> {
                refreshDailyCounters()
                reply(
                    "Your level is $level. You have $xp XP and $quests quests completed today."
                )
            }

            command.contains("quest") ||
            command.contains("mission") -> {
                refreshDailyCounters()
                reply("You have completed $quests quests today.")
            }

            command.contains("hello") ||
            command.contains("hey") -> {
                reply("Hello. ARIS is online. How can I help?")
            }

            else -> {
                reply(
                    "I heard: $raw. Ask me about your status, study, workout, screen time or reminders."
                )
            }
        }
    }

    private fun reply(message: String) {
        if (::log.isInitialized) {
            log.text = "ARIS: $message"
        }

        tts?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "aris_reply"
        )
    }

    override fun onResume() {
        super.onResume()
        refreshDailyCounters()
        handler.removeCallbacks(sessionUpdater)
        handler.post(sessionUpdater)

        if (::usageDetails.isInitialized) {
            refreshUsage()
            updateReminderDetails()
        }
    }

    override fun onPause() {
        handler.removeCallbacks(sessionUpdater)
        super.onPause()
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.getDefault())
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                log.text = "Default voice language is unavailable."
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(sessionUpdater)
        recognizer?.destroy()
        recognizer = null
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}
