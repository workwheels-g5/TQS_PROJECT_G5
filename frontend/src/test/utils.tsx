import { render } from '@testing-library/react'
import { createMemoryRouter, RouterProvider, type RouteObject } from 'react-router'
import { vi } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import { routes } from '../routes'

/** Renders the app at `path` with an in-memory router. */
export function renderAt(path: string, appRoutes: RouteObject[] = routes) {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] })
  render(
    <AuthProvider>
      <RouterProvider router={router} />
    </AuthProvider>,
  )
  return router
}

/** Replaces fetch with a mock answering each call with the next response. */
export function mockFetch(...responses: Response[]) {
  const fetchMock = vi.fn<typeof fetch>()
  for (const response of responses) fetchMock.mockResolvedValueOnce(response)
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

type Answer = Response | (() => Response)

/** Answers each "METHOD /api/path" with its response (or the next one of a list), whatever the order of the calls. */
export function mockApi(answers: Record<string, Answer | Answer[]>) {
  const queues = new Map(Object.entries(answers).map(([key, a]) => [key, Array.isArray(a) ? [...a] : [a]]))
  const fetchMock = vi.fn<typeof fetch>(async (input, init) => {
    const key = `${init?.method ?? 'GET'} ${String(input)}`
    const queue = queues.get(key)
    if (!queue?.length) throw new Error(`unexpected call: ${key}`)
    const next = queue.length > 1 ? queue.shift()! : queue[0]
    return typeof next === 'function' ? next() : next.clone()
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}
