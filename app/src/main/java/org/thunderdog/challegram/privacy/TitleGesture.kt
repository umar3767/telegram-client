package org.thunderdog.challegram.privacy

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.TextView
import org.thunderdog.challegram.navigation.ToggleHeaderView2


/** Observes the actual text bounds. Existing title taps and other toolbar controls keep their handlers. */
class TitleGesture(private val header: View) {
  private val hold = TitleHold()
  private val slop = ViewConfiguration.get(header.context).scaledTouchSlop
  private var x = 0f
  private var y = 0f
  interface Target {
    fun canOpenPrivateSpace(): Boolean
    fun openPrivateSpace()
  }
  private var target: Target? = null
  private val activate = Runnable {
    val controller = target
    target = null
    if (controller != null && hold.fire(SystemClock.uptimeMillis()) && header.hasWindowFocus() &&
      controller.canOpenPrivateSpace()) controller.openPrivateSpace()
  }
  fun cancel() {
    header.removeCallbacks(activate)
    hold.cancel()
    target = null
  }

  fun observe(event: MotionEvent, controller: Target?, title: View?): Boolean {
    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
      cancel()
      if (controller == null || title == null || !title.isShown || !controller.canOpenPrivateSpace()) return false
      x = event.rawX
      y = event.rawY
      val pos = IntArray(2)
      title.getLocationOnScreen(pos)
      val tx = x - pos[0]
      val ty = y - pos[1]
      if (ty < 0 || ty > title.height || tx < 0 || tx > title.width) return false
      when (title) {
        is TextView -> {
          val layout = title.layout ?: return false
          val localX = tx - title.totalPaddingLeft + title.scrollX
          val localY = ty - title.totalPaddingTop
          if (localX !in layout.getLineLeft(0)..layout.getLineRight(0) ||
            localY !in 0f..layout.height.toFloat()) return false
        }
        is ToggleHeaderView2 -> if (tx > title.titleWidth || ty !in title.height*.2f..title.height*.8f) return false
        else -> return false
      }
      target = controller
      hold.down(event.downTime)
      header.handler.postAtTime(activate, event.downTime + TitleHold.DELAY)
    } else if (target != null) {
      val dx = event.rawX - x
      val dy = event.rawY - y
      if (target !== controller || event.pointerCount != 1 || dx*dx + dy*dy > slop*slop) {
        cancel()
      } else if (event.actionMasked == MotionEvent.ACTION_UP) {
        if (hold.fire(event.eventTime) && controller != null && controller.canOpenPrivateSpace()) controller.openPrivateSpace()
        cancel()
      } else if (event.actionMasked != MotionEvent.ACTION_MOVE) cancel()
    }
    return target != null
  }
}
