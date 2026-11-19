#!/usr/bin/env bash
# release.sh [--dry-run]: build the signed Rootiest Notes release APK and publish it as the Gitea release v<version>, then
# release the app bundle on Google Play's internal and closed testing tracks when this machine has the Play key; without
# it the bundle waits in build/play/ for Play Console.
# <version> is upstream's versionName (app/build.gradle) plus "-r<rootiestRevision>" (app/rootiest.gradle), e.g. v2.1.0-r1.
# Run on the machine that holds the release key (README, "Releases"), from a clean main that matches origin/main, after
# bumping rootiestRevision (or rebasing onto a new upstream release) through a PR. --dry-run builds and checks
# everything but publishes nothing.

case "${1:-}" in -h | --help) awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "$0"; exit 0 ;; esac
set -euo pipefail
cd "$(dirname "$0")/.." >/dev/null
REPO=rootiest/rootiest-notes-android
# SHA-256 of the release certificate: an APK signed with anything else (the debug key) is never published.
CERT=e622a024efe3a6b254a95a4715a700f40bdf84ff5920f3732f3e3e6683438220
die() { echo "release: $*" >&2; exit 1; }

dry=0
case "$*" in
  --dry-run) dry=1 ;;
  "") ;;
  *) die "unknown argument '$*' (--dry-run or --help)" ;;
esac

