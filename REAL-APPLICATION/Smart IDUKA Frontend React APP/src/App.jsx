import { useEffect, useMemo, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { apiRequest, createBasicAuthHeader } from './lib/api.js'
import { formatDate, formatMoney } from './lib/format.js'
import { markNotificationsRead, prependNotification } from './lib/notifications.js'
import { translate as t } from './lib/translations.js'
import './App.css'

const navigation = [
  { id: 'overview', icon: 'overview', label: 'overview' },
  { id: 'inventory', icon: 'inventory', label: 'inventory' },
  { id: 'sales', icon: 'sales', label: 'sales' },
  { id: 'loans', icon: 'loans', label: 'loans' },
  { id: 'expenses', icon: 'payments', label: 'expenses' },
  { id: 'payments', icon: 'payments', label: 'payments' },
]

const paymentMethods = ['CASH', 'MOBILE_MONEY', 'CARD', 'BANK_TRANSFER', 'OTHER']
const PAGE_SIZE = 50
const MIN_BRIGHTNESS = 50
const MAX_BRIGHTNESS = 125
const DEFAULT_BRIGHTNESS = 100
const AUTH_RESTORE_TIMEOUT = 'AUTH_RESTORE_TIMEOUT'

const iconPaths = {
  overview: ['M3 3h7v7H3z', 'M14 3h7v5h-7z', 'M14 12h7v9h-7z', 'M3 14h7v7H3z'],
  inventory: ['M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z', 'M3.3 7 12 12l8.7-5', 'M12 22V12'],
  sales: ['M4 3h16v18l-3-2-3 2-3-2-3 2-4-2z', 'M8 8h8', 'M8 12h8', 'M8 16h4'],
  loans: ['M16 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2', 'M10 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M20 8v6', 'M17 11h6'],
  payments: ['M3 5h18v14H3z', 'M3 10h18', 'M7 15h4'],
  settings: ['M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z', 'M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-1.7 2.94-.08-.02a1.7 1.7 0 0 0-1.76.62l-.05.07h-3.4l-.05-.07a1.7 1.7 0 0 0-1.76-.62l-.08.02-1.7-2.94.06-.06A1.7 1.7 0 0 0 9.6 15l-.07-.04v-3.4l.07-.04a1.7 1.7 0 0 0-.34-1.88l-.06-.06 1.7-2.94.08.02a1.7 1.7 0 0 0 1.76-.62l.05-.07h3.4l.05.07a1.7 1.7 0 0 0 1.76.62l.08-.02 1.7 2.94-.06.06a1.7 1.7 0 0 0-.34 1.88l.07.04v3.4z'],
  plus: ['M12 5v14', 'M5 12h14'],
  search: ['M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z', 'm21 21-4.35-4.35'],
  sun: ['M12 3v2', 'M12 19v2', 'm4.93 4.93 1.42 1.42', 'm17.65 17.65 1.42 1.42', 'M3 12h2', 'M19 12h2', 'm4.93 19.07 1.42-1.42', 'm17.65 6.35 1.42-1.42', 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z'],
  moon: ['M20.9 13A9 9 0 0 1 11 3.1 9 9 0 1 0 20.9 13z'],
  chevron: ['m6 9 6 6 6-6'],
  close: ['M18 6 6 18', 'm6 6 12 12'],
  logout: ['M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4', 'm16 17 5-5-5-5', 'M21 12H9'],
  bell: ['M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9', 'M10 21h4'],
  arrowUp: ['M12 19V5', 'm5 12 7-7 7 7'],
  arrowDown: ['M12 5v14', 'm19 12-7 7-7-7'],
  history: ['M3 12a9 9 0 1 0 2.64-6.36L3 8', 'M3 3v5h5', 'M12 7v5l3 2'],
  alert: ['M10.3 3.9 2.4 17.5A2 2 0 0 0 4.1 20h15.8a2 2 0 0 0 1.7-2.5L13.7 3.9a2 2 0 0 0-3.4 0z', 'M12 9v4', 'M12 17h.01'],
  check: ['m5 12 4 4L19 6'],
  sparkles: ['m12 3 1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2L12 3z', 'm19 14 1 2.5 2.5 1-2.5 1-1 2.5-1-2.5-2.5-1 2.5-1 1-2.5z'],
}

function Icon({ name, size = 18, className = '' }) {
  return (
    <svg
      aria-hidden="true"
      className={className}
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      {(iconPaths[name] || []).map((path) => <path d={path} key={path} />)}
    </svg>
  )
}

function readPageContent(page, name) {
  if (!page || !Array.isArray(page.content)) {
    throw new Error(`The IDUKA service returned an unexpected ${name} response.`)
  }
  return page.content
}

function readPageMetadata(page, name) {
  if (
    !page
    || !Array.isArray(page.content)
    || typeof page.number !== 'number'
    || typeof page.totalPages !== 'number'
    || typeof page.totalElements !== 'number'
  ) {
    throw new Error(`The IDUKA service returned unexpected pagination for ${name}.`)
  }
  return { number: page.number, totalPages: page.totalPages, totalElements: page.totalElements }
}

function unitLabel(language, unit) {
  const key = { KG: 'unitKilogram', LTR: 'unitLiter', PIECE: 'unitPiece' }[unit] || 'unitPiece'
  return t(language, key)
}

function formatQuantity(value, language) {
  return Number(value).toLocaleString(language, { maximumFractionDigits: 3 })
}

function ProductThumbnail({ product }) {
  const [failedUrl, setFailedUrl] = useState('')

  if (product.imageUrl && product.imageUrl !== failedUrl) {
    return (
      <img
        className="product-thumb"
        src={product.imageUrl}
        alt=""
        loading="lazy"
        onError={() => setFailedUrl(product.imageUrl)}
      />
    )
  }

  return <div className="product-thumb product-thumb--empty" aria-hidden="true">{(product.name || '?').slice(0, 1).toUpperCase()}</div>
}

function ModalPortal({ children }) {
  useEffect(() => {
    const body = document.body
    const root = document.documentElement
    const scrollY = window.scrollY
    const previousStyles = {
      position: body.style.position,
      top: body.style.top,
      left: body.style.left,
      right: body.style.right,
      width: body.style.width,
      overflow: body.style.overflow,
      paddingRight: body.style.paddingRight,
    }
    const previousScrollBehavior = root.style.scrollBehavior

    const scrollbarWidth = window.innerWidth - document.documentElement.clientWidth
    body.style.position = 'fixed'
    body.style.top = `-${scrollY}px`
    body.style.left = '0'
    body.style.right = '0'
    body.style.width = '100%'
    body.style.overflow = 'hidden'
    if (scrollbarWidth > 0) body.style.paddingRight = `${scrollbarWidth}px`

    return () => {
      body.style.position = previousStyles.position
      body.style.top = previousStyles.top
      body.style.left = previousStyles.left
      body.style.right = previousStyles.right
      body.style.width = previousStyles.width
      body.style.overflow = previousStyles.overflow
      body.style.paddingRight = previousStyles.paddingRight
      root.style.scrollBehavior = 'auto'
      window.scrollTo(0, scrollY)
      root.style.scrollBehavior = previousScrollBehavior
    }
  }, [])

  return createPortal(children, document.body)
}

function NotificationHistoryDialog({ notifications, language, onClose, onClear }) {
  const copy = (key) => t(language, key)

  return (
    <ModalPortal>
      <div className="dialog-backdrop notification-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
        <section className="dialog-card notification-card" role="dialog" aria-modal="true" aria-labelledby="notification-title">
          <div className="dialog-heading">
            <div>
              <span className="panel-kicker">{copy('shopActivity')}</span>
              <h2 id="notification-title">{copy('notificationHistory')}</h2>
              <p>{copy('notificationDescription')}</p>
            </div>
            <button type="button" className="icon-button" onClick={onClose} aria-label={copy('close')}><Icon name="close" /></button>
          </div>
          {notifications.length ? (
            <div className="notification-history-list" role="list">
              {notifications.map((notification) => (
                <article className={`notification-item ${notification.unread ? 'is-unread' : ''}`} role="listitem" key={notification.id}>
                  <span className="notification-item-icon"><Icon name="check" size={15} /></span>
                  <span className="notification-item-copy">
                    <strong>{notification.message}</strong>
                    <time dateTime={notification.createdAt}>
                      {new Intl.DateTimeFormat(language === 'rw' ? 'rw-RW' : 'en-RW', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(notification.createdAt))}
                    </time>
                  </span>
                </article>
              ))}
            </div>
          ) : (
            <div className="notification-empty">
              <span className="notification-empty-icon"><Icon name="bell" size={21} /></span>
              <strong>{copy('noNotifications')}</strong>
              <p>{copy('notificationEmptyDescription')}</p>
            </div>
          )}
          {notifications.length > 0 && (
            <div className="dialog-actions notification-actions">
              <button type="button" className="button button--secondary" onClick={() => { onClear(); onClose() }}>{copy('clearNotifications')}</button>
            </div>
          )}
        </section>
      </div>
    </ModalPortal>
  )
}

function AssistantChatDialog({ auth, language, onClose }) {
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const messagesRef = useRef(null)
  const inputRef = useRef(null)
  const copy = (key) => t(language, key)

  useEffect(() => {
    const list = messagesRef.current
    if (list) list.scrollTop = list.scrollHeight
  }, [messages, sending])

  const sendMessage = async (event) => {
    event.preventDefault()
    const content = draft.trim()
    if (!content || sending) return

    const history = messages.slice(-12).map(({ role, content: messageContent }) => ({ role, content: messageContent }))
    setMessages((current) => [...current, { id: globalThis.crypto?.randomUUID?.() || String(Date.now()), role: 'user', content }])
    setDraft('')
    setSending(true)
    setError('')
    try {
      const response = await apiRequest('/assistant/chat', {
        auth,
        method: 'POST',
        body: { message: content, history },
        timeoutMs: 120_000,
      })
      if (typeof response?.reply !== 'string' || !response.reply.trim()) {
        throw new Error(copy('assistantEmptyReply'))
      }
      setMessages((current) => [...current, {
        id: globalThis.crypto?.randomUUID?.() || `${Date.now()}-assistant`,
        role: 'assistant',
        content: response.reply.trim(),
      }])
    } catch (chatError) {
      setError(chatError.message)
    } finally {
      setSending(false)
      inputRef.current?.focus()
    }
  }

  const applySuggestion = (suggestion) => {
    setDraft(suggestion)
    inputRef.current?.focus()
  }

  return (
    <ModalPortal>
      <div className="dialog-backdrop assistant-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !sending) onClose() }}>
        <section className="dialog-card assistant-chat-card" role="dialog" aria-modal="true" aria-labelledby="assistant-chat-title">
          <div className="dialog-heading assistant-chat-heading">
            <div>
              <span className="panel-kicker">{copy('privateLocalAssistant')}</span>
              <h2 id="assistant-chat-title">{copy('assistantTitle')}</h2>
              <p>{copy('assistantDescription')}</p>
            </div>
            <button type="button" className="icon-button" onClick={onClose} aria-label={copy('close')} disabled={sending}><Icon name="close" /></button>
          </div>
          <div className="assistant-chat-messages" ref={messagesRef} role="log" aria-live="polite">
            {!messages.length ? (
              <div className="assistant-welcome">
                <span className="assistant-welcome-icon"><Icon name="sparkles" size={21} /></span>
                <strong>{copy('assistantWelcome')}</strong>
                <p>{copy('assistantReadOnly')}</p>
                <div className="assistant-suggestions">
                  {['assistantRestockSuggestion', 'assistantBalanceSuggestion', 'assistantSummarySuggestion'].map((key) => (
                    <button type="button" key={key} onClick={() => applySuggestion(copy(key))}>{copy(key)}</button>
                  ))}
                </div>
              </div>
            ) : messages.map((message) => (
              <div className={`assistant-message assistant-message--${message.role}`} key={message.id}>
                <span>{message.role === 'assistant' ? copy('assistantShortName') : copy('you')}</span>
                <p>{message.content}</p>
              </div>
            ))}
            {sending && <div className="assistant-thinking" role="status"><span className="button-spinner" />{copy('assistantThinking')}</div>}
            <div />
          </div>
          {error && <div className="inline-error assistant-error" role="alert">{error}</div>}
          <form className="assistant-chat-form" onSubmit={sendMessage}>
            <textarea
              ref={inputRef}
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              placeholder={copy('assistantPlaceholder')}
              aria-label={copy('assistantPlaceholder')}
              maxLength={1200}
              rows={2}
              disabled={sending}
            />
            <button type="submit" className="button button--primary assistant-send-button" disabled={sending || !draft.trim()}>
              {sending ? <span className="button-spinner" /> : <Icon name="arrowUp" size={16} />}
              <span>{copy('sendMessage')}</span>
            </button>
          </form>
          <p className="assistant-privacy-note">{copy('assistantPrivacyNote')}</p>
        </section>
      </div>
    </ModalPortal>
  )
}

function ProfileAvatar({ shop, className = 'profile-avatar' }) {
  return (
    <span className={className}>
      {shop?.profilePicture
        ? <img src={shop.profilePicture} alt="" />
        : shop?.name?.slice(0, 1).toUpperCase() || 'I'}
    </span>
  )
}

function AccountSettingsDialog({ auth, shop, language, onClose, onSaved }) {
  const [form, setForm] = useState({
    profilePicture: shop?.profilePicture || '',
    mobileMoneyNumber: shop?.mobileMoneyNumber || '',
    momoPayCode: shop?.momoPayCode || '',
    airtelMoneyNumberOrCode: shop?.airtelMoneyNumberOrCode || '',
  })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const copy = (key) => t(language, key)

  const choosePicture = (event) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type) || file.size > 1024 * 1024) {
      setError(copy('invalidProfilePicture'))
      event.target.value = ''
      return
    }

    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result !== 'string') {
        setError(copy('profilePictureReadFailed'))
        return
      }
      setError('')
      setForm((current) => ({ ...current, profilePicture: reader.result }))
    }
    reader.onerror = () => setError(copy('profilePictureReadFailed'))
    reader.readAsDataURL(file)
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const profile = await apiRequest('/auth/me', {
        auth,
        method: 'PUT',
        body: form,
      })
      onSaved(profile)
    } catch (saveError) {
      setError(saveError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <ModalPortal>
      <div className="dialog-backdrop dialog-backdrop--form" onMouseDown={(event) => { if (event.target === event.currentTarget && !busy) onClose() }}>
        <section className="dialog-card dialog-card--form account-settings-card" role="dialog" aria-modal="true" aria-labelledby="account-settings-title">
          <div className="dialog-heading">
            <div>
              <span className="panel-kicker">{copy('ownerAccount')}</span>
              <h2 id="account-settings-title">{copy('profileSettingsTitle')}</h2>
              <p>{copy('profileSettingsDescription')}</p>
            </div>
            <button type="button" className="icon-button" onClick={onClose} aria-label={copy('close')} disabled={busy}><Icon name="close" /></button>
          </div>
          <form className="form-stack dialog-form" onSubmit={submit}>
            <div className="profile-picture-editor">
              <ProfileAvatar shop={{ ...shop, profilePicture: form.profilePicture }} className="profile-avatar profile-avatar--large" />
              <div className="profile-picture-controls">
                <label className="field">
                  <span>{copy('profilePicture')}</span>
                  <input type="file" accept="image/png,image/jpeg,image/webp" onChange={choosePicture} />
                </label>
                <small className="field-hint">{copy('profilePictureHint')}</small>
                {form.profilePicture && <button type="button" className="text-action" onClick={() => setForm((current) => ({ ...current, profilePicture: '' }))}>{copy('removeProfilePicture')}</button>}
              </div>
            </div>
            <label className="field">
              <span>{copy('mobileMoneyNumber')} <small>{copy('optional')}</small></span>
              <input
                type="tel"
                maxLength={40}
                value={form.mobileMoneyNumber}
                onChange={(event) => setForm((current) => ({ ...current, mobileMoneyNumber: event.target.value }))}
                placeholder="+250 7XX XXX XXX"
              />
            </label>
            <label className="field">
              <span>{copy('momoPayCode')} <small>{copy('optional')}</small></span>
              <input
                maxLength={80}
                value={form.momoPayCode}
                onChange={(event) => setForm((current) => ({ ...current, momoPayCode: event.target.value }))}
              />
            </label>
            <label className="field">
              <span>{copy('airtelMoneyNumberOrCode')} <small>{copy('optional')}</small></span>
              <input
                maxLength={80}
                value={form.airtelMoneyNumberOrCode}
                onChange={(event) => setForm((current) => ({ ...current, airtelMoneyNumberOrCode: event.target.value }))}
              />
            </label>
            {error && <div className="inline-error" role="alert">{error}</div>}
            <div className="dialog-actions">
              <button type="button" className="button button--secondary" onClick={onClose} disabled={busy}>{copy('cancel')}</button>
              <button type="submit" className="button button--primary" disabled={busy}>
                {busy ? <span className="button-spinner" /> : null}{busy ? copy('saving') : copy('saveChanges')}
              </button>
            </div>
          </form>
        </section>
      </div>
    </ModalPortal>
  )
}

