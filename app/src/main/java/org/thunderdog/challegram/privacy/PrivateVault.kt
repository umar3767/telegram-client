package org.thunderdog.challegram.privacy

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** IO dispatcher only for load/change. Published snapshots are safe for TDLib and UI threads. */
internal object PrivateVault {
  private const val ALIAS = "orvio.local.space.1"
  private val accounts = ConcurrentHashMap<Long, SpaceState>()
  private val broken = ConcurrentHashMap.newKeySet<String>()
  private val damagedOwners = ConcurrentHashMap<Long, Boolean>()
  private val empty = SpaceState()
  private lateinit var folder: File
  @Volatile private var ready = false
  private fun fileName(owner: Long) = android.util.Base64.encodeToString(
    MessageDigest.getInstance("SHA-256").digest(owner.toString().toByteArray()), 11)
  private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
  private fun generate(): SecretKey {
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
    return generator.generateKey()
  }
  @Synchronized fun load(context: Context) {
    ready = false
    accounts.clear()
    broken.clear()
    damagedOwners.clear()
    try {
      folder = File(context.noBackupFilesDir, "local-space")
      if (!folder.isDirectory && !folder.mkdirs()) return
      val files = folder.list() ?: return
      for (name in files.map { it.removeSuffix(".bak").removeSuffix(".new") }.distinct()) {
        try {
          val bytes = AtomicFile(File(folder, name)).readFully()
          val cipher = Cipher.getInstance("AES/GCM/NoPadding")
          cipher.init(Cipher.DECRYPT_MODE, store().getKey(ALIAS, null), GCMParameterSpec(128, bytes, 0, 12))
          cipher.updateAAD(name.toByteArray())
          val plain = cipher.doFinal(bytes, 12, bytes.size - 12)
          val owner = java.nio.ByteBuffer.wrap(plain).getLong(4)
          require(fileName(owner) == name)
          accounts[owner] = SpaceState.decode(plain, owner)
        } catch (_: Exception) {
          broken.add(name)
        }
      }
      ready = true
    } catch (_: Exception) { /* Remain closed, including notifications. */ }
  }

  fun state(owner: Long): SpaceState? {
    if (!ready || owner == 0L && (accounts.isNotEmpty() || broken.isNotEmpty())) return null
    // Avoid hashing the account id for every row when any record is damaged.
    if (broken.isNotEmpty() && damagedOwners.computeIfAbsent(owner) { fileName(it) in broken }) return null
    return accounts[owner] ?: empty
  }

  @Synchronized fun change(owner: Long, original: SpaceState, transform: (SpaceState) -> SpaceState): SpaceState {
    require(owner != 0L && state(owner) === original)
    val next = transform(original)
    val name = fileName(owner)
    val file = AtomicFile(File(folder, name))
    val key = store().getKey(ALIAS, null) as? SecretKey ?: run {
      check(accounts.isEmpty() && broken.isEmpty())
      generate()
    }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key)
    cipher.updateAAD(name.toByteArray())
    val encrypted = cipher.iv + cipher.doFinal(next.encode(owner))
    val output = file.startWrite()
    try {
      output.write(encrypted)
      file.finishWrite(output)
    } catch (e: Exception) {
      file.failWrite(output)
      throw e
    }
    check(file.readFully().contentEquals(encrypted))
    accounts[owner] = next
    return next
  }
}
