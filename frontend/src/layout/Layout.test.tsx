import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { tokenStore } from '../api/client'
import { json, mockFetch, renderAt } from '../test/utils'

describe('layout', () => {
  it('offers a skip link to the main content', () => {
    mockFetch(json(200, []))
    renderAt('/')

    expect(screen.getByRole('link', { name: 'Saltar para o conteúdo' })).toHaveAttribute('href', '#content')
    expect(screen.getByRole('main')).toHaveAttribute('id', 'content')
  })

  it('shows a login link without a session', () => {
    mockFetch(json(200, []))
    renderAt('/')

    expect(screen.getByRole('link', { name: 'Entrar' })).toHaveAttribute('href', '/login')
  })

  it('logs out and forgets the token', async () => {
    tokenStore.set('jwt-123')
    mockFetch(json(200, []))
    renderAt('/')

    await userEvent.setup().click(screen.getByRole('button', { name: 'Terminar sessão' }))

    expect(tokenStore.get()).toBeNull()
    expect(screen.getByRole('link', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('shows the login link again when the API answers 401 to an expired session', async () => {
    tokenStore.set('expired')
    mockFetch(json(401, {}))
    renderAt('/')

    expect(await screen.findByRole('link', { name: 'Entrar' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Terminar sessão' })).not.toBeInTheDocument()
    expect(tokenStore.get()).toBeNull()
  })

  it('shows a not-found page for unknown addresses', () => {
    renderAt('/nao-existe')

    expect(screen.getByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument()
  })
})
