package com.thesystem.aris

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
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
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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

    // Correct panel container for buttons and spacing.
    private var currentPanel: LinearLayout? = null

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

            if (studyRunning || workoutRunning) {
                updateDashboard()
            }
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
            "PERSONAL PROGRESSION INTERFACE", 10f, MUTED, true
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
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190)
            )
        )

        addSpace(10)

        statusText = makeText(
            "INITIALISING SYSTEM...", 12f, CYAN, true
        )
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
            workoutText = makeText(
                "Workout session: Not running", 14f, WHITE
            )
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
                12f, MUTED
            )
            addView(voiceInfo, matchWrap())
            addSpace(10)
            voiceButton = addActionButton("TAP TO TALK") {
                startTalk()
            }
            addSpace(8)
            handsFreeButton = addActionButton(
                "ENABLE HANDS-FREE MODE"
            ) {
                toggleHandsFree()
            }
        }

        addSpace(16)

        addSectionTitle("DEVICE INSIGHT")
        addPanel {
            usageText = makeText(
                "Screen-time information is optional.", 12f, MUTED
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
                12f, MUTED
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
            10f, MUTED, true
        )
        footer.gravity = Gravity.CENTER
        root.addView(footer, matchWrap())
    }
    private fun addSectionTitle(title: String) {
    val view = makeText(title, 12f, CYAN, true).apply {
        letterSpacing = 0.10f
    }

    root.addView(view, matchWrap())

    val accentLine = View(this).apply {
        background = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                0xFF39DFFF.toInt(),
                0xFF756BFF.toInt(),
                0x0039DFFF
            )
        ).apply {
            cornerRadius = dp(2).toFloat()
        }
    }

    root.addView(
        accentLine,
        LinearLayout.LayoutParams(dp(76), dp(2)).apply {
            topMargin = dp(7)
            bottomMargin = dp(8)
        }
    )
}

   private fun addPanel(content: LinearLayout.() -> Unit) {
    val panel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))

        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(PANEL)
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), 0x5539DFFF)
        }

        elevation = dp(4).toFloat()
        clipToOutline = true
    }

    currentPanel = panel
    panel.content()
    currentPanel = null

    root.addView(
        panel,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(4)
        }
    )
}

    private fun addActionButton(
    label: String,
    action: () -> Unit
): Button {
    val button = Button(this).apply {
        text = label
        textSize = 12f
        isAllCaps = false
        letterSpacing = 0.04f
        setTextColor(WHITE)

        background = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                0xFF123D60.toInt(),
                0xFF145A80.toInt()
            )
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), 0x8839DFFF.toInt())
        }

        elevation = dp(3).toFloat()

        typeface = Typeface.create(
            "sans-serif-medium",
            Typeface.BOLD
        )

        setPadding(dp(12), dp(6), dp(12), dp(6))
        setOnClickListener { action() }
    }

    val params = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        dp(50)
    )

    (currentPanel ?: root).addView(button, params)
    return button
}

    private fun addSpace(height: Int) {
        val space = View(this)
        val params = LinearLayout.LayoutParams(1, dp(height))
        (currentPanel ?: root).addView(space, params)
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
                Typeface.create("sans-serif-medium", Typeface.BOLD)
            } else {
                Typeface.create("sans-serif", Typeface.NORMAL)
            }
        }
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

    private fun addXp(amount: Int) {
        xp += amount

        while (xp >= 100) {
            xp -= 100
            level++
            speak("Level up. You are now level $level.")
        }

        saveProgress()
        updateDashboard()
    }

    private fun completeQuest() {
        completedQuests++
        addXp(20)
        speak("Daily quest completed. Twenty XP earned.")
    }

    private fun completeHabit() {
        completedHabits++
        addXp(10)
        speak("Habit completed. Ten XP earned.")
    }

    private fun updateDashboard() {
        if (!::levelText.isInitialized) return

        levelText.text = "LEVEL ${level.toString().padStart(2, '0')}"
        xpText.text = "$xp / 100 XP"
        questText.text = "Completed quests: $completedQuests"
        habitText.text = "Completed habits: $completedHabits"

        studyText.text = if (studyRunning) {
            "Study session: RUNNING • ${currentStudyMinutes()} min"
        } else {
            "Study total: $studyMinutes min • Not running"
        }

        workoutText.text = if (workoutRunning) {
            "Workout session: RUNNING • ${currentWorkoutMinutes()} min"
        } else {
            "Workout total: $workoutMinutes min • Not running"
        }
    }

    private fun currentStudyMinutes(): Int {
        return if (studyRunning) {
            studyMinutes +
                ((System.currentTimeMillis() - studyStartedAt) / 60000).toInt()
        } else studyMinutes
    }

    private fun currentWorkoutMinutes(): Int {
        return if (workoutRunning) {
            workoutMinutes +
                ((System.currentTimeMillis() - workoutStartedAt) / 60000).toInt()
        } else workoutMinutes
    }

    private fun toggleStudy() {
        if (studyRunning) {
            studyMinutes = currentStudyMinutes()
            studyRunning = false
            addXp(5)
            speak("Study session stopped.")
        } else {
            studyStartedAt = System.currentTimeMillis()
            studyRunning = true
            speak("Study session started. Stay focused.")
        }

        saveProgress()
        updateDashboard()
    }

    private fun toggleWorkout() {
        if (workoutRunning) {
            workoutMinutes = currentWorkoutMinutes()
            workoutRunning = false
            addXp(5)
            speak("Workout session stopped.")
        } else {
            workoutStartedAt = System.currentTimeMillis()
            workoutRunning = true
            speak("Workout session started.")
        }

        saveProgress()
        updateDashboard()
    }

    private fun showUsageStats() {
        val appOps = getSystemService(Context.APP_OPS_SERVICE)
                as AppOpsManager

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

        if (mode == AppOpsManager.MODE_ALLOWED) {
            usageText.text =
                "Usage Access is enabled. Android provides screen-time details in system settings."
            speak("Usage access is enabled.")
        } else {
            usageText.text =
                "Usage Access is not enabled. You can enable it in Android settings."
            startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            )
        }
    }

    private fun enableReminder() {
    if (Build.VERSION.SDK_INT >= 33 &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_NOTIFICATIONS
        )
        return
    }

    ReminderManager.scheduleDailyReminder(this)

    speak("Daily reminder enabled.")
    Toast.makeText(
        this,
        "Daily reminder enabled",
        Toast.LENGTH_SHORT
    ).show()
}

