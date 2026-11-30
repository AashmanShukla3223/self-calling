#!/usr/bin/env bash
# build.sh — Build signed release APKs for both distribution flavors (NO debug builds)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

export JAVA_HOME="${JAVA_HOME:-$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2}"
export PATH="$JAVA_HOME/bin:$PATH"

echo "==> Building signed release APKs (no debug)"
./gradlew --offline assembleRelease

found=0
for flavor in github fdroid; do
  APK="app/build/outputs/apk/$flavor/release/app-$flavor-release.apk"
  if [ -f "$APK" ]; then
    found=1
    echo "==> Signed $flavor release APK ready: $APK"
    ls -lh "$APK"
  else
    echo "!! Missing $APK" >&2
  fi
done

if [ "$found" -eq 0 ]; then
  echo "!! Build failed or no signed APKs found" >&2
  exit 1
fi

echo ""
echo "==> Install on device:"
echo "    adb -d install -r app/build/outputs/apk/github/release/app-github-release.apk"