upstream=$(sed -n 's/^ *versionName = "\(.*\)"$/\1/p' app/build.gradle)
revision=$(sed -n 's/^def rootiestRevision = \([0-9]*\)$/\1/p' app/rootiest.gradle)
[[ $upstream =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "no versionName in app/build.gradle"
[[ $revision =~ ^[0-9]+$ ]] || die "no rootiestRevision in app/rootiest.gradle"
ver=$upstream-r$revision
tag=v$ver

[ "$(git branch --show-current)" = main ] || die "not on main"
git fetch -q origin
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || die "main does not match origin/main"
[ -z "$(git status --porcelain)" ] || die "the working tree is not clean"
# gt, the Gitea CLI, publishes the release; GITEA_TOKEN alone does not say which Gitea it is for
command -v gt >/dev/null || die "gt (the Gitea CLI, package gitea-cli) is not installed"
export GITEA_INSTANCE_URL=${GITEA_INSTANCE_URL:-https://git.rootiest.dev}
[ -z "$(git ls-remote --tags origin "refs/tags/$tag")" ] || die "$tag exists already: bump rootiestRevision"

python3 scripts/brand.py --check || die "the branding resources are out of date: run scripts/brand.py and commit them"
./gradlew --no-daemon -q testRootiestDebugUnitTest assembleRootiestRelease bundleRootiestRelease
apk=app/build/outputs/apk/rootiest/release/app-rootiest-release.apk
aab=app/build/outputs/bundle/rootiestRelease/app-rootiest-release.aab

# the SDK Gradle built with: local.properties' sdk.dir first, as Gradle reads it, then ANDROID_HOME
sdk=$(sed -n 's/^sdk.dir=//p' local.properties 2>/dev/null || true)
sdk=${sdk:-${ANDROID_HOME:-}}
# no match is not an error here: the check below says what is missing (under pipefail, ls failing would exit silently)
apksigner=$(ls -d "$sdk"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1 || true)
[ -x "$apksigner" ] || die "apksigner not found under $sdk/build-tools"
got=$("$apksigner" verify --print-certs "$apk" 2>/dev/null | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
[ "$got" = "$CERT" ] || die "$apk is not signed with the release key (got ${got:-nothing}); is rootiest.notes.signing set in ~/.gradle/gradle.properties?"
# apksigner reads only APKs; a bundle is signed as a JAR, which keytool reads
got=$(keytool -printcert -jarfile "$aab" 2>/dev/null | sed -n 's/^[[:space:]]*SHA256: //p' | head -1 | tr -d : | tr '[:upper:]' '[:lower:]')
[ "$got" = "$CERT" ] || die "$aab is not signed with the release key (got ${got:-nothing}); is rootiest.notes.signing set in ~/.gradle/gradle.properties?"

out=$(mktemp -d)
# Obtainium finds the APK with the filter ^rootiest-notes-[0-9]
cp "$apk" "$out/rootiest-notes-$ver.apk"
# the bundle for Google Play: released on Play below, or uploaded by hand in Play Console; it stays out of the Gitea release
play=build/play
rm -rf "$play"
mkdir -p "$play"
cp "$aab" "$play/rootiest-notes-$ver.aab"
# notes: the upstream release it is based on, then the pull requests merged here since the last release (all of them
# for the first). Upstream's own merges are GitHub's "Merge pull request #N from ...", which the pattern skips.
last=$(git describe --tags --abbrev=0 --match 'v*-r*' 2>/dev/null || true)
{
  echo "Based on [Moe Memos $upstream](https://github.com/mudkipme/MoeMemosAndroid/releases/tag/$upstream)."
  echo
  git log --merges --format=%s ${last:+"$last..HEAD"} |
    sed -n "s/^Merge pull request '\(.*\)' (#\([0-9]*\)).*/- \1 (#\2)/p"
} > "$out/notes.md"

# names that the lowercase pull request titles spell in lowercase, spelled properly in Play's notes (a word inside a
# hyphenated name, such as rootiest-hub, stays as it is)
play_names=('rootiest notes:Rootiest Notes' 'rootiest status:Rootiest Status' rootiestid:RootiestID rootiest:Rootiest
  'pocket id:Pocket ID' 'moe memos:Moe Memos' catppuccin:Catppuccin tabler:Tabler mocha:Mocha latte:Latte
  'google play:Google Play' 'wear os:Wear OS' android:Android gitea:Gitea obtainium:Obtainium unifiedpush:UnifiedPush
  readme:README)
play_names_sed=()
for name in "${play_names[@]}"; do
  play_names_sed+=(-e "s/(^|[^[:alnum:]-])${name%%:*}(\$|[^[:alnum:]-])/\\1${name#*:}\\2/g")
done
# Play's release notes: only the pull requests people notice in the app (feat, fix and perf, but not those scoped to
# build, ci, deps or release, which change the tooling), without the commit type or the PR number
grep -E '^- (feat|fix|perf)(\([^)]*\))?!?: ' "$out/notes.md" | grep -Ev '^- [a-z]+\((build|ci|deps|release)\)' |
  sed -E -e 's/^- [a-z]+(\([^)]*\))?!?: /- /' -e 's/ \(#[0-9]+\)$//' | sed -E "${play_names_sed[@]}" |
  awk '{ $2 = toupper(substr($2, 1, 1)) substr($2, 2); print }' > "$out/play-notes.txt" || true
# the service account key for the Play publishing API (README, "Releases")
play_key=${PLAY_KEY:-$HOME/.local/share/android/play-publisher.json}

echo "release: $tag, $(grep -c '^- ' "$out/notes.md" || true) pull requests, $(du -h "$out/rootiest-notes-$ver.apk" | cut -f1) APK signed with the release key"
if [ $dry = 1 ]; then
  cat "$out/notes.md"
  if [ -f "$play_key" ]; then
    echo "release: Play release notes:"
    if [ -s "$out/play-notes.txt" ]; then cat "$out/play-notes.txt"; else echo "(none: no app changes)"; fi
    scripts/play-upload.py --package dev.rootiest.notes --key "$play_key" --check
  fi
  echo "release: dry run, nothing published ($out)"
  exit 0
fi
gt release create "$tag" --repo "$REPO" --target "$(git rev-parse HEAD)" --title "$tag" --no-input \
  --notes-file "$out/notes.md" --asset "$out/rootiest-notes-$ver.apk"
echo "release: published https://git.rootiest.dev/$REPO/releases/tag/$tag"
play_upload=(scripts/play-upload.py --package dev.rootiest.notes --key "$play_key" --notes "$out/play-notes.txt"
  "$play/rootiest-notes-$ver.aab=internal,alpha")
if [ -f "$play_key" ]; then
  printf -v retry '%q ' "${play_upload[@]}"
  "${play_upload[@]}" || die "the Gitea release is out, but not the Play one; retry with: ${retry% }"
else
  echo "release: no Play key at $play_key: upload the bundle in $play/ in Play Console"
fi
