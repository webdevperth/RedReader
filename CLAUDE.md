# RedReader

Unofficial open source Android client for Reddit (GPLv3), in Java and Kotlin, built with Gradle.
This is a fork of [QuantumBadger/RedReader](https://github.com/QuantumBadger/RedReader).

This repo is public. Never commit a Reddit client ID, signing key, password or personal detail.

## Branches

- **`dev-build`** is this fork's long-lived build branch for local development. Build and install the
  app from here. It holds this file, the "RedReader Dev" changes and every feature in use.
- **`master`** is a clean copy of the original project. Never commit to it directly.
- **Feature branches** hold one change each, and are merged into `dev-build` if they're worth keeping.
  Most are local experiments, not meant for upstream.
  - **Default:** when asked to create a branch without a stated base, create it from `dev-build`,
    whichever branch is checked out: `git switch -c <name> dev-build`.
  - Use `master` as the base only when the user says the change is for upstream, or names `master`.
    This file and the Dev app ID won't be there, so build it from `dev-build` after merging.
  - To offer a `dev-build` feature upstream later, create a new branch from `master` and cherry-pick
    only that feature's commits onto it. Keeping each feature in its own commits makes this easy.

Never open an upstream pull request from `dev-build` or a branch made from it: that would rename the
published app.

### Upstream remote

`origin` is this fork and `upstream` is the original project. Remotes aren't stored in the repo, so
add `upstream` once in each new clone, with pushing disabled:

```powershell
git remote add upstream https://github.com/QuantumBadger/RedReader.git
git remote set-url --push upstream DISABLED
```

It's only for fetching. To offer a change to the original project, push a feature branch to `origin`
and open a pull request from there.

### Updating from upstream

Start with no uncommitted changes. Update `master` first, then merge it into `dev-build`:

```powershell
git fetch upstream
git switch master
git merge --ff-only upstream/master
git push origin master
git switch dev-build
git merge master
```

- Run these one at a time and stop if one fails.
- If `--ff-only` fails, `master` has commits of its own. Find out why; don't force it.
- After resolving any conflicts, check that the "RedReader Dev" changes below are still in place.
  Then run all the checks and build before pushing `dev-build`.
- Merge rather than rebase, because `dev-build` is already pushed.

### What makes it "RedReader Dev"

These changes let it be installed next to the Play Store version:

- `applicationId` is `org.quantumbadger.redreader.dev` (`build.gradle.kts`).
- `app_name` is "RedReader Dev" (`strings.xml`).
- The cache provider authority follows the app ID (`AndroidManifest.xml`,
  `CacheContentProvider.java`). Authorities must be unique per device, so don't hard-code it.
- The code `namespace` and Java packages are still `org.quantumbadger.redreader`.

## Setup (Windows)

Develop on Windows rather than WSL. Everything runs through Gradle, and emulators and USB devices
are easier to reach from Windows.

1. **JDK 21**, the version CI uses. (The code itself targets Java 11.)
2. **Android SDK**, normally at `%LOCALAPPDATA%\Android\Sdk`, with `platforms/android-36`,
   `build-tools/36.0.0`, `platform-tools` and `cmdline-tools`. Android Studio is not needed.
3. **NDK**, at the version set by `ndk` in `gradle/libs.versions.toml` (about 2.2 GB unpacked):

   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\android.exe" sdk install "ndk/27.3.13750724"
   ```

   Don't use `sdkmanager "ndk;<version>"` on Windows. It splits the name at the `;`, installs
   nothing, and still exits 0.
4. **SDK location:** set `ANDROID_HOME` for your user, or create `local.properties` (gitignored) in
   the repo root:

   ```properties
   sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   ```
5. **Optional:** add the SDK's `platform-tools` to PATH for `adb`. To use `just`, run
   `winget install Casey.Just` and add `C:\Program Files\Git\bin` to the end of PATH, because
   `just` runs recipes with `sh`.

Terminals and apps that were already open don't see environment changes until they restart.

### Emulator

Use Google's standalone emulator for UI checks. It needs hardware acceleration: with Hyper-V on, it
worked on Windows 10 without turning on the "Windows Hypervisor Platform" feature, so run
`emulator.exe -accel-check` before changing any Windows features.

Install it once (2.2 GB download), then create the phone:

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\cmdline-tools\latest\bin\android.exe" sdk install emulator "system-images/android-36/google_apis/x86_64"
'no' | & "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd --name redreader_phone --device medium_phone --package '"system-images;android-36;google_apis;x86_64"'
```

The extra quotes around the `avdmanager` package name are needed, because of the `;`.

Start it, leaving out `-no-window` to see the screen:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd redreader_phone -no-window -no-audio -no-boot-anim
```

- It keeps running until stopped, so run it in the background. It's ready when
  `adb shell getprop sys.boot_completed` prints `1`.
- Stop it after use with `adb -e emu kill`, to free its RAM.
- On first launch the app shows the Reddit User Agreement. Settings can be tested after choosing
  **Decline**. Don't accept it on the user's behalf.
- `SettingsActivity` isn't exported, so `adb` can't open it directly. Go through the app's menu.
- `connectedDebugAndroidTest` takes about 2.5 minutes, and uninstalls the app when it finishes.
  Without a client ID, three tests failed on `redreader_phone`: `basicUITest` (it expects the name
  "RedReader", not "RedReader Dev"), `mainActivity_twoPane_backRestoresMenu` (no posts appeared) and
  `uITestReadSelfPost` (it couldn't find the custom subreddit box).

### Reddit client ID

The app builds without one, but can't log in or load anything from Reddit. Typical errors are
"Reddit authentication failure" and "Invalid or missing client_id parameter".

**Find the ID of an existing app:**

1. Log in to the Reddit account that created the app and open https://old.reddit.com/prefs/apps.
2. Find the app under "developed applications". Apps under "authorized applications" belong to
   other people and don't show a usable ID.
3. The client ID is the random string directly under the app's name and type. It has no label. If
   it isn't visible, click **edit**. A value labelled **secret** is not the client ID: never use or
   share it.
4. Check that the type is **installed app** and the redirect URI is exactly
   `redreader://rr_oauth_redir`. If the URI is wrong, correct it and click **update app**. If the
   type is "web app" or "script", login is likely to fail, so register a new app.

**Register a new app:** on the same page, click the button to create an app. Enter any name, choose
**installed app**, set the redirect URI to `redreader://rr_oauth_redir`, save, then find the ID as
above. Reddit may require approval before it lets an account create one.

**Add the ID to RedReader**, in one of two ways:

- **In the app (simplest):** open the menu (⋮), go to Settings > Network > Reddit client ID
  override, paste the ID, then add the account. No rebuild or restart is needed.
- **At build time:** copy `src/main/assets/reddit_auth.placeholder.txt` to `reddit_auth.txt` in the
  same folder, replace `your ID here` with the ID, keeping the quotes, and rebuild. Those must be
  the only double quotes in the file. It's gitignored. The ID ends up inside the APK, so don't
  share an APK built this way.

The in-app setting takes priority over the built-in ID. Changing the ID means existing accounts have
to log in again.

## Commands

Use `.\gradlew.bat` in PowerShell and `./gradlew` in Bash.

| Task | Command |
|---|---|
| Debug APK | `.\gradlew.bat assembleDebug` |
| Release APK (unsigned) | `.\gradlew.bat assembleRelease` |
| All checks, before every commit | `.\gradlew.bat pmd checkstyle lint test --parallel --continue` |
| Same checks through `just` | `just precommit` |
| One test class | `.\gradlew.bat testDebugUnitTest --tests "org.quantumbadger.redreader.test.general.StringUtilsTest"` |
| UI tests (needs a device or emulator) | `.\gradlew.bat connectedDebugAndroidTest` |

- Pass several tasks to one Gradle command. Don't run two Gradle builds in this checkout at once.
- A cold build with all checks takes about 6 minutes; later runs are much faster.
- The Gradle daemon is off, and the build may use up to 8 GB of heap (`gradle.properties`).
- About 86 Java deprecation warnings are normal. Lint warnings are not: they fail the build.
- CI (`.github/workflows/build.yml`) runs the release and debug builds plus all four checks. It
  doesn't run the UI tests.

## APKs, signing and installing

Gradle writes APKs to `build/outputs/apk/<debug|release>/`:

- `RedReader-debug.apk` is signed with the debug key and ready to install.
- `RedReader-release-unsigned.apk` can't be installed until it's signed. A phone reports it as
  "package appears to be invalid".

The project has no release signing config. To sign a release APK for personal use with the standard
Android debug key (its password is publicly known, so never distribute an APK signed with it), run this
from the root of the checkout or worktree that was built. It writes `build\RedReader-Dev.apk`:

```powershell
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
$rel = "build\outputs\apk\release"
$out = "build\RedReader-Dev.apk"
& "$bt\zipalign.exe" -f -P 16 4 "$rel\RedReader-release-unsigned.apk" $out
& "$bt\apksigner.bat" sign --ks "$env:USERPROFILE\.android\debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android $out
& "$bt\apksigner.bat" verify --print-certs $out
if ($LASTEXITCODE -eq 0) { Remove-Item "$rel\RedReader-release-unsigned.apk", "$out.idsig" }
```

To install it on a connected phone, run `adb install -r build\RedReader-Dev.apk`.

- **When a feature is finished and ready to be user tested, build and sign the release APK** without
  being asked, from the committed code, and say where it is. A passing build isn't enough: the unsigned
  APK can't be installed.
- **Always name the signed APK `RedReader-Dev.apk`**, whichever branch or feature it's built from,
  replacing the previous one. Don't add a version, feature or date to the name, and don't leave
  other signed copies in the folder. When handing it over, say which branch and commit it contains.
- **In a worktree, the signed APK goes in that worktree's own `build\` folder**, not the main
  checkout's. Give its full path when handing it over, and remember that removing the worktree deletes it.
- Delete the unsigned APK once the signed one is verified. Gradle creates it again on the next release
  build.
- Release builds leave `build\RedReader-Dev.apk` alone, so it's out of date until it's signed again.
  `gradlew clean` deletes it.
- "Conflicts with an existing package" means an app with the same ID but a different key is
  installed. Builds from `master` share their ID with the Play Store version, so they hit this.
- Updates must be signed with the same key. Changing keys means uninstalling, which deletes the
  app's accounts and settings.
- Settings > Backup/Restore in the app covers preferences only, not accounts.

## Code layout

App code is in `src/main/java/org/quantumbadger/redreader/` (Java and Kotlin together):

| Path | Contents |
|---|---|
| `RedReader.kt` | `Application` class: startup and background jobs |
| `activities/`, `fragments/`, `views/`, `adapters/`, `viewholders/` | View-based UI, which is most of the app |
| `compose/` | Newer Jetpack Compose UI (albums, reporting) and its theme and preferences |
| `reddit/` | Reddit API, OAuth (`api/RedditOAuth.kt`), models, URL parsing, prepared posts and comments |
| `cache/`, `http/`, `io/` | Download cache, OkHttp backend, storage helpers |
| `image/` | Image and video host lookups |
| `common/` | Shared helpers, including `General.kt`, `LinkHandler.kt`, `PrefsUtility.java` |
| `settings/` | Settings screens, defined by `src/main/res/xml/prefs_*.xml` |
| `receivers/` | Alarms, new message checks, announcements |

- `libs/redreader-common` and `libs/redreader-datamodel` are plain JVM modules with no Android code.
- Unit tests are in `src/test` (JUnit 4, with Robolectric available), UI tests in `src/androidTest`.
- Dependency and SDK versions all live in `gradle/libs.versions.toml`.

## Conventions

See `CONTRIBUTING.md` for the upstream rules. The checks enforce many of these:

- Indent with tabs. Java lines are at most 100 characters.
- Every new `.java` and `.kt` file starts with the GPL header in
  `config/checkstyle/copyright.java.txt`, copied exactly. New XML files need the GPL notice too.
- In Java, make local variables and parameters `final` where possible. No star or static imports,
  and always use braces.
- The strings `FIXME` and `RRDEBUG` fail checkstyle, even in comments.
- The minimum Android version is 5.0 (API 21), so guard newer APIs with a version check.
- Match the surrounding style. Upstream may reject reformatting, unrelated refactoring and
  micro-optimisations.
- Commit subjects are short descriptions such as "Fixed crash generating a filename from a URL with
  no path", with no `feat:` or `fix:` prefix.

### Strings

- Add new text only to `src/main/res/values/strings.xml`, at the end under a dated comment. Add a
  `<!-- Translators: ... -->` comment when the meaning isn't obvious.
- Don't edit the `values-*` translations (they come from Weblate) or reword existing English text.
- Mark preference keys and other constants `translatable="false"`.

### Adding a preference

1. Add the key and title to `strings.xml`, and any option lists to `arrays.xml`.
2. Add the entry to the right `src/main/res/xml/prefs_*.xml` file.
3. Add a getter to `PrefsUtility.java`.
4. If its summary should show the current value, register it in `SettingsFragment.java`.
5. If a change needs a restart or refresh, add it to the matching method in `PrefsUtility.java`,
   such as `isRestartRequired`.

"Navigation bar opacity" (commit `3a1ab4f3`) is a good example to follow.

### Changelog

For a user-visible change, add a line to the top entry of both `src/main/assets/changelog.txt` and
`src/main/assets/changelog-alpha.txt`. The version there can be ahead of `build.gradle.kts`.

## Line endings on Windows

`.editorconfig` asks for LF, but with `core.autocrlf=true` the working copy has CRLF, including
`gradlew` and the `.sh` files. Git still commits LF. It only causes trouble if those scripts are run
from WSL or a Linux container using this checkout.

`config/scripts/build_alpha.sh` is the upstream maintainer's release script. Don't run it: it runs
`git reset --hard` and `git clean -xdf`, then uploads the result.
