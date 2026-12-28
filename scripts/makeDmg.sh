#!/bin/sh
# Makes a compressed disk image whose Finder window shows 100x100 icons.
# Adapted from scripts/makeDmg.sh in the Wing Geometry project.
# Usage: makeDmg.sh <source folder> <volume name> <output.dmg> <app name>
# The source folder holds the app, an Applications link, README.txt, odie.f,
# Licenses and Sample Data.
# Setting the icon size drives Finder with AppleScript, so it needs a login session.
set -e
SRC=$1; VOL=$2; OUT=$3; APP=$4
TMP=$(mktemp -d)
RW="$TMP/rw.dmg"
MNT=""
# If anything fails, don't leave the temporary image mounted.
trap 'if [ -n "$MNT" ]; then hdiutil detach "$MNT" >/dev/null 2>&1 || true; fi; rm -rf "$TMP"' EXIT
rm -f "$OUT"
hdiutil create "$RW" -srcfolder "$SRC" -fs HFS+ -format UDRW -volname "$VOL" -ov >/dev/null
MNT=$(hdiutil attach "$RW" -noverify -noautoopen | sed -n 's|.*\(/Volumes/.*\)$|\1|p' | head -1)
osascript <<OSA
tell application "Finder"
  -- Finder can take a few seconds to notice a newly attached disk.
  repeat 40 times
    if exists disk "$VOL" then exit repeat
    delay 0.5
  end repeat
  tell disk "$VOL"
    open
    set current view of container window to icon view
    set toolbar visible of container window to false
    set statusbar visible of container window to false
    set bounds of container window to {200, 120, 840, 520}
    set opts to icon view options of container window
    set arrangement of opts to not arranged
    set icon size of opts to 100
    set position of item "$APP" of container window to {150, 130}
    set position of item "Applications" of container window to {490, 130}
    set position of item "README.txt" of container window to {100, 290}
    set position of item "odie.f" of container window to {250, 290}
    set position of item "Licenses" of container window to {400, 290}
    set position of item "Sample Data" of container window to {550, 290}
    close
    open
    update without registering applications
    delay 2
    close
  end tell
end tell
OSA
sync
hdiutil detach "$MNT" >/dev/null
MNT=""
hdiutil convert "$RW" -format UDBZ -o "$OUT" >/dev/null
