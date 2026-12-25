# Development tools
Required upstream: https://github.com/TGX-Android/Telegram-X (pin stable revision; recursive submodules); use its pinned TDLib, not independent latest.
Optional UI design: https://github.com/nextlevelbuilder/ui-ux-pro-max-skill (review and pin release; upstream documents uipro init --ai codex; use during DESIGN only; no runtime dependency).
Optional output compression: https://github.com/rtk-ai/rtk (review and pin verified binary; use explicit CLI commands only; no proxy, telemetry or automatic hooks; retain raw diagnostics on failure).
Ponytail: https://github.com/DietrichGebert/ponytail; principles already included in AGENTS.md; avoid duplicate installation.
Android performance: use official AndroidX Macrobenchmark, JankStats and baseline profiles only if compatible with upstream. Measure before adding dependencies.
CI: official Gradle actions/setup-gradle with cache, pinned action SHAs; avoid duplicate dependency caching. Use GitHub Actions for full milestone builds, targeted tests for small changes.
No shadcn, Magic UI, A2UI, unrelated AI toolkits or global npm installs in routine setup.
Installed as Markdown only inside .agents/skills: ponytail-review and ponytail-debt at c01848810e995f356b91dfcf5d1d24fa8c5dda67. RTK OSS 1.4.0 is available in the cloud after sourcing scripts/cloud-env.sh. No installers, global hooks or duplicated base skill. See PROGRESS.md.
