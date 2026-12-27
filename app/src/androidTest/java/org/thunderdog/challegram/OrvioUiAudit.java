package org.thunderdog.challegram;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.LinearLayout;

import androidx.collection.LongSparseArray;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.ui.IntroController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SettingsThemeController;
import org.thunderdog.challegram.util.text.Letters;
import org.thunderdog.challegram.widget.BetterChatView;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;

/** Test APK only. Disposable, offline emulator with the startup-smoke fixture, no Telegram account. */
public final class OrvioUiAudit extends Instrumentation {
  private MainActivity activity;
  private Tdlib tdlib;

  @Override public void onCreate(Bundle arguments) {
    super.onCreate(arguments);
    start();
  }

  private static void require(boolean pass, String stage) {
    if (!pass) throw new AssertionError(stage);
  }

  private void capture(String name) throws Exception {
    SystemClock.sleep(2200);
    runOnMainSync(() -> require(activity.hasWindowFocus(), "obscured screen"));
    try (InputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(
        getUiAutomation().executeShellCommand("screencap -p /data/local/tmp/" + name + ".png"))) {
      while (stream.read() != -1) { /* Wait for the command. */ }
    }
    Bundle progress = new Bundle();
    progress.putString("screen", name);
    sendStatus(0, progress);
  }

  private void dismissWarning() {
    // The alert is a separate window. Accessibility can still point at the activity.
    runOnMainSync(() -> {
      for (View root : WindowInspector.getGlobalWindowViews()) {
        View ok = root.findViewById(android.R.id.button1);
        android.widget.TextView message = root.findViewById(android.R.id.message);
        if (ok != null && message != null && message.getText().toString().contains("Telegram X")) {
          require(ok.performClick(), "dismiss notice");
        }
      }
    });
  }

  private void night(boolean enabled) {
    runOnMainSync(() -> ThemeManager.instance().setInNightMode(enabled, true));
    SystemClock.sleep(1500);
    runOnMainSync(() -> require(ThemeManager.instance().isCurrentThemeDark() == enabled, "theme switch"));
  }

  private void show(ViewController<?> controller) {
    require(activity.navigation().navigateTo(controller), "navigation");
  }

  private void settings(int mode) {
    SettingsThemeController controller = new SettingsThemeController(activity, tdlib);
    controller.setArguments(new SettingsThemeController.Args(mode));
    show(controller);
  }

  // The localized chat demo can be empty before login. Populate the existing
  // preview adapter in memory only. No send, account or database operations.
  private void fillPreview() {
    MessagesController preview = (MessagesController) activity.navigation().getCurrentStackItem();
    MessagesManager manager = preview.getManager();
    if (manager.getAdapter().getMessageCount() > 0) return;
    LongSparseArray<TdApi.User> people = new LongSparseArray<>();
    people.put(7L, TD.newFakeUser(7L, "Алиса", "Миронова"));
    manager.setDemoParticipants(people, false);
    String[] lines = {
      "Привет! Завтра идём в галерею?", "Да, выставка открывается в десять.",
      "Я возьму билеты на утренний сеанс.", "Здорово! Встретимся у главного входа?",
      "Давай. Рядом есть маленькая кофейня, можем зайти туда по пути.",
      "North Coffee?", "Да, она самая ☕", "Тогда в 9:30 у кофейни.", "До завтра!"
    };
    boolean[] outgoing = {false, true, true, false, true, false, true, false, true};
    ArrayList<TGMessage> items = new ArrayList<>();
    TGMessage previous = null;
    int start = (int) (System.currentTimeMillis() / 1000L) - 600;
    for (int i = 0; i < lines.length; i++) {
      TdApi.Message msg = new TdApi.Message();
      msg.id = 100 + i;
      msg.date = start + i * 45;
      msg.isOutgoing = outgoing[i];
      msg.senderId = msg.isOutgoing ? tdlib.mySender() : new TdApi.MessageSenderUser(7L);
      msg.content = new TdApi.MessageText(new TdApi.FormattedText(lines[i], new TdApi.TextEntity[0]), null, null);
      TGMessage current = TGMessage.valueOf(manager, msg);
      current.mergeWith(previous, i == lines.length - 1);
      current.prepareLayout();
      items.add(0, current);
      previous = current;
    }
    manager.getAdapter().resetMessages(items);
    preview.getMessagesView().scrollToPosition(0);
  }