override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
        val result = textToSpeech?.setLanguage(Locale.getDefault())

        ttsReady = result != null && result >= TextToSpeech.LANG_AVAILABLE

        if (ttsReady) {
            speak("A.R.I.S. online. System ready.")
        }
    } else {
        ttsReady = false
    }
}

    private fun speak(message: String) {
    if (!ttsReady) return

    textToSpeech?.setOnUtteranceProgressListener(
        object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                handler.post {
                    if (::coreView.isInitialized) {
                        coreView.setSpeaking(true)
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                handler.post {
                    if (::coreView.isInitialized) {
                        coreView.setSpeaking(false)
                    }
                }
            }

            override fun onError(utteranceId: String?) {
                handler.post {
                    if (::coreView.isInitialized) {
                        coreView.setSpeaking(false)
                    }
                }
            }
        }
    )

    textToSpeech?.speak(
        message,
        TextToSpeech.QUEUE_FLUSH,
        null,
        "aris_response"
    )
}

    private fun requestVoicePermission(forHandsFree: Boolean) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            if (forHandsFree) {
                handsFreeEnabled = true
                updateVoiceButtons()
                startListening()
            } else {
                startListening()
            }
        } else {
            pendingHandsFree = forHandsFree
            pendingTalk = !forHandsFree
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_AUDIO
            )
        }
    }

   override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray
) {
    super.onRequestPermissionsResult(
        requestCode, permissions, grantResults
    )

    val granted = grantResults.isNotEmpty() &&
        grantResults[0] == PackageManager.PERMISSION_GRANTED

    when (requestCode) {
        REQUEST_AUDIO -> {
            if (granted && pendingHandsFree) {
                handsFreeEnabled = true
                updateVoiceButtons()
                startListening()
            } else if (granted && pendingTalk) {
                startListening()
            } else if (!granted) {
                Toast.makeText(
                    this,
                    "Microphone permission is needed for voice control.",
                    Toast.LENGTH_LONG
                ).show()
            }

            pendingHandsFree = false
            pendingTalk = false
        }

        REQUEST_NOTIFICATIONS -> {
            if (granted) {
                ReminderManager.scheduleDailyReminder(this)
                speak("Daily reminder enabled.")
                Toast.makeText(
                    this,
                    "Daily reminder enabled",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission denied. Reminder was not enabled.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        }
}

    private fun startTalk() {
        if (listening) {
            stopListening()
        } else {
            requestVoicePermission(false)
        }
    }

    private fun toggleHandsFree() {
        if (handsFreeEnabled) {
            handsFreeEnabled = false
            stopListening()
            updateVoiceButtons()
            speak("Hands-free mode disabled.")
        } else {
            requestVoicePermission(true)
        }
    }

    private fun updateVoiceButtons() {
    if (!::handsFreeButton.isInitialized) return

    handsFreeButton.text = if (handsFreeEnabled) {
        "DISABLE HANDS-FREE MODE"
    } else {
        "ENABLE HANDS-FREE MODE"
    }

    voiceButton.text = when {
        listening -> "● LISTENING — TAP TO STOP"
        handsFreeEnabled -> "A.R.I.S. READY — HANDS-FREE"
        else -> "TAP TO TALK"
    }

    voiceButton.setTextColor(
        if (listening) CYAN else WHITE
    )

    handsFreeButton.setTextColor(
        if (handsFreeEnabled) CYAN else WHITE
    )
}

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available on this device.")
            Toast.makeText(
                this,
                "Speech recognition unavailable",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        stopListening()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    statusText.text = "A.R.I.S. LISTENING..."
                    updateVoiceButtons()
                }

                override fun onBeginningOfSpeech() {
                    statusText.text = "VOICE INPUT DETECTED"
                }

                override fun onRmsChanged(rmsdB: Float) {
    val level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
    coreView.setAudioLevel(level)
}

                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    statusText.text = "PROCESSING COMMAND..."
                }

                override fun onError(error: Int) {
                    listening = false
                    updateVoiceButtons()

                    if (handsFreeEnabled) {
                        statusText.text = "A.R.I.S. READY"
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
                    val matches = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )

                    val command = matches?.firstOrNull().orEmpty()
                    if (command.isNotBlank()) {
                        handleVoiceCommand(command)
                    }

                    updateVoiceButtons()

                    if (handsFreeEnabled) {
                        handler.postDelayed({
                            if (handsFreeEnabled && !isFinishing) {
                                startListening()
                            }
                        }, 1000)
                    } else {
                        statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            }
        )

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

        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            listening = false
            statusText.text = "VOICE INPUT UNAVAILABLE"
            updateVoiceButtons()
        }
    }

    private fun stopListening() {
        listening = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }

        speechRecognizer = null

        if (::statusText.isInitialized) {
            statusText.text = "SYSTEM ONLINE • A.R.I.S. READY"
        }

        if (::voiceButton.isInitialized) {
            updateVoiceButtons()
        }
    }

    private fun handleVoiceCommand(rawCommand: String) {
        val command = rawCommand.lowercase(Locale.getDefault())
        statusText.text = "COMMAND: ${rawCommand.uppercase()}"

        when {
            "hello" in command || "hey aris" in command -> {
                speak("Hello. A.R.I.S. is online and ready.")
            }

            "time" in command -> {
                val time = SimpleDateFormat(
                    "hh:mm a", Locale.getDefault()
                ).format(Date())
                speak("The time is $time.")
            }

            "level" in command -> {
                speak("Your current level is $level with $xp experience points.")
            }

            "start study" in command -> {
                if (!studyRunning) toggleStudy()
                speak("Study mode activated.")
            }

            "stop study" in command -> {
                if (studyRunning) toggleStudy()
                speak("Study mode stopped.")
            }

            "start workout" in command -> {
                if (!workoutRunning) toggleWorkout()
                speak("Workout mode activated.")
            }

            "stop workout" in command -> {
                if (workoutRunning) toggleWorkout()
                speak("Workout mode stopped.")
            }

            "complete quest" in command -> completeQuest()
            "complete habit" in command -> completeHabit()

            "screen time" in command || "usage" in command -> {
                showUsageStats()
            }

            "stop listening" in command -> {
                handsFreeEnabled = false
                stopListening()
                updateVoiceButtons()
                speak("Voice control stopped.")
            }

            "help" in command -> {
                speak(
                    "You can ask for the time or level, start or stop study, " +
                    "start or stop workout, complete a quest or habit, " +
                    "or check screen time."
                )
            }

            else -> {
                speak("I did not recognise that command. Say help for available commands.")
            }
        }
    }
    override fun onResume() {
        super.onResume()

        if (::statusText.isInitialized && handsFreeEnabled) {
            statusText.text = "A.R.I.S. RECONNECTING..."
            handler.postDelayed({
                if (handsFreeEnabled && !isFinishing) {
                    startListening()
                }
            }, 500)
        }
    }

    override fun onPause() {
        super.onPause()

        // Microphone is stopped whenever the app leaves the foreground.
        stopListening()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }

        speechRecognizer = null

        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }

        super.onDestroy()
    }

    inner class ArisCoreView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rotation = 0f
    private var pulse = 0f
    private var audioLevel = 0f
