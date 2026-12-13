#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

forbidden="$(
  git ls-files | awk '
    {
      path = $0
      base = path
      sub(/.*\//, "", base)
      if (base ~ /\.example$/) next
      if (base ~ /(^|\/)google-services\.json$/) print path
      else if (base ~ /(^|\/)GoogleService-Info\.plist$/) print path
      else if (base ~ /(^|\/)\.env$/) print path
      else if (base ~ /(^|\/)\.env\./ && base !~ /\.example$/) print path
      else if (base ~ /(^|\/)\.firebaserc$/) print path
      else if (base ~ /service-account/ && base ~ /\.json$/) print path
      else if (base ~ /-adminsdk-/ && base ~ /\.json$/) print path
      else if (base ~ /\.(jks|keystore|p8|p12)$/) print path
      else if (base == "keystore.properties" || base == "local.properties") print path
      else if (base == "firebase-config.ts") print path
      else if (path ~ /(^|\/)functions\/\.secret\.local$/) print path
      else if (path ~ /(^|\/)config\/verso\.config\.json$/) print path
    }
  '
)"

if [[ -n "${forbidden}" ]]; then
  echo "Tracked files that must stay out of git:"
  echo "${forbidden}"
  exit 1
fi

echo "No tracked secret files."
