#!/usr/bin/env bash
# Release a challenge by bumping its version in a pull request.
#
#   scripts/release.sh random-letter-blocks 0.2.0
#
# Opens a PR that sets version = "0.2.0" in the challenge's build.gradle.kts.
# When that PR is merged, GitHub Actions tags random-letter-blocks/v0.2.0 and publishes
# it to GitHub, Hangar, Modrinth and CurseForge (wherever the challenge has a project).
# You can also just edit the version yourself in any PR: merging it releases.
set -euo pipefail

[[ $# -eq 2 ]] || { sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
slug=$1 new_version=$2
cd "$(dirname "$0")/.."

if   [[ -f plugins/$slug/build.gradle.kts ]]; then dir=plugins/$slug
elif [[ -f mods/$slug/build.gradle.kts ]];    then dir=mods/$slug
else echo "No challenge '$slug' in plugins/ or mods/" >&2; exit 1; fi

[[ $new_version =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ && $new_version != 0.0.0 ]] \
  || { echo "Version must look like 1.2.3 or 1.2.3-beta.1 (and not 0.0.0)" >&2; exit 1; }

branch=$(git branch --show-current)
[[ $branch == main ]] || { echo "Run this from main (you're on '$branch')." >&2; exit 1; }
[[ -z $(git status --porcelain) ]] || { echo "Commit or stash your changes first." >&2; exit 1; }
git fetch -q origin main --tags
[[ $(git rev-parse HEAD) == $(git rev-parse origin/main) ]] || { echo "Local main differs from origin/main. Run: git pull" >&2; exit 1; }

current=$(sed -nE 's/^version = "([^"]+)".*/\1/p' "$dir/build.gradle.kts")
[[ $new_version != "$current" ]] || { echo "$slug is already $current." >&2; exit 1; }
git rev-parse -q --verify "refs/tags/$slug/v$new_version" >/dev/null && { echo "$slug/v$new_version was already released. Pick a new version." >&2; exit 1; }

pr_branch="release/$slug-v$new_version"
title="Release $slug v$new_version"
git switch -q -c "$pr_branch"
sed -i -E "s/^version = \"[^\"]*\"/version = \"$new_version\"/" "$dir/build.gradle.kts"
git commit -q -am "$title"
git push -q -u origin "$pr_branch"
git switch -q main
gh pr create --base main --head "$pr_branch" --title "$title" \
  --body "Bumps \`$slug\` from $current to $new_version. Merging this publishes the release automatically."
echo
echo "Merge the PR once Build passes. GitHub Actions then tags and publishes $slug v$new_version."
