#!/usr/bin/env bash
set -euo pipefail

skill="${1:-onos-network-ops}"
version="${2:-1.0.0}"
root="$(cd "$(dirname "$0")/.." && pwd)"
src="$root/skills/$skill"
out="$root/dist/$skill-$version.zip"

fail() { echo "error: $*" >&2; exit 1; }

[[ -f "$src/SKILL.md" ]] || fail "$src/SKILL.md not found"
[[ "$skill" =~ ^[a-z0-9-]+$ ]] || fail "skill name must be lowercase letters, digits and hyphens"

frontmatter="$(awk 'NR==1 && $0!="---"{exit} NR>1 && $0=="---"{exit} NR>1{print}' "$src/SKILL.md")"
name="$(sed -n 's/^name:[[:space:]]*//p' <<<"$frontmatter")"
[[ "$name" == "$skill" ]] || fail "frontmatter name '$name' does not match folder '$skill'"
grep -q '^description:[[:space:]]*[^[:space:]]' <<<"$frontmatter" || fail "frontmatter description is missing"

while IFS= read -r -d '' f; do
  grep -Iq . "$f" || fail "binary or empty file: ${f#$root/}"
done < <(find "$src" -type f -print0)

count="$(find "$src" -type f | wc -l)"
(( count < 1000 )) || fail "$count files, limit is 999"

mkdir -p "$root/dist"
rm -f "$out"
(cd "$root/skills" && zip -qr "$out" "$skill" -x '*/.*')

size="$(stat -c %s "$out")"
(( size < 50 * 1024 * 1024 )) || fail "archive is $size bytes, limit is 50 MB"

echo "$out ($count files, $size bytes)"
