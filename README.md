
# THE SYSTEM + A.R.I.S.

A native Android personal productivity and progression app.

## Current features

- Dark SYSTEM-themed dashboard
- XP and level progression
- Daily quest and habit counters
- Study and workout session timers
- Android Usage Access screen-time estimates
- Tap-to-talk voice recognition
- Spoken responses through Android TextToSpeech
- Daily 6:00 PM reminders
- Restore enabled reminders after device restart
- Local progress storage using SharedPreferences
- Manual GitHub Actions debug APK workflow

## Permissions

- Microphone: used only when the user taps the voice button.
- Usage Access: optional, for approximate app usage statistics.
- Notifications: needed to display reminders.
- Boot completed: restores a previously enabled reminder after restart.

## Important limitations

- This is a personal productivity assistant, not an unrestricted AI assistant.
- Voice recognition is user-initiated; there is no always-listening microphone.
- Screen-time totals are estimates provided by Android.
- Study and workout sessions are manually started and stopped.
- Reminders depend on Android notification settings and device restrictions.
- Progress is stored locally using SharedPreferences.
- No cloud account or AI service is currently connected.

## Build

The GitHub Actions workflow is manually triggered from the repository's Actions tab.

Workflow: `Build THE SYSTEM ARIS APK`

The workflow creates a debug APK at:

`app/build/outputs/apk/debug/app-debug.apk`
