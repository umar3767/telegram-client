package org.thunderdog.challegram.privacy

import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.telegram.TdlibAccount
import org.thunderdog.challegram.telegram.TdlibCounter
import tgx.td.findPosition

/** Presentation policy only. Never mutate TDLib objects, lists or counters. */
object PrivateChats {
  internal fun owner(account: TdlibAccount): Long =
    account.knownUserId * if (account.isDebug) -1L else 1L

  internal fun owner(td: Tdlib) = owner(td.account())
  @JvmStatic fun visible(td: Tdlib, id: Long): Boolean =
    visible(owner(td), id)

  internal fun visible(owner: Long, id: Long): Boolean =
    id == 0L || PrivateVault.state(owner)?.chats?.contains(id) == false

  @JvmStatic fun restricted(account: TdlibAccount): Boolean =
    PrivateVault.state(owner(account))?.chats?.isEmpty() != true

  @JvmStatic fun counter(td: Tdlib, list: TdApi.ChatList, raw: TdlibCounter): TdlibCounter {
    val hidden = PrivateVault.state(owner(td))?.chats ?: return TdlibCounter()
    return adjusted(raw, list, hidden, { td.chat(it) }, { td.chatNotificationsEnabled(it) })
  }

  internal inline fun adjusted(raw: TdlibCounter, list: TdApi.ChatList, hidden: Set<Long>,
    chatById: (Long) -> TdApi.Chat?, notifications: (TdApi.Chat) -> Boolean): TdlibCounter {
    if (hidden.isEmpty()) return raw
    val result = TdlibCounter()
    result.reset(raw)
    result.totalChatCount = raw.totalChatCount
    for (id in hidden) {
      // Avoid falling back to raw counts during cold startup before the cache is populated.
      val chat = chatById(id) ?: return TdlibCounter()
      if (chat.findPosition(list) == null) continue
      val unmuted = notifications(chat)
      result.totalChatCount = (result.totalChatCount - 1).coerceAtLeast(0)
      if (chat.unreadCount > 0 || chat.isMarkedAsUnread) {
        result.chatCount = (result.chatCount - 1).coerceAtLeast(0)
        if (unmuted) result.chatUnmutedCount = (result.chatUnmutedCount - 1).coerceAtLeast(0)
      }
      if (chat.isMarkedAsUnread) {
        result.markedAsUnreadCount = (result.markedAsUnreadCount - 1).coerceAtLeast(0)
        if (unmuted) result.markedAsUnreadUnmutedCount = (result.markedAsUnreadUnmutedCount - 1).coerceAtLeast(0)
      }
      result.messageCount = (result.messageCount - chat.unreadCount).coerceAtLeast(0)
      if (unmuted) result.messageUnmutedCount = (result.messageUnmutedCount - chat.unreadCount).coerceAtLeast(0)
    }
    return result
  }
}
