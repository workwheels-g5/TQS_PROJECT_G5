import { describe, expect, it } from 'vitest'
import { json, mockFetch } from '../test/utils'
import { api, ApiError, tokenStore } from './client'

describe('api client', () => {
  it('calls the backend under /api and returns the JSON body', async () => {
    const fetchMock = mockFetch(json(200, [{ id: 1 }]))

    const body = await api<{ id: number }[]>('/hubs')

    expect(body).toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/hubs')
  })

  it('sends the session token as a bearer token', async () => {
    tokenStore.set('abc')
    const fetchMock = mockFetch(json(200, {}))

    await api('/hubs')

    const headers = fetchMock.mock.calls[0][1]?.headers as Record<string, string>
    expect(headers.Authorization).toBe('Bearer abc')
  })

  it('sends no Authorization header without a session', async () => {
    const fetchMock = mockFetch(json(200, {}))

    await api('/hubs')

    const headers = fetchMock.mock.calls[0][1]?.headers as Record<string, string>
    expect(headers.Authorization).toBeUndefined()
  })

  it('sends the body as JSON', async () => {
    const fetchMock = mockFetch(json(201, {}))

    await api('/vehicles', { method: 'POST', body: { code: 'SC-001' } })

    const init = fetchMock.mock.calls[0][1]
    expect(init?.method).toBe('POST')
    expect(init?.body).toBe('{"code":"SC-001"}')
    expect((init?.headers as Record<string, string>)['Content-Type']).toBe('application/json')
  })

  it('turns a problem detail into an ApiError with the reason', async () => {
    mockFetch(json(409, { title: 'Conflict', detail: 'hub full' }))

    const error = await api('/vehicles', { method: 'POST', body: {} }).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 409, detail: 'hub full', message: 'hub full' })
  })

  it('reports the status when the error has no JSON body', async () => {
    mockFetch(new Response('Bad gateway', { status: 502 }))

    await expect(api('/hubs')).rejects.toMatchObject({ status: 502, detail: null, message: 'HTTP 502' })
  })

  it('keeps the whole problem detail, with the properties a rule adds', async () => {
    mockFetch(json(409, { detail: 'hub full', nearestHubs: [{ code: 'ADMIN' }] }))

    await expect(api('/trips/7/end', { method: 'POST', body: { hubId: 1 } })).rejects.toMatchObject({
      status: 409,
      detail: 'hub full',
      problem: { detail: 'hub full', nearestHubs: [{ code: 'ADMIN' }] },
    })
  })

  it('returns nothing for 204 No Content', async () => {
    mockFetch(new Response(null, { status: 204 }))

    await expect(api('/trips/1', { method: 'DELETE' })).resolves.toBeUndefined()
  })

  it('drops the session token when the API answers 401', async () => {
    tokenStore.set('expired')
    mockFetch(json(401, {}))

    await expect(api('/hubs')).rejects.toBeInstanceOf(ApiError)
    expect(tokenStore.get()).toBeNull()
  })
})
