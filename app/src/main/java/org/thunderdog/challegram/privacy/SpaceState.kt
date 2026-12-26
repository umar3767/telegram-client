package org.thunderdog.challegram.privacy

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** One immutable account snapshot. Never put a PIN or a chat title in serialized state. */
internal class SpaceState(
  val chats: Set<Long> = emptySet(),
  private val salt: ByteArray = byteArrayOf(),
  private val verifier: ByteArray = byteArrayOf(),
  val biometric: Boolean = false,
  private val failures: Int = 0,
  val retryAt: Long = 0
) {
  val hasPin get() = verifier.isNotEmpty()
  fun move(id: Long, hide: Boolean): SpaceState {
    require(id != 0L)
    return SpaceState(if (hide) chats + id else chats - id, salt, verifier, biometric, failures, retryAt)
  }
  fun biometrics(on: Boolean): SpaceState {
    require(hasPin)
    return SpaceState(chats, salt, verifier, on)
  }
  fun setPin(pin: CharArray?): SpaceState {
    if (pin == null) return SpaceState(chats)
    require(pin.size in 6..12 && pin.all { it in '0'..'9' })
    val random = ByteArray(16).also { SecureRandom().nextBytes(it) }
    return SpaceState(chats, random, derive(pin, random))
  }
  fun attempt(pin: CharArray, now: Long): SpaceState {
    require(hasPin && now >= retryAt)
    if (MessageDigest.isEqual(verifier, derive(pin, salt))) return SpaceState(chats, salt, verifier, biometric)
    val n = (failures + 1).coerceAtMost(12)
    return SpaceState(chats, salt, verifier, biometric, n, now + (1000L shl (n - 1)))
  }
  private fun derive(pin: CharArray, salt: ByteArray): ByteArray {
    // Available from API 24. The verifier is additionally protected by the Keystore.
    val spec = PBEKeySpec(pin, salt, 210000, 256)
    return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded }
    finally { spec.clearPassword() }
  }
  fun encode(owner: Long): ByteArray {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).use {
      it.writeInt(1)
      it.writeLong(owner)
      it.writeInt(chats.size)
      chats.forEach { id -> it.writeLong(id) }
      it.writeBoolean(hasPin)
      if (hasPin) {
        it.write(salt)
        it.write(verifier)
        it.writeBoolean(biometric)
        it.writeInt(failures)
        it.writeLong(retryAt)
      }
    }
    return bytes.toByteArray()
  }
  companion object {
    fun decode(bytes: ByteArray, owner: Long): SpaceState {
      val input = DataInputStream(bytes.inputStream())
      require(input.readInt() == 1 && input.readLong() == owner && owner != 0L)
      val ids = linkedSetOf<Long>()
      val count = input.readInt()
      require(count in 0..(input.available() / 8))
      repeat(count) { require(ids.add(input.readLong())) }
      require(0L !in ids)
      val state = if (!input.readBoolean()) SpaceState(ids) else {
        val salt = ByteArray(16).also(input::readFully)
        val verifier = ByteArray(32).also(input::readFully)
        val bio = input.readBoolean()
        val failures = input.readInt()
        val until = input.readLong()
        require(failures in 0..12 && until >= 0)
        SpaceState(ids, salt, verifier, bio, failures, until)
      }
      require(input.available() == 0)
      return state
    }
  }
}

internal class TitleHold {
  private var start = -1L
  fun down(now: Long) { start = now }
  fun cancel() { start = -1 }
  fun fire(now: Long): Boolean {
    if (start < 0 || now - start < DELAY) return false
    cancel()
    return true
  }
  companion object { const val DELAY = 2000L }
}
