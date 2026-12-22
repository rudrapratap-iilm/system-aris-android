package com.thesystem.aris

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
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
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.sin

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    companion object {
        private const val PREFS = "aris_system_data"
        private const val REQUEST_AUDIO = 101
        private const val REQUEST_NOTIFICATIONS = 102

        private const val CYAN = 0xFF39DFFF.toInt()
        private const val BLUE = 0xFF167DFF.toInt()
        private const val PURPLE = 0xFF9B6DFF.toInt()
        private const val BACKGROUND = 0xFF050B16.toInt()
        private const val PANEL = 0xFF0B1728.toInt()
        private const val WHITE = 0xFFEAF7FF.toInt()
        private const val MUTED = 0xFF8AA4BC.toInt()
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var root: LinearLayout

    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var levelText: TextView
    private lateinit var xpText: TextView
    private lateinit var statusText: TextView
    private lateinit var questText: TextView
    private lateinit var habitText: TextView
    private lateinit var studyText: TextView
    private lateinit var workoutText: TextView
    private lateinit var usageText: TextView
    private lateinit var coreView: ArisCoreView
    private lateinit var voiceButton: Button
    private lateinit var handsFreeButton: Button

    private var level = 1
    private var xp = 0
    private var completedQuests = 0
    private var completedHabits = 0
    private var studyMinutes = 0
    private var workoutMinutes = 0

    private var studyRunning = false
    private var workoutRunning = false
    private var handsFreeEnabled = false
    private var listening = false
    private var pendingHandsFree = false
    private var pendingTalk = false

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    private var studyStartedAt = 0L
    private var workoutStartedAt = 0L

    private val clockRunnable = object : Runnable {
        override fun run() {
            if (::clockText.isInitialized) {
                clockText.text = SimpleDateFormat(
                    "hh:mm:ss a", Locale.getDefault()
                ).format(Date())

                dateText.text = SimpleDateFormat(
                    "EEEE, dd MMMM yyyy", Locale.getDefault()
                ).format(Date())
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        window.decorView.systemUiVisibility = 0

        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        loadProgress()

        textToSpeech = TextToSpeech(this, this)

        buildInterface()
        updateDashboard()
        handler.post(clockRunnable)

        statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
    }

    private fun buildInterface() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(BACKGROUND)
            isFillViewport = true
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
            setBackgroundColor(BACKGROUND)
        }

        scroll.addView(
            root,
            ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scroll)

        val header = TextView(this).apply {
            text = "T H E   S Y S T E M"
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(CYAN)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }
        root.addView(header, matchWrap())

        addSpace(5)

        val subtitle = makeText(
            "PERSONAL PROGRESSION INTERFACE",
            10f,
            MUTED,
            true
        )
        subtitle.gravity = Gravity.CENTER
        root.addView(subtitle, matchWrap())

        addSpace(22)

        clockText = makeText("--:--:--", 30f, WHITE, true)
        clockText.gravity = Gravity.CENTER
        root.addView(clockText, matchWrap())

        dateText = makeText("Loading date...", 12f, MUTED)
        dateText.gravity = Gravity.CENTER
        root.addView(dateText, matchWrap())

        addSpace(22)

        coreView = ArisCoreView(this)
        root.addView(
            coreView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(190)
            )
        )

        addSpace(10)

        statusText = makeText("INITIALISING SYSTEM...", 12f, CYAN, true)
        statusText.gravity = Gravity.CENTER
        root.addView(statusText, matchWrap())

        addSpace(22)

        addSectionTitle("PLAYER PROFILE")
        addPanel {
            levelText = makeText("LEVEL 01", 23f, CYAN, true)
            addView(levelText, matchWrap())

            addSpace(5)

            xpText = makeText("0 / 100 XP", 13f, WHITE)
            addView(xpText, matchWrap())
        }

        addSpace(16)

        addSectionTitle("DAILY QUESTS")
        addPanel {
            questText = makeText("Completed quests: 0", 14f, WHITE)
            addView(questText, matchWrap())

            addSpace(8)

            addActionButton("COMPLETE DAILY QUEST") {
                completeQuest()
            }
        }

        addSpace(16)

        addSectionTitle("HABIT TRACKER")
        addPanel {
            habitText = makeText("Completed habits: 0", 14f, WHITE)
            addView(habitText, matchWrap())

            addSpace(8)

            addActionButton("MARK HABIT COMPLETE") {
                completeHabit()
            }
        }

        addSpace(16)

        addSectionTitle("FOCUS PROTOCOL")
        addPanel {
            studyText = makeText("Study session: Not running", 14f, WHITE)
            addView(studyText, matchWrap())

            addSpace(8)

            addActionButton("START / STOP STUDY") {
                toggleStudy()
            }

            addSpace(14)

            workoutText = makeText("Workout session: Not running", 14f, WHITE)
            addView(workoutText, matchWrap())

            addSpace(8)

            addActionButton("START / STOP WORKOUT") {
                toggleWorkout()
            }
        }

        addSpace(16)

        addSectionTitle("A.R.I.S. VOICE CONTROL")
        addPanel {
            val voiceInfo = makeText(
                "Tap to speak, or enable hands-free mode while this app is open.",
                12f,
                MUTED
            )
            addView(voiceInfo, matchWrap())

            addSpace(10)

            voiceButton = addActionButton("TAP TO TALK") {
                startTalk()
            }

            addSpace(8)

            handsFreeButton = addActionButton("ENABLE HANDS-FREE MODE") {
                toggleHandsFree()
            }
        }

        addSpace(16)

        addSectionTitle("DEVICE INSIGHT")
        addPanel {
            usageText = makeText(
                "Screen-time information is optional.",
                12f,
                MUTED
            )
            addView(usageText, matchWrap())

            addSpace(8)

            addActionButton("CHECK SCREEN TIME") {
                showUsageStats()
            }
        }

        addSpace(16)

        addSectionTitle("DAILY REMINDER")
        addPanel {
            val reminderInfo = makeText(
                "A daily 6:00 PM reminder can help you review your progress.",
                12f,
                MUTED
            )
            addView(reminderInfo, matchWrap())

            addSpace(8)

            addActionButton("ENABLE DAILY REMINDER") {
                enableReminder()
            }

            addSpace(8)

            addActionButton("DISABLE DAILY REMINDER") {
                disableReminder()
            }
        }

        addSpace(20)

        val footer = makeText(
            "A.R.I.S.  •  YOUR PROGRESS, YOUR CONTROL",
            10f,
            MUTED,
            true
        )
        footer.gravity = Gravity.CENTER
        root.addView(footer, matchWrap())
    }

    private fun addSectionTitle(title: String) {
        val view = makeText(title, 12f, CYAN, true)
        view.letterSpacing = 0.08f
        root.addView(view, matchWrap())
        addSpace(8)
    }

    private fun addPanel(content: LinearLayout.() -> Unit) {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(15), dp(15), dp(15))
            setBackgroundColor(PANEL)
            content()
        }

        root.addView(
            panel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(2)
            }
        )
    }

    private fun addActionButton(
        label: String,
        action: () -> Unit
    ): Button {
        val button = Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setTextColor(WHITE)
            setBackgroundColor(0xFF123452.toInt())
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            setOnClickListener { action() }
        }

        root.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        return button
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (bold) {
                Typeface.create("sans-serif", Typeface.BOLD)
            } else {
                Typeface.create("sans-serif", Typeface.NORMAL)
            }
        }
    }

    private fun addSpace(height: Int) {
        root.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun matchWrap(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
    private fun loadProgress() {
        level = prefs.getInt("level", 1)
        xp = prefs.getInt("xp", 0)
        completedQuests = prefs.getInt("quests", 0)
        completedHabits = prefs.getInt("habits", 0)
        studyMinutes = prefs.getInt("study_minutes", 0)
        workoutMinutes = prefs.getInt("workout_minutes", 0)
    }

    private fun saveProgress() {
        prefs.edit()
            .putInt("level", level)
            .putInt("xp", xp)
            .putInt("quests", completedQuests)
            .putInt("habits", completedHabits)
            .putInt("study_minutes", studyMinutes)
            .putInt("workout_minutes", workoutMinutes)
            .apply()
    }

    private fun updateDashboard() {
        if (!::levelText.isInitialized) return

        levelText.text = "LEVEL ${level.toString().padStart(2, '0')}"
        xpText.text = "$xp / 100 XP"
        questText.text = "Completed quests: $completedQuests"
        habitText.text = "Completed habits: $completedHabits"

        studyText.text = if (studyRunning) {
            "Study session: RUNNING"
        } else {
            "Study time: ${studyMinutes} minutes"
        }

        workoutText.text = if (workoutRunning) {
            "Workout session: RUNNING"
        } else {
            "Workout time: ${workoutMinutes} minutes"
        }

        saveProgress()
    }

    private fun addXp(amount: Int) {
        xp += amount

        while (xp >= 100) {
            xp -= 100
            level++
            speak("Level up. You are now level $level.")
            Toast.makeText(
                this,
                "LEVEL UP! LEVEL $level",
                Toast.LENGTH_LONG
            ).show()
        }

        updateDashboard()
    }

    private fun completeQuest() {
        completedQuests++
        addXp(25)
        updateDashboard()
        speak("Daily quest completed. 25 experience points added.")
    }

    private fun completeHabit() {
        completedHabits++
        addXp(10)
        updateDashboard()
        speak("Habit completed. 10 experience points added.")
    }

    private fun toggleStudy() {
        if (!studyRunning) {
            studyRunning = true
            studyStartedAt = System.currentTimeMillis()
            statusText.text = "FOCUS PROTOCOL ACTIVE"
            speak("Study session started.")
        } else {
            val elapsed = System.currentTimeMillis() - studyStartedAt
            val minutes = (elapsed / 60000L).toInt().coerceAtLeast(1)

            studyMinutes += minutes
            studyRunning = false
            addXp(15)

            statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
            speak("Study session completed. $minutes minutes recorded.")
        }

        updateDashboard()
    }

    private fun toggleWorkout() {
        if (!workoutRunning) {
            workoutRunning = true
            workoutStartedAt = System.currentTimeMillis()
            statusText.text = "ACTIVITY PROTOCOL ACTIVE"
            speak("Activity session started.")
        } else {
            val elapsed = System.currentTimeMillis() - workoutStartedAt
            val minutes = (elapsed / 60000L).toInt().coerceAtLeast(1)

            workoutMinutes += minutes
            workoutRunning = false
            addXp(15)

            statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
            speak("Activity session completed. $minutes minutes recorded.")
        }

        updateDashboard()
    }

    private fun enableReminder() {
        prefs.edit().putBoolean("reminder_enabled", true).apply()

        try {
            ReminderManager.scheduleDailyReminder(this)

            Toast.makeText(
                this,
                "Daily reminder enabled for 6:00 PM.",
                Toast.LENGTH_LONG
            ).show()

            speak("Daily reminder enabled.")
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Could not schedule reminder: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun disableReminder() {
        prefs.edit().putBoolean("reminder_enabled", false).apply()

        try {
            ReminderManager.cancelDailyReminder(this)
        } catch (_: Exception) {
        }

        Toast.makeText(
            this,
            "Daily reminder disabled.",
            Toast.LENGTH_SHORT
        ).show()

        speak("Daily reminder disabled.")
    }

    private fun showUsageStats() {
        if (!hasUsageAccess()) {
            Toast.makeText(
                this,
                "Enable Usage Access in Android settings, then check again.",
                Toast.LENGTH_LONG
            ).show()

            try {
                startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                )
            } catch (_: Exception) {
            }

            return
        }

        val message =
            "Usage Access is enabled. Android provides approximate app usage information."

        usageText.text = message

        Toast.makeText(
            this,
            "Usage Access permission detected.",
            Toast.LENGTH_SHORT
        ).show()

        speak("Usage access is enabled.")
    }

    private fun hasUsageAccess(): Boolean {
        return try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager

            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    packageName
                )
            }

            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun toggleHandsFree() {
        if (handsFreeEnabled) {
            stopHandsFree()
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pendingHandsFree = true
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_AUDIO
            )
            return
        }

        handsFreeEnabled = true
        handsFreeButton.text = "DISABLE HANDS-FREE MODE"
        statusText.text = "A.R.I.S. HANDS-FREE MODE ACTIVE"
        speak("Hands-free mode enabled.")
        startListening()
    }

    private fun stopHandsFree() {
        handsFreeEnabled = false
        pendingHandsFree = false
        listening = false

        speechRecognizer?.cancel()
        coreView.setListening(false)

        if (::handsFreeButton.isInitialized) {
            handsFreeButton.text = "ENABLE HANDS-FREE MODE"
        }

        if (::statusText.isInitialized) {
            statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
        }

        if (::voiceButton.isInitialized) {
            voiceButton.text = "TAP TO TALK"
        }
    }

    private fun startTalk() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pendingTalk = true
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_AUDIO
            )
            return
        }

        startListening()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(
                this,
                "Speech recognition is not available on this device.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            speechRecognizer?.destroy()

            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    coreView.setListening(true)
                    statusText.text = "A.R.I.S. LISTENING..."
                    voiceButton.text = "LISTENING..."
                }

                override fun onBeginningOfSpeech() {
                    coreView.setListening(true)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    coreView.setAudioLevel(rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    statusText.text = "PROCESSING COMMAND..."
                }

                override fun onError(error: Int) {
                    listening = false
                    coreView.setListening(false)

                    if (::voiceButton.isInitialized) {
                        voiceButton.text = "TAP TO TALK"
                    }

                    if (handsFreeEnabled && !isFinishing) {
                        handler.postDelayed({
                            if (handsFreeEnabled && !isFinishing) {
                                startListening()
                            }
                        }, 1200)
                    } else {
                        statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
                    }
                }

                override fun onResults(results: Bundle?) {
                    listening = false
                    coreView.setListening(false)

                    val matches = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )

                    val command = matches?.firstOrNull().orEmpty()

                    if (command.isNotBlank()) {
                        processVoiceCommand(command)
                    } else {
                        speak("I did not receive a command.")
                    }

                    if (::voiceButton.isInitialized) {
                        voiceButton.text = "TAP TO TALK"
                    }

                    if (handsFreeEnabled && !isFinishing) {
                        handler.postDelayed({
                            if (handsFreeEnabled && !isFinishing) {
                                startListening()
                            }
                        }, 2800)
                    } else {
                        statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    Locale.getDefault()
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            speechRecognizer?.startListening(intent)

        } catch (e: Exception) {
            listening = false
            coreView.setListening(false)

            Toast.makeText(
                this,
                "Voice control error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    private fun processVoiceCommand(rawCommand: String) {
        val command = rawCommand.lowercase(Locale.getDefault()).trim()

        when {
            command.contains("hello") || command == "hi" -> {
                speak("Hello. A.R.I.S. is online and ready.")
            }

            command.contains("time") -> {
                val time = SimpleDateFormat(
                    "hh:mm a",
                    Locale.getDefault()
                ).format(Date())

                speak("The current time is $time.")
            }

            command.contains("level") || command.contains("experience") -> {
                speak("Your current level is $level, with $xp experience points.")
            }

            command.contains("start study") -> {
                if (!studyRunning) toggleStudy()
                else speak("Your study session is already running.")
            }

            command.contains("stop study") -> {
                if (studyRunning) toggleStudy()
                else speak("No study session is running.")
            }

            command.contains("start workout") -> {
                if (!workoutRunning) toggleWorkout()
                else speak("Your activity session is already running.")
            }

            command.contains("stop workout") -> {
                if (workoutRunning) toggleWorkout()
                else speak("No activity session is running.")
            }

            command.contains("complete quest") ||
                command.contains("finish quest") -> {
                completeQuest()
            }

            command.contains("complete habit") ||
                command.contains("mark habit") -> {
                completeHabit()
            }

            command.contains("screen time") ||
                command.contains("usage") -> {
                showUsageStats()
            }

            command.contains("stop listening") ||
                command.contains("disable hands free") -> {
                stopHandsFree()
                speak("Hands-free mode disabled.")
            }

            command.contains("help") ||
                command.contains("commands") -> {
                speak(
                    "You can ask for the time or your level. " +
                    "You can start or stop study and workout sessions, " +
                    "complete a quest or habit, or check screen time."
                )
            }

            else -> {
                speak("I heard $rawCommand. This command is not supported yet.")
            }
        }
    }

    private fun speak(message: String) {
        if (!ttsReady || textToSpeech == null) return

        try {
            textToSpeech?.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "ARIS_${System.currentTimeMillis()}"
            )
        } catch (_: Exception) {
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.getDefault())

            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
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

        if (requestCode == REQUEST_AUDIO) {
            val granted = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED

            if (granted) {
                when {
                    pendingHandsFree -> {
                        pendingHandsFree = false
                        handsFreeEnabled = true
                        handsFreeButton.text = "DISABLE HANDS-FREE MODE"
                        startListening()
                    }

                    pendingTalk -> {
                        pendingTalk = false
                        startListening()
                    }
                }
            } else {
                pendingHandsFree = false
                pendingTalk = false
                handsFreeEnabled = false

                Toast.makeText(
                    this,
                    "Microphone permission was not granted.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                enableReminder()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission is needed for reminders.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (::coreView.isInitialized) {
            coreView.resumeAnimation()
        }

        if (handsFreeEnabled &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            handler.postDelayed({
                if (handsFreeEnabled && !isFinishing) {
                    startListening()
                }
            }, 500)
        }
    }

    override fun onPause() {
        if (::coreView.isInitialized) {
            coreView.pauseAnimation()
        }

        listening = false
        speechRecognizer?.cancel()

        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        try {
            speechRecognizer?.destroy()
            speechRecognizer = null

            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        } catch (_: Exception) {
        }

        super.onDestroy()
    }
}

/**
 * Animated holographic A.R.I.S. core.
 * Animation runs only while this view is attached and resumed.
 */
class ArisCoreView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var phase = 0f
    private var audioLevel = 0f
    private var listening = false
    private var animationActive = false

    private val density = resources.displayMetrics.density

    private val animationRunnable = object : Runnable {
        override fun run() {
            if (!animationActive || !isAttachedToWindow) return

            phase += 0.045f
            if (phase > 1000f) phase = 0f

            invalidate()
            postDelayed(this, 35)
        }
    }

    fun setListening(active: Boolean) {
        listening = active
        invalidate()
    }

    fun setAudioLevel(level: Float) {
        audioLevel = level.coerceIn(0f, 12f)
        invalidate()
    }

    fun resumeAnimation() {
        if (animationActive) return

        animationActive = true
        removeCallbacks(animationRunnable)
        post(animationRunnable)
    }

    fun pauseAnimation() {
        animationActive = false
        removeCallbacks(animationRunnable)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        resumeAnimation()
    }

    override fun onDetachedFromWindow() {
        pauseAnimation()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f

        val baseRadius = min(width, height) * 0.25f
        val pulse = 1f + sin(phase.toDouble()).toFloat() * 0.045f
        val radius = baseRadius * pulse

        val mainColor = if (listening) {
            0xFF9B6DFF.toInt()
        } else {
            0xFF39DFFF.toInt()
        }

        // Soft outer glow.
        paint.style = Paint.Style.FILL
        paint.color = 0xFF102A45.toInt()
        canvas.drawCircle(cx, cy, radius * 1.55f, paint)

        paint.color = 0xFF0D2039.toInt()
        canvas.drawCircle(cx, cy, radius * 1.32f, paint)

        // Rotating holographic rings.
        paint.style = Paint.Style.STROKE
        paint.color = mainColor
        paint.strokeWidth = 1.5f * density

        canvas.save()
        canvas.rotate(phase * 28f, cx, cy)
        canvas.drawOval(
            RectF(
                cx - radius * 1.35f,
                cy - radius * 0.55f,
                cx + radius * 1.35f,
                cy + radius * 0.55f
            ),
            paint
        )
        canvas.restore()

        paint.color = 0xFF277A9E.toInt()
        paint.strokeWidth = 1f * density

        canvas.save()
        canvas.rotate(-phase * 20f, cx, cy)
        canvas.drawOval(
            RectF(
                cx - radius * 1.15f,
                cy - radius * 0.75f,
                cx + radius * 1.15f,
                cy + radius * 0.75f
            ),
            paint
        )
        canvas.restore()

        // Main circular core.
        paint.style = Paint.Style.FILL
        paint.color = 0xFF0A2940.toInt()
        canvas.drawCircle(cx, cy, radius, paint)

        paint.style = Paint.Style.STROKE
        paint.color = mainColor
        paint.strokeWidth = 2f * density
        canvas.drawCircle(cx, cy, radius, paint)

        // Inner rotating arc.
        paint.color = 0xFF8CEBFF.toInt()
        paint.strokeWidth = 3f * density

        canvas.save()
        canvas.rotate(phase * 55f, cx, cy)

        canvas.drawArc(
            RectF(
                cx - radius * 0.72f,
                cy - radius * 0.72f,
                cx + radius * 0.72f,
                cy + radius * 0.72f
            ),
            25f,
            115f,
            false,
            paint
        )

        canvas.restore()

        // Central energy point.
        paint.style = Paint.Style.FILL
        paint.color = mainColor

        val corePulse = if (listening) {
            1.2f + audioLevel / 20f
        } else {
            1f + sin(phase * 1.5f) * 0.08f
        }

        canvas.drawCircle(
            cx,
            cy,
            radius * 0.24f * corePulse,
            paint
        )

        // Small orbiting particles.
        for (i in 0 until 8) {
            val angle = phase + i * (Math.PI.toFloat() / 4f)
            val orbit = radius * 1.15f

            val x = cx + kotlin.math.cos(angle) * orbit
            val y = cy + kotlin.math.sin(angle) * orbit

            paint.color = if (i % 2 == 0) {
                mainColor
            } else {
                0xFF9B6DFF.toInt()
            }

            canvas.drawCircle(
                x,
                y,
                2.2f * density,
                paint
            )
        }

        // Core label.
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 11f * density
        paint.typeface = Typeface.create(
            "sans-serif-medium",
            Typeface.BOLD
        )

        canvas.drawText(
            if (listening) "LISTENING" else "A.R.I.S.",
            cx,
            cy + radius + 30f * density,
            paint
        )
    }
}