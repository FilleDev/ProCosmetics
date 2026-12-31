#!/usr/bin/env bash
# Boots a server and fails if the plugin doesn't start cleanly.
# Usage: smoke-test.sh paper  <minecraft-version> <plugin-jar>
#        smoke-test.sh spigot <minecraft-version> <plugin-jar> <spigot-server-jar>
set -euo pipefail

# If the server dies early, writing "stop" to the pipe must fail normally instead of killing this script
trap '' PIPE

PLATFORM="$1"
VERSION="$2"
PLUGIN_JAR="$(realpath "$3")"
USER_AGENT="ProCosmetics-CI (https://github.com/FilleDev/ProCosmetics)"
START_TIMEOUT=300
STOP_TIMEOUT=60
DIR="$PWD/smoke-test/$PLATFORM-$VERSION"

case "$PLATFORM" in
  paper)
    NAME="Paper $VERSION"
    # Download the newest Paper build for this version (builds are listed newest first).
    # Prefers a STABLE build, but falls back to the newest one, since new versions often only have beta builds.
    url=$(curl -fsSL -H "User-Agent: $USER_AGENT" \
      "https://fill.papermc.io/v3/projects/paper/versions/$VERSION/builds" \
      | jq -r '(first(.[] | select(.channel == "STABLE")) // .[0]) | .downloads."server:default".url // empty') || true

    if [ -z "$url" ]; then
      echo "::warning::No Paper build found for $VERSION, skipping"
      exit 0
    fi
    mkdir -p "$DIR/plugins"
    curl -fsSL -H "User-Agent: $USER_AGENT" -o "$DIR/server.jar" "$url"
    ;;
  spigot)
    NAME="Spigot $VERSION"
    # The runnable server jar that BuildTools produced
    SERVER_JAR="${4:-}"
    if [ -z "$SERVER_JAR" ] || [ ! -f "$SERVER_JAR" ]; then
      echo "::warning::No Spigot server jar for $VERSION, skipping"
      exit 0
    fi
    mkdir -p "$DIR/plugins"
    cp "$SERVER_JAR" "$DIR/server.jar"
    ;;
  *)
    echo "Unknown platform: $PLATFORM (expected paper or spigot)" >&2
    exit 2
    ;;
esac

cp "$PLUGIN_JAR" "$DIR/plugins/ProCosmetics.jar"
echo "eula=true" > "$DIR/eula.txt"
cat > "$DIR/server.properties" <<PROPERTIES
online-mode=false
view-distance=2
simulation-distance=2
spawn-protection=0
PROPERTIES

cd "$DIR"

# Feed the console through a pipe so we can send "stop" once it's up
mkfifo console
java -Xms1G -Xmx2G -jar server.jar --nogui < console > server.log 2>&1 &
pid=$!
exec 3>console

started=false
exited_early=false
for _ in $(seq "$START_TIMEOUT"); do
  if grep -q 'Done (' server.log; then
    started=true
    break
  fi
  if ! kill -0 "$pid" 2>/dev/null; then
    exited_early=true
    break
  fi
  sleep 1
done

echo "stop" >&3 || true
for _ in $(seq "$STOP_TIMEOUT"); do
  kill -0 "$pid" 2>/dev/null || break
  sleep 1
done
kill -9 "$pid" 2>/dev/null || true
wait "$pid" 2>/dev/null || true
exec 3>&-

echo "--- ProCosmetics log lines ($NAME) ---"
grep -n 'ProCosmetics' server.log || true
echo "-----------------------------------------------"

failed=false

if [ "$exited_early" = true ]; then
  echo "::error::$NAME exited before it finished starting (see server.log)"
  failed=true
elif [ "$started" != true ]; then
  echo "::error::$NAME did not finish starting within ${START_TIMEOUT}s"
  failed=true
fi

if ! grep -q '\[ProCosmetics\] Initialized!' server.log; then
  echo "::error::ProCosmetics did not initialize on $NAME"
  failed=true
fi

# Plugin load/enable/disable failures, errors logged by the plugin, and stack traces through our code
if grep -nE 'Error occurred while (loading|enabling|disabling) ProCosmetics|Could not load .*ProCosmetics|ERROR\]: \[ProCosmetics\]|^[[:space:]]+at se\.filledev\.procosmetics\.' server.log; then
  echo "::error::ProCosmetics logged errors on $NAME (see the lines above)"
  failed=true
fi

if [ "$failed" = true ]; then
  exit 1
fi
echo "ProCosmetics started cleanly on $NAME"
