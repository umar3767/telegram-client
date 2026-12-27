package org.thunderdog.challegram

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Called on the IO dispatcher. No plaintext fallback or backup of the key or ciphertext. */
internal class ApiVault(context: Context) {
  private val file = AtomicFile(File(context.noBackupFilesDir, "telegram-api.v1"))
  private val alias = "tgx.api.v1"

  private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

  private fun generateKey(): SecretKey {
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(KeyGenParameterSpec.Builder(alias,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .build())
    return generator.generateKey()
  }

  fun read(): ApiCredentials? {
    val bytes = try {
      file.readFully()
    } catch (_: java.io.FileNotFoundException) {
      return null
    }
    require(bytes.size in 62..71)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, store().getKey(alias, null), GCMParameterSpec(128, bytes, 0, 12))
    val pair = cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString().split(':', limit = 2)
    return requireNotNull(ApiCredentials.parse(pair[0], pair[1]))
  }

  fun save(pair: ApiCredentials) {
    val key = store().getKey(alias, null) as? SecretKey ?: generateKey()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key)
    check(cipher.iv.size == 12)
    val encrypted = cipher.doFinal("${pair.id}:${pair.hash}".encodeToByteArray())
    // Check Keystore access before replacing the last usable record.
    val verify = Cipher.getInstance("AES/GCM/NoPadding")
    verify.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, cipher.iv))
    check(verify.doFinal(encrypted).decodeToString() == "${pair.id}:${pair.hash}")
    val out = file.startWrite()
    try {
      out.write(cipher.iv)
      out.write(encrypted)
      file.finishWrite(out)
    } catch (e: Exception) {
      file.failWrite(out)
      throw e
    }
    val restored = read()
    check(restored?.id == pair.id && restored.hash == pair.hash)
  }

  fun reset() {
    file.delete()
    store().deleteEntry(alias)
  }
}
