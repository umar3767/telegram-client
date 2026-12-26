package org.thunderdog.challegram

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.animation.DecelerateInterpolator
import org.thunderdog.challegram.tool.InterfaceStyle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** No BaseActivity here: its onCreate opens the current TDLib account. */
class ApiSetupActivity : Activity() {
  private val scope = MainScope()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    if (ApiSession.credentials() != null) {
      openClient()
      return
    }
    setContentView(R.layout.api_setup)
    val form = findViewById<View>(R.id.api_form)
    form.visibility = View.INVISIBLE
    val dp = resources.displayMetrics.density
    form.addOnLayoutChangeListener { view, left, _, right, _, _, _, _, _ ->
      val gutter = maxOf((24 * dp).toInt(), (right - left - (460 * dp).toInt()) / 2)
      if (view.paddingLeft != gutter) view.setPadding(gutter, view.paddingTop, gutter, view.paddingBottom)
    }
    val id = findViewById<EditText>(R.id.api_id)
    val hash = findViewById<EditText>(R.id.api_hash)
    val error = findViewById<TextView>(R.id.api_error)
    val save = findViewById<Button>(R.id.api_save)
    hash.setOnEditorActionListener { _, action, _ ->
      if (action == EditorInfo.IME_ACTION_DONE && save.isEnabled) save.performClick() else false
    }
    save.setOnClickListener {
      val pair = ApiCredentials.parse(id.text.toString(), hash.text.toString())
      if (pair == null) {
        error.visibility = View.VISIBLE
        error.setText(R.string.api_invalid)
        error.post { error.requestRectangleOnScreen(android.graphics.Rect(0, 0, error.width, error.height)) }
      } else {
        hash.text.clear()
        ApiSession.save(applicationContext, pair)
      }
    }
    scope.launch {
      ApiSession.state.collect { state ->
        if (state == ApiSession.State.READY) {
          openClient()
          return@collect
        }
        if (state == ApiSession.State.LOADING) return@collect
        if (form.visibility != View.VISIBLE) {
          form.visibility = View.VISIBLE
          if (android.os.Build.VERSION.SDK_INT >= 26 && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            form.alpha = 0f
            form.translationY = 8 * dp
            form.animate().alpha(1f).translationY(0f).setDuration(InterfaceStyle.ENTER.toLong())
              .setInterpolator(DecelerateInterpolator()).start()
          }
        }
        save.isEnabled = state != ApiSession.State.SAVING
        save.setText(if (save.isEnabled) R.string.api_continue else R.string.api_saving)
        error.text = when (state) {
          ApiSession.State.REJECTED -> getString(R.string.api_rejected)
          ApiSession.State.STORAGE_ERROR -> getString(R.string.api_storage_error)
          else -> ""
        }
        error.visibility = if (error.text.isEmpty()) View.GONE else View.VISIBLE
      }
    }
  }

  private fun openClient() {
    // Use a fixed, internal destination. Do not forward arbitrary task flags or components.
    val next = Intent(this@ApiSetupActivity, MainActivity::class.java)
    if (intent.action in listOf(Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
      next.action = intent.action
      next.setDataAndType(intent.data, intent.type)
      next.clipData = intent.clipData
      intent.extras?.let { next.putExtras(it) }
    } else {
      next.action = Intent.ACTION_MAIN
    }
    startActivity(next)
    finish()
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }
}
