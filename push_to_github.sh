#!/usr/bin/env bash
set -euo pipefail

REPO_URL="https://github.com/Fadiba21/Studios.git"
VERSION=$(grep -oP 'extra\["bitchordVersionName"\]\s*=\s*"\K[^"]+' build.gradle.kts)
BETA=$(grep -oP 'extra\["bitchordBetaSuffix"\]\s*=\s*"\K[^"]*' build.gradle.kts || true)
if [ -n "$BETA" ]; then VERSION="${VERSION}-${BETA}"; fi
TAG="v${VERSION}"
APK_FILE="dist/SpotifyBitChord-${VERSION}_arm64-v8a.apk"
NOTES_FILE="docs/releases/RELEASE_NOTES_${VERSION}.md"

git add -A
git commit -m "Release Studios ${TAG}" || true
git branch -M main
git remote get-url origin >/dev/null 2>&1 || git remote add origin "$REPO_URL"
git push -u origin main

if command -v gh >/dev/null 2>&1 && [ -f "$APK_FILE" ]; then
  if [ -f "$NOTES_FILE" ]; then
    gh release create "$TAG" "$APK_FILE" --title "Studios ${VERSION}" --notes-file "$NOTES_FILE" ||
      gh release upload "$TAG" "$APK_FILE" --clobber
  else
    gh release create "$TAG" "$APK_FILE" --title "Studios ${VERSION}" --notes "Studios ${VERSION}" ||
      gh release upload "$TAG" "$APK_FILE" --clobber
  fi
fi
