#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
DEMO_DATA="$(mktemp -d)"
trap 'rm -rf "$DEMO_DATA"' EXIT
cp data/books.txt data/members.txt "$DEMO_DATA/"
printf '2\n10\n14\n' | ./scripts/run.sh "$DEMO_DATA"
