# Verso

Verso helps you understand what you read, with almost no typing. Capture a passage, answer three questions by voice, and get a grounded grade with a verbatim quote. An optional tutor call can explain what you missed.

It is open source under the Apache License, Version 2.0. Clone it and run it yourself. It is not distributed through an app store.

## Features

- Local-first capture and grading. An account is optional.
- On-device questions and grades where the device supports them.
- A shared Kotlin core used by the Android app, with an iOS project that hosts the same Compose UI.
- JSON Schemas in `contracts` for questions, grades, call cards, extracted answers, and captures.

Screenshots will live in `docs/screenshots/`.

## Quickstart

```bash
git clone https://github.com/AniketIndulkar/verso.git
cd verso
./scripts/setup.sh
./gradlew :androidApp:assembleDebug
```

The debug APK is written under `androidApp/build/outputs/apk/debug/`. A connected phone can install it with `./gradlew :androidApp:installDebug`.

Contract tests:

```bash
cd contracts && npm test
```

## Without Firebase

A fresh clone builds with no Firebase files. Sync and tutor calls stay unavailable until you add a project of your own. See `docs/SELF_HOSTING.md`.

## Layout

| Path | What |
|---|---|
| `shared` | Kotlin Multiplatform and Compose Multiplatform |
| `androidApp` | Android app, `dev.novanest.verso`, minSdk 26 |
| `iosApp` | Xcode project hosting the shared Compose framework |
| `extension` | Chrome extension |
| `web` | Landing page, waitlist, and privacy policy |
| `functions` | Cloud Functions |
| `contracts` | JSON Schemas, fixtures, generated TypeScript |
| `config` | Example caps and flags |
| `scripts` | Setup and secret-file checks |
| `docs` | Self-hosting, privacy, demo notes |

Linux CI compiles the Android app and the iOS Kotlin libraries. Linking `Shared.framework` and running the iOS app need Xcode on a Mac.

## License

Apache License, Version 2.0. See `LICENSE`.
