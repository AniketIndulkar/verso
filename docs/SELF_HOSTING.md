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

## Your own Firebase project

When you want sync or tutor calls:

1. Create a Firebase project and register an Android app with package `dev.novanest.verso`.
2. Download `google-services.json` into `androidApp/`. Do not commit it.
3. For the extension, copy `extension/.env.example` to `extension/.env` and fill in that project's web config.
4. Copy `functions/.env.example` to `functions/.env` if you deploy functions.
5. Copy `.firebaserc.example` to `.firebaserc` and set your project id.
6. Copy `config/verso.config.example.json` to `config/verso.config.json` if `setup.sh` has not already.

`bash scripts/check-config.sh` must still report that no secret file is tracked.

iOS uses `iosApp/GoogleService-Info.plist` from `GoogleService-Info.plist.example`. Building the iOS app needs a Mac with Xcode.
