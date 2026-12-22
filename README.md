
# THE SYSTEM + A.R.I.S.

A futuristic native Android personal productivity and progression assistant.

## Core Features

- Futuristic dark SYSTEM dashboard
- Animated A.R.I.S. holographic core
- Live digital clock and date
- Player XP and level progression
- Daily quests and habit tracking
- Study session timer
- Workout session timer
- Optional Android Usage Access status check
- Tap-to-talk voice recognition
- Optional hands-free voice control while the app is open
- Spoken responses using Android TextToSpeech
- Daily 6:00 PM reminders
- Automatic reminder restoration after device restart
- Local progress storage using SharedPreferences

## A.R.I.S. Voice Assistant

A.R.I.S. supports built-in voice commands, including:

- Hello
- What time is it?
- What is my level?
- Start study
- Stop study
- Start workout
- Stop workout
- Complete quest
- Complete habit
- Check screen time
- Stop listening
- Help

Voice recognition uses Android's available speech recognition service.

A.R.I.S. currently supports local predefined commands, not unrestricted AI conversations.

## Voice and Privacy

- Microphone permission is requested when voice control is activated.
- Hands-free mode is optional.
- Hands-free listening works only while the app is open.
- Listening stops when the app moves to the background.
- No continuous background microphone monitoring is intended.
- The user can stop voice control at any time.
- Voice recognition availability depends on the Android device and its speech service.

## Permissions

| Permission | Purpose |
|---|---|
| Microphone | Activated voice recognition |
| Usage Access | Optional permission status check |
| Notifications | Daily reminders |
| Boot Completed | Restore enabled reminders after device restart |

## Daily Reminder System

- Default reminder time: 6:00 PM.
- Users can enable or disable reminders.
- Android notification permission is requested when required.
- Enabled reminders are restored after device restart.
- Notifications depend on Android system settings and device restrictions.

## Progress and Storage

- Progress is stored locally using SharedPreferences.
- Study and workout sessions are manually controlled.
- Quests and habits can be completed through the dashboard or supported voice commands.
- No cloud account is required for local progress storage.

## Usage Access Information

The app can check whether Android Usage Access permission is enabled.

It does not currently calculate or display actual screen-time totals.

## Technology

- Kotlin
- Native Android SDK
- Android TextToSpeech
- Android SpeechRecognizer
- Android AlarmManager
- Android NotificationManager
- SharedPreferences
- Gradle
- GitHub Actions

## Build Configuration

- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- Java: 17
- Kotlin: 2.0.21
- Compile SDK: 35
- Target SDK: 35
- Minimum SDK: 26
- Application ID: `com.thesystem.aris`

## Project Limitations

- No unrestricted AI chat integration.
- No continuous background microphone monitoring.
- No automatic workout or study detection.
- No actual screen-time totals yet.
- Reminder delivery depends on Android notification settings and device restrictions.
- No paid AI service or cloud account is required.

## Build APK

The project uses GitHub Actions to build the Android debug APK.

1. Open the repository on GitHub.
2. Open the **Actions** tab.
3. Select **Build THE SYSTEM ARIS APK**.
4. Select **Run workflow**.
5. Wait for the workflow to finish successfully.
6. Open the completed workflow run.
7. Download the artifact named:

`the-system-aris-debug-apk`

The generated APK is:

`app/build/outputs/apk/debug/app-debug.apk`

## Project Goal

THE SYSTEM + A.R.I.S. aims to provide a futuristic, game-inspired productivity experience with personal progression, daily challenges, voice interaction, and a clean Android interface.

**Your progress. Your system. Your control.**
