#!/usr/bin/env bash
set -euo pipefail

case "${GITHUB_EVENT_NAME:-}" in
  workflow_dispatch)
    if [[ "${BUILD_OCR:-false}" == "true" ]]; then echo true; else echo false; fi
    exit 0
    ;;
  push) base="${BEFORE_SHA:-}" ;;
  pull_request) base="${BASE_SHA:-}" ;;
  *) echo true; exit 0 ;;
esac

target="${GITHUB_SHA:-HEAD}"
if [[ -z "$base" || "$base" =~ ^0+$ ]] || ! git cat-file -e "${base}^{commit}" 2>/dev/null; then
  echo true
elif git diff --quiet "$base" "$target" -- ocr-engine/ gradle/ build.gradle.kts settings.gradle.kts gradle.properties; then
  echo false
else
  echo true
fi
