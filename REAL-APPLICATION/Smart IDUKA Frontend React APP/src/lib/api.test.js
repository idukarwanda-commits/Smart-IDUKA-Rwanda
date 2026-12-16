import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiRequest, createBasicAuthHeader } from './api.js'

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('IDUKA API client', () => {
  it('creates a UTF-8 Basic authorization header without storing credentials', () => {
    const header = createBasicAuthHeader('owner@example.com', 'ibyanga-ibanga-123')
    const encoded = header.slice('Basic '.length)
    const bytes = Uint8Array.from(atob(encoded), (character) => character.charCodeAt(0))

    expect(new TextDecoder().decode(bytes)).toBe('owner@example.com:ibyanga-ibanga-123')
  })

  it('sends authenticated JSON requests and returns the decoded response', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({ id: 8 }), {
      status: 201,
      headers: { 'Content-Type': 'application/json' },
    }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiRequest('/products', {
      auth: 'Basic example',
      method: 'POST',
      body: { name: 'Isukari', quantity: 3 },
    })

    expect(result).toEqual({ id: 8 })
    expect(fetchMock).toHaveBeenCalledWith('/api/products', expect.objectContaining({
      method: 'POST',
      headers: expect.any(Headers),
      body: JSON.stringify({ name: 'Isukari', quantity: 3 }),
      credentials: 'include',
    }))
    expect(fetchMock.mock.calls[0][1].headers.get('Authorization')).toBe('Basic example')
    expect(fetchMock.mock.calls[0][1].headers.get('Content-Type')).toBe('application/json')
  })

  it('surfaces backend errors with their HTTP status', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify({
      status: 409,
      message: 'A product with that SKU already exists',
    }), { status: 409, headers: { 'Content-Type': 'application/json' } })))

    await expect(apiRequest('/products', { auth: 'Basic example' })).rejects.toMatchObject({
      name: 'ApiError',
      status: 409,
      message: 'A product with that SKU already exists',
    })
  })

  it('fails with a clear error when the service does not respond before the timeout', async () => {
    vi.stubGlobal('fetch', vi.fn((_url, { signal }) => new Promise((_, reject) => {
      signal.addEventListener('abort', () => {
        const error = new Error('Aborted')
        error.name = 'AbortError'
        reject(error)
      })
    })))

    await expect(apiRequest('/auth/me', { timeoutMs: 5 })).rejects.toMatchObject({
      name: 'ApiError',
      code: 'TIMEOUT',
      message: 'The IDUKA service took too long to respond. Check your connection and try again.',
    })
  })
})
