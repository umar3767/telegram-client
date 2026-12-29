# Build environment — Telegram Z

Use the existing checkout. Run `bash scripts/setup.sh` at the repository root to prepare dependencies without building. On Codex Linux use `source scripts/cloud-env.sh` in each build shell. The bootstrap installs verified Temurin 25.0.2+10 and Android CLI 15859902 into /workspace/tools. Gradle uses /workspace/tools/gradle and upstream configuration and build caching. Keep local properties, Android user files, signing material and sessions out of shared caches.

Other Linux hosts need JDK 25, Git LFS, make, Perl, unzip and Android command-line tools on PATH with ANDROID_HOME set. Review and accept required SDK licenses locally before unattended setup. scripts/install-android.sh reads both NDK versions, platforms, build tools and CMake from version.properties. No standalone Rust installation is specified by this revision. Use the pinned wrapper.

Run the milestone check from the root:

```sh
./gradlew --max-workers=3 --continue -PorvioCandidate=true :app:assembleLatestUniversalDebugAndroidTest :app:assembleLatestUniversalDebug :app:lintLatestUniversalDebug :app:testLatestUniversalDebugUnitTest
```

Keep raw diagnostics outside Git. Use targeted tasks for incremental work. GitHub Actions builds on main and design-refinement pushes (excluding documentation and skill-only updates) or manually. It uses preinstalled Android tools and licenses on Ubuntu, with Gradle caching. The separate owner-signing workflow runs only on design-refinement, uses the existing protected environment, and signs a verified candidate without rebuilding. See SIGNING_PHONE.md.

New local.properties files set app.disable_signing=true to select the experimental debug configuration. The TDLib LFS fallback uses Python 3.11+ and curl to verify public GitHub media against the pinned SHA-256 values. Obtain individual Telegram application credentials at https://my.telegram.org/apps and enter them on the first-run screen. BuildConfig and local.properties are no longer sources of Telegram API credentials. Do not log, upload or commit them. Use your own Firebase configuration for push and review branding, GPL distribution obligations and https://core.telegram.org/api/terms before release.
