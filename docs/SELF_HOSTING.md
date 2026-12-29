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

1. Create a Firebase project and register an Android app with package `dev.novanest.verso`. Also register a web app for the extension.
2. Enable Anonymous Authentication, Cloud Firestore, Cloud Functions, Firebase AI Logic (Gemini Developer API), and App Check.
3. Cloud Functions need the Blaze plan. Set a budget alert and spend cap first.
4. Download `google-services.json` into `androidApp/`. Do not commit it.
5. For the extension, copy `extension/.env.example` to `extension/.env` and fill in that project's web config.
6. Copy `functions/.env.example` to `functions/.env` if you deploy functions.
7. Copy `.firebaserc.example` to `.firebaserc` and set your project id.
8. Copy `config/verso.config.example.json` to `config/verso.config.json` if `setup.sh` has not already.
9. Deploy rules and functions: `npx firebase deploy --only firestore:rules,functions`.
10. For the landing page, copy `web/.env.example` to `web/.env`, then `cd web && npm ci && npm run build`. Deploy Hosting with `npx firebase deploy --only hosting`.
11. Grant the Functions service account the Service Account Token Creator role so pairing can mint custom tokens.
12. After debug App Check tokens are registered, enforce App Check on Firestore and Functions.

On the phone, open Inbox → Pair and show the 6-digit code. In the extension popup, choose Pair with phone and enter that code. Codes expire after 10 minutes and work once.

`bash scripts/check-config.sh` must still report that no secret file is tracked.

iOS uses `iosApp/GoogleService-Info.plist` from `GoogleService-Info.plist.example`. Building the iOS app needs a Mac with Xcode.
