# Android release & signing

Merging a release PR into `master` ships it. The pipeline is `.github/workflows/release.yml`.
It covers Android only; for iOS see `docs/appstore/`.

## How to ship

1. Create `release/android-X.Y.Z` (or `hotfix/X.Y.Z`) from `master`.
2. On that branch, set a new `versionName` and a higher `versionCode` in `app/build.gradle.kts`.
3. Write the Play "What's new" text in `app/src/main/play/release-notes/en-US/default.txt` (500 characters at most).
4. Push. **Build APK** runs the tests and builds a debug APK you can try on a phone.
5. Open a PR into `master` and merge it when you want to release. The workflow then:
   - checks the version is new, and runs the unit tests,
   - builds an AAB and APK and checks they are signed with the 2048 upload key,
   - tags `android-vX.Y.Z` and creates a GitHub Release with both files,
   - uploads the AAB to Google Play production as a **20% staged rollout**,
   - comments the result on the PR.
6. Watch Crashlytics for a day or two, then raise the rollout to 100% in Play Console.

If the version, the tests or the signing fail, nothing is tagged or uploaded. PRs from other branches (such as
`release/ios-*`) and from forks never start a release.

**This repository is public**, so the AAB and APK on the GitHub Release can be downloaded by anyone.

To run it by hand once the workflow is on `master`: Actions → Release Android → Run workflow. The `internal` track
option releases to internal testers only. A version can go up only once, so testing one that way uses up its versionCode.

## Secrets

GitHub → Settings → Secrets and variables → Actions:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | base64 of the upload keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | keystore password |
| `ANDROID_KEY_ALIAS` | key alias |
| `ANDROID_KEY_PASSWORD` | key password (often the same as the keystore password) |
| `PLAY_SERVICE_ACCOUNT_JSON` | JSON key of the Play service account. Without it the Play upload is skipped |

Never commit these or send them in chat. The upload key's certificate SHA-256 starts with `23:A7:48:53`.

The service account must be a user in the Play Console account that owns the game (Users and permissions), with
**Release to production** and **Release apps to testing tracks** for 2048 Elemental Sprites.
