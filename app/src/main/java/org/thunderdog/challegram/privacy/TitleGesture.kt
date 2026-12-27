package org.thunderdog.challegram.privacy

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.TextView
import org.thunderdog.challegram.navigation.ToggleHeaderView2

/** Captures only a valid title touch sequence; short taps preserve the original click. */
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
  private var pressedTitle: View? = null
  private var captured = false
  private val activate = Runnable {
    val controller = target
    if (controller != null && hold.fire(SystemClock.uptimeMillis())) {
      // Retain ownership until UP/CANCEL, even after navigation starts.
      val title = pressedTitle
      target = null
      pressedTitle = null
      if (title?.isShown == true && header.isShown && header.hasWindowFocus() &&
        controller.canOpenPrivateSpace()) controller.openPrivateSpace()
    }
  }

  private fun abortPending() {
    header.removeCallbacks(activate)
    hold.cancel()
    target = null
    pressedTitle = null
  }

  fun cancel() {
    abortPending()
    captured = false
  }

  fun observe(event: MotionEvent, controller: Target?, title: View?): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        cancel()
        if (controller == null || title == null || !header.isShown || !header.hasWindowFocus() ||
          !title.isShown || !controller.canOpenPrivateSpace()) return false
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
            // Vertical gravity can move the text within the title view.
            val left = minOf(layout.getLineLeft(0), layout.getLineRight(0))
            val right = maxOf(layout.getLineLeft(0), layout.getLineRight(0))
            if (localX !in left..right) return false
          }
          is ToggleHeaderView2 -> {
            val left = title.paddingLeft.toFloat()
            if (tx !in left..(left + title.titleWidth) || ty !in title.height*.15f..title.height*.9f) return false
          }
          else -> return false
        }
        captured = true
        target = controller
        pressedTitle = title
        hold.down(event.downTime)
        val handler = header.handler
        if (handler == null || !handler.postAtTime(activate, event.downTime + TitleHold.DELAY)) {
          cancel()
          return false
        }
        return true
      }
      else -> {
        if (!captured) return false
        val pending = target
        if (pending != null) {
          val dx = event.rawX - x
          val dy = event.rawY - y
          if (pending !== controller || pressedTitle !== title || event.pointerCount != 1 ||
            dx*dx + dy*dy > slop*slop) {
            abortPending()
          } else if (event.actionMasked == MotionEvent.ACTION_UP) {
            val click = pressedTitle
            val open = hold.fire(event.eventTime)
            abortPending()
            captured = false
            if (pending.canOpenPrivateSpace() && header.hasWindowFocus()) {
              if (open) pending.openPrivateSpace()
              else if (event.eventTime - event.downTime < TitleHold.DELAY) click?.performClick()
            }
            return true
          } else if (event.actionMasked != MotionEvent.ACTION_MOVE) abortPending()
        }
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) cancel()
        return true
      }
    }
  }
}