function PreferencesPopover({ language, setLanguage, theme, setTheme, brightness, setBrightness, shop, onLogout, onEditProfile }) {
  return (
    <div className="preferences-popover">
      <p className="popover-heading">{t(language, 'preferences')}</p>
      <label className="preference-row">
        <span>{t(language, 'language')}</span>
        <select value={language} onChange={(event) => setLanguage(event.target.value)} aria-label={t(language, 'language')}>
          <option value="en">English</option>
          <option value="rw">Kinyarwanda</option>
        </select>
      </label>
      <div className="preference-row">
        <span>{t(language, 'appearance')}</span>
        <div className="theme-switch" role="group" aria-label={t(language, 'appearance')}>
          <button type="button" className={theme === 'light' ? 'is-selected' : ''} onClick={() => setTheme('light')} aria-label={t(language, 'lightMode')}>
            <Icon name="sun" size={15} />
          </button>
          <button type="button" className={theme === 'dark' ? 'is-selected' : ''} onClick={() => setTheme('dark')} aria-label={t(language, 'darkMode')}>
            <Icon name="moon" size={15} />
          </button>
        </div>
      </div>
      <label className="brightness-control">
        <span className="brightness-control-heading">
          <span>{t(language, 'brightness')}</span>
          <output>{brightness}%</output>
        </span>
        <input
          type="range"
          min={MIN_BRIGHTNESS}
          max={MAX_BRIGHTNESS}
          step="5"
          value={brightness}
          onChange={(event) => setBrightness(Number(event.target.value))}
          aria-label={t(language, 'brightness')}
        />
      </label>
      {shop && (
        <div className="shop-profile">
          <ProfileAvatar shop={shop} />
          <span className="profile-copy"><strong>{shop.name}</strong><small>{shop.ownerEmail}</small></span>
        </div>
      )}
      {onEditProfile && (
        <button type="button" className="profile-settings-action" onClick={onEditProfile}>
          <Icon name="settings" size={15} /> {t(language, 'editProfile')}
        </button>
      )}
      {onLogout && (
        <button type="button" className="popover-logout" onClick={onLogout}>
          <Icon name="logout" size={16} /> {t(language, 'signOut')}
        </button>
      )}
    </div>
  )
}

function TopBar({ language, setLanguage, theme, setTheme, brightness, setBrightness, shop, auth, onProfileSaved, onLogout, activeTab, setActiveTab, notifications = [], onNotificationsViewed, onClearNotifications }) {
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [accountSettingsOpen, setAccountSettingsOpen] = useState(false)
  const [notificationHistoryOpen, setNotificationHistoryOpen] = useState(false)
  const unreadCount = notifications.filter((notification) => notification.unread).length

  return (
    <header className="app-header">
      <div className="header-main">
        <a className="brand" href="#top" aria-label="IDUKA home">
          <span className="brand-mark">I</span>
          <span className="brand-word">IDUKA<span className="brand-dot">.</span><small>{t(language, 'brandTagline')}</small></span>
        </a>
        <div className="header-right">
          <span className="connection-pill"><span className="connection-dot" />{t(language, 'connected')}</span>
          <button
            type="button"
            className="icon-button notification-trigger"
            onClick={() => { setSettingsOpen(false); setNotificationHistoryOpen(true); onNotificationsViewed?.() }}
            aria-label={t(language, 'notificationHistory')}
            title={t(language, 'notificationHistory')}
          >
            <Icon name="bell" />
            {unreadCount > 0 && <span className="notification-count">{unreadCount > 9 ? '9+' : unreadCount}</span>}
          </button>
          <button
            type="button"
            className="icon-button settings-trigger"
            aria-label={t(language, 'openSettings')}
            aria-expanded={settingsOpen}
            onClick={() => setSettingsOpen((open) => !open)}
          >
            <Icon name="settings" />
          </button>
          <button type="button" className="profile-button" onClick={() => setSettingsOpen((open) => !open)} aria-label={t(language, 'shopSettings')}>
            <ProfileAvatar shop={shop} />
            <span className="profile-button-name">{shop?.name || 'IDUKA'}</span>
            <Icon name="chevron" size={15} />
          </button>
          {settingsOpen && (
            <>
              <button type="button" className="popover-backdrop" aria-label={t(language, 'closeSettings')} onClick={() => setSettingsOpen(false)} />
              <PreferencesPopover
                language={language}
                setLanguage={setLanguage}
                theme={theme}
                setTheme={setTheme}
                brightness={brightness}
                setBrightness={setBrightness}
                shop={shop}
                onLogout={onLogout}
                onEditProfile={() => { setSettingsOpen(false); setAccountSettingsOpen(true) }}
              />
            </>
          )}
        </div>
      </div>
      <nav className="top-navigation" aria-label={t(language, 'mainNavigation')}>
        {navigation.map((item) => (
          <button
            type="button"
            key={item.id}
            className={`nav-link ${activeTab === item.id ? 'is-active' : ''}`}
            onClick={() => setActiveTab(item.id)}
            aria-current={activeTab === item.id ? 'page' : undefined}
          >
            <Icon name={item.icon} size={17} />
            {t(language, item.label)}
          </button>
        ))}
      </nav>
      {accountSettingsOpen && (
        <AccountSettingsDialog
          auth={auth}
          shop={shop}
          language={language}
          onClose={() => setAccountSettingsOpen(false)}
          onSaved={(profile) => {
            onProfileSaved(profile)
            setAccountSettingsOpen(false)
          }}
        />
      )}
      {notificationHistoryOpen && (
        <NotificationHistoryDialog
          notifications={notifications}
          language={language}
          onClose={() => setNotificationHistoryOpen(false)}
          onClear={onClearNotifications}
        />
      )}
    </header>
  )
}

function AuthScreen({ language, setLanguage, theme, setTheme, brightness, setBrightness, onAuthenticated, initialError }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ email: '', password: '', shopName: '', location: '' })
  const [rememberMe, setRememberMe] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(initialError || '')
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [currentYear] = useState(() => new Date().getFullYear())
  const copy = (key) => t(language, key)

  const updateField = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }))

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const auth = createBasicAuthHeader(form.email.trim(), form.password)
      let shop
      if (mode === 'register') {
        shop = await apiRequest('/auth/register', {
          method: 'POST',
          body: {
            email: form.email.trim(),
            password: form.password,
            shopName: form.shopName.trim(),
            location: form.location.trim(),
            preferredLanguage: language,
          },
        })
      } else {
        shop = await apiRequest(`/auth/login?rememberMe=${rememberMe}`, { auth, method: 'POST' })
      }
      onAuthenticated(auth, shop)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page" id="top">
      <a className="skip-link" href="#auth-main">{copy('skipToContent')}</a>
      <header className="auth-header">
        <a className="brand" href="#top" aria-label="IDUKA home">
          <span className="brand-mark">I</span>
          <span className="brand-word">IDUKA<span className="brand-dot">.</span><small>{copy('brandTagline')}</small></span>
        </a>
        <div className="header-right auth-header-right">
          <button
            type="button"
            className="icon-button settings-trigger"
            aria-label={copy('openSettings')}
            aria-expanded={settingsOpen}
            onClick={() => setSettingsOpen((open) => !open)}
          >
            <Icon name="settings" />
          </button>
          {settingsOpen && (
            <>
              <button type="button" className="popover-backdrop" aria-label={copy('closeSettings')} onClick={() => setSettingsOpen(false)} />
              <PreferencesPopover
                language={language}
                setLanguage={setLanguage}
                theme={theme}
                setTheme={setTheme}
                brightness={brightness}
                setBrightness={setBrightness}
              />
            </>
          )}
        </div>
      </header>
      <section className="auth-layout" id="auth-main" tabIndex="-1">
        <div className="auth-intro">
          <div className="eyebrow"><span className="eyebrow-dot" /> {copy('madeForRwanda')}</div>
          <h1>{copy(mode === 'login' ? 'authTitle' : 'registerTitle')}</h1>
          <p>{copy(mode === 'login' ? 'authSubtitle' : 'registerSubtitle')}</p>
          <div className="auth-promise">
            <span className="promise-icon"><Icon name="sparkles" size={20} /></span>
            <div><strong>{copy('ownerFirstTitle')}</strong><span>{copy('ownerFirstText')}</span></div>
          </div>
          <div className="auth-promise">
            <span className="promise-icon promise-icon--gold"><Icon name="inventory" size={20} /></span>
            <div><strong>{copy('oneClearView')}</strong><span>{copy('oneClearViewText')}</span></div>
          </div>
        </div>
        <section className="auth-card" aria-label={copy('ownerAccount')}>
          <div className="auth-card-heading">
            <span className="card-kicker">{copy(mode === 'login' ? 'welcomeBack' : 'getStarted')}</span>
            <h2>{copy(mode === 'login' ? 'signIn' : 'createShop')}</h2>
            <p>{copy(mode === 'login' ? 'signInDescription' : 'createShopDescription')}</p>
          </div>
          <form onSubmit={submit} className="form-stack">
            {mode === 'register' && (
              <>
                <label className="field">
                  <span>{copy('shopName')}</span>
                  <input name="shopName" value={form.shopName} onChange={updateField} autoComplete="organization" required maxLength={160} placeholder={copy('shopNamePlaceholder')} />
                </label>
                <label className="field">
                  <span>{copy('location')}</span>
                  <input name="location" value={form.location} onChange={updateField} autoComplete="address-level2" placeholder={copy('locationPlaceholder')} />
                </label>
              </>
            )}
            <label className="field">
              <span>{copy('email')}</span>
              <input name="email" type="email" value={form.email} onChange={updateField} autoComplete="email" required placeholder="you@example.com" />
            </label>
            <label className="field">
              <span>{copy('password')}</span>
              <div className="password-input-wrap">
                <input name="password" type={showPassword ? 'text' : 'password'} value={form.password} onChange={updateField} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} required minLength={mode === 'register' ? 12 : undefined} maxLength={72} placeholder={mode === 'register' ? copy('passwordHint') : '••••••••••••'} />
                <button type="button" className="password-toggle" onClick={() => setShowPassword((visible) => !visible)} aria-label={copy(showPassword ? 'hidePassword' : 'showPassword')} aria-pressed={showPassword}>{copy(showPassword ? 'hidePassword' : 'showPassword')}</button>
              </div>
              {mode === 'register' && <small className="field-hint">{copy('passwordRequirement')}</small>}
            </label>
            {mode === 'login' && (
              <label className="remember-row">
                <input type="checkbox" checked={rememberMe} onChange={(event) => setRememberMe(event.target.checked)} />
                <span>{copy('rememberMe')}</span>
              </label>
            )}
            {error && <div className="inline-error" role="alert">{error === AUTH_RESTORE_TIMEOUT ? copy('serviceTimedOut') : error}</div>}
            <button type="submit" className="button button--primary button--wide" disabled={busy}>
              {busy ? <span className="button-spinner" /> : null}
              {busy ? copy('pleaseWait') : copy(mode === 'login' ? 'signIn' : 'createShop')}
              {!busy && <span aria-hidden="true">→</span>}
            </button>
          </form>
          <div className="auth-switch">
            <span>{copy(mode === 'login' ? 'noAccount' : 'alreadyAccount')}</span>
            <button type="button" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError('') }}>
              {copy(mode === 'login' ? 'createShop' : 'signIn')}
            </button>
          </div>
          <p className="auth-footnote">{copy('secureNote')}</p>
        </section>
      </section>
      <footer className="auth-footer"><span>© {currentYear} IDUKA</span><span>{copy('builtForRwanda')}</span></footer>
    </main>
  )
}

