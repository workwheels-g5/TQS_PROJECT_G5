import { act, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { tokenStore } from '../api/client'
import { json, mockApi, renderAt } from '../test/utils'

const HUBS = [
  { id: 1, code: 'GATE', name: 'Portaria', capacity: 10 },
  { id: 4, code: 'WH-A', name: 'Armazém A', capacity: 8 },
]
const SCOOTER = { id: 11, code: 'SC-001', hubCode: 'WH-A', status: 'AVAILABLE', batteryLevel: 80 }
const NOW = new Date('2026-12-14T10:00:00Z')
const RESERVATION = {
  id: 5,
  vehicleId: 11,
  vehicleCode: 'SC-001',
  employeeEmail: 'ana@altamar.example',
  status: 'ACTIVE',
  reservedAt: '2026-12-14T10:00:00Z',
  expiresAt: '2026-12-14T10:10:00Z',
}
const TRIP = {
  id: 7,
  vehicleCode: 'SC-001',
  employeeEmail: 'ana@altamar.example',
  startHubCode: 'WH-A',
  endHubCode: null,
  status: 'ACTIVE',
  startedAt: '2026-12-14T10:02:00Z',
  endedAt: null,
}
const NONE = () => new Response(null, { status: 204 })
const NO_RESERVATION = { 'GET /api/hubs': json(200, HUBS), 'GET /api/reservations/active': NONE }
const RESERVED = { 'GET /api/hubs': json(200, HUBS), 'GET /api/reservations/active': json(200, RESERVATION) }
const WITH_SCOOTER = { ...NO_RESERVATION, 'GET /api/hubs/4/vehicles': json(200, [SCOOTER]) }

type User = ReturnType<typeof userEvent.setup>

const setup = () => userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

async function pickScooter(user: User) {
  await user.selectOptions(await screen.findByLabelText('Hub onde está'), await screen.findByRole('option', { name: 'Armazém A' }))
  await user.click(await screen.findByRole('radio', { name: /SC-001 · 80 % de bateria/ }))
}

async function confirmChecklist(user: User) {
  for (const box of await screen.findAllByRole('checkbox')) await user.click(box)
}

describe('reservation page', () => {
  beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: true, now: NOW })
    tokenStore.set('jwt-123')
  })
  afterEach(() => vi.useRealTimers())

  it('is behind the login', () => {
    tokenStore.set(null)
    mockApi({})
    const router = renderAt('/reserve')

    expect(router.state.location.pathname).toBe('/login')
    expect(router.state.location.state).toEqual({ from: '/reserve' })
  })

  it('is reachable from the main navigation', async () => {
    mockApi(NO_RESERVATION)
    const user = setup()
    const router = renderAt('/')

    await user.click(screen.getByRole('link', { name: 'Reservar' }))

    expect(router.state.location.pathname).toBe('/reserve')
    expect(await screen.findByRole('heading', { name: 'Reservar', level: 1 })).toBeInTheDocument()
  })

  it('reserves the chosen scooter and shows the 10 minutes left (R6)', async () => {
    const fetchMock = mockApi({ ...WITH_SCOOTER, 'POST /api/reservations': json(201, RESERVATION) })
    const user = setup()
    renderAt('/reserve')

    expect(await screen.findByRole('button', { name: 'Reservar' })).toBeDisabled()
    await pickScooter(user)
    vi.setSystemTime(NOW)
    await user.click(screen.getByRole('button', { name: 'Reservar' }))

    const active = await screen.findByRole('region', { name: 'Reserva ativa' })
    expect(active).toHaveTextContent('Trotinete SC-001, guardada para si até às 10:10.')
    expect(screen.getByRole('timer')).toHaveTextContent(/^(10:00|9:5\d)$/)
    const call = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')
    expect(call?.[1]?.body).toBe('{"vehicleId":11}')
  })

  it.each([
    ['department quota', 'O seu departamento já tem o máximo de trotinetes em uso.'],
    ['scooter not available', 'Esta trotinete já não está disponível.'],
    ['employee already has an active trip', 'Já tem uma viagem ativa.'],
    ['reservations only until 19:15', 'Só é possível reservar até às 19:15.'],
  ])('explains in words why the reservation was refused: %s', async (detail, text) => {
    mockApi({ ...WITH_SCOOTER, 'POST /api/reservations': json(409, { detail }) })
    const user = setup()
    renderAt('/reserve')

    await pickScooter(user)
    await user.click(screen.getByRole('button', { name: 'Reservar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(text)
    expect(screen.getByRole('button', { name: 'Reservar' })).toBeEnabled()
  })

  it('finds the active reservation again after a reload and counts down', async () => {
    mockApi(RESERVED)
    vi.setSystemTime('2026-12-14T10:04:00Z')
    renderAt('/reserve')

    expect(await screen.findByRole('timer')).toHaveTextContent(/^(6:00|5:5\d)$/)
    expect(screen.queryByRole('heading', { name: 'Reservar uma trotinete' })).not.toBeInTheDocument()

    await wait(60_000)
    expect(screen.getByRole('timer')).toHaveTextContent(/^(5:00|4:5\d)$/)
  })

  it('starts the trip on the reserved scooter after the checklist (R11) and goes to the trip page', async () => {
    const fetchMock = mockApi({ ...RESERVED, 'POST /api/trips': json(201, TRIP), 'GET /api/trips/active': json(200, TRIP) })
    const user = setup()
    const router = renderAt('/reserve')

    expect(await screen.findByRole('button', { name: 'Iniciar viagem' })).toBeDisabled()
    await confirmChecklist(user)
    await user.click(screen.getByRole('button', { name: 'Iniciar viagem' }))

    expect(await screen.findByRole('heading', { name: 'Viagem em curso' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/trip')
    const call = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')
    expect(call?.[1]?.body).toBe('{"vehicleId":11,"checklistConfirmed":true}')
  })

  it('needs the checklist again when a point is unticked', async () => {
    mockApi(RESERVED)
    const user = setup()
    renderAt('/reserve')

    await confirmChecklist(user)
    expect(screen.getByRole('button', { name: 'Iniciar viagem' })).toBeEnabled()
    await user.click(screen.getByRole('checkbox', { name: 'Tenho capacete' }))

    expect(screen.getByRole('button', { name: 'Iniciar viagem' })).toBeDisabled()
  })

  it('keeps the reservation when the trip is refused', async () => {
    mockApi({ ...RESERVED, 'POST /api/trips': json(409, { detail: 'reservation expired' }) })
    const user = setup()
    renderAt('/reserve')

    await confirmChecklist(user)
    await user.click(screen.getByRole('button', { name: 'Iniciar viagem' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('A sua reserva expirou. Faça uma nova.')
    expect(screen.getByRole('region', { name: 'Reserva ativa' })).toBeInTheDocument()
  })

  it('cancels the reservation and offers a new one', async () => {
    const fetchMock = mockApi({ ...RESERVED, 'POST /api/reservations/5/cancel': json(200, { ...RESERVATION, status: 'CANCELLED' }) })
    const user = setup()
    renderAt('/reserve')

    await user.click(await screen.findByRole('button', { name: 'Cancelar reserva' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Reserva cancelada.')
    expect(screen.getByRole('heading', { name: 'Reservar uma trotinete' })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('/api/reservations/5/cancel', expect.objectContaining({ method: 'POST' }))
  })

  it('keeps the reservation on the screen when it cannot be cancelled', async () => {
    mockApi({ ...RESERVED, 'POST /api/reservations/5/cancel': json(503, {}) })
    const user = setup()
    renderAt('/reserve')

    await user.click(await screen.findByRole('button', { name: 'Cancelar reserva' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível cancelar a reserva (HTTP 503).')
    expect(screen.getByRole('button', { name: 'Cancelar reserva' })).toBeEnabled()
  })

  it('after 10 minutes waits for the backend to free the scooter and offers a new reservation', async () => {
    mockApi({
      ...RESERVED,
      'GET /api/reservations/active': [json(200, RESERVATION), json(200, RESERVATION), json(503, {}), NONE],
    })
    vi.setSystemTime('2026-12-14T10:09:50Z')
    renderAt('/reserve')
    await screen.findByRole('timer')

    await wait(11_000)
    expect(screen.getByText('O tempo da reserva terminou.')).toBeInTheDocument()
    expect(screen.queryByRole('timer')).not.toBeInTheDocument()

    await wait(10_000)
    expect(await screen.findByText(/A sua reserva expirou e a trotinete voltou/)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Reservar uma trotinete' })).toBeInTheDocument()
  })

  it('offers no reservation when the active one cannot be loaded and lets the employee try again', async () => {
    mockApi({ ...RESERVED, 'GET /api/reservations/active': [json(503, {}), json(200, RESERVATION)] })
    const user = setup()
    renderAt('/reserve')

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível saber se tem uma reserva ativa.')
    expect(screen.queryByRole('button', { name: 'Reservar' })).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Tentar de novo' }))

    expect(await screen.findByRole('region', { name: 'Reserva ativa' })).toBeInTheDocument()
  })

  it('tells the user when the hubs cannot be loaded', async () => {
    mockApi({ ...NO_RESERVATION, 'GET /api/hubs': json(503, {}) })
    renderAt('/reserve')

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os hubs (HTTP 503).')
  })

  it('only lists the scooters of the last chosen hub, whatever the order of the answers', async () => {
    let answerSlowHub: (response: Response) => void = () => undefined
    const slow = new Promise<Response>((resolve) => (answerSlowHub = resolve))
    const fetchMock = mockApi(WITH_SCOOTER)
    const answer = fetchMock.getMockImplementation()!
    fetchMock.mockImplementation((input, init) => (String(input) === '/api/hubs/1/vehicles' ? slow : answer(input, init)))
    const user = setup()
    renderAt('/reserve')

    await user.selectOptions(await screen.findByLabelText('Hub onde está'), await screen.findByRole('option', { name: 'Portaria' }))
    await pickScooter(user)
    await act(async () => answerSlowHub(json(200, [])))

    expect(screen.getByRole('radio', { name: /SC-001/ })).toBeChecked()
  })
})
