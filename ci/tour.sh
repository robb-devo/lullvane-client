#!/bin/bash
# Runs the mod's screen tour (src/gametest) in the real game under a virtual display with software OpenGL and collects
# its pictures and logs in build/tour/. Run from LullvaneClient/ after the build.
#   tour.sh modpack   the release jars inside the Lullvane modpack
#   tour.sh alone     the mod with nothing but Fabric API, from Gradle
set -u
SETUP=$1
OUT=$PWD/build/tour
mkdir -p "$OUT"

Xvfb :99 -screen 0 1920x1080x24 -nolisten tcp > "$OUT/xvfb.log" 2>&1 &
XVFB=$!
trap 'kill $XVFB 2>/dev/null' EXIT
sleep 2
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5 MESA_GLSL_VERSION_OVERRIDE=450
# llvmpipe reports about 30 MB of free video memory through these two extensions, which is too little for Complementary.
export MESA_EXTENSION_OVERRIDE="-GL_NVX_gpu_memory_info -GL_ATI_meminfo"
glxinfo -B > "$OUT/glxinfo.txt" 2>&1 || true

if [ "$SETUP" = modpack ]; then
  GAME=${RUNNER_TEMP:-/tmp}/game
  MAIN=$HOME/.lvmc
  mkdir -p "$GAME" "$MAIN"
  python3 -m pip install --quiet --user portablemc==4.4.1 || exit 1
  python3 ci/fetch_pack.py pack "$GAME" > "$OUT/fetch.log" 2>&1 || { cat "$OUT/fetch.log"; exit 1; }
  cp $(ls build/libs/*.jar | grep -v -- '-sources') build/gametest-libs/*.jar "$GAME/mods/"
  # The pack's own first start, plus what the tour needs (no tutorial, no sound, no pause without focus)
  grep -vE "^(version|onboardAccessibility):" src/gametest/player/options.txt >> "$GAME/options.txt"
  ls -la "$GAME/mods" > "$OUT/mods.txt"
else
  GAME=$PWD/build/gametest
fi

START=$(date +%s)
if [ "$SETUP" = modpack ]; then
  LOADER=$(python3 -c "import json;print(json.load(open('pack/modrinth.index.json'))['dependencies']['fabric-loader'])")
  timeout 1800 "$HOME/.local/bin/portablemc" --main-dir "$MAIN" --work-dir "$GAME" start "fabric:1.21.1:$LOADER" -u Tour \
    --resolution 1920x1080 --jvm "$JAVA_HOME_21_X64/bin/java" --jvm-args "-Xms1G -Xmx3G" > "$OUT/game.log" 2>&1
else
  chmod +x gradlew
  timeout 1800 ./gradlew runGametest --console=plain > "$OUT/game.log" 2>&1
fi
CODE=$?
cp -r "$GAME/screenshots" "$GAME/crash-reports" "$GAME/config/lullvane.json" "$OUT/" 2>/dev/null
cp "$GAME/logs/latest.log" "$OUT/" 2>/dev/null
echo "::notice title=tour $SETUP::$(ls "$OUT/screenshots" 2>/dev/null | wc -l) pictures, exit $CODE, $(( $(date +%s) - START )) s"
grep -hE "Tour |Mixin|ERROR|Exception|AssertionError|What went wrong" "$OUT/game.log" | grep -v DEBUG | head -25 | while read -r line; do
  echo "::notice title=log $SETUP::${line:0:400}"
done
# portablemc returns 0 even after a crash, so the log decides.
grep -q "Tour finished" "$OUT/game.log" && [ ! -d "$OUT/crash-reports" ]
