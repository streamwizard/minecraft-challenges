#!/usr/bin/env bash
# Create a new challenge from a template.
#
#   scripts/new-challenge.sh paper  random-letter-blocks "Minecraft, but every minute only blocks with a random letter survive"
#   scripts/new-challenge.sh fabric no-jumping           "Minecraft, but you can't jump"
#
# paper  -> plugins/<slug>   (Paper server plugin)
# fabric -> mods/<slug>      (Fabric mod)
set -euo pipefail

usage() { sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
[[ $# -eq 3 ]] || usage

type=$1 slug=$2 title=$3
root=$(cd "$(dirname "$0")/.." && pwd)

case $type in
  paper)  template=paper-plugin; dest_dir=plugins ;;
  fabric) template=fabric-mod;   dest_dir=mods ;;
  *) echo "Unknown type '$type' (use paper or fabric)" >&2; usage ;;
esac

[[ $slug =~ ^[a-z][a-z0-9-]*[a-z0-9]$ ]] || { echo "Slug must be lowercase kebab-case, e.g. random-letter-blocks" >&2; exit 1; }

dest="$root/$dest_dir/$slug"
[[ ! -e $dest ]] || { echo "$dest already exists" >&2; exit 1; }

group=$(grep -E '^group=' "$root/gradle.properties" | cut -d= -f2)
package="$group.${slug//-/}"
pkgpath=${package//.//}
modid=${slug//-/_}
class=$(echo "$slug" | sed -E 's/(^|-)([a-z0-9])/\U\2/g')
name=$(echo "$slug" | sed -E 's/(^|-)([a-z0-9])/ \U\2/g; s/^ //')   # random-letter-blocks -> Random Letter Blocks

# Escape for use as sed replacement
esc() { printf '%s' "$1" | sed -e 's/[\/&|]/\\&/g'; }

cp -r "$root/templates/$template" "$dest"

# Rename paths containing placeholders (deepest first)
find "$dest" -depth -name '*__*' | while read -r path; do
  base=$(basename "$path")
  new=${base//__CLASS__/$class}
  new=${new//__MODID__/$modid}
  if [[ $base == __PKGPATH__ ]]; then
    mkdir -p "$(dirname "$path")/$pkgpath"
    mv "$path"/* "$(dirname "$path")/$pkgpath/"
    rmdir "$path"
  else
    mv "$path" "$(dirname "$path")/$new"
  fi
done

# Replace placeholders in file contents
find "$dest" -type f -exec sed -i \
  -e "s|__PACKAGE__|$(esc "$package")|g" \
  -e "s|__CLASS__|$(esc "$class")|g" \
  -e "s|__MODID__|$(esc "$modid")|g" \
  -e "s|__SLUG__|$(esc "$slug")|g" \
  -e "s|__TITLE__|$(esc "$title")|g" \
  -e "s|__NAME__|$(esc "$name")|g" \
  {} +

# Add to the challenges table in the root README
kind=$([[ $type == paper ]] && echo "Paper plugin" || echo "Fabric mod")
row="| [$title]($dest_dir/$slug) | $kind | 🚧 In progress | [Releases](https://github.com/streamwizard/minecraft-challenges/releases?q=$slug&expanded=true) |"
if grep -q '<!-- challenges:end -->' "$root/README.md"; then
  awk -v row="$row" '/<!-- challenges:end -->/ { print row } { print }' "$root/README.md" > "$root/README.md.tmp"
  mv "$root/README.md.tmp" "$root/README.md"
fi

# Add to the "Which challenge?" dropdown of the bug report form
bug_form="$root/.github/ISSUE_TEMPLATE/bug_report.yml"
if [[ -f $bug_form ]]; then
  awk -v opt="        - $slug" '/^        - Other \/ repo build$/ { print opt } { print }' "$bug_form" > "$bug_form.tmp"
  mv "$bug_form.tmp" "$bug_form"
fi

echo "Created $dest_dir/$slug  (class $package.$class)"
echo "Added to README.md and the bug report form"
echo "Build:  ./gradlew :$dest_dir:$slug:build"
