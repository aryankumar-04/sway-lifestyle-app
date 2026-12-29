#!/bin/sh
# Pre-push secret and blocked-file scan for Sway.
# Usage: sh scripts/check-secrets.sh
# Fails with exit code 1 if any secret, personal path, or blocked file is found.

set -eu

REPO_ROOT="$(git rev-parse --show-toplevel)"
cd "$REPO_ROOT"

FAILED=0

echo "[check-secrets] Checking tracked files for blocked filenames..."
BLOCKED_FILES="$(git ls-files | grep -E '(^|/)(\.env(\..+)?|local\.properties|google-services\.json)$|\.(jks|keystore|apk|aab|pem|p12|key)$' | grep -vE '(^|/)\.env\.example$' || true)"
if [ -n "$BLOCKED_FILES" ]; then
    echo "ERROR: Blocked file(s) tracked in Git:" >&2
    echo "$BLOCKED_FILES" >&2
    FAILED=1
fi

echo "[check-secrets] Scanning tracked files for secrets and personal paths..."
SECRET_PATTERN='AIza[0-9A-Za-z\-_]{35}|ghp_[0-9A-Za-z]{36}|github_pat_[0-9A-Za-z_]{20,}|sk-[0-9A-Za-z]{20,}|AKIA[0-9A-Z]{16}|-----BEGIN (RSA |EC |DSA |OPENSSH )?PRIVATE KEY-----|firebaseio\.com|[A-Za-z]:\\Users\\|[A-Za-z]:/Users/|[A-Za-z]:\\Programming\\|[A-Za-z]:/Programming/|/home/[a-zA-Z0-9._-]+/'

SECRET_HITS="$(git grep -nIE "$SECRET_PATTERN" -- . ':!scripts/check-secrets.sh' ':!AGENTS.md' 2>/dev/null || true)"
if [ -n "$SECRET_HITS" ]; then
    echo "ERROR: Potential secret or personal path found in tracked files:" >&2
    echo "$SECRET_HITS" >&2
    FAILED=1
fi

# Check outgoing commits when called from pre-push (or against upstream if available)
RANGE=""
if [ $# -ge 1 ] && [ -n "$1" ]; then
    RANGE="$1"
elif git rev-parse --verify --quiet '@{u}' >/dev/null 2>&1; then
    RANGE='@{u}..HEAD'
fi

if [ -n "$RANGE" ]; then
    echo "[check-secrets] Scanning outgoing commits ($RANGE)..."
    DIFF_BLOCKED="$(git diff --name-only "$RANGE" 2>/dev/null | grep -E '(^|/)(\.env(\..+)?|local\.properties|google-services\.json)$|\.(jks|keystore|apk|aab|pem|p12|key)$' | grep -vE '(^|/)\.env\.example$' || true)"
    if [ -n "$DIFF_BLOCKED" ]; then
        echo "ERROR: Blocked file(s) in outgoing commits:" >&2
        echo "$DIFF_BLOCKED" >&2
        FAILED=1
    fi

    DIFF_HITS="$(git log -p "$RANGE" -- . ':!scripts/check-secrets.sh' ':!AGENTS.md' 2>/dev/null | grep -E '^\+' | grep -vE '^\+\+\+' | grep -E "$SECRET_PATTERN" || true)"
    if [ -n "$DIFF_HITS" ]; then
        echo "ERROR: Potential secret or personal path found in outgoing commits:" >&2
        echo "$DIFF_HITS" >&2
        FAILED=1
    fi
fi

if [ "$FAILED" -ne 0 ]; then
    echo "[check-secrets] FAILED. Resolve the findings above before pushing." >&2
    exit 1
fi

echo "[check-secrets] OK - no secrets or blocked files found."
exit 0
