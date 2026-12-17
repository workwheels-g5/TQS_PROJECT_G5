import { waitFor } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { json, mockFetch, renderAt } from '../test/utils'

describe('page header', () => {
  it.each([
    ['/', 'Hubs · WorkWheels'],
    ['/login', 'Entrar · WorkWheels'],
    ['/nao-existe', 'Página não encontrada · WorkWheels'],
  ])('names the browser tab after the page at %s', async (path, title) => {
    mockFetch(json(200, []))
    renderAt(path)

    await waitFor(() => expect(document.title).toBe(title))
  })
})
