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

/** The backend's error body (RFC 9457 problem detail); some rules add their own properties to it. */
export type Problem = { detail?: unknown; [property: string]: unknown }

/**
 * An error answer from the API; `detail` comes from the backend's ProblemDetail body when there is one,
 * and `problem` is the whole body (e.g. the hubs with free space when a hub is full).
 */
export class ApiError extends Error {
  readonly status: number
  readonly detail: string | null
  readonly problem: Problem | null

  constructor(status: number, detail: string | null, problem: Problem | null = null) {
    super(detail ?? `HTTP ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.detail = detail
    this.problem = problem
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
  if (!res.ok) {
    const problem = await problemBody(res)
    throw new ApiError(res.status, typeof problem?.detail === 'string' ? problem.detail : null, problem)
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

async function problemBody(res: Response): Promise<Problem | null> {
  try {
    const body: unknown = await res.json()
    return typeof body === 'object' && body !== null ? (body as Problem) : null
  } catch {
    return null
  }
}
