#!/usr/bin/env bash
# Used by .github/workflows/release.yml. Safe to run locally to preview a release:
#
#   scripts/ci/release-prepare.sh random-letter-blocks/v0.1.0 /tmp/release
#
# Checks the tag, then writes <outdir>/notes.md and <outdir>/release.env
# (CATEGORY, SLUG, VERSION, TITLE, PROJECT, JAR, PRERELEASE).
set -euo pipefail

fail() { echo "::error::$*" >&2; exit 1; }

[[ $# -eq 2 ]] || fail "usage: $0 <slug>/v<version> <outdir>"
tag=$1 out=$2
cd "$(dirname "$0")/../.."

re='^([a-z][a-z0-9-]*[a-z0-9])/v([0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?)$'
[[ $tag =~ $re ]] || fail "Tag '$tag' must look like <challenge>/v<major>.<minor>.<patch>, e.g. random-letter-blocks/v0.1.0"
slug=${BASH_REMATCH[1]} version=${BASH_REMATCH[2]}

if [[ -f plugins/$slug/build.gradle.kts ]]; then
  category=plugins kind="Paper plugin"
  install="Drop the jar in your Paper server's \`plugins/\` folder and restart. Players join with a normal Minecraft client."
elif [[ -f mods/$slug/build.gradle.kts ]]; then
  category=mods kind="Fabric mod"
  install="Drop the jar in your \`mods/\` folder together with [Fabric API](https://modrinth.com/mod/fabric-api)."
else
  fail "No challenge '$slug' in plugins/ or mods/"
fi
dir=$category/$slug

declared=$(sed -nE 's/^version = "([^"]+)".*/\1/p' "$dir/build.gradle.kts")
[[ $declared == "$version" ]] || fail "Tag says $version but $dir/build.gradle.kts has version = \"$declared\". Bump it first, or fix the tag."

title=$(sed -n '1s/^# //p' "$dir/README.md")
[[ -n $title ]] || title=$slug
minecraft=$(sed -nE 's/^minecraft = "([^"]+)".*/\1/p' gradle/libs.versions.toml)
prerelease=false; [[ $version == *-* ]] && prerelease=true
repo_url=${GITHUB_SERVER_URL:-https://github.com}/${GITHUB_REPOSITORY:-streamwizard/minecraft-challenges}

# Previous release of this same challenge, if any
prev=$(git describe --tags --abbrev=0 --match "$slug/v*" "$tag^" 2>/dev/null || true)
range=${prev:+$prev..}$tag
changes=$(git log --no-merges --invert-grep --grep='^Release ' --format='- %s (%h)' "$range" -- "$dir" build-logic gradle settings.gradle.kts)

mkdir -p "$out"
{
  echo "**$title**"
  echo
  echo "$kind · Minecraft $minecraft"
  echo
  echo "### Install"
  echo
  echo "$install"
  echo
  echo "Rules, commands and config: [README]($repo_url/tree/$tag/$dir)"
  echo
  echo "### Changes"
  echo
  echo "${changes:-- No changes}"
  if [[ -n $prev ]]; then
    echo
    echo "**Full diff:** [$prev...$tag]($repo_url/compare/$prev...$tag)"
  fi
} > "$out/notes.md"

cat > "$out/release.env" <<ENV
CATEGORY=$category
SLUG=$slug
VERSION=$version
TITLE=$title v$version
PROJECT=:$category:$slug
JAR=build/dist/$category/$slug-$version.jar
PRERELEASE=$prerelease
ENV

echo "Release $tag: $kind '$title' $version (previous: ${prev:-none})"
