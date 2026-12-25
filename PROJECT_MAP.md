# FOUNDATION source map

Telegram X v0.29.1.1817 at 2258d6dbb5c2a163dd017a1607dce3b783292502. Upstream README and setup entry point are preserved as UPSTREAM.md and scripts/upstream-setup.sh. See LICENSE (GPLv3) and submodule licenses.

- Build graph and versions in settings.gradle.kts, app/build.gradle.kts, buildSrc/src/main/kotlin/Config.kt, version.properties and gradle/libs.versions.toml.
- Build configuration in buildSrc/src/main/kotlin/tgx/gradle/source/AppConfigurationSource.kt. Private overrides belong in ignored local.properties.
- Native code in app/jni/CMakeLists.txt, app/jni/third_party and app/jni/tgvoip. AndroidX Media sources in app/thirdparty/androidx-media/{legacy,lollipop,latest}.
- TDLib wrapper in tdlib/build.gradle.kts at 6c7857c4a5b35e137b36a7428d08313cb85bcb5b. tdlib/source/td at 42e6a5259551178d1dab54a22ad96d14bd906e20. Gitlinks and .gitmodules pin dependencies.
- Device tests in baseline-profile/src/main/java/tgx/baselineprofile/{BaselineProfileGenerator,StartupBenchmarks}.kt require generateBaselineProfile. JVM regression tests in app/src/test/java/org/thunderdog/challegram/ApiCredentialsTest.java. Android 15 launch smoke checks in scripts/emulator-smoke.sh and scripts/startup-smoke.py.
- Setup in scripts/setup.sh, scripts/cloud-{tools,env}.sh and scripts/install-android.sh. CI in .github/workflows/foundation.yml.

## app/src/main/java/org/thunderdog/challegram

- Startup gate in BaseApplication.kt, ApiSetupActivity.kt and ApiSession.kt. ApiCredentials.java validates input and ApiVault.kt stores the encrypted pair. TDLib parameters are supplied in telegram/Tdlib.java.
- Chats and conversations in ui/ChatsController.java and ui/MessagesController.java.
- Navigation and motion in navigation/ViewController.java and util/FlowListAnimator.java.
- Theme handling in theme/ThemeManager.java and theme/ThemedColorAnimator.java.
- Client and account lifecycle in telegram/Tdlib.java, telegram/TdlibAccount.java and telegram/TdlibManager.java.
- Notifications in telegram/TdlibNotificationManager.java. Local settings in unsorted/Settings.java.
