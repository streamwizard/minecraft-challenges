#!/usr/bin/env bash
# Prints the release tags that should exist but don't yet, as JSON for GitHub Actions:
#   tags=["random-letter-blocks/v0.2.0"]
#
# A challenge needs a release when its build.gradle.kts version is not 0.0.0
# (0.0.0 = never released) and the tag <challenge>/v<version> doesn't exist yet.
# Used by .github/workflows/auto-release.yml after every push to main.
set -euo pipefail
cd "$(dirname "$0")/../.."

tags=()
for build in plugins/*/build.gradle.kts mods/*/build.gradle.kts; do
  [[ -f $build ]] || continue
  slug=$(basename "$(dirname "$build")")
  version=$(sed -nE 's/^version = "([^"]+)".*/\1/p' "$build")
  [[ -n $version && $version != 0.0.0 ]] || continue
  tag="$slug/v$version"
  git rev-parse -q --verify "refs/tags/$tag" >/dev/null && continue
  tags+=("$tag")
done

json=$(printf '%s\n' "${tags[@]:-}" | python3 -c 'import json,sys; print(json.dumps([l for l in sys.stdin.read().split("\n") if l]))')
echo "tags=$json"
