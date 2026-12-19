#!/usr/bin/env bash
# Run a local test server in Docker (Docker Desktop works).
#
#   scripts/dev-server.sh paper                       # Paper server with every plugin
#   scripts/dev-server.sh paper random-letter-blocks  # only this plugin
#   scripts/dev-server.sh fabric                      # Fabric server with every mod (+ Fabric API)
#   scripts/dev-server.sh paper --fresh               # delete the test world first
#   scripts/dev-server.sh stop                        # stop and remove the containers
#
# Connect to localhost from Minecraft. Ctrl+C stops the server. Server commands:
#   docker compose -f dev/compose.yaml exec paper rcon-cli
set -euo pipefail

usage() { sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
[[ $# -ge 1 ]] || usage
type=$1; shift
root=$(cd "$(dirname "$0")/.." && pwd)
cd "$root"

if [[ $type == stop ]]; then
  exec docker compose -f dev/compose.yaml --profile paper --profile fabric down
fi
[[ $type == paper || $type == fabric ]] || usage
fresh=false only=""
for arg in "$@"; do
  case $arg in
    --fresh) fresh=true ;;
    -*) usage ;;
    *) only=$arg ;;
  esac
done

command -v docker >/dev/null || { echo "Docker not found. Start Docker Desktop (and enable WSL integration on Windows)." >&2; exit 1; }

# Your Minecraft name, asked once and kept in dev/.env
if ! grep -qs '^MC_OP=.\+' dev/.env || grep -qs '^MC_OP=YourMinecraftName' dev/.env; then
  read -r -p "Your Minecraft name (you get op on test servers): " name
  printf 'MC_OP=%s\n' "$name" > dev/.env
fi

category=$([[ $type == paper ]] && echo plugins || echo mods)
rm -rf "build/dist/$category"   # no stale jars from older versions
if [[ -n $only ]]; then
  [[ -f $category/$only/build.gradle.kts ]] || { echo "No $category/$only" >&2; exit 1; }
  ./gradlew -q ":$category:$only:dist"
else
  ./gradlew -q dist
fi

# Stage only the jars this run should load
stage=dev/staging/$category
rm -rf "$stage" && mkdir -p "$stage"
if [[ -n $only ]]; then
  cp "build/dist/$category/$only"-*.jar "$stage/"
else
  cp build/dist/"$category"/*.jar "$stage/" 2>/dev/null || true
fi
echo "Loading: $(ls "$stage" | tr '\n' ' ')"

$fresh && { echo "Deleting the $type test world"; rm -rf "dev/data/$type"; }
mkdir -p "dev/data/$type"   # create it ourselves, so Docker doesn't make it owned by root

toml=gradle/libs.versions.toml
export MINECRAFT_VERSION=$(sed -nE 's/^minecraft = "([^"]+)".*/\1/p' $toml)
export FABRIC_LOADER_VERSION=$(sed -nE 's/^fabric-loader = "([^"]+)".*/\1/p' $toml)

exec docker compose -f dev/compose.yaml --profile "$type" up
