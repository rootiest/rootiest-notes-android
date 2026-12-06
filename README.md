# Rootiest Notes for Android

<img alt="Rootiest Notes" src="https://pages.rootiest.fyi/icons/color/rootiest-notes.svg" width="128" height="128" />

**Rootiest Notes** is the Android app for [Rootiest Notes](https://notes.rootiest.com), the Rootiest
[✍️memos](https://github.com/usememos/memos) server. It's a modified version of [Moe Memos](https://memos.moe),
so it also works with any other Memos server Moe Memos supports, or with notes kept only on the device.

## A modified version of Moe Memos

This app is based on [Moe Memos for Android](https://github.com/mudkipme/MoeMemosAndroid) by mudkip and its
contributors. It was forked from Moe Memos 2.1.0 on 2026-11-11 and has been modified since. Moe Memos' authors haven't
endorsed or reviewed it, so please report problems with this app to Rootiest Solutions, not to Moe Memos.

What it changes from Moe Memos:

- **Name and identity:**
  - It's called Rootiest Notes, with its own app ID (`dev.rootiest.notes`) and launcher icon.
  - It installs alongside Moe Memos.
- **Wording:** items are called notes instead of memos, in every language.
- **Colors:**
  - It uses the Rootiest palette: Catppuccin Mocha with a green accent in dark mode, and Latte with a flamingo accent in light mode.
  - The activity chart shades from the background toward the theme's accent, instead of upstream's fixed greens.
  - Settings > Preferences > *Wallpaper colors* switches to wallpaper colors on Android 12 and later.
- **Sign-in and exports:**
  - The sign-in page starts with `https://notes.rootiest.com`.
  - On a server that offers RootiestID sign-in, **Use RootiestID** signs in in the browser instead of pasting an access token:
    - The app makes an access token for this device, valid for a year and listed in Memos' settings as "Rootiest Notes on <device>".
    - A month before that token expires, the app makes a new one for the next start and then revokes the old one, so the account stays signed in.
    - Removing the account from the app revokes that token.
  - When the server no longer accepts an account's token, the app asks to sign in again with RootiestID (or a new access token), not to create a token that never expires.
  - Local exports are named `RootiestNotes-Export-<time>.zip`. They keep Moe Memos' format, so either app restores them.
- **Sharing:** other apps can share any file to it, one or several at a time, not only text and images. Each shared file is attached to a new note, as in the Rootiest Notes web app.
- **Default notes app:** on Android 14 and later it can be chosen as the default notes app (Settings > Apps > Default
  apps > Notes app, where the phone offers it). The system then opens a quick note, for example from the lock screen
  or a stylus button. Over the lock screen the quick note only writes a new note and shows nothing already saved;
  **Open in Rootiest Notes** unlocks the phone and carries the text into the full editor.
- **Settings:**
  - The icons are [Tabler Icons](https://tabler.io/icons) outlines, as in other Rootiest projects (`app/src/rootiest/res/drawable/ic_tabler_*.xml`).
  - Settings > About shows the app's version and links to Moe Memos, this source code, the [app's privacy policy](https://rootiest.com/privacy/notes-app), and a Rootiest support ticket for reporting problems.
- **Releases:** they're published here for [Obtainium](https://obtainium.imranr.dev) and on Google Play's closed testing track. Moe Memos' GitHub workflows and store listing were removed.

The git history has every change, with dates. All of them are in the `rootiest` build flavor (below), so Moe Memos'
own code is changed only where it calls into the flavor, and in one fix that applies to both flavors: an access token
the Android Keystore fails to decrypt is kept and tried again, where Moe Memos deletes it and signs the account out.

## Installing

Get it from Google Play's closed test, or download the APK yourself. Both are signed with the same key, so either one
updates the other. It installs alongside Moe Memos.

### Google Play (closed testing)

Rootiest Notes is in closed testing on Google Play. Anyone can join. Do all three steps with **the same Google account
your phone's Play Store uses**:

1. **Join** the [Rootiest Notes Google Group](https://groups.google.com/g/rootiest-notes).
2. **Opt in** to testing at
   [play.google.com/apps/testing/dev.rootiest.notes](https://play.google.com/apps/testing/dev.rootiest.notes). It works
   from any browser.
3. **Install** it from [Google Play](https://play.google.com/store/apps/details?id=dev.rootiest.notes). Updates then
   arrive like any other app's.

To try it without an account on a Memos server, choose **Add Local Account** on the first screen.

Please keep the app installed for at least **14 days**: Google needs that before the app can be published to everyone.

- **Already got a "welcome to the group" email?** You're a member: go straight to step 2.
- **"Item not found" in the Play Store:** the Play Store is signed in to a different Google account than the one in the
  group. Switch accounts in the Play Store (tap your profile picture), then open the install link again.
- **The opt-in page says you can't join:** you're not in the group yet, or you just joined. Wait a few minutes and
  reload. Google can take up to an hour to pass new testers through.

The group is for announcements only. To report a problem, open **Settings → About → Report an Issue** in the app, or go
to [support.rootiest.dev](https://support.rootiest.dev).

### APK and Obtainium

Each release is on the [Releases page](https://git.rootiest.dev/rootiest/rootiest-notes-android/releases) as a signed
APK. To let [Obtainium](https://obtainium.imranr.dev) install it and keep it updated, add it in one of three ways:

- **One tap:** on the phone, open [Add Rootiest Notes to Obtainium][obtainium].
- **From a file:** download
  [`rootiest-notes.json`](https://git.rootiest.dev/rootiest/rootiest-notes-android/raw/branch/main/obtainium/rootiest-notes.json) and import it
  in Obtainium under **Settings → Import/export → Obtainium import**.
- **By hand:** add the app from `https://git.rootiest.dev/rootiest/rootiest-notes-android` with the Forgejo source and
  the APK filter `^rootiest-notes-[0-9]`.

[obtainium]: https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.rootiest.notes%22%2C%22url%22%3A%22https%3A%2F%2Fgit.rootiest.dev%2Frootiest%2Frootiest-notes-android%22%2C%22author%22%3A%22rootiest%22%2C%22name%22%3A%22Rootiest%20Notes%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22includeDrafts%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22invertReleaseTitlesFilter%5C%22%3Afalse%2C%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22invertReleaseNotesFilter%5C%22%3Afalse%2C%5C%22verifyLatestTag%5C%22%3Afalse%2C%5C%22sortMethodChoice%5C%22%3A%5C%22date%5C%22%2C%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C%5C%22releaseTitleAsVersion%5C%22%3Afalse%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C%5C%22versionDetection%5C%22%3Afalse%2C%5C%22releaseDateAsVersion%5C%22%3Afalse%2C%5C%22useVersionCodeAsOSVersion%5C%22%3Afalse%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5Erootiest-notes-%5B0-9%5D%5C%22%2C%5C%22invertAPKFilter%5C%22%3Afalse%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22minimumUpdateAgeDays%5C%22%3A%5C%22%5C%22%2C%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C%5C%22skipUpdateNotifications%5C%22%3Afalse%2C%5C%22refreshBeforeDownload%5C%22%3Afalse%2C%5C%22detectionDateAsReleaseDate%5C%22%3Afalse%2C%5C%22trackOnly%5C%22%3Afalse%2C%5C%22appName%5C%22%3A%5C%22%5C%22%2C%5C%22appAuthor%5C%22%3A%5C%22%5C%22%2C%5C%22installerMode%5C%22%3A%5C%22%5C%22%2C%5C%22shizukuPretendToBeGooglePlay%5C%22%3Afalse%2C%5C%22allowInsecure%5C%22%3Afalse%2C%5C%22allowedSigningCertHashes%5C%22%3A%5C%22%5C%22%2C%5C%22about%5C%22%3A%5C%22%5C%22%2C%5C%22updateHealthStaleRelease%5C%22%3A%5C%22%5C%22%2C%5C%22updateHealthStaleVersion%5C%22%3A%5C%22%5C%22%2C%5C%22updateHealthFailedChecks%5C%22%3A%5C%22%5C%22%2C%5C%22updateHealthArchived%5C%22%3A%5C%22%5C%22%2C%5C%22updateHealthFilteredReleases%5C%22%3A%5C%22%5C%22%7D%22%2C%22overrideSource%22%3A%22Codeberg%22%7D

Release versions are Moe Memos' version plus a Rootiest revision. For example, `2.1.0-r1` is the first Rootiest release based on Moe Memos 2.1.0.

## Building

You need JDK 17 or later and the Android SDK, with `sdk.dir` set in `local.properties` or `ANDROID_HOME` set.

```sh
./gradlew assembleRootiestDebug   # app/build/outputs/apk/rootiest/debug/app-rootiest-debug.apk
./gradlew installRootiestDebug    # onto a connected device
./gradlew testRootiestDebugUnitTest
```

The app has two build flavors, set up in `app/rootiest.gradle`. `app/build.gradle` applies that file and is otherwise upstream's.

| Flavor | Builds |
|---|---|
| `rootiest` (default) | Rootiest Notes, `dev.rootiest.notes` |
| `upstream` | Moe Memos as upstream ships it, `me.mudkip.moememos`, to compare against |

Where the Rootiest code lives:

- **Resources:** `app/src/rootiest/` overrides upstream's resources and code hooks by name.
- **Generated resources:** `scripts/brand.py` generates most of the overrides from upstream's files:
  - the renamed strings
  - the "note" wording, from `scripts/brand-wording.tsv`
  - the launcher shortcuts
  - the launcher icon, from [rootiest-icons](https://git.rootiest.dev/rootiest/rootiest-icons), expected next to this checkout
- **Code hooks:** `Brand.kt`, `BrandColors.kt`, `AboutItems.kt`, `SettingIcons.kt`, `BrandSignIn.kt` and `BrandAccountHooks.kt` exist in both `app/src/rootiest/` and `app/src/upstream/`.
  - The rootiest copies hold the Rootiest values.
  - The upstream copies keep Moe Memos' values.
- **RootiestID sign-in:** `app/src/rootiest/java/me/mudkip/moememos/rootiestid/`, with its tests in `app/src/testRootiest/`.
- **Quick note (default notes app):** `app/src/rootiest/java/me/mudkip/moememos/quicknote/`, declared in
  `app/src/rootiest/AndroidManifest.xml`.

`python3 scripts/brand.py --check` reports any generated file that's out of date.

## Updating to a new Moe Memos release

1. Merge the upstream release on a branch:

   ```sh
   git fetch upstream --tags
   git merge <tag>
   ```

2. Run `python3 scripts/brand.py`.
   - If upstream added or reworded a string that mentions a memo, the script stops and names it.
   - Add or update that string's row in `scripts/brand-wording.tsv`, then run the script again.
3. Review `git diff app/src/rootiest`.
4. Check that the hooks still match upstream's code: `Theme.kt`, the widgets, `SettingsPage.kt`, `LoginPage.kt`, `AccountPage.kt`, `AccountService.kt`, `HeatmapStat.kt` and `ShareContent.kt` (shared files of every type must still reach the editor).
5. Reset `rootiestRevision` in `app/rootiest.gradle` to 1.
6. Build both flavors and run the tests, then open a pull request.

## Releases

Releases are signed with the Rootiest Notes release key, which is never in this repository.

- **Where the key is set:** the Gradle property `rootiest.notes.signing` in `~/.gradle/gradle.properties` names a properties file with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`.
- **Without the property:** release builds are signed with the debug key. They still install for testing, but `scripts/release.sh` refuses to publish them, because it checks for the release certificate pinned in the script.

To release:

1. Raise `rootiestRevision` in `app/rootiest.gradle` (or merge a new upstream release) through a pull request.
2. On `main`, run `scripts/release.sh --dry-run`, then `scripts/release.sh`. It needs `gt`, the Gitea CLI (package
   `gitea-cli`), signed in to `https://git.rootiest.dev`.

It publishes `rootiest-notes-<version>.apk` as the Gitea release `v<version>`, with the pull requests merged since the
last release as its notes, and leaves the Google Play bundle in `build/play/`. Then it releases that bundle on Google Play's
internal and closed testing tracks (`internal` and `alpha`, uploaded once) with `scripts/play-upload.py`. Its release notes list only the pull requests people notice in the
app: `feat`, `fix` and `perf`, but not those scoped to `build`, `ci`, `deps` or `release`. They drop the type and
number, spell product names such as RootiestID properly (the `play_names` list in `release.sh`), and are cut to Play's
500 characters. `--dry-run` signs in to Play and lists the tracks instead. If
the upload fails, the Gitea release is already out, and `release.sh` prints the command to retry it. A version already on
internal testing goes to closed testing on its own, with its notes, with
`scripts/play-upload.py --package dev.rootiest.notes --promote internal=alpha` (nothing is uploaded).

Google Play:

- **Signing:** Play signs with the release key itself (Play App Signing set to the existing key, uploaded with Google's PEPK
  tool), so Play and Gitea builds update each other.
- **Uploading:** `play-upload.py` signs in as the service account `rootiest-apps-publish@rootiest-apps.iam.gserviceaccount.com`,
  which Play Console's Users and permissions lets release the app. Its JSON key is at
  `~/.local/share/android/play-publisher.json` (or `$PLAY_KEY`), on the same machine as the release key. Without it, upload
  the bundle in Play Console by hand. The script needs only Python's standard library and `openssl`.

## License

Rootiest Notes for Android is free software under the [GNU General Public License v3](LICENSE), like Moe Memos.
Copyright © Moe Memos' authors, and © 2026 Rootiest for the changes listed above. Moe Memos is a third-party
client for memos, and neither project is affiliated with memos.

The settings icons come from [Tabler Icons](https://github.com/tabler/tabler-icons) 3.51.0, under the MIT License,
Copyright © 2020-2026 Paweł Kuna.