function MetricCard({ icon, label, value, note, tone }) {
  return (
    <article className={`metric-card metric-card--${tone}`}>
      <div className="metric-top">
        <span className="metric-icon"><Icon name={icon} size={18} /></span>
        <span className="metric-note">{note}</span>
      </div>
      <p className="metric-label">{label}</p>
      <strong className="metric-value">{value}</strong>
    </article>
  )
}

function PeriodSummaryPanel({ auth, language }) {
  const [period, setPeriod] = useState('MONTHLY')
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    apiRequest(`/analytics/period-summary?period=${period}`, { auth })
      .then((result) => {
        if (!result || !result.startDate || !result.endDate
          || !['salesRevenue', 'outstandingFromPeriod', 'currentOutstandingBalance', 'costOfGoodsSold', 'grossProfit', 'expenses', 'interestRevenue', 'netProfit', 'currentInventoryRetailValue', 'productCount', 'lowStockProductCount', 'piecesInStock', 'kilogramsInStock', 'litersInStock']
            .every((key) => Number.isFinite(Number(result[key])))) {
          throw new Error('INVALID_PERIOD_SUMMARY')
        }
        if (active) setSummary(result)
      })
      .catch((requestError) => {
        if (active) setError(requestError.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [auth, period])

  return (
    <section className="panel page-panel period-summary-panel" aria-label={t(language, 'periodSummary')}>
      <div className="panel-heading">
        <div>
          <span className="panel-kicker">{t(language, 'quickReports')}</span>
          <h2>{t(language, 'periodSummary')}</h2>
          <p>{summary?.period === period ? `${summary.startDate} – ${summary.endDate}` : t(language, 'periodSummaryDescription')}</p>
        </div>
        <div className="row-actions" role="group" aria-label={t(language, 'choosePeriod')}>
          {['DAILY', 'MONTHLY', 'YEARLY'].map((value) => (
            <button
              type="button"
              className={`button button--secondary button--small${period === value ? ' period-button--active' : ''}`}
              aria-pressed={period === value}
              key={value}
              onClick={() => {
                if (period !== value) {
                  setLoading(true)
                  setError('')
                  setPeriod(value)
                }
              }}
            >
              {t(language, `period_${value}`)}
            </button>
          ))}
        </div>
      </div>
      {error && <div className="inline-error" role="alert">{t(language, 'periodSummaryError')} {error === 'INVALID_PERIOD_SUMMARY' ? t(language, 'unexpectedPeriodSummary') : error}</div>}
      {loading && summary?.period !== period ? (
        <div className="loading-inline" role="status"><span className="button-spinner" />{t(language, 'loadingPeriodSummary')}</div>
      ) : summary?.period === period && (
        <>
          <div className="metrics-grid">
            <MetricCard icon="sales" tone="blue" label={t(language, 'periodSales')} value={formatMoney(summary.salesRevenue, language)} note={t(language, 'selectedPeriod')} />
            <MetricCard icon="loans" tone="purple" label={t(language, 'periodOutstanding')} value={formatMoney(summary.outstandingFromPeriod, language)} note={t(language, 'periodOutstandingNote')} />
            <MetricCard icon="loans" tone="purple" label={t(language, 'currentOutstanding')} value={formatMoney(summary.currentOutstandingBalance, language)} note={t(language, 'allOpenBalances')} />
            <MetricCard icon="inventory" tone="green" label={t(language, 'periodCostOfGoods')} value={formatMoney(summary.costOfGoodsSold, language)} note={t(language, 'selectedPeriod')} />
            <MetricCard icon="payments" tone="gold" label={t(language, 'periodExpenses')} value={formatMoney(summary.expenses, language)} note={t(language, 'selectedPeriod')} />
            <MetricCard icon="sparkles" tone="gold" label={t(language, 'periodNetProfit')} value={formatMoney(summary.netProfit, language)} note={t(language, 'netProfitDefinition')} />
            <MetricCard icon="inventory" tone="green" label={t(language, 'currentInventoryValue')} value={formatMoney(summary.currentInventoryRetailValue, language)} note={`${summary.productCount} ${t(language, 'productsLabel')}`} />
            <MetricCard icon="alert" tone="purple" label={t(language, 'periodLowStockProducts')} value={summary.lowStockProductCount.toLocaleString()} note={`${t(language, 'currentStockByUnit')}: ${formatQuantity(summary.piecesInStock, language)} ${unitLabel(language, 'PIECE')} · ${formatQuantity(summary.kilogramsInStock, language)} ${unitLabel(language, 'KG')} · ${formatQuantity(summary.litersInStock, language)} ${unitLabel(language, 'LTR')}`} />
          </div>
          {loading && <div className="loading-inline" role="status"><span className="button-spinner" />{t(language, 'loadingPeriodSummary')}</div>}
        </>
      )}
    </section>
  )
}

function EmptyState({ title, text, action, onAction }) {
  return (
    <div className="empty-state">
      <span className="empty-icon"><Icon name="sparkles" size={21} /></span>
      <strong>{title}</strong>
      <p>{text}</p>
      {action && <button type="button" className="button button--secondary button--small" onClick={onAction}>{action}</button>}
    </div>
  )
}

function Pagination({ pageInfo, language, onPageChange }) {
  if (!pageInfo || pageInfo.totalPages <= 1) return null
  const firstItem = pageInfo.number * PAGE_SIZE + 1
  const lastItem = Math.min((pageInfo.number + 1) * PAGE_SIZE, pageInfo.totalElements)

  return (
    <div className="table-pagination">
      <span>{t(language, 'showing')} {firstItem}–{lastItem} {t(language, 'of')} {pageInfo.totalElements}</span>
      <div>
        <button type="button" className="button button--secondary button--small" disabled={pageInfo.number <= 0} onClick={() => onPageChange(pageInfo.number - 1)}>{t(language, 'previous')}</button>
        <span className="pagination-page">{t(language, 'page')} {pageInfo.number + 1} {t(language, 'of')} {pageInfo.totalPages}</span>
        <button type="button" className="button button--secondary button--small" disabled={pageInfo.number + 1 >= pageInfo.totalPages} onClick={() => onPageChange(pageInfo.number + 1)}>{t(language, 'next')}</button>
      </div>
    </div>
  )
}

function ProductTable({ products, language, onEdit, onAdjust, onHistory }) {
  if (!products.length) {
    return <EmptyState title={t(language, 'noProducts')} text={t(language, 'noProductsText')} action={t(language, 'addProduct')} onAction={() => onEdit(null)} />
  }

  return (
    <div className="table-scroll">
      <table className="data-table">
        <thead><tr>
          <th>{t(language, 'product')}</th>
          <th>{t(language, 'category')}</th>
          <th>{t(language, 'stock')}</th>
          <th>{t(language, 'unitCost')}</th>
          <th>{t(language, 'sellingPrice')}</th>
          <th className="actions-heading">{t(language, 'actions')}</th>
        </tr></thead>
        <tbody>
          {products.map((product) => {
            const low = product.quantity <= product.lowStockThreshold
            return (
              <tr key={product.id}>
                <td>
                  <div className="product-cell">
                    <ProductThumbnail product={product} />
                    <span className="product-cell-copy"><strong>{product.name}</strong><small>{product.sku || `ID-${product.id}`}</small></span>
                  </div>
                </td>
                <td><span className="muted-cell">{product.category || t(language, 'uncategorized')}</span></td>
                <td><span className={`stock-pill ${low ? 'stock-pill--low' : ''}`}><span />{formatQuantity(product.quantity, language)} {unitLabel(language, product.unit)}</span></td>
                <td>{formatMoney(product.unitCost, language)}</td>
                <td className="table-strong">{formatMoney(product.unitPrice, language)}</td>
                <td>
                  <div className="row-actions">
                    <button type="button" className="text-action" onClick={() => onAdjust(product)}>{t(language, 'adjustStock')}</button>
                    <button type="button" className="icon-button icon-button--small" onClick={() => onHistory(product)} aria-label={`${t(language, 'stockHistory')} — ${product.name}`} title={t(language, 'stockHistory')}><Icon name="history" size={16} /></button>
                    <button type="button" className="icon-button icon-button--small" onClick={() => onEdit(product)} aria-label={`${t(language, 'edit')} — ${product.name}`} title={t(language, 'edit')}><Icon name="settings" size={16} /></button>
                  </div>
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

function MonthlyBars({ history, field, language, signed = false, label }) {
  const maxValue = Math.max(1, ...history.map((point) => Math.abs(Number(point[field] || 0))))
  const locale = language === 'rw' ? 'rw-RW' : 'en-RW'

  return (
    <div className="monthly-chart-scroll">
      <div className={`monthly-bars ${signed ? 'monthly-bars--signed' : ''}`} role="img" aria-label={label}>
        {history.map((point) => {
          const value = Number(point[field] || 0)
          const month = new Intl.DateTimeFormat(locale, { month: 'short' }).format(new Date(`${point.month}-01T00:00:00`))
          const height = `${Math.max(value === 0 ? 0 : 2, Math.abs(value) / maxValue * (signed ? 46 : 100))}%`
          return (
            <div className="monthly-bar-column" key={point.month} title={`${point.month}: ${formatMoney(value, language)}`}>
              <div className="monthly-bar-area">
                {signed && <span className="monthly-bar-zero" />}
                <span
                  className={`monthly-bar ${signed ? value < 0 ? 'monthly-bar--loss' : 'monthly-bar--profit' : 'monthly-bar--credit'}`}
                  style={signed
                    ? { height, ...(value < 0 ? { top: '50%' } : { bottom: '50%' }) }
                    : { height }}
                />
              </div>
              <small>{month}</small>
            </div>
          )
        })}
      </div>
    </div>
  )
}

function CustomerCreditScatter({ points, language }) {
  const width = 620
  const height = 250
  const left = 78
  const right = 18
  const top = 14
  const bottom = 46
  const plotWidth = width - left - right
  const plotHeight = height - top - bottom
  const maxPurchases = Math.max(1, ...points.map((point) => Number(point.totalPurchases || 0)))
  const maxCredit = Math.max(1, ...points.map((point) => Number(point.outstandingCredit || 0)))

  return (
    <div className="scatter-chart-scroll">
      <svg className="credit-scatter" viewBox={`0 0 ${width} ${height}`} role="img" aria-label={t(language, 'creditScatterDescription')}>
        <line x1={left} y1={top} x2={left} y2={top + plotHeight} className="chart-axis" />
        <line x1={left} y1={top + plotHeight} x2={width - right} y2={top + plotHeight} className="chart-axis" />
        <text x={left - 8} y={top + 5} textAnchor="end" className="chart-axis-label">{formatMoney(maxCredit, language)}</text>
        <text x={left - 8} y={top + plotHeight} textAnchor="end" className="chart-axis-label">{formatMoney(0, language)}</text>
        <text x={left} y={height - 12} className="chart-axis-label">{formatMoney(0, language)}</text>
        <text x={width - right} y={height - 12} textAnchor="end" className="chart-axis-label">{formatMoney(maxPurchases, language)}</text>
        <text x={width / 2} y={height - 1} textAnchor="middle" className="chart-axis-label">{t(language, 'totalPurchases')}</text>
        {points.map((point) => {
          const purchaseValue = Number(point.totalPurchases || 0)
          const creditValue = Number(point.outstandingCredit || 0)
          const x = left + purchaseValue / maxPurchases * plotWidth
          const y = top + plotHeight - creditValue / maxCredit * plotHeight
          const overLimit = point.creditLimit != null && creditValue > Number(point.creditLimit)
          return (
            <circle
              key={point.customerId}
              cx={x}
              cy={y}
              r="4.5"
              className={`credit-scatter-point ${overLimit ? 'credit-scatter-point--risk' : ''}`}
            >
              <title>{`${point.customerName}: ${t(language, 'totalPurchases')} ${formatMoney(purchaseValue, language)}, ${t(language, 'outstanding')} ${formatMoney(creditValue, language)}`}</title>
            </circle>
          )
        })}
      </svg>
    </div>
  )
}

function FinanceOutlook({ trends, language, onNavigate }) {
  const history = trends.history || []
  const forecast = trends.profitForecast

  return (
    <section className="finance-outlook" aria-label={t(language, 'financialOutlook')}>
      <div className="finance-chart-grid">
        <section className="panel finance-chart-panel">
          <div className="panel-heading">
            <div><span className="panel-kicker">{t(language, 'shopCredit')}</span><h2>{t(language, 'outstandingCreditTrend')}</h2><p>{t(language, 'wholeShopOutstanding')}: {formatMoney(trends.currentOutstandingCredit, language)}</p></div>
          </div>
          {history.length ? <MonthlyBars history={history} field="outstandingCredit" language={language} label={t(language, 'outstandingCreditTrend')} /> : <EmptyState title={t(language, 'noTrendData')} text={t(language, 'noTrendDataDescription')} />}
        </section>
        <section className="panel finance-chart-panel">
          <div className="panel-heading">
            <div><span className="panel-kicker">{t(language, 'profitAndLoss')}</span><h2>{t(language, 'monthlyNetProfit')}</h2><p>{t(language, 'netProfitDefinition')}</p></div>
          </div>
          {history.some((point) => point.netProfit != null) ? (
            <MonthlyBars history={history.filter((point) => point.netProfit != null)} field="netProfit" language={language} signed label={t(language, 'monthlyNetProfit')} />
          ) : <EmptyState title={t(language, 'forecastNotReady')} text={t(language, 'recordExpensesToForecast')} action={t(language, 'addExpense')} onAction={() => onNavigate('expenses')} />}
          <div className={`forecast-summary ${forecast?.available && Number(forecast.projectedNetProfit) < 0 ? 'forecast-summary--loss' : ''}`}>
            <span className="panel-kicker">{t(language, 'next90DayEstimate')}</span>
            {forecast?.available ? (
              <>
                <strong>{formatMoney(forecast.projectedNetProfit, language)}</strong>
                <small>{t(language, 'trendEstimate')} · {forecast.dataMonths} {t(language, 'monthsOfExpenseEvidence')}</small>
              </>
            ) : (
              <small>{t(language, 'recordExpensesToForecast')}</small>
            )}
          </div>
        </section>
      </div>

      <section className="panel finance-chart-panel">
        <div className="panel-heading">
          <div><span className="panel-kicker">{t(language, 'customerCredit')}</span><h2>{t(language, 'customerCreditScatter')}</h2><p>{t(language, 'creditScatterDescription')}</p></div>
        </div>
        {trends.customerCreditPoints?.length
          ? <CustomerCreditScatter points={trends.customerCreditPoints} language={language} />
          : <EmptyState title={t(language, 'noCustomersYet')} text={t(language, 'customerTotalsDescription')} />}
      </section>

      {trends.creditWarnings?.length > 0 && (
        <section className="panel credit-warning-panel">
          <div className="panel-heading">
            <div><span className="panel-kicker">{t(language, 'attentionNeeded')}</span><h2>{t(language, 'creditRiskWarnings')}</h2></div>
            <button type="button" className="link-button" onClick={() => onNavigate('loans')}>{t(language, 'review')} <span aria-hidden="true">→</span></button>
          </div>
          <ul className="credit-warning-list">
            {trends.creditWarnings.map((warning) => (
              <li key={warning.customerId}>
                <span><strong>{warning.customerName}</strong><small>{warning.reasons.map((reason) => t(language, `creditWarning_${reason}`)).join(' · ')}</small></span>
                <strong>{formatMoney(warning.outstandingCredit, language)}</strong>
              </li>
            ))}
          </ul>
        </section>
      )}

      <details className="panel finance-evidence">
        <summary>{t(language, 'forecastEvidence')}</summary>
        <p>{t(language, 'forecastEvidenceDescription')}</p>
        {trends.historicalCostsApproximate && <p className="evidence-warning">{t(language, 'historicalCostCaveat')}</p>}
        {trends.creditHistoryApproximate && <p className="evidence-warning">{t(language, 'creditHistoryCaveat')}</p>}
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>{t(language, 'month')}</th><th>{t(language, 'salesRevenue')}</th><th>{t(language, 'costOfGoods')}</th><th>{t(language, 'operatingExpenses')}</th><th>{t(language, 'netProfit')}</th><th>{t(language, 'outstandingCredit')}</th></tr></thead>
            <tbody>{history.map((point) => (
              <tr key={point.month}>
                <td className="table-strong">{point.month}</td>
                <td>{formatMoney(point.salesRevenue, language)}</td>
                <td>{formatMoney(point.costOfGoodsSold, language)}</td>
                <td>{point.operatingExpenses == null ? '—' : formatMoney(point.operatingExpenses, language)}</td>
                <td className={Number(point.netProfit) < 0 ? 'evidence-loss' : ''}>{point.netProfit == null ? '—' : formatMoney(point.netProfit, language)}</td>
                <td>{formatMoney(point.outstandingCredit, language)}</td>
              </tr>
            ))}</tbody>
          </table>
        </div>
        {forecast?.available && <small>{t(language, 'forecastMethodNote')} {forecast.dataMonths} {t(language, 'monthsOfExpenseEvidence')}.</small>}
      </details>
    </section>
  )
}

function AiForecastPanel({ forecast, loading, error, language, onGenerate }) {
  const predictedProducts = (forecast?.productDemand || [])
    .filter((product) => Number(product.predictedDemand) > 0)
    .sort((left, right) => Number(right.predictedDemand) - Number(left.predictedDemand))
    .slice(0, 10)

  return (
    <section className="panel ai-forecast-panel" aria-label={t(language, 'aiForecastTitle')}>
      <div className="panel-heading ai-forecast-heading">
        <div>
          <span className="panel-kicker">{t(language, 'aiForecastTitle')}</span>
          <p>{t(language, 'aiForecastDescription')}</p>
        </div>
        <button type="button" className="button button--primary" onClick={onGenerate} disabled={loading}>
          {loading ? <span className="button-spinner" /> : <Icon name="sparkles" size={16} />}
          {loading ? t(language, 'aiForecastTraining') : t(language, 'aiForecastRun')}
        </button>
      </div>
      {error && <p className="inline-error" role="alert">{t(language, 'aiForecastError')} {error}</p>}
      {!forecast ? (
        <p className="ai-forecast-message" role="status">{t(language, 'aiForecastWaiting')}</p>
      ) : !forecast.demandAvailable ? (
        <p className="ai-forecast-message" role="status">{t(language, 'aiForecastInsufficient')}</p>
      ) : (
        <>
          <p className="ai-forecast-meta">{forecast.historyDays} {t(language, 'aiForecastHistory')} · {t(language, 'aiForecastMethod')}</p>
          <div className="ai-forecast-metrics">
            <div className="forecast-summary">
              <span className="panel-kicker">{t(language, 'aiForecastSales')}</span>
              <strong>{formatMoney(forecast.predictedSalesRevenue, language)}</strong>
            </div>
            <div className={`forecast-summary ${forecast.profitAvailable && Number(forecast.predictedNetProfit) < 0 ? 'forecast-summary--loss' : ''}`}>
              <span className="panel-kicker">{t(language, 'aiForecastProfit')}</span>
              {forecast.profitAvailable
                ? <strong>{formatMoney(forecast.predictedNetProfit, language)}</strong>
                : <small>{t(language, 'aiForecastProfitUnavailable')}</small>}
            </div>
          </div>
          <div className="ai-forecast-products">
            <h3>{t(language, 'aiForecastDemand')}</h3>
            {predictedProducts.length ? (
              <div className="table-scroll">
                <table className="data-table">
                  <thead><tr>
                    <th>{t(language, 'aiForecastProduct')}</th>
                    <th>{t(language, 'aiForecastCurrentStock')}</th>
                    <th>{t(language, 'aiForecastDemand30')}</th>
                    <th>{t(language, 'aiForecastRestock')}</th>
                  </tr></thead>
                  <tbody>{predictedProducts.map((product) => (
                    <tr key={product.productId}>
                      <td className="table-strong">{product.productName}</td>
                      <td>{formatQuantity(product.currentStock, language)} {unitLabel(language, product.unit)}</td>
                      <td>{formatQuantity(product.predictedDemand, language)} {unitLabel(language, product.unit)}</td>
                      <td>{formatQuantity(product.suggestedRestockQuantity, language)} {unitLabel(language, product.unit)}</td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            ) : <p className="ai-forecast-message">{t(language, 'aiForecastNoProducts')}</p>}
          </div>
        </>
      )}
    </section>
  )
}

function Overview({ dashboard, trends, aiForecast, aiForecastLoading, aiForecastError, onGenerateAiForecast, products, sales, loans, payments, auth, language, onNavigate, onCreateProduct, onCreateSale }) {
  const lowStock = products.filter((product) => product.quantity <= product.lowStockThreshold)
  const overdueLoans = loans.filter((loan) => loan.status === 'OVERDUE')
  const categoryCounts = useMemo(() => {
    const counts = new Map()
    products.forEach((product) => {
      const category = product.category || t(language, 'uncategorized')
      counts.set(category, (counts.get(category) || 0) + 1)
    })
    return [...counts.entries()].sort((a, b) => b[1] - a[1]).slice(0, 4)
  }, [products, language])
  const maxCategoryCount = Math.max(1, ...categoryCounts.map(([, count]) => count))

  return (
    <>
      <section className="welcome-banner">
        <div>
          <span className="welcome-eyebrow"><Icon name="sparkles" size={15} /> {t(language, 'ownerDashboard')}</span>
          <h1>{t(language, 'welcomeTitle')}</h1>
          <p>{t(language, 'welcomeDescription')}</p>
        </div>
        <div className="welcome-actions">
          <button type="button" className="button button--white" onClick={onCreateSale}><Icon name="plus" size={17} />{t(language, 'newSale')}</button>
          <button type="button" className="button button--outline-light" onClick={onCreateProduct}><Icon name="plus" size={17} />{t(language, 'addProduct')}</button>
        </div>
        <div className="banner-decoration banner-decoration--one" />
        <div className="banner-decoration banner-decoration--two" />
      </section>

      {(dashboard.lowStockProductCount > 0 || overdueLoans.length > 0) && (
        <div className="attention-banner">
          <span className="attention-icon"><Icon name="alert" size={18} /></span>
          <p>
            <strong>{t(language, 'attentionNeeded')}</strong>
            {' '}
            {dashboard.lowStockProductCount > 0 && `${dashboard.lowStockProductCount} ${t(language, 'lowStockProducts')}`}
            {dashboard.lowStockProductCount > 0 && overdueLoans.length > 0 ? ' · ' : ''}
            {overdueLoans.length > 0 && `${overdueLoans.length} ${t(language, 'overdueAccounts')}`}
          </p>
          <button type="button" onClick={() => onNavigate(dashboard.lowStockProductCount > 0 ? 'inventory' : 'loans')}>{t(language, 'review')} <span aria-hidden="true">→</span></button>
        </div>
      )}

      <section className="metrics-grid" aria-label={t(language, 'shopSummary')}>
        <MetricCard icon="inventory" tone="green" label={t(language, 'productsInCatalog')} value={dashboard.productCount.toLocaleString()} note={`${formatQuantity(dashboard.piecesInStock, language)} ${unitLabel(language, 'PIECE')} · ${formatQuantity(dashboard.kilogramsInStock, language)} ${unitLabel(language, 'KG')} · ${formatQuantity(dashboard.litersInStock, language)} ${unitLabel(language, 'LTR')}`} />
        <MetricCard icon="payments" tone="blue" label={t(language, 'stockRetailValue')} value={formatMoney(dashboard.inventoryRetailValue, language)} note={t(language, 'atSellingPrice')} />
        <MetricCard icon="sparkles" tone="gold" label={t(language, 'potentialMargin')} value={formatMoney(dashboard.potentialGrossMarginValue, language)} note={t(language, 'beforeExpenses')} />
        <MetricCard icon="loans" tone="purple" label={t(language, 'customerCredit')} value={formatMoney(dashboard.customerCreditOutstanding, language)} note={`${(dashboard.openLoanCount + dashboard.openSaleCount).toLocaleString()} ${t(language, 'openAccounts')}`} />
      </section>
      <section className="panel top-customer-card">
        <div><span className="panel-kicker">{t(language, 'topCustomer')}</span><strong>{dashboard.topCustomerName || '—'}</strong></div>
        <div><span className="panel-kicker">{t(language, 'totalPurchases')}</span><strong>{formatMoney(dashboard.topCustomerPurchases, language)}</strong></div>
      </section>

      <PeriodSummaryPanel auth={auth} language={language} />

      <div className="overview-grid">
        <section className="panel recent-panel">
          <div className="panel-heading">
            <div><span className="panel-kicker">{t(language, 'latestUpdates')}</span><h2>{t(language, 'recentPayments')}</h2></div>
            <button type="button" className="link-button" onClick={() => onNavigate('payments')}>{t(language, 'viewAll')} <span aria-hidden="true">→</span></button>
          </div>
          {payments.length ? (
            <div className="activity-list">
              {payments.slice(0, 5).map((payment) => (
                <div className="activity-row" key={payment.id}>
                  <span className={`activity-icon ${payment.saleId ? 'activity-icon--sale' : 'activity-icon--loan'}`}><Icon name={payment.revenueType === 'INTEREST_REVENUE' ? 'payments' : payment.saleId ? 'sales' : 'loans'} size={17} /></span>
                  <span className="activity-copy"><strong>{payment.revenueType === 'INTEREST_REVENUE' ? t(language, 'interestRevenue') : payment.saleId ? `${t(language, 'sale')} #${payment.saleId}` : `${t(language, 'loan')} #${payment.loanId}`}</strong><small>{payment.method?.replaceAll('_', ' ') || t(language, 'payment')} · {formatDate(payment.paidAt, language)}</small></span>
                  <strong className="activity-amount">{formatMoney(payment.amount, language)}</strong>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState title={t(language, 'noPaymentsYet')} text={t(language, 'paymentsAppearHere')} />
          )}
        </section>
        <section className="panel insight-panel">
          <div className="panel-heading">
            <div><span className="panel-kicker">{t(language, 'shopHealth')}</span><h2>{t(language, 'keepOnTrack')}</h2></div>
            <span className="insight-badge"><Icon name="sparkles" size={15} /> IDUKA</span>
          </div>
          <div className="insight-summary">
            <span className="insight-check"><Icon name="check" size={17} /></span>
            <p><strong>{lowStock.length || overdueLoans.length ? t(language, 'reviewSuggested') : t(language, 'lookingGood')}</strong><small>{lowStock.length || overdueLoans.length ? t(language, 'reviewSuggestedText') : t(language, 'lookingGoodText')}</small></p>
          </div>
          {categoryCounts.length ? (
            <div className="category-chart">
              <div className="chart-caption"><span>{t(language, 'catalogByCategory')}</span><span>{products.length} {t(language, 'productsLabel')}</span></div>
              {categoryCounts.map(([category, count], index) => (
                <div className="category-bar-row" key={category}>
                  <span>{category}</span>
                  <div className="category-track"><span className={`category-fill category-fill--${index}`} style={{ width: `${Math.max(8, (count / maxCategoryCount) * 100)}%` }} /></div>
                  <strong>{count}</strong>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState title={t(language, 'catalogEmpty')} text={t(language, 'catalogEmptyText')} action={t(language, 'addProduct')} onAction={onCreateProduct} />
          )}
          {lowStock.length > 0 && (
            <button type="button" className="insight-action" onClick={() => onNavigate('inventory')}>
              <Icon name="alert" size={16} /> {lowStock.length} {t(language, 'needRestock')} <span aria-hidden="true">→</span>
            </button>
          )}
        </section>
      </div>

      <section className="panel sales-preview">
        <div className="panel-heading">
          <div><span className="panel-kicker">{t(language, 'salesActivity')}</span><h2>{t(language, 'recentSales')}</h2></div>
          <button type="button" className="link-button" onClick={() => onNavigate('sales')}>{t(language, 'viewAll')} <span aria-hidden="true">→</span></button>
        </div>
        {sales.length ? (
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>{t(language, 'saleReference')}</th><th>{t(language, 'customer')}</th><th>{t(language, 'date')}</th><th>{t(language, 'total')}</th><th>{t(language, 'status')}</th><th>{t(language, 'balance')}</th></tr></thead>
              <tbody>{sales.slice(0, 4).map((sale) => (
                <tr key={sale.id}>
                  <td className="table-strong">#{sale.id}</td>
                  <td>{sale.customerName || t(language, 'walkInCustomer')}</td>
                  <td className="muted-cell">{formatDate(sale.createdAt, language)}</td>
                  <td className="table-strong">{formatMoney(sale.totalAmount, language)}</td>
                  <td><StatusBadge status={sale.status} language={language} /></td>
                  <td>{formatMoney(sale.outstandingBalance, language)}</td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        ) : (
          <EmptyState title={t(language, 'noSalesYet')} text={t(language, 'salesAppearHere')} action={t(language, 'newSale')} onAction={onCreateSale} />
        )}
      </section>
      <AiForecastPanel forecast={aiForecast} loading={aiForecastLoading} error={aiForecastError} language={language} onGenerate={onGenerateAiForecast} />
      <FinanceOutlook trends={trends} language={language} onNavigate={onNavigate} />
    </>
  )
}

function StatusBadge({ status, language }) {
  const normalized = (status || 'OPEN').toLowerCase().replaceAll('_', '-')
  const labelKeys = {
    paid: 'paid',
    settled: 'settled',
    unpaid: 'unpaid',
    open: 'open',
    overdue: 'overdue',
    'partially-paid': 'partiallyPaid',
  }
  return <span className={`status-badge status-badge--${normalized}`}>{t(language, labelKeys[normalized] || 'open')}</span>
}

function InventoryPage({ products, language, search, setSearch, pageInfo, onPageChange, onEdit, onAdjust, onHistory }) {
  const filteredProducts = useMemo(() => {
    const query = search.trim().toLocaleLowerCase()
    if (!query) return products
    return products.filter((product) => `${product.name} ${product.sku || ''} ${product.category || ''}`.toLocaleLowerCase().includes(query))
  }, [products, search])

  return (
    <section className="panel page-panel">
      <div className="panel-heading inventory-heading">
        <div><span className="panel-kicker">{t(language, 'stockControl')}</span><h2>{t(language, 'inventory')}</h2><p>{t(language, 'inventoryDescription')}</p></div>
        <button type="button" className="button button--primary" onClick={() => onEdit(null)}><Icon name="plus" size={17} />{t(language, 'addProduct')}</button>
      </div>
      <div className="table-tools">
        <label className="search-field"><Icon name="search" size={17} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder={t(language, 'searchProducts')} aria-label={t(language, 'searchProducts')} /></label>
        <span className="result-count">{filteredProducts.length} {t(language, 'productsLabel')} · {t(language, 'page')} {pageInfo.number + 1}</span>
      </div>
      <ProductTable products={filteredProducts} language={language} onEdit={onEdit} onAdjust={onAdjust} onHistory={onHistory} />
      <Pagination pageInfo={pageInfo} language={language} onPageChange={onPageChange} />
    </section>
  )
}

function SalesPage({ sales, language, pageInfo, onPageChange, onCreateSale, onRecordPayment }) {
  return (
    <section className="panel page-panel">
      <div className="panel-heading inventory-heading">
        <div><span className="panel-kicker">{t(language, 'salesActivity')}</span><h2>{t(language, 'sales')}</h2><p>{t(language, 'salesDescription')}</p></div>
        <button type="button" className="button button--primary" onClick={onCreateSale}><Icon name="plus" size={17} />{t(language, 'newSale')}</button>
      </div>
      {sales.length ? (
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>{t(language, 'saleReference')}</th><th>{t(language, 'customer')}</th><th>{t(language, 'items')}</th><th>{t(language, 'date')}</th><th>{t(language, 'total')}</th><th>{t(language, 'status')}</th><th>{t(language, 'balance')}</th><th>{t(language, 'actions')}</th></tr></thead>
            <tbody>{sales.map((sale) => (
              <tr key={sale.id}>
                <td className="table-strong">#{sale.id}</td>
                <td>{sale.customerName || t(language, 'walkInCustomer')}</td>
                <td>{(sale.items || []).length}</td>
                <td className="muted-cell">{formatDate(sale.createdAt, language)}</td>
                <td className="table-strong">{formatMoney(sale.totalAmount, language)}</td>
                <td><StatusBadge status={sale.status} language={language} /></td>
                <td>{formatMoney(sale.outstandingBalance, language)}</td>
                <td>{Number(sale.outstandingBalance) > 0 && <button type="button" className="text-action" onClick={() => onRecordPayment('sale', sale)}>{t(language, 'recordPayment')}</button>}</td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      ) : <EmptyState title={t(language, 'noSalesYet')} text={t(language, 'salesAppearHere')} action={t(language, 'newSale')} onAction={onCreateSale} />}
      <Pagination pageInfo={pageInfo} language={language} onPageChange={onPageChange} />
    </section>
  )
}

function CreditLimitForm({ customer, language, onSave }) {
  const [creditLimit, setCreditLimit] = useState(customer.creditLimit == null ? '' : String(customer.creditLimit))
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    try {
      await onSave(customer.customerId, creditLimit)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="credit-limit-form" onSubmit={submit}>
      <input
        aria-label={`${t(language, 'creditLimit')} — ${customer.name}`}
        type="number"
        min="0"
        step="1"
        value={creditLimit}
        onChange={(event) => setCreditLimit(event.target.value)}
        placeholder={t(language, 'noLimit')}
      />
      <button type="submit" className="text-action" disabled={busy}>{t(language, 'save')}</button>
    </form>
  )
}

function LoansPage({ loans, outstandingSales, customerSummaries, language, pageInfo, onPageChange, onCreateCredit, onRecordPayment, onSaveCreditLimit }) {
  return (
    <>
      <section className="panel page-panel">
        <div className="panel-heading">
          <div><span className="panel-kicker">{t(language, 'customerAccounts')}</span><h2>{t(language, 'customerTotals')}</h2><p>{t(language, 'customerTotalsDescription')}</p></div>
        </div>
        {customerSummaries.length ? (
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>{t(language, 'customer')}</th><th>{t(language, 'phone')}</th><th>{t(language, 'totalPurchases')}</th><th>{t(language, 'balance')}</th><th>{t(language, 'creditLimit')}</th><th>{t(language, 'transactions')}</th></tr></thead>
              <tbody>{customerSummaries.map((customer) => (
                <tr key={`${customer.customerId}-${customer.creditLimit ?? ''}`}>
                  <td className="table-strong">{customer.name}</td>
                  <td className="muted-cell">{customer.phone || '—'}</td>
                  <td>{formatMoney(customer.totalPurchases, language)}</td>
                  <td className="table-strong">{formatMoney(customer.outstandingCredit, language)}</td>
                  <td><CreditLimitForm customer={customer} language={language} onSave={onSaveCreditLimit} /></td>
                  <td>{customer.transactionCount}</td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        ) : <EmptyState title={t(language, 'noCustomersYet')} text={t(language, 'customerTotalsDescription')} />}
        <Pagination pageInfo={pageInfo.customers} language={language} onPageChange={(page) => onPageChange('customers', page)} />
      </section>
      <section className="panel page-panel">
        <div className="panel-heading inventory-heading">
          <div><span className="panel-kicker">{t(language, 'customerAccounts')}</span><h2>{t(language, 'loans')}</h2><p>{t(language, 'loansDescription')}</p></div>
          <button type="button" className="button button--primary" onClick={onCreateCredit}><Icon name="plus" size={17} />{t(language, 'addLoan')}</button>
        </div>
        {loans.length ? (
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>{t(language, 'customer')}</th><th>{t(language, 'phone')}</th><th>{t(language, 'dueDate')}</th><th>{t(language, 'amount')}</th><th>{t(language, 'paid')}</th><th>{t(language, 'balance')}</th><th>{t(language, 'status')}</th><th>{t(language, 'actions')}</th></tr></thead>
              <tbody>{loans.map((loan) => (
                <tr key={loan.id}>
                  <td><span className="table-strong">{loan.customerName}</span><small className="table-subline">#{loan.id}</small></td>
                  <td className="muted-cell">{loan.customerPhone || '—'}</td>
                  <td className="muted-cell">{loan.dueDate ? formatDate(loan.dueDate, language) : '—'}</td>
                  <td>{formatMoney(loan.amount, language)}</td>
                  <td>{formatMoney(loan.amountPaid, language)}</td>
                  <td className="table-strong">{formatMoney(loan.outstandingBalance, language)}</td>
                  <td><StatusBadge status={loan.status} language={language} /></td>
                  <td>{Number(loan.outstandingBalance) > 0 && <button type="button" className="text-action" onClick={() => onRecordPayment('loan', loan)}>{t(language, 'recordPayment')}</button>}</td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        ) : <EmptyState title={t(language, 'noLoansYet')} text={t(language, 'loansAppearHere')} action={t(language, 'addLoan')} onAction={onCreateCredit} />}
        <Pagination pageInfo={pageInfo.loans} language={language} onPageChange={(page) => onPageChange('loans', page)} />
      </section>
      <section className="panel page-panel">
        <div className="panel-heading">
          <div><span className="panel-kicker">{t(language, 'salesActivity')}</span><h2>{t(language, 'outstandingSales')}</h2><p>{t(language, 'outstandingSalesDescription')}</p></div>
        </div>
        {outstandingSales.length ? (
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>{t(language, 'saleReference')}</th><th>{t(language, 'customer')}</th><th>{t(language, 'date')}</th><th>{t(language, 'total')}</th><th>{t(language, 'paid')}</th><th>{t(language, 'balance')}</th><th>{t(language, 'actions')}</th></tr></thead>
              <tbody>{outstandingSales.map((sale) => (
                <tr key={sale.id}>
                  <td className="table-strong">#{sale.id}</td>
                  <td>{sale.customerName || t(language, 'walkInCustomer')}</td>
                  <td className="muted-cell">{formatDate(sale.createdAt, language)}</td>
                  <td>{formatMoney(sale.totalAmount, language)}</td>
                  <td>{formatMoney(sale.amountPaid, language)}</td>
                  <td className="table-strong">{formatMoney(sale.outstandingBalance, language)}</td>
                  <td><button type="button" className="text-action" onClick={() => onRecordPayment('sale', sale)}>{t(language, 'recordPayment')}</button></td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        ) : <EmptyState title={t(language, 'noOutstandingSales')} text={t(language, 'noOutstandingSalesDescription')} />}
        <Pagination pageInfo={pageInfo.saleCredit} language={language} onPageChange={(page) => onPageChange('saleCredit', page)} />
      </section>
    </>
  )
}

function ExpensesPage({ expenses, language, pageInfo, onPageChange, onCreateExpense, onDeleteExpense }) {
  return (
    <section className="panel page-panel">
      <div className="panel-heading inventory-heading">
        <div><span className="panel-kicker">{t(language, 'profitAndLoss')}</span><h2>{t(language, 'expenses')}</h2><p>{t(language, 'expensesDescription')}</p></div>
        <button type="button" className="button button--primary" onClick={onCreateExpense}><Icon name="plus" size={17} />{t(language, 'addExpense')}</button>
      </div>
      {expenses.length ? (
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>{t(language, 'date')}</th><th>{t(language, 'description')}</th><th>{t(language, 'category')}</th><th>{t(language, 'amount')}</th><th>{t(language, 'actions')}</th></tr></thead>
            <tbody>{expenses.map((expense) => (
              <tr key={expense.id}>
                <td className="muted-cell">{formatDate(expense.incurredOn, language)}</td>
                <td className="table-strong">{expense.description}</td>
                <td>{expense.category || '—'}</td>
                <td>{formatMoney(expense.amount, language)}</td>
                <td><button type="button" className="text-action expense-delete" onClick={() => onDeleteExpense(expense)}>{t(language, 'delete')}</button></td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      ) : <EmptyState title={t(language, 'noExpensesYet')} text={t(language, 'expensesDescription')} action={t(language, 'addExpense')} onAction={onCreateExpense} />}
      <Pagination pageInfo={pageInfo} language={language} onPageChange={onPageChange} />
    </section>
  )
}

function PaymentsPage({ payments, interestRevenue, language, pageInfo, onPageChange }) {
  return (
    <section className="panel page-panel">
      <div className="panel-heading inventory-heading">
        <div><span className="panel-kicker">{t(language, 'moneyIn')}</span><h2>{t(language, 'payments')}</h2><p>{t(language, 'paymentsDescription')}</p><p><strong>{t(language, 'interestRevenue')}:</strong> {formatMoney(interestRevenue, language)}</p></div>
      </div>
      {payments.length ? (
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>{t(language, 'paymentReference')}</th><th>{t(language, 'relatedTo')}</th><th>{t(language, 'method')}</th><th>{t(language, 'date')}</th><th>{t(language, 'amount')}</th></tr></thead>
            <tbody>{payments.map((payment) => (
              <tr key={payment.id}>
                <td className="table-strong">#{payment.id}</td>
                <td>{payment.revenueType === 'INTEREST_REVENUE' ? t(language, 'interestRevenue') : payment.saleId ? `${t(language, 'sale')} #${payment.saleId}` : payment.loanId ? `${t(language, 'loan')} #${payment.loanId}` : t(language, 'payment')}</td>
                <td><span className="method-pill">{payment.method?.replaceAll('_', ' ') || t(language, 'payment')}</span></td>
                <td className="muted-cell">{formatDate(payment.paidAt, language)}</td>
                <td className="table-strong">{formatMoney(payment.amount, language)}</td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      ) : <EmptyState title={t(language, 'noPaymentsYet')} text={t(language, 'paymentsAppearHere')} />}
      <Pagination pageInfo={pageInfo} language={language} onPageChange={onPageChange} />
    </section>
  )
}

function ActionDialog({ dialog, products, language, onClose, onSubmit }) {
  const [form, setForm] = useState(() => getInitialForm(dialog, products))
  const [today] = useState(() => new Date().toISOString().slice(0, 10))
  const [error, setError] = useState(dialog.error || '')
  const [busy, setBusy] = useState(false)
  const copy = (key) => t(language, key)
  const setField = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
  const selectedSaleProduct = dialog.type === 'sale'
    ? products.find((product) => String(product.id) === form.productId)
    : null
  const saleQuantity = Number(form.quantity)
  const saleTotal = selectedSaleProduct && Number.isFinite(saleQuantity) && saleQuantity > 0
    ? Number(selectedSaleProduct.unitPrice) * saleQuantity
    : 0

  if (dialog.type === 'history') {
    return (
      <ModalPortal>
        <div className="dialog-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
          <section className="dialog-card" role="dialog" aria-modal="true" aria-labelledby="dialog-title">
            <div className="dialog-heading"><div><span className="panel-kicker">{copy('inventory')}</span><h2 id="dialog-title">{copy('stockHistory')}</h2><p>{dialog.product.name}</p></div><button type="button" className="icon-button" onClick={onClose} aria-label={copy('close')}><Icon name="close" /></button></div>
            {dialog.loading ? <div className="loading-inline"><span className="button-spinner" />{copy('loadingHistory')}</div> : dialog.error ? <div className="inline-error" role="alert">{dialog.error}</div> : dialog.movements?.length ? (
              <div className="movement-list">{dialog.movements.map((movement) => (
                <div className="movement-row" key={movement.id}>
                  <span className={`movement-sign ${movement.quantityChange < 0 ? 'movement-sign--down' : ''}`}><Icon name={movement.quantityChange < 0 ? 'arrowDown' : 'arrowUp'} size={17} /></span>
                  <span className="movement-copy"><strong>{movement.reason || movement.movementType}</strong><small>{movement.movementType?.replaceAll('_', ' ')} · {formatDate(movement.createdAt, language)}</small></span>
                  <span className="movement-quantity">{movement.quantityChange > 0 ? '+' : ''}{formatQuantity(movement.quantityChange, language)} {unitLabel(language, dialog.product.unit)}<small>{copy('after')} {formatQuantity(movement.quantityAfter, language)} {unitLabel(language, dialog.product.unit)}</small></span>
                </div>
              ))}</div>
            ) : <EmptyState title={copy('noStockHistory')} text={copy('noStockHistoryText')} />}
          </section>
        </div>
      </ModalPortal>
    )
  }

  const isProduct = dialog.type === 'product'
  const isEditing = isProduct && Boolean(dialog.product)
  const titleKey = {
    product: isEditing ? 'editProduct' : 'addProduct',
    stock: 'adjustStock',
    sale: dialog.creditMode ? 'addLoan' : 'newSale',
    loan: 'addLoan',
    payment: 'recordPayment',
    expense: 'addExpense',
  }[dialog.type]

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      await onSubmit(dialog.type, form, dialog)
    } catch (submitError) {
      setError(submitError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <ModalPortal>
      <div className="dialog-backdrop dialog-backdrop--form" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
        <section className="dialog-card dialog-card--form" role="dialog" aria-modal="true" aria-labelledby="dialog-title">
          <div className="dialog-heading">
            <div><span className="panel-kicker">{copy('shopManagement')}</span><h2 id="dialog-title">{copy(titleKey)}</h2><p>{dialog.creditMode ? copy('creditSaleDialogDescription') : getDialogDescription(dialog.type, language)}</p></div>
            <button type="button" className="icon-button" onClick={onClose} aria-label={copy('close')}><Icon name="close" /></button>
          </div>
          <form className="form-stack dialog-form" onSubmit={submit}>
            {dialog.type === 'product' && (
            <>
              <div className="field-grid">
                <label className="field"><span>{copy('productName')}</span><input name="name" value={form.name} onChange={setField} required maxLength={160} /></label>
                <label className="field"><span>{copy('sku')} <small>{copy('optional')}</small></span><input name="sku" value={form.sku} onChange={setField} /></label>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('category')}</span><input name="category" value={form.category} onChange={setField} placeholder={copy('categoryPlaceholder')} /></label>
                <label className="field"><span>{copy('unit')}</span><select name="unit" value={form.unit} onChange={setField}><option value="PIECE">{copy('unitPiece')}</option><option value="KG">{copy('unitKilogram')}</option><option value="LTR">{copy('unitLiter')}</option></select></label>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('quantity')} ({unitLabel(language, form.unit)})</span><input name="quantity" type="number" min="0" step={form.unit === 'PIECE' ? '1' : '0.001'} value={form.quantity} onChange={setField} required /></label>
                <label className="field"><span>{copy('lowStockThreshold')} ({unitLabel(language, form.unit)})</span><input name="lowStockThreshold" type="number" min="0" step={form.unit === 'PIECE' ? '1' : '0.001'} value={form.lowStockThreshold} onChange={setField} required /></label>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('unitCost')} <small>RWF</small></span><input name="unitCost" type="number" min="0" step="1" value={form.unitCost} onChange={setField} required /></label>
                <label className="field"><span>{copy('sellingPrice')} <small>RWF</small></span><input name="unitPrice" type="number" min="0" step="1" value={form.unitPrice} onChange={setField} required /></label>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('productPhotoUrl')} <small>{copy('optional')}</small></span><input name="imageUrl" type="url" value={form.imageUrl} onChange={setField} placeholder="https://" /></label>
              </div>
              <p className="form-note">{copy('photoUrlNote')}</p>
            </>
            )}
            {dialog.type === 'stock' && (
            <>
              <div className="selected-product"><ProductThumbnail product={dialog.product} /><span><strong>{dialog.product.name}</strong><small>{copy('currentStock')}: {formatQuantity(dialog.product.quantity, language)} {unitLabel(language, dialog.product.unit)}</small></span></div>
              <label className="field"><span>{copy('quantityChange')} ({unitLabel(language, dialog.product.unit)})</span><input name="quantityChange" type="number" step={dialog.product.unit === 'PIECE' ? '1' : '0.001'} value={form.quantityChange} onChange={setField} required /></label>
              <small className="field-hint">{copy('stockChangeHint')}</small>
              <label className="field"><span>{copy('reason')}</span><input name="reason" value={form.reason} onChange={setField} placeholder={copy('reasonPlaceholder')} /></label>
            </>
            )}
            {dialog.type === 'sale' && (
            <>
              <div className="field-grid">
                <label className="field"><span>{copy('customer')} {!dialog.creditMode && <small>{copy('optional')}</small>}</span><input name="customerName" value={form.customerName} onChange={setField} placeholder={copy('walkInCustomer')} required={Boolean(dialog.creditMode)} /></label>
                <label className="field"><span>{copy('phone')} <small>{copy('optional')}</small></span><input name="customerPhone" type="tel" value={form.customerPhone} onChange={setField} placeholder="+250" /></label>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('product')}</span><select name="productId" value={form.productId} onChange={setField} required disabled={!products.length}><option value="">{copy('chooseProduct')}</option>{products.filter((product) => product.quantity > 0).map((product) => <option value={product.id} key={product.id}>{product.name} · {formatMoney(product.unitPrice, language)} · {product.quantity} {copy('left')}</option>)}</select></label>
                <label className="field"><span>{copy('quantity')} ({selectedSaleProduct ? unitLabel(language, selectedSaleProduct.unit) : ''})</span><input name="quantity" type="number" min={selectedSaleProduct?.unit === 'PIECE' ? '1' : '0.001'} step={selectedSaleProduct?.unit === 'PIECE' ? '1' : '0.001'} value={form.quantity} onChange={setField} required /></label>
              </div>
              {!products.some((product) => product.quantity > 0) && <div className="inline-note">{copy('noStockForSale')}</div>}
              <div className="sale-total" aria-live="polite">
                <span>{copy('totalToPay')}</span>
                <strong>{formatMoney(saleTotal, language)}</strong>
              </div>
              <div className="field-grid">
                <label className="field"><span>{copy('amountReceived')} <small>{copy('optional')}</small></span><input name="paymentAmount" type="number" min="0" step="1" value={form.paymentAmount} onChange={setField} placeholder="0" /></label>
                <label className="field"><span>{copy('paymentMethod')}</span><select name="method" value={form.method} onChange={setField}>{paymentMethods.map((method) => <option value={method} key={method}>{copy(`method_${method}`)}</option>)}</select></label>
              </div>
              <p className="form-note">{copy(dialog.creditMode ? 'creditSalePaymentNote' : 'salePaymentNote')}</p>
            </>
            )}
            {dialog.type === 'loan' && (
            <>
              <label className="field"><span>{copy('customerName')}</span><input name="customerName" value={form.customerName} onChange={setField} required /></label>
              <div className="field-grid">
                <label className="field"><span>{copy('phone')} <small>{copy('optional')}</small></span><input name="customerPhone" type="tel" value={form.customerPhone} onChange={setField} placeholder="+250" /></label>
                <label className="field"><span>{copy('loanAmount')} <small>RWF</small></span><input name="amount" type="number" min="1" step="1" value={form.amount} onChange={setField} required /></label>
              </div>
              <label className="field"><span>{copy('dueDate')} <small>{copy('optional')}</small></span><input name="dueDate" type="date" value={form.dueDate} onChange={setField} /></label>
              <label className="field"><span>{copy('notes')} <small>{copy('optional')}</small></span><textarea name="notes" rows="3" value={form.notes} onChange={setField} /></label>
            </>
            )}
            {dialog.type === 'payment' && (
            <>
              <div className="selected-product selected-product--payment">
                <span className="promise-icon"><Icon name={dialog.kind === 'sale' ? 'sales' : 'loans'} size={18} /></span>
                <span><strong>{dialog.kind === 'sale' ? copy('sale') : copy('loan')} #{dialog.record.id} · {dialog.record.customerName || copy('walkInCustomer')}</strong><small>{copy('outstanding')}: {formatMoney(dialog.record.outstandingBalance, language)}</small></span>
              </div>
              <label className="field"><span>{copy('amount')} <small>RWF</small></span><input name="amount" type="number" min="1" step="1" value={form.amount} onChange={setField} required /></label>
              <p className="form-note">{copy('paymentExcessNote')}</p>
              <label className="field"><span>{copy('paymentMethod')}</span><select name="method" value={form.method} onChange={setField}>{paymentMethods.map((method) => <option value={method} key={method}>{copy(`method_${method}`)}</option>)}</select></label>
              <label className="field"><span>{copy('reference')} <small>{copy('optional')}</small></span><input name="reference" value={form.reference} onChange={setField} /></label>
              <label className="field"><span>{copy('notes')} <small>{copy('optional')}</small></span><textarea name="notes" rows="2" value={form.notes} onChange={setField} /></label>
            </>
            )}
            {dialog.type === 'expense' && (
            <>
              <label className="field"><span>{copy('description')}</span><input name="description" value={form.description} onChange={setField} required maxLength={180} /></label>
              <div className="field-grid">
                <label className="field"><span>{copy('category')} <small>{copy('optional')}</small></span><input name="category" value={form.category} onChange={setField} maxLength={80} /></label>
                <label className="field"><span>{copy('amount')} <small>RWF</small></span><input name="amount" type="number" min="1" step="1" value={form.amount} onChange={setField} required /></label>
              </div>
              <label className="field"><span>{copy('date')}</span><input name="incurredOn" type="date" value={form.incurredOn} onChange={setField} max={today} required /></label>
              <p className="form-note">{copy('expenseTrackingNote')}</p>
            </>
            )}
            {error && <div className="inline-error" role="alert">{error}</div>}
            <div className="dialog-actions">
              <button type="button" className="button button--secondary" onClick={onClose} disabled={busy}>{copy('cancel')}</button>
              <button type="submit" className="button button--primary" disabled={busy || (dialog.type === 'sale' && !products.some((product) => product.quantity > 0))}>
                {busy ? <span className="button-spinner" /> : null}{busy ? copy('saving') : copy(isEditing ? 'saveChanges' : 'save')}
              </button>
            </div>
          </form>
        </section>
      </div>
    </ModalPortal>
  )
}

function getInitialForm(dialog, products) {
  if (dialog.type === 'product' && dialog.product) {
    const { name, sku, category, quantity, unit, unitCost, unitPrice, lowStockThreshold, imageUrl } = dialog.product
    return { name, sku: sku || '', category: category || '', quantity: String(quantity), unit: unit || 'PIECE', unitCost: String(unitCost), unitPrice: String(unitPrice), lowStockThreshold: String(lowStockThreshold), imageUrl: imageUrl || '' }
  }
  if (dialog.type === 'product') return { name: '', sku: '', category: '', quantity: '0', unit: 'PIECE', unitCost: '', unitPrice: '', lowStockThreshold: '5', imageUrl: '' }
  if (dialog.type === 'stock') return { quantityChange: '', reason: '' }
  if (dialog.type === 'sale') return { customerName: '', customerPhone: '', productId: products.find((product) => product.quantity > 0)?.id?.toString() || '', quantity: '1', paymentAmount: '', method: 'CASH' }
  if (dialog.type === 'loan') return { customerName: '', customerPhone: '', amount: '', dueDate: '', notes: '' }
  if (dialog.type === 'payment') return { amount: '', method: 'CASH', reference: '', notes: '' }
  if (dialog.type === 'expense') return { description: '', category: '', amount: '', incurredOn: new Date().toISOString().slice(0, 10) }
  return {}
}

function getDialogDescription(type, language) {
  const key = { product: 'productDialogDescription', stock: 'stockDialogDescription', sale: 'saleDialogDescription', loan: 'loanDialogDescription', payment: 'paymentDialogDescription', expense: 'expenseTrackingNote' }[type]
  return t(language, key)
}

function App() {
  const [currentYear] = useState(() => new Date().getFullYear())
  const [theme, setTheme] = useState(() => localStorage.getItem('iduka-theme') === 'dark' ? 'dark' : 'light')
  const [language, setLanguage] = useState(() => localStorage.getItem('iduka-language') === 'rw' ? 'rw' : 'en')
  const [brightness, setBrightness] = useState(() => {
    const savedBrightness = Number(localStorage.getItem('iduka-brightness'))
    return Number.isFinite(savedBrightness) && savedBrightness >= MIN_BRIGHTNESS && savedBrightness <= MAX_BRIGHTNESS
      ? savedBrightness
      : DEFAULT_BRIGHTNESS
  })
  const [auth, setAuth] = useState(null)
  const [isAuthenticated, setIsAuthenticated] = useState(false)
  const [authReady, setAuthReady] = useState(false)
  const [authRestoreError, setAuthRestoreError] = useState('')
  const [shop, setShop] = useState(null)
  const [activeTab, setActiveTab] = useState('overview')
  const [dashboard, setDashboard] = useState(null)
  const [trends, setTrends] = useState(null)
  const [aiForecast, setAiForecast] = useState(null)
  const [aiForecastLoading, setAiForecastLoading] = useState(false)
  const [aiForecastError, setAiForecastError] = useState('')
  const aiForecastRequestId = useRef(0)
  const [products, setProducts] = useState([])
  const [sales, setSales] = useState([])
  const [outstandingSales, setOutstandingSales] = useState([])
  const [loans, setLoans] = useState([])
  const [customerSummaries, setCustomerSummaries] = useState([])
  const [expenses, setExpenses] = useState([])
  const [payments, setPayments] = useState([])
  const [pageNumbers, setPageNumbers] = useState({ inventory: 0, sales: 0, loans: 0, saleCredit: 0, customers: 0, expenses: 0, payments: 0 })
  const [pageInfo, setPageInfo] = useState({
    inventory: { number: 0, totalPages: 0, totalElements: 0 },
    sales: { number: 0, totalPages: 0, totalElements: 0 },
    loans: { number: 0, totalPages: 0, totalElements: 0 },
    saleCredit: { number: 0, totalPages: 0, totalElements: 0 },
    customers: { number: 0, totalPages: 0, totalElements: 0 },
    expenses: { number: 0, totalPages: 0, totalElements: 0 },
    payments: { number: 0, totalPages: 0, totalElements: 0 },
  })
  const [loading, setLoading] = useState(false)
  const [workspaceError, setWorkspaceError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState(null)
  const [notice, setNotice] = useState('')
  const [notifications, setNotifications] = useState([])
  const [assistantOpen, setAssistantOpen] = useState(false)
  const [search, setSearch] = useState('')

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('iduka-theme', theme)
  }, [theme])

  useEffect(() => {
    localStorage.setItem('iduka-language', language)
  }, [language])

  useEffect(() => {
    document.documentElement.style.setProperty('--app-brightness', `${brightness}%`)
    localStorage.setItem('iduka-brightness', String(brightness))
  }, [brightness])

  useEffect(() => {
    let active = true
    apiRequest('/auth/me', { timeoutMs: 10_000 }).then((profile) => {
      if (!active) return
      setShop(profile)
      setIsAuthenticated(true)
    }).catch((restoreError) => {
      if (active && restoreError.status !== 401) {
        setAuthRestoreError(
          restoreError.code === 'TIMEOUT'
            ? AUTH_RESTORE_TIMEOUT
            : restoreError.message,
        )
      }
    }).finally(() => {
      if (active) setAuthReady(true)
    })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!isAuthenticated) return undefined
    let active = true
    setLoading(true)
    setWorkspaceError('')
    Promise.all([
      apiRequest('/analytics/dashboard', { auth }),
      apiRequest('/analytics/trends', { auth }),
      apiRequest(`/products?page=${pageNumbers.inventory}&size=${PAGE_SIZE}&sort=name,asc`, { auth }),
      apiRequest(`/sales?page=${pageNumbers.sales}&size=${PAGE_SIZE}&sort=createdAt,desc`, { auth }),
      apiRequest(`/loans?page=${pageNumbers.loans}&size=${PAGE_SIZE}&sort=createdAt,desc`, { auth }),
      apiRequest(`/sales/outstanding?page=${pageNumbers.saleCredit}&size=${PAGE_SIZE}&sort=createdAt,desc`, { auth }),
      apiRequest(`/customers?page=${pageNumbers.customers}&size=${PAGE_SIZE}&sort=name,asc`, { auth }),
      apiRequest(`/expenses?page=${pageNumbers.expenses}&size=${PAGE_SIZE}&sort=incurredOn,desc`, { auth }),
      apiRequest(`/payments?page=${pageNumbers.payments}&size=${PAGE_SIZE}&sort=paidAt,desc`, { auth }),
    ]).then(([analytics, financialTrends, productPage, salePage, loanPage, outstandingSalePage, customerPage, expensePage, paymentPage]) => {
      if (!active) return
      if (!analytics || typeof analytics.productCount !== 'number'
        || !['piecesInStock', 'kilogramsInStock', 'litersInStock'].every((key) => Number.isFinite(Number(analytics[key])))) {
        throw new Error('The IDUKA service returned unexpected dashboard analytics.')
      }
      if (!financialTrends || !Array.isArray(financialTrends.history) || !Array.isArray(financialTrends.creditWarnings)) {
        throw new Error('The IDUKA service returned unexpected financial trend data.')
      }
      const nextPageInfo = {
        inventory: readPageMetadata(productPage, 'products'),
        sales: readPageMetadata(salePage, 'sales'),
        loans: readPageMetadata(loanPage, 'customer credit'),
        saleCredit: readPageMetadata(outstandingSalePage, 'outstanding sales'),
        customers: readPageMetadata(customerPage, 'customers'),
        expenses: readPageMetadata(expensePage, 'expenses'),
        payments: readPageMetadata(paymentPage, 'payments'),
      }
      setDashboard(analytics)
      setTrends(financialTrends)
      setProducts(productPage.content)
      setSales(salePage.content)
      setOutstandingSales(outstandingSalePage.content)
      setLoans(loanPage.content)
      setCustomerSummaries(customerPage.content)
      setExpenses(expensePage.content)
      setPayments(paymentPage.content)
      setPageInfo(nextPageInfo)
    }).catch((loadError) => {
      if (active) setWorkspaceError(loadError.message)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [auth, isAuthenticated, pageNumbers, reloadKey])

  useEffect(() => {
    if (!notice) return undefined
    const timeout = window.setTimeout(() => setNotice(''), 3600)
    return () => window.clearTimeout(timeout)
  }, [notice])

  const invalidateAiForecast = () => {
    aiForecastRequestId.current += 1
    setAiForecast(null)
    setAiForecastLoading(false)
    setAiForecastError('')
  }

  const addNotification = (message) => {
    setNotifications((current) => prependNotification(current, message))
  }

  const recordAction = (message) => {
    addNotification(message)
    setNotice(message)
  }

  const handleAuthenticated = (header, profile) => {
    invalidateAiForecast()
    setAuth(header)
    setIsAuthenticated(true)
    setAuthRestoreError('')
    setShop(profile)
    setNotifications([])
    setAssistantOpen(false)
    setActiveTab('overview')
  }

  const logout = async () => {
    invalidateAiForecast()
    try {
      await apiRequest('/auth/logout', { auth, method: 'POST' })
    } catch (logoutError) {
      setNotice(`${t(language, 'signOutFailed')} ${logoutError.message}`)
    }
    setAuth(null)
    setIsAuthenticated(false)
    setShop(null)
    setDashboard(null)
    setTrends(null)
    setProducts([])
    setSales([])
    setLoans([])
    setExpenses([])
    setPayments([])
    setNotifications([])
    setAssistantOpen(false)
    setPageNumbers({ inventory: 0, sales: 0, loans: 0, saleCredit: 0, customers: 0, expenses: 0, payments: 0 })
    setWorkspaceError('')
    setDialog(null)
  }

  const generateAiForecast = async () => {
    const requestId = aiForecastRequestId.current + 1
    aiForecastRequestId.current = requestId
    setAiForecastLoading(true)
    setAiForecastError('')
    try {
      const forecast = await apiRequest('/analytics/ai-forecast', { auth, timeoutMs: 120_000 })
      if (requestId === aiForecastRequestId.current) {
        setAiForecast(forecast)
      }
    } catch (forecastError) {
      if (requestId === aiForecastRequestId.current) {
        setAiForecastError(forecastError.message)
      }
    } finally {
      if (requestId === aiForecastRequestId.current) {
        setAiForecastLoading(false)
      }
    }
  }

  const openStockHistory = async (product) => {
    setDialog({ type: 'history', product, movements: [], loading: true })
    try {
      const page = await apiRequest(`/products/${product.id}/stock-movements?page=0&size=50&sort=createdAt,desc`, { auth })
      setDialog((current) => current?.type === 'history' && current.product.id === product.id ? { ...current, movements: readPageContent(page, 'stock history'), loading: false } : current)
    } catch (historyError) {
      setDialog((current) => current?.type === 'history' && current.product.id === product.id ? { ...current, error: historyError.message, loading: false } : current)
    }
  }

  const saveCustomerCreditLimit = async (customerId, rawLimit) => {
    const creditLimit = rawLimit === '' ? null : Number(rawLimit)
    try {
      if (creditLimit !== null && (!Number.isFinite(creditLimit) || creditLimit < 0)) {
        throw new Error(t(language, 'creditLimitInvalid'))
      }
      await apiRequest(`/customers/${customerId}/credit-limit`, {
        auth,
        method: 'PUT',
        body: { creditLimit },
      })
      recordAction(t(language, 'creditLimitSaved'))
      setReloadKey((key) => key + 1)
    } catch (saveError) {
      setNotice(saveError.message)
    }
  }

  const deleteExpense = async (expense) => {
    if (!window.confirm(t(language, 'confirmDeleteExpense'))) return
    try {
      await apiRequest(`/expenses/${expense.id}`, { auth, method: 'DELETE' })
      recordAction(t(language, 'expenseDeleted'))
      invalidateAiForecast()
      setPageNumbers((current) => ({ ...current, expenses: 0 }))
      setReloadKey((key) => key + 1)
    } catch (deleteError) {
      setNotice(deleteError.message)
    }
  }

  const submitDialog = async (type, values, currentDialog) => {
    if (type === 'product') {
      const body = {
        name: values.name.trim(),
        sku: values.sku.trim() || null,
        category: values.category.trim() || null,
        quantity: Number(values.quantity),
        unit: values.unit,
        unitCost: Number(values.unitCost),
        unitPrice: Number(values.unitPrice),
        lowStockThreshold: Number(values.lowStockThreshold),
        imageUrl: values.imageUrl.trim() || null,
      }
      const editing = currentDialog.product
      await apiRequest(editing ? `/products/${editing.id}` : '/products', { auth, method: editing ? 'PUT' : 'POST', body })
      recordAction(t(language, editing ? 'productUpdated' : 'productAdded'))
    } else if (type === 'stock') {
      const quantityChange = Number(values.quantityChange)
      const isPieceProduct = currentDialog.product.unit === 'PIECE'
      if (!Number.isFinite(quantityChange) || quantityChange === 0 || (isPieceProduct && !Number.isInteger(quantityChange))) throw new Error(t(language, 'stockChangeValidation'))
      await apiRequest(`/products/${currentDialog.product.id}/stock-adjustments`, { auth, method: 'POST', body: { quantityChange, reason: values.reason.trim() || null } })
      recordAction(t(language, 'stockUpdated'))
    } else if (type === 'sale') {
      const product = products.find((item) => item.id === Number(values.productId))
      const quantity = Number(values.quantity)
      if (!product || !Number.isFinite(quantity) || quantity <= 0 || (product.unit === 'PIECE' && !Number.isInteger(quantity))) throw new Error(t(language, 'saleValidation'))
      if (currentDialog.creditMode && !values.customerName.trim()) throw new Error(t(language, 'customerRequired'))
      if (quantity > product.quantity) throw new Error(t(language, 'insufficientStock'))
      const received = Number(values.paymentAmount || 0)
      if (!Number.isFinite(received) || received < 0) throw new Error(t(language, 'paymentAmountInvalid'))
      const sale = await apiRequest('/sales', {
        auth,
        method: 'POST',
        body: { customerName: values.customerName.trim() || null, customerPhone: values.customerPhone.trim() || null, items: [{ productId: product.id, quantity }] },
      })
      addNotification(t(language, currentDialog.creditMode ? 'creditSaleSaved' : 'saleSaved'))
      if (received > 0) {
        try {
          await apiRequest(`/sales/${sale.id}/payments`, { auth, method: 'POST', body: { amount: received, method: values.method } })
          addNotification(t(language, 'paymentSaved'))
        } catch (paymentError) {
          setReloadKey((key) => key + 1)
          throw new Error(`${t(language, 'saleSavedPaymentFailed')} ${paymentError.message}`)
        }
      }
      setNotice(t(language, currentDialog.creditMode
        ? received > 0 ? 'creditSaleAndPaymentSaved' : 'creditSaleSaved'
        : received > 0 ? 'saleAndPaymentSaved' : 'saleSaved'))
    } else if (type === 'loan') {
      await apiRequest('/loans', {
        auth,
        method: 'POST',
        body: {
          customerName: values.customerName.trim(),
          customerPhone: values.customerPhone.trim() || null,
          amount: Number(values.amount),
          dueDate: values.dueDate || null,
          notes: values.notes.trim() || null,
        },
      })
      recordAction(t(language, 'loanSaved'))
    } else if (type === 'payment') {
      const path = currentDialog.kind === 'sale' ? `/sales/${currentDialog.record.id}/payments` : `/loans/${currentDialog.record.id}/payments`
      await apiRequest(path, { auth, method: 'POST', body: { amount: Number(values.amount), method: values.method, reference: values.reference.trim() || null, notes: values.notes.trim() || null } })
      recordAction(t(language, 'paymentSaved'))
    } else if (type === 'expense') {
      await apiRequest('/expenses', {
        auth,
        method: 'POST',
        body: {
          description: values.description.trim(),
          category: values.category.trim() || null,
          amount: Number(values.amount),
          incurredOn: values.incurredOn,
        },
      })
      recordAction(t(language, 'expenseSaved'))
    }
    if (type === 'sale' || (type === 'payment' && currentDialog.kind === 'sale')) {
      setPageNumbers((current) => ({ ...current, saleCredit: 0 }))
    }
    if (type === 'sale' || type === 'loan') {
      setPageNumbers((current) => ({ ...current, customers: 0 }))
    }
    if (type === 'expense') {
      setPageNumbers((current) => ({ ...current, expenses: 0 }))
    }
    invalidateAiForecast()
    setDialog(null)
    setReloadKey((key) => key + 1)
  }

  const navigateToTab = (tab) => {
    setActiveTab(tab)
    setSearch('')
    if (tab === 'overview') {
      setPageNumbers((current) => ({ ...current, sales: 0, payments: 0 }))
    }
  }

  const changePage = (section, page) => {
    setPageNumbers((current) => ({ ...current, [section]: page }))
  }

  if (!authReady) {
    return (
      <main className="auth-page auth-loading" id="top">
        <a className="brand" href="#top" aria-label="IDUKA home">
          <span className="brand-mark">I</span>
          <span className="brand-word">IDUKA<span className="brand-dot">.</span><small>{t(language, 'brandTagline')}</small></span>
        </a>
        <div className="workspace-loading" role="status" aria-live="polite">
          <span className="button-spinner" />
          <p>{t(language, 'checkingSignIn')}</p>
        </div>
      </main>
    )
  }

  if (!isAuthenticated) {
    return <AuthScreen language={language} setLanguage={setLanguage} theme={theme} setTheme={setTheme} brightness={brightness} setBrightness={setBrightness} onAuthenticated={handleAuthenticated} initialError={authRestoreError} />
  }

  if (loading && !dashboard) {
    return <div className="app-shell"><TopBar language={language} setLanguage={setLanguage} theme={theme} setTheme={setTheme} brightness={brightness} setBrightness={setBrightness} shop={shop} auth={auth} onProfileSaved={(profile) => { setShop(profile); recordAction(t(language, 'profileSaved')) }} onLogout={logout} activeTab={activeTab} setActiveTab={setActiveTab} notifications={notifications} onNotificationsViewed={() => setNotifications((current) => markNotificationsRead(current))} onClearNotifications={() => setNotifications([])} /><div className="workspace-loading"><span className="button-spinner" /><p>{t(language, 'loadingShop')}</p></div></div>
  }

  const pageTitle = t(language, navigation.find((item) => item.id === activeTab)?.label || 'overview')
  const lowStockCount = dashboard?.lowStockProductCount || 0

  return (
    <div className="app-shell" id="top">
      <a className="skip-link" href="#main-content">{t(language, 'skipToContent')}</a>
      <TopBar language={language} setLanguage={setLanguage} theme={theme} setTheme={setTheme} brightness={brightness} setBrightness={setBrightness} shop={shop} auth={auth} onProfileSaved={(profile) => { setShop(profile); recordAction(t(language, 'profileSaved')) }} onLogout={logout} activeTab={activeTab} setActiveTab={navigateToTab} notifications={notifications} onNotificationsViewed={() => setNotifications((current) => markNotificationsRead(current))} onClearNotifications={() => setNotifications([])} />
      <main className="workspace" id="main-content" tabIndex="-1">
        <div className="page-heading">
          <div><div className="breadcrumb">{t(language, 'home')} <span>/</span> {pageTitle}</div><h1>{pageTitle}</h1></div>
          <div className="page-heading-right">
            {activeTab === 'inventory' && <span className={`stock-summary ${lowStockCount ? 'stock-summary--alert' : ''}`}><Icon name={lowStockCount ? 'alert' : 'check'} size={16} />{lowStockCount} {t(language, 'lowStock')}</span>}
            <span className="today-date"><Icon name="sun" size={16} />{formatDate(new Date(), language)}</span>
          </div>
        </div>
        {workspaceError && <div className="workspace-error" role="alert"><Icon name="alert" size={18} /><span><strong>{t(language, 'serviceIssue')}</strong> {workspaceError}</span><button type="button" onClick={() => setReloadKey((key) => key + 1)}>{t(language, 'tryAgain')}</button></div>}
        {!dashboard ? (
          <section className="panel load-failure"><EmptyState title={t(language, 'unableToLoad')} text={t(language, 'connectBackend')} action={t(language, 'tryAgain')} onAction={() => setReloadKey((key) => key + 1)} /></section>
        ) : (
          <>
            {activeTab === 'overview' && <Overview dashboard={dashboard} trends={trends} aiForecast={aiForecast} aiForecastLoading={aiForecastLoading} aiForecastError={aiForecastError} onGenerateAiForecast={generateAiForecast} products={products} sales={sales} loans={loans} payments={payments} auth={auth} language={language} onNavigate={navigateToTab} onCreateProduct={() => setDialog({ type: 'product' })} onCreateSale={() => setDialog({ type: 'sale' })} />}
            {activeTab === 'inventory' && <InventoryPage products={products} language={language} search={search} setSearch={setSearch} pageInfo={pageInfo.inventory} onPageChange={(page) => changePage('inventory', page)} onEdit={(product) => setDialog({ type: 'product', product })} onAdjust={(product) => setDialog({ type: 'stock', product })} onHistory={openStockHistory} />}
            {activeTab === 'sales' && <SalesPage sales={sales} language={language} pageInfo={pageInfo.sales} onPageChange={(page) => changePage('sales', page)} onCreateSale={() => setDialog({ type: 'sale' })} onRecordPayment={(kind, record) => setDialog({ type: 'payment', kind, record })} />}
            {activeTab === 'loans' && <LoansPage loans={loans} outstandingSales={outstandingSales} customerSummaries={customerSummaries} language={language} pageInfo={pageInfo} onPageChange={changePage} onCreateCredit={() => setDialog({ type: 'sale', creditMode: true })} onRecordPayment={(kind, record) => setDialog({ type: 'payment', kind, record })} onSaveCreditLimit={saveCustomerCreditLimit} />}
            {activeTab === 'expenses' && <ExpensesPage expenses={expenses} language={language} pageInfo={pageInfo.expenses} onPageChange={(page) => changePage('expenses', page)} onCreateExpense={() => setDialog({ type: 'expense' })} onDeleteExpense={deleteExpense} />}
            {activeTab === 'payments' && <PaymentsPage payments={payments} interestRevenue={dashboard.interestRevenue} language={language} pageInfo={pageInfo.payments} onPageChange={(page) => changePage('payments', page)} />}
          </>
        )}
      </main>
      <footer className="app-footer"><span>© {currentYear} IDUKA</span><span>{t(language, 'builtForRwanda')} <span aria-hidden="true">·</span> {shop?.timeZone || 'Africa/Kigali'}</span></footer>
      <button type="button" className="assistant-launcher" onClick={() => setAssistantOpen(true)} aria-label={t(language, 'assistantButton')}>
        <Icon name="sparkles" size={18} /><span>{t(language, 'assistantButton')}</span>
      </button>
      {notice && <div className="toast-message" role="status"><span className="toast-check"><Icon name="check" size={15} /></span>{notice}</div>}
      {dialog && <ActionDialog key={`${dialog.type}-${dialog.product?.id || dialog.record?.id || 'new'}`} dialog={dialog} products={products} language={language} onClose={() => setDialog(null)} onSubmit={submitDialog} />}
      {assistantOpen && <AssistantChatDialog auth={auth} language={language} onClose={() => setAssistantOpen(false)} />}
    </div>
  )
}

export default App
