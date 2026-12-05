#!/bin/sh
# Lightweight Gradle bootstrapper. Downloads Gradle 8.1.1 on first run.
set -eu
VERSION=8.1.1
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/banderamz-bootstrap"
DIST="$BASE/gradle-$VERSION"
if [ ! -x "$DIST/bin/gradle" ]; then
  mkdir -p "$BASE"
  ZIP="$BASE/gradle-$VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -O "$ZIP"
  else
    echo "Install curl or wget to download Gradle." >&2; exit 1
  fi
  unzip -q -o "$ZIP" -d "$BASE"
fi
exec "$DIST/bin/gradle" "$@"
