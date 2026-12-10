#!/usr/bin/env bash
# Boots a real Paper/Folia server with the built plugin, stops it, and fails if AntiEscape
# didn't enable cleanly or left an error in the log.
# Usage: smoke-test.sh <paper|folia> <minecraft version> <plugin jar>
set -euo pipefail

PROJECT="$1"
VERSION="$2"
PLUGIN_JAR="$(cd "$(dirname "$3")" && pwd)/$(basename "$3")"
WORK="${RUNNER_TEMP:-/tmp}/smoke-$PROJECT-$VERSION"
API="https://fill.papermc.io/v3/projects/$PROJECT/versions/$VERSION/builds/latest"

rm -rf "$WORK"
mkdir -p "$WORK/plugins"
cd "$WORK"

echo "::group::Download $PROJECT $VERSION"
BUILD_JSON="$(curl -fsSL -A "AntiEscape-CI (github.com/xOrcun/AntiEscape)" "$API")"
URL="$(printf '%s' "$BUILD_JSON" | python3 -c 'import json,sys; print(json.load(sys.stdin)["downloads"]["server:default"]["url"])')"
SHA="$(printf '%s' "$BUILD_JSON" | python3 -c 'import json,sys; print(json.load(sys.stdin)["downloads"]["server:default"]["checksums"]["sha256"])')"
curl -fsSL -A "AntiEscape-CI (github.com/xOrcun/AntiEscape)" -o server.jar "$URL"
echo "$SHA  server.jar" | sha256sum -c -
echo "::endgroup::"

cp "$PLUGIN_JAR" plugins/
echo "eula=true" > eula.txt
cat > server.properties <<'EOF'
online-mode=false
level-type=flat
generate-structures=false
spawn-protection=0
view-distance=2
simulation-distance=2
EOF

# Feed "stop" to the console once the server has started; give up after 5 minutes
feed_console() {
    for _ in $(seq 1 300); do
        if grep -q "Done (" server-output.log 2>/dev/null; then
            sleep 5 # let delayed startup tasks (update check, metrics) run
            echo "stop"
            return
        fi
        sleep 1
    done
    echo "stop"
}
: > server-output.log
feed_console | timeout 480 java -Xms1G -Xmx2G -jar server.jar --nogui > server-output.log 2>&1 || true
STARTED=0
grep -q "Done (" server-output.log && STARTED=1

LOG="server-output.log"
echo "::group::AntiEscape lines in the server log"
grep -n -i "antiescape" "$LOG" || true
echo "::endgroup::"

FAILED=0
fail() { echo "::error::$PROJECT $VERSION: $1"; FAILED=1; }

[ "$STARTED" = 1 ] || fail "server did not finish starting"
grep -q "Enabling AntiEscape" "$LOG" || fail "AntiEscape was not enabled"
grep -q "Disabling AntiEscape" "$LOG" || fail "AntiEscape was not disabled on stop"
if grep -q -E "Error occurred while enabling AntiEscape|Could not load '?plugins/AntiEscape|Error occurred while disabling AntiEscape" "$LOG"; then
    fail "AntiEscape failed to load, enable or disable"
fi
# Any stack trace that goes through our code
if grep -n -E "^\s+at org\.xorcun\.antiescape\." "$LOG"; then
    fail "an exception went through AntiEscape code (see the lines above)"
fi
# Errors/warnings logged by AntiEscape itself
if grep -n -E "(ERROR|SEVERE)\]:? \[AntiEscape\]" "$LOG"; then
    fail "AntiEscape logged an error"
fi

if [ "$FAILED" = 1 ]; then
    echo "::group::Full server log"
    cat "$LOG"
    echo "::endgroup::"
    exit 1
fi
echo "OK: $PROJECT $VERSION started and stopped with AntiEscape enabled cleanly"
