# Development tools
Required upstream: https://github.com/TGX-Android/Telegram-X (pin stable revision; recursive submodules); use its pinned TDLib, not independent latest.
Optional UI design: https://github.com/nextlevelbuilder/ui-ux-pro-max-skill (review and pin release; upstream documents uipro init --ai codex; use during DESIGN only; no runtime dependency).
Optional output compression: https://github.com/rtk-ai/rtk (review and pin verified binary; use explicit CLI commands only; no proxy, telemetry or automatic hooks; retain raw diagnostics on failure).
Ponytail: https://github.com/DietrichGebert/ponytail; principles already included in AGENTS.md; avoid duplicate installation.
Android performance: use official AndroidX Macrobenchmark, JankStats and baseline profiles only if compatible with upstream. Measure before adding dependencies.
CI: official Gradle actions/setup-gradle with cache, pinned action SHAs; avoid duplicate dependency caching. Use GitHub Actions for full milestone builds, targeted tests for small changes.
No shadcn, Magic UI, A2UI, unrelated AI toolkits or global npm installs in routine setup.
Status: sources identified, not installed in cloud. Record exact revisions and smoke-test results in PROGRESS.md after installation.
