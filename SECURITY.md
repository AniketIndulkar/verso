# Security

## Reporting a vulnerability

Please report a vulnerability privately through GitHub: open a draft security advisory on this repository. Do not file a public issue, and do not include a live key, token, or account dump in the report.

## Secrets

Never commit credentials. That includes `google-services.json`, `GoogleService-Info.plist`, `.env` files, service-account keys, keystores, `keystore.properties`, `local.properties`, and `.firebaserc`. Commit the `*.example` templates only, and fill in your own values locally.

If a real secret is committed, rotate it. Deleting the file in a later commit does not remove it from history.

`scripts/check-config.sh` fails when a secret file is tracked. `scripts/install-hooks.sh` installs a pre-commit check, and CI scans history with gitleaks.

## Self-hosting

Each person who runs Verso uses their own Firebase project and is responsible for that project's keys, billing, and user data. This repository does not ship a Firebase project.
