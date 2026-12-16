#!/usr/bin/env bash
# Fast developer build for Termux or any terminal.
#   ./scripts/fast-build.sh                 -> arm64-only, minimal variants, debug APK
#   SMOLLM_ABI=x86_64 ./scripts/fast-build.sh
#   SMOLLM_VARIANTS=all ./scripts/fast-build.sh
#   ./scripts/fast-build.sh assembleRelease   (any Gradle task can be passed)
set -euo pipefail
cd "$(dirname "$0")/.."

TASK_ARGS=("$@")
[ ${#TASK_ARGS[@]} -eq 0 ] && TASK_ARGS=(assembleDebug)

ARGS=(
  "-Psmollm.devAbi=${SMOLLM_ABI:-arm64-v8a}"
  "-Psmollm.variants=${SMOLLM_VARIANTS:-minimal}"
)

# ccache makes rebuilds of llama.cpp near-instant after a clean
if command -v ccache >/dev/null 2>&1; then
  ARGS+=("-Psmollm.ccache=true")
fi

# Termux ships its own aapt2 build; the Maven one does not run on Termux
if [ -n "${PREFIX:-}" ] && [ -x "$PREFIX/bin/aapt2" ]; then
  ARGS+=("-Pandroid.aapt2FromMavenOverride=$PREFIX/bin/aapt2")
fi

exec ./gradlew "${TASK_ARGS[@]}" "${ARGS[@]}" \
  --build-cache --configuration-cache --parallel --console=plain
