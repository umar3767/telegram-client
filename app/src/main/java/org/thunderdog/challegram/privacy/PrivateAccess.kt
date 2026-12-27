package org.thunderdog.challegram.privacy

import android.app.AlertDialog
import android.content.DialogInterface
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputFilter
import android.text.InputType
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.thunderdog.challegram.R
import org.thunderdog.challegram.BaseActivity
import org.thunderdog.challegram.BaseApplication
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.ui.MainController
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Only a live foreground controller can authorize entry. Nothing is saved to a Bundle. */
object PrivateAccess {
  @Volatile private var session = java.lang.ref.WeakReference<PrivateController>(null)
  private var active: PrivateController?
    get() = session.get()
    set(value) { session = java.lang.ref.WeakReference(value) }
  private var generation = 0L
  private var prompt: AlertDialog? = null
  private var cancellation: CancellationSignal? = null

  @JvmStatic fun ids(owner: Long) = PrivateVault.state(owner)?.chats?.toLongArray() ?: LongArray(0)
  @JvmStatic fun pinEnabled(owner: Long) = PrivateVault.state(owner)?.hasPin == true
  @JvmStatic fun secure(activity: BaseActivity?) = activity != null && active?.context() === activity
  @JvmStatic fun allowed(td: Tdlib, id: Long): Boolean {
    if (PrivateChats.visible(td, id)) return true
    val session = active ?: return false
    return session.tdlib() === td && session.owner == PrivateChats.owner(td) &&
      !session.isDestroyed && UI.isResumed() && PrivateVault.state(session.owner)?.chats?.contains(id) == true
  }
  @JvmStatic fun close(controller: PrivateController) {
    if (active === controller) {
      active = null
      generation++
      controller.context().checkDisallowScreenshots()
    }
  }
  @JvmStatic fun lock(activity: BaseActivity) {
    generation++
    cancellation?.cancel()
    cancellation = null
    prompt?.dismiss()
    prompt = null
    if (!secure(activity)) return
    val controller = active ?: return
    active = null
    val nav = activity.navigation()
    // Keep the old window secure until every private child has been detached.
    if (nav.isAnimating || nav.isDestroyed || activity.isFinishing || activity.isWindowPopupShowing || !controller.tdlib().isAuthorized) {
      activity.window.decorView.visibility = android.view.View.INVISIBLE
      activity.finish()
    } else {
      nav.setController(MainController(activity, controller.tdlib()))
      activity.checkDisallowScreenshots()
    }
  }

  private class Request(val source: ViewController<*>) {
    val token = ++generation
    val td = source.tdlib()
    val owner = PrivateChats.owner(td)
    val activity = source.context()
    fun valid() = token == generation && owner != 0L && owner == PrivateChats.owner(td) &&
      !source.isDestroyed && td.isAuthorized && UI.isResumed() && !activity.isFinishing && !activity.isDestroyed &&
      activity.navigation().currentStackItem === source && td.context().current() === td
    fun error(text: String = activity.getString(R.string.space_error)) {
      if (token == generation) Toast.makeText(activity, text, Toast.LENGTH_LONG).show()
    }
    fun update(state: SpaceState, transform: (SpaceState) -> SpaceState, done: (SpaceState) -> Unit) {
      if (!valid()) return
      BaseApplication.scope.launch {
        val next = withContext(Dispatchers.IO) {
          try { PrivateVault.change(owner, state, transform) } catch (_: Exception) { null }
        }
        if (next == null) error() else if (valid()) done(next)
      }
    }

    fun dialog(builder: AlertDialog.Builder): AlertDialog {
      val dialog = builder.create()
      dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
      dialog.setOnDismissListener { if (prompt === dialog) prompt = null }
      prompt = dialog
      dialog.show()
      activity.modifyAlert(dialog, null)
      return dialog
    }

    fun pin(title: String, submit: (CharArray) -> Unit) {
      if (!valid()) return
      val input = EditText(activity).apply {
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        filters = arrayOf(InputFilter.LengthFilter(12))
        isSaveEnabled = false
        if (Build.VERSION.SDK_INT >= 26) {
          importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
          imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        setSingleLine()
      }
      val d = dialog(AlertDialog.Builder(activity).setTitle(title).setMessage(activity.getString(R.string.space_length))
        .setView(input).setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, null))
      d.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
        val pin = CharArray(input.length())
        android.text.TextUtils.getChars(input.text, 0, pin.size, pin, 0)
        input.text.clear()
        if (pin.size < 6 || pin.any { it !in '0'..'9' }) {
          pin.fill('0')
          input.error = activity.getString(R.string.space_invalid)
        } else {
          d.dismiss()
          if (valid()) submit(pin) else pin.fill('0')
        }
      }
      input.requestFocus()
    }

    fun authenticate(state: SpaceState, done: (SpaceState) -> Unit) {
      if (!state.hasPin) { done(state); return }
      fun fallback() {
        if (!valid()) return
        val wait = state.retryAt - System.currentTimeMillis()
        if (wait > 0) { error(activity.getString(R.string.space_retry, (wait + 999) / 1000)); return }
        pin(activity.getString(R.string.space_unlock)) { digits ->
          update(state, {
            try { it.attempt(digits, System.currentTimeMillis()) } finally { digits.fill('0') }
          }) { if (it.retryAt == 0L) done(it) else error(activity.getString(R.string.space_wrong)) }
        }
      }
      if (state.biometric && Build.VERSION.SDK_INT >= 28)
        biometric { if (it) done(state) else fallback() }
      else fallback()
    }

