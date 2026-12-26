package org.thunderdog.challegram.tool;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Build;
import android.view.View;

import me.vkryl.core.ColorUtils;

/** Shared metrics for custom-drawn surfaces. Dimensions are in dp, timings in ms. */
public final class InterfaceStyle {
  private InterfaceStyle () { }

  public static final int GUTTER = 16;
  public static final int GAP = 12;
  public static final int INSET = 20;
  public static final int TOUCH = 48;
  public static final int SECTION = 40;
  public static final int ICON = 24;
  public static final int AVATAR = 48;
  public static final int ROW_TEXT = GUTTER + AVATAR + GAP;
  public static final int SETTING_TEXT = 68;
  public static final int ACTION_RADIUS = 16;
  public static final int FIELD_RADIUS = 15;
  public static final int DISPLAY = 30;
  public static final int TITLE = 18;
  public static final int BODY = 16;
  public static final int COMPOSER = 17;
  public static final int BUBBLE_INSET = 10;
  public static final int GROUP_GAP = 4;
  public static final int KEYBOARD = 210;
  public static final int META = 14;
  public static final int CAPTION = 13;
  public static final int SHEET_IN = 224;
  public static final int SHEET_OUT = 184;
  public static final int ENTER = 238;
  public static final int EXIT = 196;
  public static final int FADE = 112;

  public static void drawIconTile (Canvas c, float cx, float cy, int color) {
    float r = Screen.dp(17f);
    float corner = Screen.dp(10f);
    RectF rect = Paints.getRectF();
    rect.set(cx - r, cy - r, cx + r, cy + r);
    c.drawRoundRect(rect, corner, corner, Paints.fillingPaint(ColorUtils.alphaColor(.095f, color)));
  }

  // Canvas and fixed-height rows have a finite line box. Flexible layouts use sp directly.
  public static float typeSize (View view, int dp, float maxScale) {
    float scale = view.getResources().getConfiguration().fontScale;
    return Screen.dp(dp * Math.max(.9f, Math.min(scale, maxScale)));
  }

  public static long motion (long duration) {
    if (Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) return 0;
    return org.thunderdog.challegram.unsorted.Settings.instance().needReduceMotion()
      ? Math.min(FADE, duration) : duration;
  }

  // A vote while dragging or flinging. Android retains control of refresh rate and power policy.
  public static void scrolling (View view, boolean active) {
    if (Build.VERSION.SDK_INT >= 35) {
      view.setRequestedFrameRate(active ? View.REQUESTED_FRAME_RATE_CATEGORY_HIGH : View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT);
    }
  }
}
