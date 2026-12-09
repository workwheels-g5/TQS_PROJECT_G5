/** Thin client for the WorkWheels REST API (same origin: Vite proxies /api in dev, nginx in Docker). */

const TOKEN_KEY = 'workwheels.token'

const tokenListeners = new Set<() => void>()

/**
 * The session token lives in sessionStorage, so closing the tab logs the user out. Changes are announced to
 * subscribers, so the UI also logs out when the API drops an expired token (401).
 */
export const tokenStore = {
  get: (): string | null => sessionStorage.getItem(TOKEN_KEY),
  set: (token: string | null): void => {
    if (token) sessionStorage.setItem(TOKEN_KEY, token)
    else sessionStorage.removeItem(TOKEN_KEY)
    tokenListeners.forEach((listener) => listener())
  },
  /** Calls `listener` after every change; returns the function that stops it. */
  subscribe: (listener: () => void): (() => void) => {
    tokenListeners.add(listener)
    return () => tokenListeners.delete(listener)
  },
}

/** An error answer from the API; `detail` comes from the backend's ProblemDetail body when there is one. */
export class ApiError extends Error {
  readonly status: number
  readonly detail: string | null

  constructor(status: number, detail: string | null) {
    super(detail ?? `HTTP ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.detail = detail
  }
}

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export async function api<T>(path: string, options: { method?: Method; body?: unknown } = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'
  const token = tokenStore.get()
  if (token) headers.Authorization = `Bearer ${token}`

  const res = await fetch(`/api${path}`, {
    method: options.method ?? 'GET',
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })

  if (res.status === 401) tokenStore.set(null)
  if (!res.ok) throw new ApiError(res.status, await problemDetail(res))
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

async function problemDetail(res: Response): Promise<string | null> {
  try {
    const body = (await res.json()) as { detail?: unknown }
    return typeof body.detail === 'string' ? body.detail : null
  } catch {
    return null
  }
}
