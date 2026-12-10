#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
source scripts/java-env.sh

if ! command -v mvn >/dev/null 2>&1; then
  CANDIDATE="$HOME/Library/Apache/apache-maven-3.9.16/bin"
  if [[ -x "$CANDIDATE/mvn" ]]; then
    export PATH="$CANDIDATE:$PATH"
  fi
fi

if ! command -v mvn >/dev/null 2>&1; then
  echo "Apache Maven 3.9+ is required for JUnit tests. Install Maven and run ./scripts/test.sh." >&2
  exit 1
fi
mvn test
