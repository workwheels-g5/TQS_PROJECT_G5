import { screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { json, mockFetch, renderAt } from '../test/utils'

describe('hubs page', () => {
  it('lists the hubs from the API', async () => {
    mockFetch(json(200, [{ id: 4, code: 'WH-A', name: 'Armazém A', capacity: 8 }]))
    renderAt('/')

    const row = await screen.findByRole('row', { name: /Armazém A/ })

    expect(within(row).getByText('WH-A')).toBeInTheDocument()
    expect(within(row).getByText('8')).toBeInTheDocument()
  })

  it('tells the user when the hubs cannot be loaded', async () => {
    mockFetch(json(503, {}))
    renderAt('/')

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os hubs (HTTP 503)')
  })
})
