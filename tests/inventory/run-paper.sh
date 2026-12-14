#!/usr/bin/env bash
# Starts a Paper server with the plugin and runs the inventory scenarios against it.
# Usage: run-paper.sh <paper version> <client version> <plugin jar> [extra plugin jars...]
set -euo pipefail
server_version="$1"; client_version="$2"; plugin="$3"; shift 3
here="$(cd "$(dirname "$0")" && pwd)"
dir="$(mktemp -d)"
mkdir -p "$dir/plugins/ConfigStackMC"
cp "$plugin" "$@" "$dir/plugins/"
cp "$here/config.yml" "$dir/plugins/ConfigStackMC/config.yml"

# Paper's download service: the current one first, the older one as a fallback.
url="$(curl -fsSL "https://fill.papermc.io/v3/projects/paper/versions/$server_version/builds/latest" \
        | jq -r '.downloads["server:default"].url' 2>/dev/null || true)"
if [ -z "$url" ] || [ "$url" = "null" ]; then
  build="$(curl -fsSL "https://api.papermc.io/v2/projects/paper/versions/$server_version/builds" | jq -r '.builds[-1].build')"
  name="$(curl -fsSL "https://api.papermc.io/v2/projects/paper/versions/$server_version/builds/$build" | jq -r '.downloads.application.name')"
  url="https://api.papermc.io/v2/projects/paper/versions/$server_version/builds/$build/downloads/$name"
fi
curl -fsSL -o "$dir/paper.jar" "$url"

level_type=flat
case "$server_version" in 1.13*|1.14*|1.15*|1.16*|1.17*|1.18*) ;; *) level_type='minecraft\:flat' ;; esac
cat > "$dir/server.properties" <<EOF
online-mode=false
enable-rcon=true
rcon.port=25575
rcon.password=inventory-test
level-type=$level_type
generate-structures=false
spawn-monsters=false
spawn-animals=false
spawn-protection=0
view-distance=4
EOF
echo "eula=true" > "$dir/eula.txt"

cd "$dir"
java -Xmx1500M -jar paper.jar --nogui > server.log 2>&1 &
server=$!
trap 'kill $server 2>/dev/null || true' EXIT
for _ in $(seq 1 300); do
  grep -q 'Done (' server.log && break
  kill -0 $server 2>/dev/null || { cat server.log; exit 1; }
  sleep 1
done
grep -q 'Done (' server.log || { tail -50 server.log; echo "The server did not start in 300 s"; exit 1; }
for _ in $(seq 1 120); do grep -qi 'rcon running' server.log && break; sleep 1; done
grep -i 'configstackmc' server.log || true

cd "$here"
status=0
SERVER_VERSION="$server_version" CLIENT_VERSION="$client_version" RCON_PASSWORD=inventory-test node scenarios.js || status=$?
grep -iE 'exception|error' "$dir/server.log" | grep -v -i 'rcon' | head -20 || true
[ "$status" = 0 ] || { echo "--- last lines of the server log"; tail -n 40 "$dir/server.log"; }
exit $status
