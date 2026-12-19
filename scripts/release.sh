#!/usr/bin/env bash
# Release one challenge. main is protected, so this is two steps:
#
#   1. scripts/release.sh random-letter-blocks 0.2.0
#      Opens a PR that bumps the version. Merge it once the Build check passes.
#
#   2. scripts/release.sh random-letter-blocks
#      On an up-to-date main: tags <challenge>/v<version>, shows the release notes,
#      and pushes the tag after you confirm. GitHub Actions publishes the release.
set -euo pipefail

[[ $# -ge 1 && $# -le 2 ]] || { sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
slug=$1 new_version=${2:-}
cd "$(dirname "$0")/.."

if   [[ -f plugins/$slug/build.gradle.kts ]]; then dir=plugins/$slug
elif [[ -f mods/$slug/build.gradle.kts ]];    then dir=mods/$slug
else echo "No challenge '$slug' in plugins/ or mods/" >&2; exit 1; fi

branch=$(git branch --show-current)
[[ $branch == main ]] || { echo "Run this from main (you're on '$branch')." >&2; exit 1; }
[[ -z $(git status --porcelain) ]] || { echo "Commit or stash your changes first." >&2; exit 1; }
git fetch -q origin main --tags
[[ $(git rev-parse HEAD) == $(git rev-parse origin/main) ]] || { echo "Local main differs from origin/main. Run: git pull" >&2; exit 1; }

current=$(sed -nE 's/^version = "([^"]+)".*/\1/p' "$dir/build.gradle.kts")

# Step 1: version bump through a pull request
if [[ -n $new_version ]]; then
  [[ $new_version =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]] || { echo "Version must look like 1.2.3 or 1.2.3-beta.1" >&2; exit 1; }
  [[ $new_version != "$current" ]] || { echo "$slug is already $current. Release it with: scripts/release.sh $slug" >&2; exit 1; }
  git rev-parse -q --verify "refs/tags/$slug/v$new_version" >/dev/null && { echo "$slug/v$new_version was already released." >&2; exit 1; }

  pr_branch="release/$slug-v$new_version"
  title="Release $slug v$new_version"
  git switch -q -c "$pr_branch"
  sed -i -E "s/^version = \"[^\"]*\"/version = \"$new_version\"/" "$dir/build.gradle.kts"
  git commit -q -am "$title"
  git push -q -u origin "$pr_branch"
  git switch -q main
  gh pr create --base main --head "$pr_branch" --title "$title" \
    --body "Bumps \`$slug\` from $current to $new_version. After merging, run \`git pull && scripts/release.sh $slug\` to tag and publish."
  echo
  echo "Merge the PR once Build passes, then:  git pull && scripts/release.sh $slug"
  exit 0
fi

# Step 2: tag the version that is on main
tag="$slug/v$current"
git rev-parse -q --verify "refs/tags/$tag" >/dev/null && { echo "$tag was already released. Bump first: scripts/release.sh $slug <new-version>" >&2; exit 1; }

git tag -a "$tag" -m "$slug v$current"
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
read -r -p "Push $tag and publish the release? [y/N] " answer
if [[ $answer != [yY] ]]; then
  git tag -d "$tag" >/dev/null
  echo "Cancelled. Nothing pushed."
  exit 1
fi

git push -q origin "$tag"
echo "Pushed $tag. Follow the build: https://github.com/streamwizard/minecraft-challenges/actions/workflows/release.yml"
