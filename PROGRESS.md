# Current status — 1822

**Released:** [Unofficial Telegram Z 1822](https://github.com/umar3767/telegram-client/releases/tag/telegram-z-1822), prerelease.
- Source tag: `telegram-z-1822`, commit `86d87a2524997d3c520fa18878935a598f386fc4`.
- APK: [Unofficial-Telegram-Z-1822.apk](https://github.com/umar3767/telegram-client/releases/download/telegram-z-1822/Unofficial-Telegram-Z-1822.apk), 59,987,297 bytes.
- APK SHA-256: `bad2613ff08ee8ebdb4f3a7108e098bf7d49c5215292e88402761422ac78a2b8`.
- Package `dev.umar.tgclient`, versionCode `1822300`, owner certificate SHA-256 `924c305aab3f4273c77f9fef93fb06aee5c3d0ebbe4e63f7d48d9c61e07aa547`.
- [Build and test CI 52081173127](https://github.com/umar3767/telegram-client/actions/runs/52081173127): successful, 5 credential + 6 privacy tests; Android 15 branding/privacy/audit passed. Lint no new findings, 17 pre-existing baseline warnings. Non-debuggable APK, both ARM ABIs, 16 KiB APK/native alignment.
- [Signing and publication CI 52084161163](https://github.com/umar3767/telegram-client/actions/runs/52084161163): successful policy, signing v2/v3, unchanged payload, Android 15 upgrade from signed 1821 with encrypted API settings retained, relaunch, publication and checksum of public download.
- **Not confirmed:** live-account migration, notification delivery, biometrics, real private chats and 120 Hz performance on physical Redmi/HyperOS. Software-emulator performance is not a hardware benchmark. Firebase remains unconfigured.

## Repository maintenance
- Public-facing README and changelog now point to the current release. Historical plans and redundant screenshots are archived by immutable Git commit, not destroyed.
- The default branch is intended to track the verified source and maintenance docs; development/signing remains on `design-refinement`. Existing tags, releases, source, dependencies, licenses, tests and signing configuration are preserved.
- Repository cleanup changes documentation and non-runtime display assets only. No new APK or application version is needed.

[Complete development history through 1822](https://github.com/umar3767/telegram-client/blob/a67a4d5eb760810a327f2c63e774ccfb60f65af3/PROGRESS.md) · [Archive index](docs/HISTORY.md)
