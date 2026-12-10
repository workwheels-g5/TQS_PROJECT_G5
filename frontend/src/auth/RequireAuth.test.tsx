import { screen } from '@testing-library/react'
import { useEffect } from 'react'
import type { RouteObject } from 'react-router'
import { describe, expect, it } from 'vitest'
import { api, tokenStore } from '../api/client'
import { routes } from '../routes'
import { json, mockFetch, renderAt } from '../test/utils'
import { RequireAuth } from './RequireAuth'

/** A private page that calls the API as soon as it opens. */
function PrivatePage() {
  useEffect(() => {
    api('/private').catch(() => undefined)
  }, [])
  return <h1>Área privada</h1>
}

const withPrivatePage: RouteObject[] = [
  { path: '/private', element: <RequireAuth><PrivatePage /></RequireAuth> },
  ...routes,
]

describe('RequireAuth', () => {
  it('sends a visitor without a session to the login page', () => {
    const router = renderAt('/private', withPrivatePage)

    expect(screen.getByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
    expect(router.state.location.state).toEqual({ from: '/private' })
  })

  it('shows the page to a logged-in user', () => {
    tokenStore.set('jwt-123')
    mockFetch(json(200, {}))
    renderAt('/private', withPrivatePage)

    expect(screen.getByRole('heading', { name: 'Área privada' })).toBeInTheDocument()
  })

  it('sends the user to the login page when the session expires (401)', async () => {
    tokenStore.set('expired')
    mockFetch(json(401, {}))
    const router = renderAt('/private', withPrivatePage)

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/login')
  })
})
