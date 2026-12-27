package org.thunderdog.challegram

import android.app.Instrumentation
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.TextView
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.privacy.*
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.telegram.TdlibCounter
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Only used in the disposable, offline startup test. No real chats or login. */
object PrivacyChecks {
  @JvmStatic fun checkAll(test: Instrumentation, activity: MainActivity, td: Tdlib) {
    val base = test.targetContext
    check(!td.chatTitle(Tdlib.CLOUD_RESOURCES_CHAT_ID).isNullOrEmpty())
    val dir = java.nio.file.Files.createTempDirectory(base.cacheDir.toPath(), "space-audit").toFile()
    val isolated = object : ContextWrapper(base) { override fun getNoBackupFilesDir(): File = dir }
    try {
      PrivateVault.load(isolated)
      val a = 501L
      val b = 502L
      val chat = 711L
      val digits = CharArray(8) { ('0'.code + java.security.SecureRandom().nextInt(10)).toChar() }
      val hidden = PrivateVault.change(a, PrivateVault.state(a)!!) { it.move(chat, true).setPin(digits) }
      check(!PrivateChats.visible(a, chat) && PrivateChats.visible(b, chat))
      check(!PrivateAccess.secure(activity))
      val folder = TdApi.ChatListFolder(9)
      val archive = TdApi.ChatListArchive()
      val privateChat = TdApi.Chat().apply {
        id = chat
        unreadCount = 3
        positions = arrayOf(TdApi.ChatPosition(folder, 200L, false, null), TdApi.ChatPosition(archive, 201L, false, null))
      }
      val raw = TdlibCounter(6, 3, 2, 0, 0, 7, 4)
      for (list in arrayOf(folder, archive, TdApi.ChatListMain())) {
        val shown = PrivateChats.adjusted(raw, list, hidden.chats, { privateChat }, { true })
        check(shown.messageCount == if (list is TdApi.ChatListMain) 7 else 4)
        check(shown.chatCount == if (list is TdApi.ChatListMain) 3 else 2)
      }
      check(raw.messageCount == 7 && privateChat.unreadCount == 3)
      privateChat.unreadCount++
      check(PrivateChats.adjusted(raw, folder, hidden.chats, { privateChat }, { false }).messageCount == 3)
      PrivateVault.load(isolated)
      check(!PrivateChats.visible(a, chat) && PrivateChats.visible(b, chat))
      // Link and notification routes must fail closed while an account is unresolved.
      check(!PrivateAccess.allowed(td, chat))
      val photo = TdApi.StorageStatisticsByFileType(TdApi.FileTypePhoto(), 123L, 1)
      val entry = TdApi.StorageStatisticsByChat(chat, 123L, 1, arrayOf(photo))
      val stats = org.thunderdog.challegram.data.TGStorageStats(td,
        TdApi.StorageStatistics(123L, 1, arrayOf(entry)))
      check(stats.chatList.isEmpty() && stats.totalFilesEntry.size == 123L)
      check(stats.otherChatsEntry.excludeChatIds.contentEquals(longArrayOf(chat)))
      val done = CountDownLatch(1)
      val params = org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().onDone { done.countDown() }
      td.ui().openChat(org.thunderdog.challegram.telegram.TdlibContext(activity, td), privateChat, params)
      check(done.await(5, TimeUnit.SECONDS))
      check(PrivateChats.adjusted(raw, folder, hidden.chats, { null }, { false }).chatCount == 0)
      privateChat.isMarkedAsUnread = true
      privateChat.unreadCount = 0
      val onlyPrivate = TdlibCounter(1, 1, 1, 1, 1, 0, 0)
      val filtered = PrivateChats.adjusted(onlyPrivate, archive, hidden.chats, { privateChat }, { true })
      check(filtered.totalChatCount == 0 && filtered.chatCount == 0 && filtered.markedAsUnreadCount == 0)
      check(onlyPrivate.totalChatCount == 1 && onlyPrivate.chatCount == 1)
      val restored = PrivateVault.state(a)!!
      check(restored.hasPin && restored.attempt(digits, 1L).retryAt == 0L)
      digits.fill('0')
      PrivateVault.change(a, restored) { it.move(chat, false) }
      check(PrivateChats.visible(a, chat))
      val file = File(dir, "local-space").listFiles()!!.single()
      val damaged = file.readBytes().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
      file.writeBytes(damaged)
      PrivateVault.load(isolated)
      check(!PrivateChats.visible(a, chat) && PrivateChats.visible(b, chat))
      check(PrivateVault.state(a) == null && file.readBytes().contentEquals(damaged))
    } finally {
      PrivateVault.load(base)
      dir.deleteRecursively()
    }
    val count = AtomicInteger()
    val fired = CountDownLatch(1)
    val target = object : TitleGesture.Target {
      override fun canOpenPrivateSpace() = true
      override fun openPrivateSpace() { count.incrementAndGet(); fired.countDown() }
    }
    lateinit var view: TextView
    lateinit var gesture: TitleGesture
    test.runOnMainSync {
      view = TextView(activity).apply { text = "Telegram"; textSize = 23f }
      activity.addContentView(view, ViewGroup.LayoutParams(-2, -2))
      gesture = TitleGesture(view)
    }
    test.waitForIdleSync()
    val start = SystemClock.uptimeMillis()
    test.runOnMainSync {
      val loc = IntArray(2)
      view.getLocationOnScreen(loc)
      fun touch(action: Int, offset: Float = 0f) {
        val e = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action,
          loc[0] + view.width * .5f + offset, loc[1] + view.height * .5f, 0)
        gesture.observe(e, target, view)
        e.recycle()
      }
      val down = MotionEvent.ACTION_DOWN
      touch(down); touch(MotionEvent.ACTION_UP)
      touch(down); touch(MotionEvent.ACTION_MOVE, 500f)
      touch(down); touch(MotionEvent.ACTION_POINTER_DOWN)
      touch(down); touch(MotionEvent.ACTION_CANCEL)
      touch(down); gesture.cancel()
    }
    SystemClock.sleep(2200)
    check(count.get() == 0)
    test.runOnMainSync {
      val loc = IntArray(2)
      view.getLocationOnScreen(loc)
      val now = SystemClock.uptimeMillis()
      val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN,
        loc[0] + view.width * .5f, loc[1] + view.height * .5f, 0)
      gesture.observe(down, target, view)
      down.recycle()
    }
    check(fired.await(10, TimeUnit.SECONDS) && count.get() == 1)
    test.runOnMainSync { gesture.cancel(); (view.parent as ViewGroup).removeView(view) }

    // Real folder/filter header: its native long-click must not steal the two-second hold.
    val customCount = AtomicInteger()
    val shortClicks = AtomicInteger()
    val legacyLongClicks = AtomicInteger()
    val customFired = java.util.concurrent.Semaphore(0)
    val customTarget = object : TitleGesture.Target {
      override fun canOpenPrivateSpace() = true
      override fun openPrivateSpace() { customCount.incrementAndGet(); customFired.release() }
    }
    lateinit var custom: org.thunderdog.challegram.navigation.ToggleHeaderView2
    lateinit var container: android.widget.FrameLayout
    test.runOnMainSync {
      container = object : android.widget.FrameLayout(activity) {
        private val titleGesture = TitleGesture(this)
        override fun dispatchTouchEvent(event: MotionEvent): Boolean =
          titleGesture.observe(event, customTarget, custom) || super.dispatchTouchEvent(event)
      }
      custom = org.thunderdog.challegram.navigation.ToggleHeaderView2(activity).apply {
        setTextTop(17f)
        setTriangleTop(16f)
        setTitle("Telegram", false)
        setOnClickListener { shortClicks.incrementAndGet() }
        setOnLongClickListener { legacyLongClicks.incrementAndGet(); true }
      }
      val height = (56 * activity.resources.displayMetrics.density).toInt()
      container.addView(custom, ViewGroup.LayoutParams(-1, height))
      activity.addContentView(container, ViewGroup.LayoutParams(-1, height))
    }
    test.waitForIdleSync()
    fun customTouch(action: Int, downTime: Long) {
      val loc = IntArray(2)
      custom.getLocationOnScreen(loc)
      check(custom.titleWidth > 0)
      val e = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action,
        loc[0] + custom.paddingLeft + custom.titleWidth * .5f, loc[1] + custom.height * .5f, 0)
      check(container.dispatchTouchEvent(e))
      e.recycle()
    }
    test.runOnMainSync {
      val now = SystemClock.uptimeMillis()
      customTouch(MotionEvent.ACTION_DOWN, now)
      customTouch(MotionEvent.ACTION_UP, now)
    }
    check(shortClicks.get() == 1 && customCount.get() == 0)
    // Repeat without restarting the activity; every new DOWN must re-arm the gesture.
    repeat(8) { attempt ->
      val customStart = SystemClock.uptimeMillis()
      test.runOnMainSync { customTouch(MotionEvent.ACTION_DOWN, customStart) }
      check(customFired.tryAcquire(10, TimeUnit.SECONDS))
      test.runOnMainSync {
        customTouch(MotionEvent.ACTION_UP, customStart)
        val now = SystemClock.uptimeMillis()
        customTouch(MotionEvent.ACTION_DOWN, now)
        customTouch(MotionEvent.ACTION_UP, now)
      }
      check(customCount.get() == attempt + 1 && shortClicks.get() == attempt + 2 && legacyLongClicks.get() == 0)
    }
    test.runOnMainSync { (container.parent as ViewGroup).removeView(container) }
  }
}
