#!/usr/bin/env bash
set -euo pipefail

REPO_URL="https://github.com/Fadiba21/Studios.git"
TAG="v2.0.0"
APK_FILE="Studios_2.0.0.apk"

git add -A
git commit -m "Release Studios v2.0.0: Platform Style Switcher, Mochy Audio Lab & Fixes" || true
git branch -M main
git remote get-url origin >/dev/null 2>&1 || git remote add origin "$REPO_URL"
git push -u origin main

if command -v gh >/dev/null 2>&1 && [ -f "$APK_FILE" ]; then
  gh release create "$TAG" "$APK_FILE"     --title "Studios v2.0.0"     --notes-file RELEASE_NOTES_2.0.0.md ||   gh release upload "$TAG" "$APK_FILE" --clobber
fi
