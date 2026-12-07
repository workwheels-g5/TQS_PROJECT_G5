import { screen } from '@testing-library/react'
import type { RouteObject } from 'react-router'
import { describe, expect, it } from 'vitest'
import { tokenStore } from '../api/client'
import { routes } from '../routes'
import { renderAt } from '../test/utils'
import { RequireAuth } from './RequireAuth'

const withPrivatePage: RouteObject[] = [
  { path: '/private', element: <RequireAuth><h1>Área privada</h1></RequireAuth> },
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
    renderAt('/private', withPrivatePage)

    expect(screen.getByRole('heading', { name: 'Área privada' })).toBeInTheDocument()
  })
})
