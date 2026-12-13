#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

if ! command -v java >/dev/null 2>&1; then
  echo "JDK 17 or newer is required."
  exit 1
fi

mkdir -p config
if [[ ! -f config/verso.config.json ]]; then
  cp config/verso.config.example.json config/verso.config.json
  echo "Wrote config/verso.config.json from the example."
fi

copy_example() {
  local src="$1"
  local dest="$2"
  if [[ -f "$dest" ]]; then
    echo "keep $dest"
    return
  fi
  cp "$src" "$dest"
  echo "copied $src -> $dest"
}

if [[ "${VERSO_COPY_EXAMPLES:-}" == "1" ]]; then
  copy_example androidApp/google-services.json.example androidApp/google-services.json
  copy_example iosApp/GoogleService-Info.plist.example iosApp/GoogleService-Info.plist
  copy_example extension/.env.example extension/.env
  copy_example functions/.env.example functions/.env
  copy_example .firebaserc.example .firebaserc
else
  echo "Firebase files were not copied. The Android app still builds without them."
  echo "Set VERSO_COPY_EXAMPLES=1 to copy the templates, then replace every placeholder."
fi

bash scripts/check-config.sh

echo
echo "Next:"
echo "  ./gradlew :androidApp:assembleDebug"
echo "  (cd contracts && npm test)"
echo "See docs/SELF_HOSTING.md for a Firebase project of your own."
