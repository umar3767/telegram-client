package org.thunderdog.challegram.privacy;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.data.TGFoundChat;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.widget.BetterChatView;

public final class PrivateController extends ViewController<Void> {
  public final long owner;
  private long[] ids;
  private TextView notice;
  private RecyclerView list;
  private SettingView settings;

  PrivateController(Context context, Tdlib tdlib, long owner) {
    super(context, tdlib);
    this.owner = owner;
  }

  @Override public int getId() { return R.id.controller_privateSpace; }
  @Override public CharSequence getName() { return context.getString(R.string.space_title); }
  @Override protected int getBackButton() { return BackHeaderButton.TYPE_BACK; }
  @Override public boolean shouldDisallowScreenshots() { return true; }

  @Override protected View onCreateView(Context context) {
    LinearLayout root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(Theme.fillingColor());
    settings = new SettingView(context, tdlib);
    settings.setType(SettingView.TYPE_SETTING);
    settings.setIcon(R.drawable.baseline_lock_24);
    settings.setName(context.getString(R.string.space_protection));
    settings.setOnClickListener(v -> PrivateAccess.settings(this));
    root.addView(settings, -1, Screen.dp(60));
    notice = new TextView(context);
    notice.setTextSize(14);
    notice.setTextColor(Theme.textDecentColor());
    int pad = Screen.dp(20);
    notice.setPadding(pad, pad / 2, pad, pad);
    root.addView(notice, -1, -2);
    list = new RecyclerView(context);
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setPadding(0, 0, 0, Screen.dp(48));
    list.setClipToPadding(false);
    root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    ids = PrivateAccess.ids(owner);
    list.setAdapter(new Rows());
    refresh();
    return root;
  }

  public void refresh() {
    if (isDestroyed() || notice == null) return;
    boolean pin = PrivateAccess.pinEnabled(owner);
    settings.setData(pin ? context.getString(R.string.space_pin_on) : context.getString(R.string.space_pin_off));
    notice.setText(context.getString(R.string.space_notice,
      pin ? "" : context.getString(R.string.space_no_pin),
      context.getString(ids.length == 0 ? R.string.space_add : R.string.space_restore)));
  }

  @Override public void onFocus() {
    super.onFocus();
    if (list != null) list.getAdapter().notifyItemRangeChanged(0, ids.length);
  }

  @Override public void destroy() {
    PrivateAccess.close(this);
    if (list != null) list.setAdapter(null);
    super.destroy();
  }

  private final class Row extends RecyclerView.ViewHolder {
    final BetterChatView view;
    long id;
    Row(BetterChatView view) {
      super(view);
      this.view = view;
      view.setLayoutParams(new RecyclerView.LayoutParams(-1, Screen.dp(72)));
      view.setOnClickListener(v -> {
        if (isFocused() && PrivateAccess.allowed(tdlib, id))
          tdlib.ui().openChat(PrivateController.this, id, null);
      });
      view.setOnLongClickListener(v -> {
        final long chatId = id;
        showOptions(null, new int[]{R.id.btn_privateSpace, R.id.btn_cancel},
          new String[]{context.getString(R.string.space_return), context.getString(android.R.string.cancel)}, null,
          new int[]{R.drawable.baseline_unarchive_24, R.drawable.baseline_cancel_24}, (item, action) -> {
            if (action == R.id.btn_privateSpace) PrivateAccess.move(PrivateController.this, chatId, false);
            return true;
          });
        return true;
      });
    }
    void bind(TdApi.Chat chat) {
      if (isDestroyed() || chat == null || id != chat.id) return;
      view.setChat(new TGFoundChat(tdlib, null, chat, false, null));
      view.setPreviewChatId(null, 0, null);
    }
  }

  private final class Rows extends RecyclerView.Adapter<Row> {
    @Override public int getItemCount() { return ids.length; }
    @Override public Row onCreateViewHolder(ViewGroup parent, int type) {
      return new Row(new BetterChatView(parent.getContext(), tdlib));
    }
    @Override public void onBindViewHolder(Row row, int index) {
      row.id = ids[index];
      row.view.setChat(null);
      row.view.setTitle(context.getString(R.string.space_missing));
      row.view.setSubtitle("");
      row.view.setUnreadCount(0, false, false);
      TdApi.Chat chat = tdlib.chat(row.id);
      if (chat != null) row.bind(chat);
      else {
        row.view.setAvatar(null, new org.thunderdog.challegram.data.AvatarPlaceholder.Metadata());
        row.view.setEmojiStatus(null);
        tdlib.chat(row.id, loaded -> runOnUiThreadOptional(() -> row.bind(loaded)));
      }
    }
    @Override public void onViewAttachedToWindow(Row row) { row.view.attach(); }
    @Override public void onViewDetachedFromWindow(Row row) { row.view.detach(); }
    @Override public void onViewRecycled(Row row) { row.id = 0; row.view.setChat(null); }
  }
}
