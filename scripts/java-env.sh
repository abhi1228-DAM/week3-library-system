#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -x /usr/libexec/java_home ]]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  fi
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/javac" ]]; then
  echo "Java 21 or later is required. Install a JDK, then set JAVA_HOME." >&2
  exit 1
fi

export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
if [[ -d "$HOME/Library/Apache/apache-maven-3.9.16/bin" ]]; then
  export PATH="$HOME/Library/Apache/apache-maven-3.9.16/bin:$PATH"
fi
