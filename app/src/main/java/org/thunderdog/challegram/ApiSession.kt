package org.thunderdog.challegram

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.thunderdog.challegram.tool.UI

/** Process-wide, like the previous build configuration. No account or Activity references. */
object ApiSession {
  enum class State { LOADING, MISSING, STORAGE_ERROR, REJECTED, SAVING, READY }
  internal val state = MutableStateFlow(State.LOADING)
  private lateinit var vault: ApiVault
  @Volatile private var current: ApiCredentials? = null

  @JvmStatic fun credentials(): ApiCredentials? = current

  internal fun load(context: Context, onReady: () -> Unit) {
    BaseApplication.scope.launch {
      try {
        current = withContext(Dispatchers.IO) {
          org.thunderdog.challegram.privacy.PrivateVault.load(context)
          vault = ApiVault(context)
          vault.read()
        }
        state.value = if (current == null) State.MISSING else State.READY
      } catch (_: Exception) {
        state.value = State.STORAGE_ERROR
      }
      state.first { it == State.READY }
      onReady()
    }
  }

  internal fun save(context: Context, pair: ApiCredentials) {
    val previous = state.value
    if (previous == State.SAVING || previous == State.READY || previous == State.LOADING) return
    state.value = State.SAVING
    BaseApplication.scope.launch {
      try {
        withContext(Dispatchers.IO) {
          // Keep the previous ciphertext and key until the atomic replacement succeeds.
          if (previous == State.STORAGE_ERROR) vault = ApiVault(context)
          vault.save(pair)
        }
        current = pair
        state.value = State.READY
      } catch (_: Exception) {
        state.value = State.STORAGE_ERROR
      }
    }
  }

  @JvmStatic fun whenReady(action: Runnable) {
    BaseApplication.scope.launch {
      state.first { it == State.READY }
      action.run()
    }
  }

  // Android can restore MainActivity directly from Recents after process death.
  @JvmStatic fun checkRestoredActivity(activity: BaseActivity) {
    if (current != null) return
    BaseApplication.scope.launch {
      state.first { it != State.LOADING && it != State.SAVING }
      if (current == null && UI.getUiContext() === activity && !activity.isFinishing && !activity.isDestroyed) {
        activity.startActivity(Intent(activity, ApiSetupActivity::class.java))
        activity.finish()
      }
    }
  }

  /** Ignore stale failures from clients already using the previous pair. */
  @JvmStatic fun reject(pair: ApiCredentials, retry: Runnable) {
    BaseApplication.scope.launch {
      if (current === pair) {
        current = null
        state.value = State.LOADING
        val reset = withContext(Dispatchers.IO) { runCatching { vault.reset() }.isSuccess }
        state.value = if (reset) State.REJECTED else State.STORAGE_ERROR
        if (UI.isResumed()) UI.getUiContext()?.let { checkRestoredActivity(it) }
      }
      whenReady(retry)
    }
  }
}
