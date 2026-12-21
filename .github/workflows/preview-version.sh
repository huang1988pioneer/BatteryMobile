#!/usr/bin/env bash
set -euo pipefail

# v1.2.1 was the first signed preview with versionCode 5.
tags=$(git tag --list --sort=-version:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$')
last=${tags%%$'\n'*}
git merge-base --is-ancestor "$last" HEAD || { echo "Stale build or divergent history"; exit 1; }
if git diff --quiet "$last" HEAD -- app/src/main app/build.gradle.kts gradle gradlew '*.gradle.kts' gradle.properties; then
  echo "No Android release changes since $last"
  exit 0
else
  [[ $? == 1 ]] || exit 1
fi

tag="${last%.*}.$((${last##*.} + 1))"
# Count releases in the signed series, including the baseline.
count=$(git tag --merged HEAD --contains v1.2.1 | grep -Ec '^v[0-9]+\.[0-9]+\.[0-9]+$')
code=$((5 + count))
echo "TAG=$tag" >> "$GITHUB_ENV"
echo "VERSION_CODE=$code" >> "$GITHUB_ENV"
echo "publish=true" >> "$GITHUB_OUTPUT"
echo "Preparing $tag ($code)"
