#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${TMPDIR:-/tmp}/routinify-domain-regressions"
rm -rf "$OUT"
mkdir -p "$OUT"
kotlinc "$ROOT"/app/src/main/java/cyou/lucky/routinify/domain/*.kt "$ROOT"/tools/DomainRegressionRunner.kt -d "$OUT/domain-regressions.jar"
kotlin -classpath "$OUT/domain-regressions.jar" DomainRegressionRunnerKt