  @Override public void onStart() {
    Bundle result = new Bundle();
    try {
      Context target = getTargetContext();
      require(Settings.Global.getInt(target.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1, "offline");
      File vault = new File(target.getNoBackupFilesDir(), "telegram-api.v1");
      byte[] encrypted = Files.readAllBytes(vault.toPath());
      require(encrypted.length == 67 && !new String(encrypted, java.nio.charset.StandardCharsets.ISO_8859_1)
        .contains("abcdabcdabcdabcdabcdabcdabcdabcd"), "encrypted storage");
      ActivityMonitor monitor = addMonitor(MainActivity.class.getName(), null, false);
      target.startActivity(new Intent(target, ApiSetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      activity = (MainActivity) waitForMonitorWithTimeout(monitor, 45000);
      require(activity != null, "main activity");
      SystemClock.sleep(5000);
      runOnMainSync(() -> {
        ViewController<?> root = activity.navigation().getCurrentStackItem();
        require(root instanceof IntroController, "unauthorized intro");
        tdlib = root.tdlib();
      });
      dismissWarning();
      SystemClock.sleep(1000);
      night(true);
      capture("welcome-dark");
      night(false);
      runOnMainSync(() -> settings(SettingsThemeController.MODE_INTERFACE_OPTIONS));
      capture("settings-light");
      night(true);
      capture("settings-dark");
      runOnMainSync(() -> settings(SettingsThemeController.MODE_THEMES));
      capture("appearance-dark");
      night(false);
      runOnMainSync(() -> show(new Rows(activity, tdlib)));
      capture("sample-rows-light");
      night(true);
      runOnMainSync(() -> {
        tdlib.settings().setChatStyle(ThemeManager.CHAT_STYLE_BUBBLES);
        MessagesController preview = new MessagesController(activity, tdlib);
        preview.setArguments(new MessagesController.Arguments(MessagesController.PREVIEW_MODE_FONT_SIZE, null, null));
        show(preview);
      });
      SystemClock.sleep(2800);
      runOnMainSync(this::fillPreview);
      capture("preview-dark");
      night(false);
      capture("preview-light");
      runOnMainSync(() -> {
        MessagesController preview = (MessagesController) activity.navigation().getCurrentStackItem();
        require(preview.getManager().getAdapter().getMessageCount() > 0 &&
          preview.getMessagesView().getChildCount() > 1, "visible preview messages");
      });
      BrandChecks.checkAll(this);
      result.putString("branding", "passed");
      PrivacyChecks.checkAll(this, activity, tdlib);
      result.putString("privacy", "passed");
      // Match the synthetic smoke fixture before damaging only its temporary vault.
      ApiCredentials credentials = ApiSession.credentials();
      require(credentials != null && credentials.id == 123456 &&
        credentials.hash.equals("abcdabcdabcdabcdabcdabcdabcdabcd"), "fixture only");
      Files.write(vault.toPath(), new byte[encrypted.length]);
      result.putString("audit", "passed");
      finish(Activity.RESULT_OK, result);
    } catch (Throwable failure) {
      result.putString("audit", failure.getClass().getSimpleName() + " at " + failure.getStackTrace()[0]);
      finish(Activity.RESULT_CANCELED, result);
    }
  }

  // Production search/contact/call rows in a test-only controller, never a simulated account.
  private static final class Rows extends ViewController<Void> {
    Rows(Context context, Tdlib tdlib) { super(context, tdlib); }
    @Override public int getId() { return R.id.controller_chats; }
    @Override public CharSequence getName() { return "Пример списка"; }
    @Override protected View onCreateView(Context context) {
      LinearLayout rows = new LinearLayout(context);
      rows.setOrientation(LinearLayout.VERTICAL);
      rows.setBackgroundColor(Theme.fillingColor());
      String[][] data = {
        {"АМ", "Алиса Миронова", "Встретимся у входа в 18:30?", "16:42"},
        {"ST", "Studio North", "The new layout is ready", "15:07"},
        {"СД", "Семейные дела", "Илья: Уже в пути ☀️", "14:20"},
        {"ПК", "Павел Ким", "Отправил фотографии", "12:05"},
        {"ЛК", "Литературный клуб", "Обсуждаем новую главу в пятницу", "11:32"},
        {"МВ", "Мария Волкова", "Спасибо! До завтра", "09:58"},
        {"أ", "أصدقاء", "أراك غدًا", "09:04"}
      };
      for (int i = 0; i < data.length; i++) {
        String[] row = data[i];
        BetterChatView view = new BetterChatView(context, tdlib());
        view.setTitle(row[1]);
        view.setSubtitle(row[2]);
        view.setTime(row[3]);
        view.setAvatar(null, new AvatarPlaceholder.Metadata(tdlib().accentColor(i), new Letters(row[0])));
        view.setUnreadCount(i == 0 ? 2 : i == 2 ? 12 : 0, i == 2, false);
        rows.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(72f));
      }
      return rows;
    }
  }
}
