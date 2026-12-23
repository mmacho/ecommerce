#!/usr/bin/env bash
# POSIX entry point for the deterministic gate. The real orchestration lives in verify-all.mjs
# so Windows and Linux run exactly the same steps.
set -euo pipefail
cd "$(dirname "$0")/.."
exec node scripts/verify-all.mjs "$@"
