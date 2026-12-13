#!/usr/bin/env bash
set -euo pipefail

# The product forbids this token in code and strings. The token is assembled
# here so this check file itself is not a match.
token="strea"
token="${token}k"

cd "$(git rev-parse --show-toplevel)"

matches="$(git grep -I -n -i -F --full-name -e "${token}" -- . || true)"

if [[ -n "${matches}" ]]; then
  echo "${matches}"
  echo
  echo "Banned word found in the repository."
  exit 1
fi

echo "Banned-word check passed."
