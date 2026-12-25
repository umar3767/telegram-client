# Progress

## FOUNDATION — completed for debug build and CI

- Imported TGX-Android/Telegram-X v0.29.1.1817 (2258d6dbb5c2a163dd017a1607dce3b783292502). Preserved GPLv3 LICENSE, notices, UPSTREAM.md and original setup entry point under scripts/upstream-setup.sh. Verified all 31 index gitlinks against upstream, including the TDLib wrapper. TDLib source checked out at 42e6a5259551178d1dab54a22ad96d14bd906e20.
- Proposed debug identity dev.umar.tgclient / Unofficial Telegram. Removed upstream service configurations from the import and put non-working placeholders in local.properties.sample. Owner API credentials, push services, compliant release assets and signing remain external. No login or release tested.
- Verified preinstalled Git LFS 3.6.1. Installed Temurin 25.0.2+10, Android CLI 22.0 (15859902). Aligned the wrapper JAR to the official Gradle 9.8.0 SHA-256 and pinned the distribution checksum. Fixed Java proxy routing and read-only Android/JGit home paths. Gradle caches are under /workspace/tools.
- Installed Markdown-only ponytail-review and ponytail-debt from DietrichGebert/ponytail c01848810e995f356b91dfcf5d1d24fa8c5dda67 with MIT notices. Verified front matter and byte equality. No base skill duplicate or automatic hooks.
- Added GitHub Actions workflow with pinned actions, Gradle caching, concurrency cancellation and manual or main triggers. YAML structure and shell syntax checked locally. Hosted results are recorded below.

## Local checks

- After sourcing scripts/cloud-env.sh, ./gradlew -p buildSrc --max-workers=3 build passed including validatePlugins. 2 tasks executed, 9 up-to-date, test NO-SOURCE.
- git submodule update --init --recursive --depth 1 --jobs 4 encountered proxy HTTP 403 on chromium.googlesource.com (WebRTC base, third_party and libyuv) and gitlab.freedesktop.org (pixman). Resolved through the original repositories when access was restored.
- The milestone command in ENVIRONMENT.md initially failed on missing AndroidX Media ProGuard files. Fetched the three pinned Media revisions and verified eight rule files per SDK flavor.
- Android SDK license accepted with user consent. Verified platforms android-37.0 and android-37.2, platform-tools 37.0.3, build-tools 37.0.0, CMake 3.22.1 and NDK 30.0.16248370 and 23.2.8568313. Repeated scripts/install-android.sh successfully.
- TDLib Git LFS batch access was denied. Retrieved all 42 public .so objects from GitHub media at the pinned commit, checked pointer SHA-256 values and passed git lfs fsck. scripts/tdlib-lfs.py provides the fallback.
- For newly created local.properties, app.disable_signing=true selects upstream experimental mode without release Firebase configuration. The Google Services error was resolved.

## Final local validation

- All 56 recursive gitlinks match. The four restored commits are libyuv b56492e2dfc064f65ef27fed9c45d9bbfc2e2ad2, pixman 14735ced17e0053abbb925f9cf18c05ed9f52378, Chromium base fd5eca261fa03e22f053a0eaa5b010ca01c6fe51 and third_party 121de111a913373d1ac15e4605da24fd22b21bcf. The sparse Chromium checkout includes Opus headers required by WebRTC. :app:validateGitSetup passed unchanged.
- :app:lintLatestUniversalDebug completed with no new issues. The existing lint-baseline.xml suppressed 17 warnings. :app:testLatestUniversalDebugUnitTest returned NO-SOURCE. No JVM tests ran.
- After resolving the Opus include error, :app:assembleLatestUniversalDebug succeeded in 13m 59s, 18 tasks executed and 201 up-to-date. The generated version name differs from the upstream tag. Version code 1817000, package dev.umar.tgclient.
- bash scripts/check-debug-apk.sh passed for app/build/outputs/apk/latestUniversal/debug/Unofficial-Telegram-0.29.3.1817-debug.apk. Verified APK v2 signature, alignment, debug flag, launcher activity, DEX and native libraries for both ARM ABIs. SHA-256 0c18344bee7bdafdd927415544e2dffcb42c4a5b4d4a7698461280b5ed51bb1d. No device execution or account login.
- Local actionlint v1.7.12 passed. The workflow includes APK verification.
- Checked UI/UX Pro Max v2.15.0. Its Android stack targets Jetpack Compose. Compatibility with the existing Android Views implementation is unconfirmed, so it was not installed. RTK OSS v1.4.0 for x86_64 Linux was installed locally at /workspace/tools/rtk-1.4.0/rtk after verifying release archive SHA-256 73a40ba6c7a1c4d2dc92f59976dfb043203e52d714d20efc906297a254a7a838. Version and log filtering smoke checks passed. Telemetry disabled, no hooks or proxy.

