# THE SYSTEM + A.R.I.S.

A native Android personal productivity and progression assistant.

## Features

- Futuristic dark SYSTEM dashboard
- Animated A.R.I.S. holographic core
- Live digital clock
- Player XP and level progression
- Daily quests and habit tracking
- Study and workout session timers
- Optional Android screen-time estimates
- Tap-to-talk voice recognition
- Optional hands-free voice mode while the app is open
- Spoken responses using Android TextToSpeech
- Daily 6:00 PM reminders
- Restore enabled reminders after device restart
- Local progress storage using SharedPreferences

## Voice and privacy

- Microphone permission is requested when voice control is activated.
- Hands-free mode is optional and can be stopped by the user.
- Voice recognition is not intended to run in the background.
- No continuous background microphone monitoring.
- Voice recognition availability depends on the Android device and its speech service.

## Permissions

- Microphone: for activated voice recognition.
- Usage Access: optional, for approximate app usage statistics.
- Notifications: for daily reminders.
- Boot completed: restores an enabled reminder after device restart.

## Limitations

- A.R.I.S. currently supports built-in local voice commands, not unrestricted AI chat.
- Screen-time information is an estimate supplied by Android.
- Study and workout sessions are manually controlled.
- Reminders depend on Android notification settings and device restrictions.
- Progress is stored locally on the device.
- No paid AI service or cloud account is required.

## Build

The GitHub Actions workflow is manually triggered from the repository's Actions tab.

Workflow: `Build THE SYSTEM ARIS APK`

The workflow creates a debug APK at:

`app/build/outputs/apk/debug/app-debug.apk`