private var coreState = "IDLE"

fun setCoreState(state: String) {
    coreState = state

    if (state == "IDLE") {
        audioLevel = 0f
    }

    invalidate()
}

fun setSpeaking(active: Boolean) {
    setCoreState(if (active) "SPEAKING" else "IDLE")
}

fun setListening(active: Boolean) {
    setCoreState(if (active) "LISTENING" else "IDLE")
}

fun setThinking(active: Boolean) {
    setCoreState(if (active) "THINKING" else "IDLE")
}

fun setSpeaking(active: Boolean) {
    speaking = active

    if (!active) {
        audioLevel = 0f
    }

    invalidate()
}

    fun setAudioLevel(level: Float) {
        audioLevel = level.coerceIn(0f, 1f)
        invalidate()
    }

    private val animation = object : Runnable {
        override fun run() {
    rotation += when (coreState) {
        "THINKING" -> 3.5f
        "LISTENING" -> 2.2f
        "SPEAKING" -> 2.8f
        else -> 1.2f
    }

    pulse += 0.08f

    if (pulse > 6.28f) pulse = 0f

    if (coreState == "SPEAKING") {
        audioLevel = (
            0.22f + (sin(pulse * 3f) + 1f) * 0.18f
        ).coerceIn(0f, 1f)
    } else if (coreState != "LISTENING") {
        audioLevel *= 0.90f
    }

    invalidate()
    handler.postDelayed(this, 35)
}
    }

    init {
        handler.post(animation)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.32f
        val glow = (sin(pulse.toDouble()).toFloat() + 1f) / 2f

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * resources.displayMetrics.density
        paint.color = CYAN
        paint.alpha = (150 + glow * 105).toInt()

        canvas.drawCircle(
            cx, cy,
            radius * (1f + audioLevel * 0.16f),
            paint
        )

        paint.color = BLUE
        paint.strokeWidth = 1.5f * resources.displayMetrics.density

        val outer = RectF(
            cx - radius * 1.35f,
            cy - radius * 1.35f,
            cx + radius * 1.35f,
            cy + radius * 1.35f
        )

        canvas.save()
        canvas.rotate(rotation, cx, cy)
        canvas.drawArc(outer, 20f, 110f, false, paint)
        canvas.drawArc(outer, 200f, 110f, false, paint)
        canvas.restore()

        paint.color = PURPLE
        paint.strokeWidth = 1f * resources.displayMetrics.density

        val inner = RectF(
            cx - radius * 0.75f,
            cy - radius * 0.75f,
            cx + radius * 0.75f,
            cy + radius * 0.75f
        )

        canvas.save()
        canvas.rotate(-rotation * 1.4f, cx, cy)
        canvas.drawArc(inner, 0f, 180f, false, paint)
        canvas.drawArc(inner, 180f, 180f, false, paint)
        canvas.restore()

        paint.style = Paint.Style.FILL
        paint.color = CYAN
        paint.alpha = (180 + glow * 75).toInt()

        canvas.drawCircle(
            cx,
            cy,
            radius * (0.22f + glow * 0.04f + audioLevel * 0.10f),
            paint
        )

        paint.color = WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f * resources.displayMetrics.density
        paint.typeface = Typeface.create(
            "sans-serif-medium",
            Typeface.BOLD
        )

        canvas.drawText(
            "A.R.I.S.",
            cx,
            cy + radius * 1.75f,
            paint
        )
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animation)
        super.onDetachedFromWindow()
    }
}
}