## Hosted CI and downloadable APK

- Branch `foundation-ci`, tag [foundation-1817](https://github.com/umar3767/telegram-client/tree/foundation-1817) at `45e6d8e0447c038a49cb4c7f671bae40f11ed78b`. Main unchanged.
- Two runner setup failures were corrected before compilation. Temurin 25.0.2 resolves to 25.0.2+10 LTS. SDK Manager is now located under ANDROID_HOME with a verified CLI fallback.
- [GitHub Actions 51753343124](https://github.com/umar3767/telegram-client/actions/runs/51753343124) succeeded. Gradle completed in 19m 30s. Git setup validation remained enabled. Lint found no new issues with 17 baseline warnings. JVM test task reported NO-SOURCE. APK smoke checks passed, including v2 signing, alignment, launcher and ARM libraries.
- [Publication 51756467741](https://github.com/umar3767/telegram-client/actions/runs/51756467741) reused the CI artifact without rebuilding. The one-time publisher was removed. A public download of the [debug APK](https://github.com/umar3767/telegram-client/releases/download/foundation-1817/Unofficial-Telegram-0.29.3.1817-debug.apk) matched SHA-256 `32db457f3bbb4363caa3dbc149484d450c70f076e48b5a48b01d37c46eb462b6`. The earlier local build has a different checksum and may use a different debug key.
- Android 7.0+ (API 24), ARM64 or ARMv7. Installation and runtime on a physical phone remain unverified. This prerelease uses placeholder Telegram API settings and no owner Firebase configuration. It is intended for installation checks only.

DESIGN & MOTION, PRIVACY and FINAL AUDIT have not started.

## FOUNDATION HOTFIX — verified Android 15 launch

- The original API ID was zero. Pinned TDLib rejects nonpositive IDs with 400 in tdlib/source/td/td/telegram/Td.cpp. The first-run gate now validates both fields before sending SetTdlibParameters. Removed build-time API values and added Android Keystore AES-GCM storage in noBackupFilesDir. API rejection opens setup again. Network and unrelated errors do not erase credentials.
- Build commit b544568c4711f8a95d6531eb1ea7910c600dcedb on foundation-hotfix. [CI build job](https://github.com/umar3767/telegram-client/actions/runs/51808584246/job/160168082971) passed with 5 JVM tests, no new lint issues (17 baseline warnings), v2 signature and 16 KiB APK alignment. All 11 ARM64 libraries have 16 KiB ELF load alignment. Gitlinks and TDLib validation retained.
- The first combined run failed during emulator setup after the build succeeded. Shared the AVD location across tools and disabled host GPU acceleration after emulator crashes. The [final CI verification](https://github.com/umar3767/telegram-client/actions/runs/51815142859) checked that the application source was unchanged, verified the successful build job and artifact digest, then exercised that same APK. No second APK build.
- Android 15 API 35 x86_64 emulator with ARM64 translation passed missing and malformed credential checks, TDLib acceptance of synthetic local parameters offline without optional permissions or Firebase credentials, MainActivity launch, Keystore cold restart and authenticated ciphertext damage recovery. No login attempted. HyperOS, physical ARM devices, server-side acceptance, push delivery and online network recovery remain unverified.
- [Published prerelease](https://github.com/umar3767/telegram-client/releases/tag/foundation-hotfix-1817) via [publication job](https://github.com/umar3767/telegram-client/actions/runs/51815578834). Downloaded the public APK and verified SHA-256 18c3d3e3f6c18113dcc94ccc31a2a002d136f328584bb53338ea523cc2e5329c. Different debug signing certificates prevent in-place upgrade from foundation-1817. The temporary verification and publication workflows were retired. The standard workflow keeps the Android 15 job.
- No DESIGN & MOTION work performed.
