# iosApp

Xcode project that hosts the shared Compose Multiplatform UI (`Shared.framework` via `MainViewController`).

## What Linux CI checks

- `./gradlew :shared:compileKotlinIosSimulatorArm64` and `:shared:compileTestKotlinIosSimulatorArm64` (Kotlin/Native klib)
- `iosApp.xcodeproj` runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`
- Swift entry points import `Shared` and call `MainViewControllerKt.MainViewController()`
- Bundle id `dev.novanest.verso`, App Group `group.dev.novanest.verso`
- Share Extension and Action Extension placeholders

## What needs macOS and Xcode

- Linking `Shared.framework` (`linkDebugFrameworkIosSimulatorArm64` is skipped on Linux)
- `embedAndSignAppleFrameworkForXcode` from the Xcode build phase
- `xcodebuild` for the app and the extensions
- A simulator or device run
