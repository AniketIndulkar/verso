#!/usr/bin/env bash
set -euo pipefail

root="$(git rev-parse --show-toplevel)"
hook="$root/.git/hooks/pre-commit"
mkdir -p "$root/.git/hooks"

cat > "$hook" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail

root="$(git rev-parse --show-toplevel)"
cd "$root"

bash scripts/check-config.sh

staged="$(git diff --cached --name-only --diff-filter=ACMR)"
blocked=""
while IFS= read -r path; do
  [[ -z "$path" ]] && continue
  base="${path##*/}"
  case "$base" in
    *.example|*.example.json|*.example.plist) continue ;;
  esac
  case "$base" in
    google-services.json|GoogleService-Info.plist|.env|.firebaserc|keystore.properties|local.properties|firebase-config.ts)
      blocked="${blocked}${path}"$'\n'
      ;;
    *.jks|*.keystore|*.p8|*.p12)
      blocked="${blocked}${path}"$'\n'
      ;;
  esac
  case "$base" in
    *service-account*.json|*-adminsdk-*.json)
      blocked="${blocked}${path}"$'\n'
      ;;
  esac
done <<< "$staged"

if [[ -n "$blocked" ]]; then
  echo "Refusing to commit secret files:"
  printf '%s' "$blocked"
  exit 1
fi

if command -v gitleaks >/dev/null 2>&1; then
  gitleaks protect --staged --config .gitleaks.toml --redact --verbose
fi
EOF

chmod +x "$hook"
echo "Installed $hook"
