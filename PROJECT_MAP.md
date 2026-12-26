# Orvio source map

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

## Orvio interface

- App identity defaults live in `local.properties.sample`. The launcher uses `app/src/main/res/drawable/orvio_{mark,symbol}.xml` and the adaptive icons in `app/src/sinceOreo`.
- Before TDLib starts, `ApiSetupActivity.kt` uses `app/src/main/res/layout/api_setup.xml`, `values*/orvio.xml` and the field and action drawables. In the client, the built-in palettes are `app/src/main/other/themes/{Classic,Night Blue}.tgx-theme`. Run `python3 scripts/check-design.py` for text contrast.
- Inside the Java package above, `tool/InterfaceStyle.java` holds shared metrics, icon rendering and the API 35 scroll hint. See `v/{Custom,Messages}RecyclerView.java`, `navigation/NavigationController.java` and `mediaview/MediaViewController.java` for motion.
- Entry and navigation use `ui/{Intro,Phone,Main}Controller.java` and `navigation/ViewPagerTopView.java`. List rows use `component/dialogs/ChatView.java` and `data/TGChat.java`. Message entry uses `component/chat/InputView.java` and `widget/SendButton.java`.
- Shared headers and menus live in `navigation/{HeaderView,DoubleHeaderView,ComplexHeaderView,DrawerHeaderView,DrawerItemView,OptionsLayout}.java`. Other shared states use `component/base/SettingView.java` and `widget/{EmptySmartView,EmptyTextView,NetworkStatusBarView}.java`.

## Design refinement and signing

- [DESIGN_AUDIT.md](DESIGN_AUDIT.md) records the references, visual roles, metrics, coverage and limitations. Shared settings are in `ui/{SettingHolder,SettingsAdapter}.java` and `component/base/{SettingView,TogglerView}.java`. Conversations use `data/TGMessage.java`, `component/chat/ReplyComponent.java`, `widget/{EmojiLayout,KeyboardFrameLayout}.java` and `component/attach/MediaLayout.java`.
- `.github/workflows/foundation.yml` builds a non-debuggable candidate with `-PorvioCandidate=true`, checks `scripts/check-debug-apk.sh --candidate` and runs `scripts/emulator-smoke.sh` with `scripts/startup-smoke.py`. The test APK contains `app/src/androidTest/java/org/thunderdog/challegram/OrvioUiAudit.java`. It uses synthetic credentials on a disposable offline emulator, exercises native controllers and tests recovery from damaged encrypted settings.
- [SIGNING_PHONE.md](SIGNING_PHONE.md) describes owner setup. Keep the private key out of Gradle, the source tree, logs, screenshots and published files.
- `.github/workflows/orvio-sign.yml` pins a successful source run, commit and APK SHA-256. The workflow references the four Android secrets only in the signing step under `orvio-signing`. Repository-level secrets remain accessible to other authorized workflows. Separate jobs run the signed APK, reinstall it with retained settings, then publish and verify a public download. The workflow is triggered via `.github/orvio-sign-request.md` in `design-refinement`. The request file contains no secrets.
