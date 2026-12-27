# Nekograph

A private Telegram client for Android, built on the official Telegram source (13.4.6, GPL-2.0, see LICENSE). For its owner's own phone only: not published, no advertising, no data collection.

## Where things are
- `TMessagesProj/src/main/java/org/nekograph/`: everything that is ours. One package for each feature.
- Official files are changed in single lines that end with `// NEKO:<id>`. `nekograph-dev/docs/HOOKS.md` says what each of them does.
- `nekograph-dev/staging/`: the same parts before they are laid over the official source, with the tests of the debug build.
- `nekograph-dev/tools/`: build, patches and tests. The patches are in `tools/patches/`.
- `nekograph-dev/docs/specs/`: what each feature does.

## Build
JDK 17, Android SDK 36. The scripts expect this tree as `app/`, with `staging/`, `tools/` and `docs/` beside it.

`bash tools/build.sh phone` makes the APK for a phone (arm64), `bash tools/build.sh lean` the one for the test phones.

## What is not here
- `local.properties`: the Android SDK folder, `apiId` and `apiHash` from my.telegram.org.
- `keys/`: the signing key. **Without it a new APK does not install over the old one. Keep a copy of that folder.**
- `TMessagesProj_AppStandalone/google-services.json`.
