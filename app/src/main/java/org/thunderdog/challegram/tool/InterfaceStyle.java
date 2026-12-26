package org.thunderdog.challegram.tool;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Build;
import android.view.View;

import me.vkryl.core.ColorUtils;

/** Shared metrics for custom-drawn surfaces. Dimensions are in dp, timings in ms. */
public final class InterfaceStyle {
  private InterfaceStyle () { }

  public static final int GUTTER = 14;
  public static final int GAP = 12;
  public static final int TITLE = 19;
  public static final int ENTER = 260;
  public static final int EXIT = 215;
  public static final int FADE = 120;

  public static void drawIconTile (Canvas c, float cx, float cy, int color) {
    float r = Screen.dp(18f);
    float corner = Screen.dp(12f);
    RectF rect = Paints.getRectF();
    rect.set(cx - r, cy - r, cx + r, cy + r);
    c.drawRoundRect(rect, corner, corner, Paints.fillingPaint(ColorUtils.alphaColor(.10f, color)));
  }

  // A vote while dragging or flinging. Android retains control of refresh rate and power policy.
  public static void scrolling (View view, boolean active) {
    if (Build.VERSION.SDK_INT >= 35) {
      view.setRequestedFrameRate(active ? View.REQUESTED_FRAME_RATE_CATEGORY_HIGH : View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT);
    }
  }
}
