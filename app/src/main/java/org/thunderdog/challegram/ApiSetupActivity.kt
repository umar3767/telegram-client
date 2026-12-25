package org.thunderdog.challegram

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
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
    val id = findViewById<EditText>(R.id.api_id)
    val hash = findViewById<EditText>(R.id.api_hash)
    val error = findViewById<TextView>(R.id.api_error)
    val save = findViewById<Button>(R.id.api_save)
    save.setOnClickListener {
      val pair = ApiCredentials.parse(id.text.toString(), hash.text.toString())
      if (pair == null) {
        error.setText(R.string.api_invalid)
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
        save.isEnabled = state != ApiSession.State.LOADING && state != ApiSession.State.SAVING
        error.text = when (state) {
          ApiSession.State.REJECTED -> getString(R.string.api_rejected)
          ApiSession.State.STORAGE_ERROR -> getString(R.string.api_storage_error)
          ApiSession.State.SAVING -> getString(R.string.api_saving)
          else -> ""
        }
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
