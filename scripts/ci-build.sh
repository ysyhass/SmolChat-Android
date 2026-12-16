#!/usr/bin/env bash
# One command to build the debug APK on GitHub Actions and download it.
#   ./scripts/ci-build.sh                 commit, push, build, download to ~/apk-out
#   OUT_DIR=/sdcard/Download ./scripts/ci-build.sh
#   REPO_NAME=MyFork ./scripts/ci-build.sh
set -euo pipefail
cd "$(dirname "$0")/.."

REPO_NAME="${REPO_NAME:-SmolChat-Android}"
OUT_DIR="${OUT_DIR:-$HOME/apk-out}"
WORKFLOW="debug-apk.yml"
ARTIFACT="app-debug"

log() { printf '\n==> %s\n' "$*"; }
die() { printf '\nERROR: %s\n' "$*" >&2; exit 1; }

# 1. Tools and login
command -v gh >/dev/null 2>&1 || die "GitHub CLI missing. Run: pkg install gh"
command -v git >/dev/null 2>&1 || die "git missing. Run: pkg install git"
if ! gh auth status >/dev/null 2>&1; then
  log "Logging in to GitHub"
  gh auth login
fi
gh auth setup-git

# 2. Git identity from the GitHub account
[ -d .git ] || { log "Initializing git repository"; git init -b main; }
git config user.name >/dev/null 2>&1 || git config user.name "$(gh api user -q .login)"
git config user.email >/dev/null 2>&1 || \
  git config user.email "$(gh api user -q .id)+$(gh api user -q .login)@users.noreply.github.com"

# 3. Register llama.cpp and cpu_features as submodules if they are not already tracked
add_submodule() {
  local path="$1" url="$2"
  if ! git ls-files --stage -- "$path" | grep -q '^160000'; then
    log "Adding submodule $path"
    rm -rf "$path"
    git submodule add -f "$url" "$path"
  fi
}
add_submodule external/llama.cpp https://github.com/ggerganov/llama.cpp
add_submodule external/cpu_features https://github.com/google/cpu_features

# 4. Commit whatever changed
chmod +x gradlew scripts/*.sh
git add -A
if git diff --cached --quiet; then
  log "No changes to commit"
else
  log "Committing changes"
  git commit -m "Update SmolChat ($(date -u +%Y-%m-%dT%H:%M:%SZ))"
fi

# 5. Create the GitHub repo on first run, then push
if ! git remote get-url origin >/dev/null 2>&1; then
  log "Creating private GitHub repo $REPO_NAME"
  gh repo create "$REPO_NAME" --private --source=. --remote=origin
fi
log "Pushing to GitHub"
git push -u origin HEAD

# 6. Find the run for this commit (a push starts one automatically), or start one
SHA="$(git rev-parse HEAD)"
RUN_ID=""
for _ in $(seq 1 12); do
  RUN_ID="$(gh run list --workflow "$WORKFLOW" --limit 10 --json databaseId,headSha \
    -q ".[] | select(.headSha==\"$SHA\") | .databaseId" 2>/dev/null | head -n1 || true)"
  [ -n "$RUN_ID" ] && break
  sleep 5
done
if [ -z "$RUN_ID" ]; then
  log "No run found for this commit; starting one"
  gh workflow run "$WORKFLOW"
  sleep 10
  RUN_ID="$(gh run list --workflow "$WORKFLOW" --limit 1 --json databaseId -q '.[0].databaseId')"
fi
URL="$(gh run view "$RUN_ID" --json url -q .url 2>/dev/null || true)"
log "Build running: ${URL:-run $RUN_ID}"

# 7. Wait for completion. Polls every 30 s and survives dropped connections.
while true; do
  STATUS="$(gh run view "$RUN_ID" --json status -q .status 2>/dev/null || echo unknown)"
  [ "$STATUS" = "completed" ] && break
  printf '  status: %s (%s)\r' "$STATUS" "$(date +%H:%M:%S)"
  sleep 30
done
echo

CONCLUSION="$(gh run view "$RUN_ID" --json conclusion -q .conclusion)"
if [ "$CONCLUSION" != "success" ]; then
  gh run view "$RUN_ID" --log-failed 2>/dev/null | tail -n 80 || true
  die "Build finished with: $CONCLUSION. Failing log above. Full log: gh run view $RUN_ID --log-failed"
fi

# 8. Download the APK
log "Downloading $ARTIFACT"
mkdir -p "$OUT_DIR"
gh run download "$RUN_ID" --name "$ARTIFACT" --dir "$OUT_DIR"
log "Done: $(ls -1 "$OUT_DIR"/*.apk 2>/dev/null | head -n1 || echo "$OUT_DIR")"
