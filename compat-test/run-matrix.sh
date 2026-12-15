#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
jar="$(realpath "${1:?Usage: run-matrix.sh built-quickshulker.jar}")"
mc="$(sed -n 's/^minecraft_version=//p' gradle.properties | tr -d '\r')"
case "$mc" in
  26.1) old=3.0.0-26.1 ;;
  26.2) old=3.1.0-26.2 ;;
  26.3) old=3.1.0-26.3 ;;
  # No upstream 26.4 build yet. Keep the wire-contract tests mandatory.
  26.4) old=${ORIGINAL_V3_VERSION:-} ;;
  *) echo "Unsupported Minecraft version: $mc" >&2; exit 1 ;;
esac
results="$PWD/compat-test/build/matrix-results"
mkdir -p "$results" compat-test/build/reference
if [[ -n "$old" ]]; then
  [[ "$old" == 3.*-"$mc" ]] || { echo "Wrong v3 reference for $mc: $old" >&2; exit 1; }
  old_jar="$PWD/compat-test/build/reference/quickshulker-$old.jar"
  curl --fail --location --retry 3 \
    "https://github.com/MoRanpcy/quickshulker/releases/download/$old/quickshulker-$old.jar" -o "$old_jar"
else
  echo "No upstream v3 client pinned for $mc; testing vanilla, Fabric without QS, and v4."
fi

# Keep one real dedicated server alive across clients. Nothing is mocked in the
# handshake or inventory packet paths. Bind only loopback, with offline test IDs.
echo "Starting Minecraft $mc compatibility server"
./gradlew -p compat-test runServer -PquickShulkerJar="$jar" \
  -PmatrixName=ci-server -PmatrixPort=25574 --console=plain > >(tee "$results/server.log") 2>&1 &
server_pid=$!
cleanup() {
  touch "$results/ci-server-stop"
  for ((i=0; i<30; i++)); do
    if ! kill -0 "$server_pid" 2>/dev/null; then break; fi
    sleep 1
  done
  kill "$server_pid" 2>/dev/null || true
  wait "$server_pid" || true
}
trap cleanup EXIT
for ((i=0; i<180; i++)); do
  if grep -qs 'Done (' "$results/server.log"; then break; fi
  if ! kill -0 "$server_pid" 2>/dev/null; then exit 1; fi
  sleep 1
done
grep -q 'Done (' "$results/server.log"

run_client() {
  local name="$1" task="$2"
  shift 2
  echo "Starting $name client (timeout: 240s)"
  # RenderPearl skips Mesa's CPU Vulkan device by default on 26.4.
  JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Drenderpearl.vulkan.allowcpudevice=true" \
    timeout -k 15s 240s xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" ./gradlew -p compat-test "$task" \
    -PmatrixName="ci-$name" -PmatrixPort=25574 --console=plain "$@" \
    2>&1 | tee "$results/$name.log"
  grep '^PASS ' "$results/ci-$name.txt"
  grep '^PASS authoritative ' "$results/ci-server-server.txt"
  cp "$results/ci-server-server.txt" "$results/ci-$name-server.txt"
}
run_client vanilla runVanillaClient
run_client fabric-without-qs runClient -PexpectedClient=none
if [[ -n "$old" ]]; then
  run_client original-v3 runClient -PexpectedClient=old -PquickShulkerJar="$old_jar"
fi
run_client v4 runClient -PexpectedClient=new -PexpectedDirect=true -PquickShulkerJar="$jar"
