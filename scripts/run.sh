#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
source scripts/java-env.sh

mkdir -p build/classes
find src/main/java -name '*.java' -print0 | xargs -0 "$JAVA_HOME/bin/javac" --release 21 -encoding UTF-8 -d build/classes
if [[ -d src/main/resources ]]; then
  cp -R src/main/resources/. build/classes/
fi

exec "$JAVA_HOME/bin/java" -cp build/classes library.Main "$@"
