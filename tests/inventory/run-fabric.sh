#!/usr/bin/env bash
# Starts a Fabric server with the mod and Fabric API and runs the inventory scenarios against it.
# Usage: run-fabric.sh <minecraft version> <client version> <mod jar> <fabric api version> <loader version>
set -euo pipefail
server_version="$1"; client_version="$2"; mod="$3"; api="$4"; loader="$5"
here="$(cd "$(dirname "$0")" && pwd)"
dir="$(mktemp -d)"
mkdir -p "$dir/mods" "$dir/config"
cp "$mod" "$dir/mods/"
cp "$here/config.yml" "$dir/config/configstackmc.yml"
curl -fsSL -o "$dir/mods/fabric-api.jar" "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$api/fabric-api-$api.jar"
# Old Fabric API builds on the maven only list their modules; the full jar a server needs is on Modrinth.
if ! unzip -l "$dir/mods/fabric-api.jar" | grep -q "lifecycle-events"; then
  url="$(curl -fsSL https://api.modrinth.com/v2/project/fabric-api/version | jq -r --arg v "$api" '[.[] | select(.version_number == $v)][0].files | (map(select(.primary)) + .)[0].url')"
  echo "The maven jar has no modules inside, so the Fabric API comes from Modrinth: $url"
  curl -fsSL -o "$dir/mods/fabric-api.jar" "$url"
fi
echo "Fabric API $api: $(unzip -l "$dir/mods/fabric-api.jar" | grep -c "lifecycle-events") lifecycle files, $(stat -c %s "$dir/mods/fabric-api.jar") bytes"
installer="$(curl -fsSL https://meta.fabricmc.net/v2/versions/installer | jq -r '.[0].version')"
curl -fsSL -o "$dir/server.jar" "https://meta.fabricmc.net/v2/versions/loader/$server_version/$loader/$installer/server/jar"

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

# Minecraft 1.14's remote console now and then never takes connections; then the server is
# started once more (the client exits with code 3 when the console stays unreachable).
server=""
trap 'kill $server 2>/dev/null || true' EXIT
for try in 1 2; do
  cd "$dir"
  rm -f server.log
  java -Xmx1500M -jar server.jar nogui > server.log 2>&1 &
  server=$!
  for _ in $(seq 1 300); do
    grep -q 'Done (' server.log && break
    kill -0 $server 2>/dev/null || { cat server.log; exit 1; }
    sleep 1
  done
  grep -q 'Done (' server.log || { tail -50 server.log; echo "The server did not start in 300 s"; exit 1; }
  for _ in $(seq 1 120); do grep -qi 'rcon running' server.log && break; sleep 1; done
  grep -i 'configstackmc\|mixin' server.log | head -20 || true

  cd "$here"
  status=0
  SERVER_KIND=fabric SERVER_VERSION="$server_version" CLIENT_VERSION="$client_version" RCON_PASSWORD=inventory-test node scenarios.js || status=$?
  [ "$status" = 3 ] && [ "$try" = 1 ] || break
  echo "The remote console never answered, so the server starts once more"
  kill $server 2>/dev/null || true; wait $server 2>/dev/null || true
done
grep -iE 'exception|error' "$dir/server.log" | grep -v -i 'rcon' | head -20 || true
[ "$status" = 0 ] || { echo "--- last lines of the server log"; tail -n 40 "$dir/server.log"; }
exit $status
