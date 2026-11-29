import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiRequest, ApiError } from './httpClient.ts'

function respond(status: number, body: string) {
  const fetchMock = vi.fn().mockResolvedValue(new Response(body || null, { status }))
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => {
  vi.unstubAllGlobals()
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
})

describe('apiRequest', () => {
  it('[FE-UT-06] leitura usa cookies de mesma origem e não envia token CSRF', async () => {
    document.cookie = 'XSRF-TOKEN=abc'
    const fetchMock = respond(200, '{"ok":true}')
    await expect(apiRequest('/api/public/events')).resolves.toEqual({ ok: true })
    const [, init] = fetchMock.mock.calls[0]
    expect(init.credentials).toBe('same-origin')
    expect(init.headers).not.toHaveProperty('X-XSRF-TOKEN')
  })

  it('[FE-UT-07] escrita envia o token CSRF do cookie e o corpo em JSON', async () => {
    document.cookie = 'XSRF-TOKEN=abc%3D1'
    const fetchMock = respond(204, '')
    await expect(apiRequest('/api/auth/logout', { method: 'POST', body: { a: 1 } })).resolves.toBeUndefined()
    const [, init] = fetchMock.mock.calls[0]
    expect(init.headers).toMatchObject({ 'X-XSRF-TOKEN': 'abc=1', 'Content-Type': 'application/json' })
    expect(init.body).toBe('{"a":1}')
  })

  it('[FE-UT-08] erro vira ApiError com status, código e mensagem', async () => {
    respond(403, '{"error":"forbidden","message":"Acesso negado."}')
    const error = await apiRequest('/api/organizer/events').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 403, code: 'forbidden', message: 'Acesso negado.' })
  })

  it('[FE-UT-09] erro sem corpo JSON tem mensagem genérica', async () => {
    respond(502, '<html>')
    await expect(apiRequest('/api/x')).rejects.toMatchObject({ status: 502, code: 'unknown' })
  })
})
