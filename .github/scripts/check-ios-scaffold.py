#!/usr/bin/env python3
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[2]
errors: list[str] = []


def must_contain(path: Path, needle: str) -> None:
    text = path.read_text(encoding="utf-8")
    if needle not in text:
        errors.append(f"{path.relative_to(ROOT)} is missing {needle!r}")


def must_exist(path: Path) -> None:
    if not path.exists():
        errors.append(f"missing {path.relative_to(ROOT)}")


pbxproj = ROOT / "iosApp/iosApp.xcodeproj/project.pbxproj"
must_exist(pbxproj)
must_contain(pbxproj, ":shared:embedAndSignAppleFrameworkForXcode")
must_contain(pbxproj, "Compile Kotlin Framework")
must_contain(pbxproj, "iosApp/Verso.entitlements")

must_contain(ROOT / "iosApp/iosApp/ContentView.swift", "import Shared")
must_contain(ROOT / "iosApp/iosApp/ContentView.swift", "MainViewControllerKt.MainViewController()")
must_contain(ROOT / "iosApp/iosApp/iOSApp.swift", "import Shared")
must_contain(ROOT / "iosApp/Configuration/Config.xcconfig", "BUNDLE_ID=dev.novanest.verso")
must_contain(ROOT / "iosApp/Configuration/Config.xcconfig", "APP_GROUP=group.dev.novanest.verso")
must_contain(
    ROOT / "iosApp/iosApp/Verso.entitlements",
    "group.dev.novanest.verso",
)

must_exist(ROOT / "iosApp/ShareExtension/Info.plist")
must_exist(ROOT / "iosApp/ActionExtension/Info.plist")
must_exist(ROOT / "shared/src/iosMain/kotlin/dev/novanest/verso/MainViewController.kt")

if errors:
    print("iOS scaffold check failed:")
    for error in errors:
        print(f"- {error}")
    sys.exit(1)

print("iOS scaffold check passed.")
print("xcodebuild and Kotlin/Native iOS framework signing require macOS/Xcode.")
