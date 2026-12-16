# Self-hosting

Verso builds and runs without a Firebase project. Capture and the shared grading rules stay on the device. Sync and tutor calls need a Firebase project that you create and pay for yourself. This repository does not include one.

## Local build

1. Install JDK 17 or newer, and the Android SDK if you want an APK.
2. Clone the repository and run `./scripts/setup.sh`.
3. Build:

```bash
./gradlew :androidApp:assembleDebug
```

The debug APK is `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

Without `androidApp/google-services.json`, the Android app runs **local-only**: capture, on-device questions via ML Kit GenAI Prompt (on supported phones), and Inbox. Sync and tutor stay hidden with a hint. The Google Services Gradle plugin is applied only when a real `google-services.json` is present.

## Your own Firebase project

When you want Firebase AI Logic hybrid (`FirebaseHybridAi`), sync, or tutor calls:

1. Create a Firebase project and register an Android app with package `dev.novanest.verso`.
2. Enable Firebase AI Logic (Gemini Developer API) and App Check.
3. Download `google-services.json` into `androidApp/`. Do not commit it.
4. For the extension, copy `extension/.env.example` to `extension/.env` and fill in that project's web config.
5. Copy `functions/.env.example` to `functions/.env` if you deploy functions.
6. Copy `.firebaserc.example` to `.firebaserc` and set your project id.
7. Copy `config/verso.config.example.json` to `config/verso.config.json` if `setup.sh` has not already.

`bash scripts/check-config.sh` must still report that no secret file is tracked.

iOS uses `iosApp/GoogleService-Info.plist` from `GoogleService-Info.plist.example`. Building the iOS app needs a Mac with Xcode.
