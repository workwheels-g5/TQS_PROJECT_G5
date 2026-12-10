import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { tokenStore } from '../api/client'
import { json, mockFetch, renderAt } from '../test/utils'

async function logIn(email: string, password: string) {
  const user = userEvent.setup()
  await user.type(screen.getByLabelText('Email da empresa'), email)
  await user.type(screen.getByLabelText('Palavra-passe'), password)
  await user.click(screen.getByRole('button', { name: 'Entrar' }))
}

describe('login page', () => {
  it('stores the token and goes to the hubs after a valid login', async () => {
    const fetchMock = mockFetch(json(200, { token: 'jwt-123' }), json(200, []))
    const router = renderAt('/login')

    await logIn('ana@altamar.example', 'secret')

    expect(await screen.findByRole('heading', { name: 'Hubs' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(tokenStore.get()).toBe('jwt-123')
    expect(fetchMock.mock.calls[0][0]).toBe('/api/auth/login')
    expect(fetchMock.mock.calls[0][1]?.body).toBe('{"email":"ana@altamar.example","password":"secret"}')
  })

  it('shows an error and keeps no token after a wrong password', async () => {
    mockFetch(json(401, { detail: 'bad credentials' }))
    renderAt('/login')

    await logIn('ana@altamar.example', 'wrong')

    expect(await screen.findByRole('alert')).toHaveTextContent('Email ou palavra-passe inválidos.')
    expect(tokenStore.get()).toBeNull()
  })

  it('shows a generic error when the server fails', async () => {
    mockFetch(json(500, {}))
    renderAt('/login')

    await logIn('ana@altamar.example', 'secret')

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível entrar')
  })

  it('cannot be submitted with empty fields', () => {
    renderAt('/login')

    expect(screen.getByRole('button', { name: 'Entrar' })).toBeDisabled()
  })

  it('returns to the page the user wanted after logging in', async () => {
    mockFetch(json(200, { token: 'jwt-123' }), json(200, []))
    const router = renderAt('/login')
    await router.navigate('/login', { state: { from: '/not-a-page' } })

    await logIn('ana@altamar.example', 'secret')

    expect(await screen.findByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/not-a-page')
  })
})
