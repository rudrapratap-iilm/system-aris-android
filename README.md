# THE SYSTEM + A.R.I.S. — Android starter

A small native Android prototype for the SYSTEM progression screen and A.R.I.S. voice interaction.

## Current features
- Native Android app screen
- Tap-to-talk speech recognition using Android's speech service
- Spoken replies using Android TextToSpeech
- Basic status, quest, study and greeting commands
- Simple XP, level and quest counter
- GitHub Actions workflow to build a debug APK

## Build from an Android phone
1. Extract this ZIP.
2. Create a GitHub repository named `system-aris-android`.
3. Upload the project contents, preserving folders. Ensure `.github/workflows/build-apk.yml` is present.
4. Open the repository's Actions tab and run **Build THE SYSTEM ARIS APK**.
5. Download the `the-system-aris-debug-apk` artifact and extract `app-debug.apk`.
6. Install the APK. Android may ask you to allow installation from the browser or file manager.

## Important limitations
This is an early starter, not a complete always-on assistant. It does not yet include a wake phrase, background microphone service, automatic phone-usage tracking, Health Connect, persistent database, scheduled reminders, or AI/cloud reasoning. Android requires explicit permissions and visible user controls for sensitive access. Always-listening while locked is not promised.

## Next development stages
1. Add local persistent storage.
2. Add consent-based UsageStats access and user-controlled activity tracking.
3. Add safe reminders and study timers.
4. Add Health Connect only if the user chooses to connect it.
5. Explore an opt-in foreground voice service with clear microphone indicators and Android-compliant controls.
