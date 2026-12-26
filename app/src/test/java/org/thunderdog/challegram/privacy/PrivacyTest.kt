package org.thunderdog.challegram.privacy

import org.junit.Assert.*
import org.junit.Test

class PrivacyTest {
  @Test fun boundaryAndOneShot() {
    val hold = TitleHold()
    hold.down(450)
    assertFalse(hold.fire(2449))
    assertTrue(hold.fire(2450))
    assertFalse(hold.fire(3450))
  }
  @Test fun cancelAndRestart() {
    val hold = TitleHold()
    hold.down(100)
    hold.cancel()
    assertFalse(hold.fire(2500))
    hold.down(3500)
    assertFalse(hold.fire(4000))
    hold.cancel()
    assertFalse(hold.fire(7500))
  }
  @Test fun moveRestoreAndRestart() {
    val original = SpaceState()
    val hidden = original.move(44, true).move(-202, true).move(44, true)
    assertTrue(original.chats.isEmpty())
    val restored = SpaceState.decode(hidden.encode(81), 81).move(44, false)
    assertEquals(setOf(-202L), restored.chats)
    assertEquals(2, hidden.chats.size)
  }
  @Test fun wrongAccountAndDamagedStateRejected() {
    val bytes = SpaceState().move(1, true).encode(64)
    assertTrue(runCatching { SpaceState.decode(bytes, 65) }.isFailure)
    assertTrue(runCatching { SpaceState.decode(bytes.copyOf(12), 64) }.isFailure)
    assertTrue(runCatching { SpaceState.decode(bytes + 0.toByte(), 64) }.isFailure)
    bytes[3] = 2
    assertTrue(runCatching { SpaceState.decode(bytes, 64) }.isFailure)
  }
  @Test fun pinAndRetryPersistAndBioRequiresPin() {
    val state = SpaceState().move(33, true)
    assertTrue(runCatching { state.biometrics(true) }.isFailure)
    assertTrue(runCatching { state.setPin("100".toCharArray()) }.isFailure)
    val locked = state.setPin("523157".toCharArray()).biometrics(true)
    val wrong = locked.attempt("111111".toCharArray(), 100)
    val saved = SpaceState.decode(wrong.encode(80), 80)
    assertTrue(saved.hasPin && saved.biometric && saved.retryAt > 100)
    assertTrue(runCatching { saved.attempt("523157".toCharArray(), 101) }.isFailure)
    val success = saved.attempt("523157".toCharArray(), saved.retryAt)
    assertEquals(0L, success.retryAt)
    assertFalse(success.setPin(null).biometric)
    assertEquals(state.chats, success.setPin(null).chats)
  }
}
