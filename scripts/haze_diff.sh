#!/usr/bin/env bash
# Diffs sora's copy of ArchiveTune's haze code against the source, ignoring package/import lines.
# No output between the headers means the copy is identical.
set -u
cd "$(dirname "$0")/.."
SRC_URL=https://raw.githubusercontent.com/4nx3b/ArchiveTune/main/app/src/main/kotlin/moe/rukamori/archivetune/ui/screens/HomeFeedDesign.kt
SORA=app/src/main/kotlin/com/mochyy/mochymusic/ui/component/haze/HomeTopFadeBlur.kt
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
curl -sf --max-time 60 "$SRC_URL" -o "$TMP/at.kt" || { echo 'download failed'; exit 2; }
block() { awk '/^private val HomeTopFadeRun/{on=1} on{print} /^fun rememberScreenHeaderHaze/{exit}' "$1" | grep -vE '^(package|import) '; }
locals() { grep -E '^val Local(Home|Search|Library)HazeState' "$1"; }
echo '== HomeTopFadeBlur block'
diff -u <(block "$TMP/at.kt") <(block "$SORA"); a=$?
echo '== haze state locals'
diff -u <(locals "$TMP/at.kt") <(locals "$SORA"); b=$?
[ $a -eq 0 ] && [ $b -eq 0 ] && echo 'IDENTICAL' || { echo 'DIFFERS'; exit 1; }
