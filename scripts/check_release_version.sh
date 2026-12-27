#!/usr/bin/env bash
#
# Reads the Android version from app/build.gradle.kts and checks that it is safe to release:
#  - versionName is X.Y.Z and versionCode is a number,
#  - versionCode is higher than in every earlier android-v* tag, and than in the commit given as $1 (optional),
#  - the tag android-vX.Y.Z is free, or already on this commit (a re-run of the same release).
# In GitHub Actions, writes version_name, version_code and tag to $GITHUB_OUTPUT.
set -euo pipefail
cd "$(dirname "$0")/.."

FILE=app/build.gradle.kts
code_in() { sed -nE 's/^[[:space:]]*versionCode = ([0-9]+).*/\1/p' | head -n 1; }
fail() { echo "::error::$1" >&2; exit 1; }

NAME="$(sed -nE 's/^[[:space:]]*versionName = "([^"]+)".*/\1/p' "$FILE" | head -n 1)"
CODE="$(code_in < "$FILE")"
[[ "$NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "versionName '$NAME' in $FILE is not X.Y.Z."
[[ "$CODE" =~ ^[0-9]+$ ]] || fail "No versionCode found in $FILE."

TAG="android-v$NAME"
if git rev-parse -q --verify "refs/tags/$TAG" >/dev/null; then
  [ "$(git rev-parse "$TAG^{commit}")" = "$(git rev-parse HEAD)" ] ||
    fail "$TAG was already released. Give this release a new versionName and versionCode."
fi

check_older() { # <ref> <label>
  local old
  old="$(git show "$1:$FILE" 2>/dev/null | code_in || true)"
  if [ -n "$old" ] && [ "$CODE" -le "$old" ]; then
    fail "versionCode $CODE must be higher than $old ($2)."
  fi
}
while read -r t; do
  if [ -n "$t" ] && [ "$t" != "$TAG" ]; then check_older "$t" "$t"; fi
done < <(git tag -l 'android-v*')
if [ -n "${1:-}" ]; then check_older "$1" "the version on master before this merge"; fi

echo "Releasing $NAME (versionCode $CODE) as $TAG"
if [ -n "${GITHUB_OUTPUT:-}" ]; then
  { echo "version_name=$NAME"; echo "version_code=$CODE"; echo "tag=$TAG"; } >> "$GITHUB_OUTPUT"
fi
