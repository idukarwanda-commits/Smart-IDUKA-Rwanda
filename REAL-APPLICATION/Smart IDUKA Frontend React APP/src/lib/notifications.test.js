import { describe, expect, it } from 'vitest'
import { markNotificationsRead, NOTIFICATION_HISTORY_LIMIT, prependNotification } from './notifications.js'

describe('in-app action notifications', () => {
  it('adds new activity to the front of a bounded unread history', () => {
    const history = Array.from({ length: NOTIFICATION_HISTORY_LIMIT }, (_, index) => ({
      id: `old-${index}`,
      message: `Action ${index}`,
      createdAt: new Date(0).toISOString(),
      unread: false,
    }))

    const next = prependNotification(history, 'Sale saved.')

    expect(next).toHaveLength(NOTIFICATION_HISTORY_LIMIT)
    expect(next[0]).toMatchObject({ message: 'Sale saved.', unread: true })
    expect(next.some((notification) => notification.id === 'old-29')).toBe(false)
  })

  it('marks notifications as read without mutating the existing history', () => {
    const history = [{ id: 'one', message: 'Stock updated.', unread: true }]

    const next = markNotificationsRead(history)

    expect(next).toEqual([{ ...history[0], unread: false }])
    expect(history[0].unread).toBe(true)
  })
})
