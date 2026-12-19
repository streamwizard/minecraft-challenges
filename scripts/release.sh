#!/usr/bin/env bash
# Release one challenge.
#
#   scripts/release.sh random-letter-blocks          # release the version in its build.gradle.kts
#   scripts/release.sh random-letter-blocks 0.2.0    # bump to 0.2.0, commit, then release
#
# Creates the tag <challenge>/v<version>, shows the release notes, and pushes after you confirm.
# GitHub Actions then builds the jar and publishes the release.
set -euo pipefail

[[ $# -ge 1 && $# -le 2 ]] || { sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
slug=$1 new_version=${2:-}
cd "$(dirname "$0")/.."

if   [[ -f plugins/$slug/build.gradle.kts ]]; then dir=plugins/$slug
elif [[ -f mods/$slug/build.gradle.kts ]];    then dir=mods/$slug
else echo "No challenge '$slug' in plugins/ or mods/" >&2; exit 1; fi

branch=$(git branch --show-current)
[[ $branch == main ]] || { echo "Release from main (you're on '$branch')." >&2; exit 1; }
[[ -z $(git status --porcelain) ]] || { echo "Commit or stash your changes first." >&2; exit 1; }
git fetch -q origin main --tags
[[ $(git rev-parse HEAD) == $(git rev-parse origin/main) ]] || { echo "Local main differs from origin/main. Pull or push first." >&2; exit 1; }

if [[ -n $new_version ]]; then
  sed -i -E "s/^version = \"[^\"]*\"/version = \"$new_version\"/" "$dir/build.gradle.kts"
  git add "$dir/build.gradle.kts"
  git commit -q -m "Release $slug v$new_version"
fi

version=$(sed -nE 's/^version = "([^"]+)".*/\1/p' "$dir/build.gradle.kts")
tag="$slug/v$version"
git rev-parse -q --verify "refs/tags/$tag" >/dev/null && { echo "Tag $tag already exists. Bump the version: scripts/release.sh $slug <new-version>" >&2; exit 1; }

git tag -a "$tag" -m "$slug v$version"
preview=$(mktemp -d)
if ! scripts/ci/release-prepare.sh "$tag" "$preview"; then
  git tag -d "$tag" >/dev/null
  exit 1
fi

echo
echo "──────── release notes ────────"
cat "$preview/notes.md"
echo "───────────────────────────────"
echo
read -r -p "Push $tag${new_version:+ and the version bump commit} to GitHub and publish? [y/N] " answer
if [[ $answer != [yY] ]]; then
  git tag -d "$tag" >/dev/null
  [[ -n $new_version ]] && git reset -q --hard HEAD~1
  echo "Cancelled. Nothing pushed."
  exit 1
fi

[[ -n $new_version ]] && git push -q origin main
git push -q origin "$tag"
echo "Pushed $tag. Follow the build: https://github.com/streamwizard/minecraft-challenges/actions/workflows/release.yml"
