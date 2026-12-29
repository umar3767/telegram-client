# Agent instructions — maintenance after 1822

Read README.md, PROGRESS.md and PROJECT_MAP.md first; read PRODUCT_SPEC.md and PRIVACY_BRIEF.md for changes affecting functionality or privacy, DESIGN_BRIEF.md for visual changes, ENVIRONMENT.md and TOOLS.md before environment work. 1822 is released. Do not restart completed milestones or reinstall existing tools by default.

- Work on `design-refinement`; `main` is the verified release snapshot. Make focused changes and keep approved design, native motion, and existing functionality, package `dev.umar.tgclient`, Keystore identifiers and on-device data compatible.
- Reuse pinned dependencies, Gradle wrapper, CI cache and existing tools. No full build in setup. Batch related changes; run targeted tests first, then one relevant full CI build for a release. Never skip security checks or invent evidence.
- No secrets, private sessions, keys, personal data or real chat material in Git/logs. Preserve GPLv3, third-party notices, pinned submodules, Telegram API terms and distinct unofficial branding.
- For upgrades, increment version, retain exact owner certificate pin, authenticate only through existing protected `orvio-signing` environment on `design-refinement`, and follow SIGNING_PHONE.md. Sign the verified candidate, not an arbitrary artifact; verify upgrade from the latest published signed APK, currently 1822. Do not regenerate key or weaken gates. Do not compile again just to sign.
- Never overwrite existing release tags/assets or claim hardware performance from emulators. Report true limitations. Update PROGRESS.md and CHANGELOG.md for changes, PROJECT_MAP.md only when paths change. Keep old history available through docs/HISTORY.md.
- Keep documentation-only and non-runtime asset cleanup separate from changes to application code. Do not require repeated builds for unchanged release binaries. Never remove necessary source, build scripts, tests or dependency pins for a smaller repository.
