# Contributing

By contributing, you agree that your contributions are licensed under the Apache License, Version 2.0. See `LICENSE`.

## Build

```bash
./scripts/setup.sh
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug
cd contracts && npm test
cd ../extension && npm ci && npm test && npm run build
cd ../functions && npm ci && npm test && npm run build
cd ../web && npm ci && npm test && npm run build
```


Linux can compile the iOS Kotlin libraries:

```bash
./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64
```

Linking the iOS app and running it need Xcode on a Mac. Open `iosApp/iosApp.xcodeproj`.

## Tests

- Shared rules: `./gradlew :shared:testAndroidHostTest`
- Contracts: `cd contracts && npm test`
- Extension: `cd extension && npm test && npm run build`
- Functions: `cd functions && npm test && npm run build`
- Web: `cd web && npm test && npm run build`
- Firestore rules: `cd functions && npx firebase emulators:exec --only auth,firestore,functions --project demo-verso "npm run test:emulator"`
- Secret files: `bash scripts/check-config.sh`


## Pull requests

Keep commits focused. Do not commit secrets, keystores, or local SDK paths. Run the tests above before opening a pull request.

`scripts/install-hooks.sh` installs a local pre-commit check for secret filenames and, when `gitleaks` is on your `PATH`, a staged-content scan.
