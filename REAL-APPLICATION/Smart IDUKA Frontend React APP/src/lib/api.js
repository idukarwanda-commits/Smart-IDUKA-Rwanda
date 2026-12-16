const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

export class ApiError extends Error {
  constructor(message, status = null, code = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export function createBasicAuthHeader(email, password) {
  const bytes = new TextEncoder().encode(`${email}:${password}`)
  let binary = ''
  bytes.forEach((byte) => { binary += String.fromCharCode(byte) })
  return `Basic ${btoa(binary)}`
}

export async function apiRequest(path, { auth, method = 'GET', body, timeoutMs = 30_000 } = {}) {
  const headers = new Headers()
  if (auth) headers.set('Authorization', auth)
  if (body !== undefined) headers.set('Content-Type', 'application/json')

  const controller = new AbortController()
  const timeoutId = globalThis.setTimeout(() => controller.abort(), timeoutMs)
  let response
  let responseText
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      credentials: 'include',
      signal: controller.signal,
    })
    responseText = await response.text()
  } catch (error) {
    if (error instanceof TypeError) {
      throw new ApiError('Cannot reach the IDUKA service. Check that the backend is running and try again.')
    }
    if (error?.name === 'AbortError') {
      throw new ApiError(
        'The IDUKA service took too long to respond. Check your connection and try again.',
        null,
        'TIMEOUT',
      )
    }
    throw error
  } finally {
    globalThis.clearTimeout(timeoutId)
  }

  let payload = null
  if (responseText) {
    try {
      payload = JSON.parse(responseText)
    } catch {
      payload = responseText
    }
  }

  if (!response.ok) {
    const message = typeof payload === 'string'
      ? payload
      : payload?.message || payload?.detail || payload?.error || `Request failed with status ${response.status}.`
    throw new ApiError(message, response.status)
  }

  if (response.status === 204 || !responseText) return null
  return payload
}
