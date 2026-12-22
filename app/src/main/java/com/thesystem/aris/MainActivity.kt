
package com.thesystem.aris

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.os.Bundle
import android.content.Intent
import android.content.Context
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var usageDetails: TextView

    private var xp = 0
    private var level = 1
    private var quests = 0
    private var dailyUsageMs = 0L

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

        status = TextView(this).apply {
            textSize = 17f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 24)
        }

        val talk = Button(this).apply {
            text = "TAP TO TALK TO ARIS"
            setOnClickListener { startListening() }
        }

        val quest = Button(this).apply {
            text = "COMPLETE DAILY QUEST (+20 XP)"
            setOnClickListener {
                xp += 20
                quests++

                while (xp >= level * 100) {
                    xp -= level * 100
                    level++
                }

                saveProgress()
                updateStatus()
                reply("Quest recorded. Your progress has been saved.")
            }
        }

        val usageTitle = TextView(this).apply {
            text = "ACTIVITY INTELLIGENCE"
            textSize = 19f
            setTextColor(0xFF62D9FF.toInt())
            setPadding(0, 30, 0, 12)
        }

        usageDetails = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFE3EDF7.toInt())
            setPadding(4, 8, 4, 12)
            text = "Screen time: Checking..."
        }

        val permissionButton = Button(this).apply {
            text = "ENABLE USAGE ACCESS"
            setOnClickListener {
                try {
                    startActivity(
                        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    )
                } catch (e: Exception) {
                    log.text = "Unable to open Usage Access settings."
                }
            }
        }

        val refreshButton = Button(this).apply {
            text = "REFRESH SCREEN TIME"
            setOnClickListener { refreshUsage() }
        }

        log = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFE3EDF7.toInt())
            setPadding(4, 24, 4, 0)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(status)
        layout.addView(talk)
        layout.addView(quest)
        layout.addView(usageTitle)
        layout.addView(usageDetails)
        layout.addView(permissionButton)
        layout.addView(refreshButton)
        layout.addView(log)

        setContentView(layout)

        updateStatus()
        log.text = "ARIS online. Local memory loaded."
        refreshUsage()
    }

    private fun loadProgress() {
        xp = prefs.getInt("xp", 0)
        level = prefs.getInt("level", 1)
        quests = prefs.getInt("quests", 0)
    }

    private fun saveProgress() {
        prefs.edit()
            .putInt("xp", xp)
            .putInt("level", level)
            .putInt("quests", quests)
            .apply()
    }

    private fun updateStatus() {
        status.text = "LEVEL $level • XP $xp • QUESTS $quests"
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE)
                as AppOpsManager

        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            applicationInfo.uid,
            packageName
        )

        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun refreshUsage() {
        if (!::usageDetails.isInitialized) return

        if (!hasUsageAccess()) {
            usageDetails.text =
                "Screen time unavailable.\nEnable Usage Access to begin monitoring."
            return
        }

        try {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            val start = calendar.timeInMillis
            val end = System.currentTimeMillis()

            val manager = getSystemService(Context.USAGE_STATS_SERVICE)
                    as UsageStatsManager

            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                start,
                end
            )

            if (stats.isNullOrEmpty()) {
                usageDetails.text = "No usage information available yet."
                return
            }

            val appUsage = stats
                .filter { it.totalTimeInForeground > 0 }
                .sortedByDescending { it.totalTimeInForeground }

            dailyUsageMs = appUsage.sumOf {
                it.totalTimeInForeground
            }

            val total = formatDuration(dailyUsageMs)

            val details = StringBuilder()
            details.append("TODAY'S SCREEN TIME\n")
            details.append(total)
            details.append("\n\nTOP USED APPS\n")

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

                details.append(appName)
                details.append(" — ")
                details.append(
                    formatDuration(item.totalTimeInForeground)
                )
                details.append("\n")
            }

            usageDetails.text = details.toString()
            log.text = "Screen-time information updated."

        } catch (e: Exception) {
            usageDetails.text = "Unable to read usage information."
        }
    }

    private fun formatDuration(milliseconds: Long): String {
        val minutes = milliseconds / 60000
        val hours = minutes / 60
        val remainingMinutes = minutes % 60

        return if (hours > 0) {
            "${hours}h ${remainingMinutes}m"
        } else {
            "${remainingMinutes}m"
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech recognition is unavailable.")
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(
            object : android.speech.RecognitionListener {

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

                    handleCommand(words)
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
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.getDefault())

        when {
            command.contains("screen time") ||
            command.contains("phone usage") ||
            command.contains("usage") -> {
                refreshUsage()

                if (hasUsageAccess()) {
                    reply(
                        "Your recorded screen time today is " +
                        formatDuration(dailyUsageMs)
                    )
                } else {
                    reply(
                        "Please enable Usage Access in Android settings."
                    )
                }
            }

            command.contains("status") ||
            command.contains("level") -> {
                reply(
                    "Your level is $level. You have $xp XP and $quests completed quests."
                )
            }

            command.contains("quest") ||
            command.contains("mission") -> {
                reply(
                    "Your daily quest is to complete a useful study or skill session."
                )
            }

            command.contains("study") -> {
                reply(
                    "Start with one focused and manageable study session."
                )
            }

            command.contains("hello") ||
            command.contains("hey") -> {
                reply("Hello. ARIS is online. How can I help?")
            }

            else -> {
                reply(
                    "I heard: $raw. Try asking for your status, screen time or daily quest."
                )
            }
        }
    }

    private fun reply(message: String) {
        log.text = "ARIS: $message"

        tts?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "aris_reply"
        )
    }

    override fun onResume() {
        super.onResume()

        if (::usageDetails.isInitialized) {
            refreshUsage()
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}