    @androidx.annotation.RequiresApi(28)
    fun biometric(result: (Boolean) -> Unit) {
      BaseApplication.scope.launch {
        val cipher = withContext(Dispatchers.IO) {
          try {
            val alias = "orvio.local.biometric"
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val key = store.getKey(alias, null) as? SecretKey ?: run {
              val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
              generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true).build())
              generator.generateKey()
            }
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
          } catch (_: Exception) { null }
        }
        if (!valid()) return@launch
        if (cipher == null) { result(false); return@launch }
        val signal = CancellationSignal()
        cancellation = signal
        fun finish(ok: Boolean) {
          if (cancellation !== signal || !valid()) return
          cancellation = null
          result(ok)
        }
        try {
          val biometric = BiometricPrompt.Builder(activity).setTitle(activity.getString(R.string.space_biometric))
            .setNegativeButton(activity.getString(R.string.space_fallback), activity.mainExecutor) { _, _ -> finish(false) }.build()
          biometric.authenticate(BiometricPrompt.CryptoObject(cipher), signal, activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
              override fun onAuthenticationSucceeded(auth: BiometricPrompt.AuthenticationResult) {
                finish(auth.cryptoObject?.cipher === cipher && runCatching { cipher.doFinal(ByteArray(16)) }.isSuccess)
              }
              override fun onAuthenticationError(code: Int, message: CharSequence) {
                if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && !signal.isCanceled) finish(false)
              }
            })
        } catch (_: Exception) { finish(false) }
      }
    }
  }

  @JvmStatic fun enter(main: MainController) {
    val request = Request(main)
    if (!request.valid() || !main.canOpenPrivateSpace()) return
    val state = PrivateVault.state(request.owner) ?: return request.error()
    request.authenticate(state) {
      if (!request.valid() || !main.canOpenPrivateSpace() || PrivateVault.state(request.owner) !== it) return@authenticate
      val controller = PrivateController(request.activity, request.td, request.owner)
      active = controller
      request.activity.checkDisallowScreenshots()
      if (!request.activity.navigation().navigateTo(controller)) close(controller)
    }
  }

  @JvmStatic fun move(source: ViewController<*>, id: Long, hide: Boolean) {
    val current = source.context().navigation().currentStackItem ?: return
    if (current.tdlib() !== source.tdlib()) return
    val request = Request(current)
    if (!request.valid() || id == 0L || (!hide && active !== source)) return
    val state = PrivateVault.state(request.owner) ?: return request.error()
    if (state.chats.contains(id) == hide) return
    fun save(current: SpaceState) {
      if (!request.valid()) return
      BaseApplication.scope.launch {
        val changed = withContext(Dispatchers.IO) {
          try { PrivateVault.change(request.owner, current) { it.move(id, hide) }; true }
          catch (_: Exception) { false }
        }
        if (!changed) { request.error(); return@launch }
        val td = request.td
        if (PrivateChats.owner(td) != request.owner) return@launch
        td.notifications().onUpdateNotifications(id)
        td.context().resetBadge(true)
        val activity = request.activity
        if (activity.isFinishing || activity.isDestroyed || td.context().current() !== td) return@launch
        // Normal restore can overlap the dismissal animation of its own menu.
        // setController destroys the old private controller synchronously.
        if (activity.navigation().isAnimating) {
          if (secure(activity)) lock(activity) else activity.finish()
        } else activity.navigation().setController(MainController(activity, td))
      }
    }
    if (hide) request.authenticate(state, ::save) else save(state)
  }

  @JvmStatic fun settings(controller: PrivateController) {
    if (active !== controller) return
    val r = Request(controller)
    val state = PrivateVault.state(r.owner) ?: return r.error()
    val items = mutableListOf(if (state.hasPin) r.activity.getString(R.string.space_change) else r.activity.getString(R.string.space_set))
    if (state.hasPin) {
      items.add(r.activity.getString(R.string.space_disable))
      if (Build.VERSION.SDK_INT >= 28) items.add(if (state.biometric) r.activity.getString(R.string.space_bio_off) else r.activity.getString(R.string.space_bio_on))
    }
    val updated: (SpaceState) -> Unit = { controller.refresh() }
    r.dialog(AlertDialog.Builder(r.activity).setTitle(r.activity.getString(R.string.space_protection))
      .setItems(items.toTypedArray()) { _, index ->
        when (index) {
          0 -> r.pin(r.activity.getString(R.string.space_new)) { first ->
            r.pin(r.activity.getString(R.string.space_confirm)) { second ->
              val same = first.contentEquals(second)
              first.fill('0')
              if (!same) { second.fill('0'); r.error(r.activity.getString(R.string.space_mismatch)) }
              else r.update(state, { try { it.setPin(second) } finally { second.fill('0') } }, updated)
            }
          }
          1 -> r.update(state, { it.setPin(null) }, updated)
          2 -> if (state.biometric) r.update(state, { it.biometrics(false) }, updated)
            else if (Build.VERSION.SDK_INT >= 28) r.biometric { ok ->
              if (ok) r.update(state, { it.biometrics(true) }, updated)
              else r.error(r.activity.getString(R.string.space_bio_error))
            }
        }
      }.setNegativeButton(android.R.string.cancel, null))
  }
}
