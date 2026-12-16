export const NOTIFICATION_HISTORY_LIMIT = 30

export function prependNotification(history, message) {
  const id = globalThis.crypto?.randomUUID?.()
    || `${Date.now()}-${Math.random().toString(36).slice(2)}`
  return [{
    id,
    message,
    createdAt: new Date().toISOString(),
    unread: true,
  }, ...history].slice(0, NOTIFICATION_HISTORY_LIMIT)
}

export function markNotificationsRead(history) {
  return history.map((notification) => notification.unread
    ? { ...notification, unread: false }
    : notification)
}
