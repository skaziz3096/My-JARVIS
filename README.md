# JARVIS Android Starter

A starter Android app for a personal voice assistant.

## Features in this starter
- Jetpack Compose JARVIS-style chat screen
- Android SpeechRecognizer voice input
- Android TextToSpeech spoken replies
- HTTP integration point for an ASP.NET Core backend
- Configurable backend URL

## Requirements
- Android Studio (current stable)
- JDK 17
- Android SDK 35
- Android device or emulator

## Run
1. Open this folder in Android Studio.
2. Let Gradle sync.
3. In `app/src/main/java/com/example/jarvis/MainActivity.kt`, set `BACKEND_URL`
   to your reachable ASP.NET Core API URL.
4. Run on an Android device and grant microphone permission.

For a physical phone and a development PC on the same Wi-Fi, use the PC's LAN
IP address, for example `http://192.168.1.10:5000/`.
Do not use `localhost` on the phone: that points to the phone itself.

The starter uses cleartext HTTP for local development. For production, use HTTPS.
Do not put AI provider API keys in the Android app. Keep them on the backend.

## Backend contract
POST `/api/chat`
Request:
```json
{ "message": "Hello Jarvis" }
```
Response:
```json
{ "reply": "Hello. How can I help?" }
```

## Important
This is a starter project, not a finished always-listening assistant. Android
restricts background microphone use. Voice input starts when the user taps the
microphone button. Add background wake-word support only with an explicit,
foreground-service-based design and appropriate permissions.


## Build an APK using only your phone (GitHub Actions)
1. Create/sign in to a GitHub account and create a **public or private** repository named `JarvisAndroidStarter`.
2. On GitHub mobile web, open the new repository and use **Add file → Upload files**. Upload the contents of this project (including the hidden `.github` folder; if the mobile upload UI hides it, upload the ZIP from a browser in desktop mode or use GitHub's web upload flow). Commit to the `main` branch.
3. Open the repository's **Actions** tab and allow workflows if GitHub asks. Run **Build JARVIS Android APK** (or wait for the push build).
4. Open the completed workflow run, scroll to **Artifacts**, and download `jarvis-debug-apk`. Extract the downloaded artifact ZIP to get `app-debug.apk`.
5. Tap the APK and allow your browser/file manager to install unknown apps if Android asks. Install it.

This first APK is a **voice-enabled starter/demo**, not a full generative AI assistant yet. It supports speech recognition, spoken responses, and a few built-in demo replies. The real AI brain requires a separately hosted HTTPS ASP.NET Core backend; provider API keys must stay on that server, never inside the APK.

## Build APK with GitHub Actions (phone-only workflow)
1. Create a new GitHub repository.
2. Upload the contents of this folder to the repository (including the hidden
   `.github/workflows/build-apk.yml` file).
3. Open the repository's Actions tab. If prompted, enable workflows.
4. Select "Build JARVIS APK" and tap "Run workflow", or push to the main branch.
5. Open the completed workflow run, scroll to Artifacts, and download
   `jarvis-debug-apk`.
6. Extract the downloaded artifact ZIP to get `app-debug.apk`, then install it.

The APK is a debug build. Android may ask you to allow Chrome or Files to install
unknown apps. Only install APKs you built from your own repository.
