import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { activeTripStore } from '../api/trips'
import { json, renderAt } from '../test/utils'

const HUBS = [
  { id: 1, code: 'GATE', name: 'Portaria', capacity: 10 },
  { id: 3, code: 'PROD', name: 'Produção', capacity: 15 },
  { id: 4, code: 'WH-A', name: 'Armazém A', capacity: 8 },
]
const SCOOTER = { id: 11, code: 'SC-001', hubCode: 'WH-A', status: 'AVAILABLE', batteryLevel: 80 }
const ACTIVE = {
  id: 7,
  vehicleCode: 'SC-001',
  employeeEmail: 'ana@altamar.example',
  startHubCode: 'WH-A',
  endHubCode: null,
  status: 'ACTIVE',
  startedAt: '2026-12-01T10:00:00Z',
  endedAt: null,
}
const COMPLETED = { ...ACTIVE, endHubCode: 'PROD', status: 'COMPLETED', endedAt: '2026-12-01T10:07:00Z' }

type Answer = Response | (() => Response)

/** Answers each "METHOD /api/path" with its response (or the next one of a list), whatever the order of the calls. */
function mockApi(answers: Record<string, Answer | Answer[]>) {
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

async function fillStartForm(user: ReturnType<typeof userEvent.setup>, { checklist = true } = {}) {
  await user.type(screen.getByLabelText('Email da empresa'), 'ana@altamar.example')
  await user.selectOptions(await screen.findByLabelText('Hub onde está'), await screen.findByRole('option', { name: 'Armazém A' }))
  await user.click(await screen.findByRole('radio', { name: /SC-001 · 80 % de bateria/ }))
  if (checklist) {
    await user.click(screen.getByRole('checkbox', { name: 'Tenho capacete' }))
    await user.click(screen.getByRole('checkbox', { name: 'Verifiquei os travões' }))
    await user.click(screen.getByRole('checkbox', { name: 'Só vai uma pessoa na trotinete' }))
  }
}

describe('trip page', () => {
  it('lists the available scooters of the chosen hub', async () => {
    mockApi({ 'GET /api/hubs': json(200, HUBS), 'GET /api/hubs/4/vehicles': json(200, [SCOOTER]) })
    const user = userEvent.setup()
    renderAt('/trip')

    await user.selectOptions(await screen.findByLabelText('Hub onde está'), await screen.findByRole('option', { name: 'Armazém A' }))

    expect(await screen.findByRole('group', { name: 'Trotinete' })).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: /SC-001 · 80 % de bateria/ })).toBeInTheDocument()
  })

  it('says so when a hub has no scooter available', async () => {
    mockApi({ 'GET /api/hubs': json(200, HUBS), 'GET /api/hubs/1/vehicles': json(200, []) })
    const user = userEvent.setup()
    renderAt('/trip')

    await user.selectOptions(await screen.findByLabelText('Hub onde está'), await screen.findByRole('option', { name: 'Portaria' }))

    expect(await screen.findByText('Não há trotinetes disponíveis neste hub.')).toBeInTheDocument()
  })

  it('cannot start a trip until the whole safety checklist is confirmed (R11)', async () => {
    mockApi({ 'GET /api/hubs': json(200, HUBS), 'GET /api/hubs/4/vehicles': json(200, [SCOOTER]) })
    const user = userEvent.setup()
    renderAt('/trip')

    await fillStartForm(user, { checklist: false })
    await user.click(screen.getByRole('checkbox', { name: 'Tenho capacete' }))
    await user.click(screen.getByRole('checkbox', { name: 'Verifiquei os travões' }))

    expect(screen.getByRole('button', { name: 'Iniciar viagem' })).toBeDisabled()
    await user.click(screen.getByRole('checkbox', { name: 'Só vai uma pessoa na trotinete' }))
    expect(screen.getByRole('button', { name: 'Iniciar viagem' })).toBeEnabled()
  })

  it('starts the trip and remembers it in the tab', async () => {
    const fetchMock = mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/hubs/4/vehicles': json(200, [SCOOTER]),
      'POST /api/trips': json(201, ACTIVE),
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await fillStartForm(user)
    await user.click(screen.getByRole('button', { name: 'Iniciar viagem' }))

    expect(await screen.findByRole('heading', { name: 'Viagem em curso' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Viagem em curso' })).toHaveTextContent(
      'Trotinete SC-001, desde Armazém A às 10:00.',
    )
    const start = fetchMock.mock.calls.find(([url, init]) => url === '/api/trips' && init?.method === 'POST')
    expect(start?.[1]?.body).toBe('{"employeeEmail":"ana@altamar.example","vehicleId":11,"checklistConfirmed":true}')
    expect(activeTripStore.get()).toBe(7)
  })

  it('explains in words why a trip was refused (R2)', async () => {
    mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/hubs/4/vehicles': json(200, [SCOOTER]),
      'POST /api/trips': json(409, { detail: 'outside operating hours (07:00-20:00)' }),
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await fillStartForm(user)
    await user.click(screen.getByRole('button', { name: 'Iniciar viagem' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('O serviço só funciona entre as 07:00 e as 20:00.')
    expect(activeTripStore.get()).toBeNull()
  })

  it('shows the backend reason when it has no translation', async () => {
    mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/hubs/4/vehicles': json(200, [SCOOTER]),
      'POST /api/trips': json(500, {}),
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await fillStartForm(user)
    await user.click(screen.getByRole('button', { name: 'Iniciar viagem' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível iniciar a viagem (HTTP 500).')
  })

  it('ends the trip at a hub with free space and shows the duration', async () => {
    activeTripStore.set(7)
    mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/trips/7': json(200, ACTIVE),
      'POST /api/trips/7/end': json(200, COMPLETED),
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await screen.findByRole('heading', { name: 'Viagem em curso' })
    await user.selectOptions(screen.getByLabelText('Hub de chegada'), await screen.findByRole('option', { name: 'Produção' }))
    await user.click(screen.getByRole('button', { name: 'Terminar viagem' }))

    const summary = await screen.findByRole('region', { name: 'Viagem terminada' })
    expect(summary).toHaveTextContent('Deixou a trotinete SC-001 em Produção. Duração: 7 min.')
    expect(activeTripStore.get()).toBeNull()
  })

  it('at a full hub shows the nearest hubs with free space and ends the trip at one of them (R7)', async () => {
    activeTripStore.set(7)
    const nearestHubs = [
      { id: 2, code: 'ADMIN', name: 'Edifício Administrativo', freeSlots: 12, distanceMetres: 130 },
      { id: 9, code: 'LAB', name: 'Laboratório', freeSlots: 1, distanceMetres: null },
    ]
    const fetchMock = mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/trips/7': json(200, ACTIVE),
      'POST /api/trips/7/end': [
        json(409, { detail: 'hub full', nearestHubs }),
        json(200, { ...COMPLETED, endHubCode: 'ADMIN' }),
      ],
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await screen.findByRole('heading', { name: 'Viagem em curso' })
    await user.selectOptions(screen.getByLabelText('Hub de chegada'), await screen.findByRole('option', { name: 'Portaria' }))
    await user.click(screen.getByRole('button', { name: 'Terminar viagem' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('O hub Portaria está cheio.')
    const list = screen.getByRole('list', { name: 'Hubs com lugar mais próximos' })
    const items = within(list).getAllByRole('listitem')
    expect(items[0]).toHaveTextContent('Edifício Administrativo: 12 lugares livres a 130 m')
    expect(items[1]).toHaveTextContent('Laboratório: 1 lugar livre')
    expect(items[1]).not.toHaveTextContent(' m ')

    await user.click(within(items[0]).getByRole('button', { name: 'Terminar em Edifício Administrativo' }))

    expect(await screen.findByRole('heading', { name: 'Viagem terminada' })).toBeInTheDocument()
    const ends = fetchMock.mock.calls.filter(([url]) => url === '/api/trips/7/end')
    expect(ends.map(([, init]) => init?.body)).toEqual(['{"hubId":1}', '{"hubId":2}'])
  })

  it('forgets a remembered trip that has already ended', async () => {
    activeTripStore.set(7)
    mockApi({ 'GET /api/hubs': json(200, HUBS), 'GET /api/trips/7': json(200, COMPLETED) })
    renderAt('/trip')

    expect(await screen.findByRole('heading', { name: 'Iniciar uma viagem' })).toBeInTheDocument()
    await vi.waitFor(() => expect(activeTripStore.get()).toBeNull())
  })

  it('forgets a remembered trip the backend does not know', async () => {
    activeTripStore.set(7)
    mockApi({ 'GET /api/hubs': json(200, HUBS), 'GET /api/trips/7': json(404, { detail: 'trip 7 not found' }) })
    renderAt('/trip')

    expect(await screen.findByRole('heading', { name: 'Iniciar uma viagem' })).toBeInTheDocument()
    expect(activeTripStore.get()).toBeNull()
  })

  it('keeps the remembered trip when it cannot be loaded and lets the employee try again', async () => {
    activeTripStore.set(7)
    mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/trips/7': [json(503, {}), json(200, ACTIVE)],
    })
    const user = userEvent.setup()
    renderAt('/trip')

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível recuperar a viagem em curso.')
    expect(screen.queryByRole('heading', { name: 'Iniciar uma viagem' })).not.toBeInTheDocument()
    expect(activeTripStore.get()).toBe(7)

    await user.click(screen.getByRole('button', { name: 'Tentar de novo' }))

    expect(await screen.findByRole('heading', { name: 'Viagem em curso' })).toBeInTheDocument()
    expect(activeTripStore.get()).toBe(7)
  })

  it('keeps the remembered trip when the network fails', async () => {
    activeTripStore.set(7)
    vi.stubGlobal('fetch', vi.fn<typeof fetch>(async (input) => {
      if (String(input) === '/api/trips/7') throw new TypeError('Failed to fetch')
      return json(200, HUBS)
    }))
    renderAt('/trip')

    expect(await screen.findByRole('button', { name: 'Tentar de novo' })).toBeInTheDocument()
    expect(activeTripStore.get()).toBe(7)
  })

  it('offers a new trip after one ends', async () => {
    activeTripStore.set(7)
    mockApi({
      'GET /api/hubs': json(200, HUBS),
      'GET /api/trips/7': json(200, ACTIVE),
      'POST /api/trips/7/end': json(200, COMPLETED),
    })
    const user = userEvent.setup()
    renderAt('/trip')

    await screen.findByRole('heading', { name: 'Viagem em curso' })
    await user.selectOptions(screen.getByLabelText('Hub de chegada'), await screen.findByRole('option', { name: 'Produção' }))
    await user.click(screen.getByRole('button', { name: 'Terminar viagem' }))
    await user.click(await screen.findByRole('button', { name: 'Nova viagem' }))

    expect(screen.getByRole('heading', { name: 'Iniciar uma viagem' })).toBeInTheDocument()
  })

  it('is reachable from the main navigation', async () => {
    mockApi({ 'GET /api/hubs': json(200, HUBS) })
    const user = userEvent.setup()
    const router = renderAt('/')

    await user.click(screen.getByRole('link', { name: 'Viagem' }))

    expect(router.state.location.pathname).toBe('/trip')
    expect(await screen.findByRole('heading', { name: 'Viagem', level: 1 })).toBeInTheDocument()
  })
})
