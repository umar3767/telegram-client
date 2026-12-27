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

## PRIVACY 1819

Paths below are relative to `app/src/main/java/org/thunderdog/challegram/` unless noted.

- `ui/MainController.java`, `navigation/HeaderView.java` and `privacy/TitleGesture.kt` target the Telegram text on the main chat list. `privacy/SpaceState.kt` defines the 2000 ms threshold, local membership, versioned record and PIN retry policy.
- `ApiSession.kt` loads `privacy/PrivateVault.kt` before TDLib startup. The app uses atomic AES-GCM files in `noBackupFilesDir/local-space`, bound to account identity and production/test environment. The Android Keystore protects the local key. A damaged or unreadable record blocks visibility for its owner and is left intact.
- `privacy/PrivateAccess.kt` validates foreground, account and generation, presents PIN and biometric prompts and clears transient access. `privacy/PrivateController.java` uses the existing settings and chat rows. Chat actions live in `telegram/TdlibUi.java`. Lifecycle, navigation, saved state and screen capture guards are in `{BaseActivity,MainActivity}.java`, `navigation/NavigationController.java`, `widget/PopupLayout.java` and `ui/MessagesController.java`.
- `privacy/PrivateChats.kt` defines the common visibility predicate and derives local counters from TDLib snapshots. List and folder consumers include `telegram/TdlibChatList{,Slice}.java`, `data/TGChat.java` and `ui/{Chats,EditChatFolder,SelectChats,Main}Controller.java`. Search and suggestions use `component/dialogs/SearchManager.java`, `helper/InlineSearchContext.java`, `component/attach/MediaBottomInlineBotsController.java` and `ui/{Contacts,CallList,Share}Controller.java`.
- Check notifications, badge counts and external actions together in `telegram/Tdlib{,Manager,BadgeCounter,NotificationGroup,NotificationHelper,NotificationManager,NotificationStyle}.java`. Locked chats cannot be implicitly opened from links or notification actions. The underlying Telegram chat, folder membership and read state remain server-managed.
- JVM checks live in `app/src/test/java/org/thunderdog/challegram/privacy/PrivacyTest.kt`. Android checks are in `app/src/androidTest/java/org/thunderdog/challegram/{OrvioUiAudit.java,PrivacyChecks.kt}`. `scripts/startup-smoke.py` in signed mode installs the owner-signed 1818 baseline, saves an offline fixture, upgrades to 1819 with data retained and reinstalls it.

- 1821 gesture routing: `MainActivity.dispatchTouchEvent` calls `navigation/HeaderView.observePrivateHold` before parent dispatch; `privacy/TitleGesture.kt` owns the sequence; `ui/MainController.canOpenPrivateSpace` validates the selected pager page, foreground and overlay state. Repeated gesture test: `PrivacyChecks.kt`.

## FINAL AUDIT + BRANDING preparation
- Read `FINAL_AUDIT_BRIEF.md` for scoped final audit, branding, signing and owner acceptance requirements. Selected copper icon reference is `.agents/branding/telegram-z-icon.png` with editable source `.agents/branding/telegram-z-icon.svg`; they are design references, not runtime assets.
- Brand label in `local.properties.sample`, `app/build.gradle.kts`, first-run `app/src/main/res/values/api_setup.xml`; launcher resources in `app/src/main/res/drawable/orvio_{mark,symbol}.xml`, `app/src/main/res/mipmap-anydpi-v21/` and `app/src/sinceOreo/res/mipmap-anydpi-v26/`. APK label assertions in `scripts/check-debug-apk.sh` and smoke script where applicable. Keep stable resource identifiers, storage aliases and package.
