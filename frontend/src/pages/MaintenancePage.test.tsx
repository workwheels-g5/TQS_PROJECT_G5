import { act, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { tokenStore } from '../api/client'
import { json, mockApi, mockFetch, renderAt } from '../test/utils'

const HUBS = [
  { id: 1, code: 'GATE', name: 'Portaria', capacity: 10 },
  { id: 4, code: 'WH-A', name: 'Armazém A', capacity: 8 },
]
const TECHNICIANS = [
  { name: 'Inês Ramos', email: 'ines@altamar.example' },
  { name: 'Rui Costa', email: 'rui@altamar.example' },
]
const LATE = {
  id: 6,
  vehicleId: 12,
  vehicleCode: 'SC-002',
  hubCode: 'GATE',
  reason: 'BRAKE_SENSOR',
  priority: 'CRITICAL',
  status: 'OPEN',
  openedAt: '2026-12-01T05:00:00Z',
  dueAt: '2026-12-01T09:00:00Z',
  overdue: true,
  closedAt: null,
  intervention: null,
  repairMinutes: null,
  assignedTo: null,
  assignedAt: null,
}
const RECENT = {
  ...LATE,
  id: 5,
  vehicleId: 11,
  vehicleCode: 'SC-001',
  hubCode: 'WH-A',
  reason: 'LOW_BATTERY',
  openedAt: '2026-12-01T08:00:00Z',
  dueAt: '2026-12-01T12:00:00Z',
  overdue: false,
}
const CLOSED = {
  ...RECENT,
  status: 'CLOSED',
  closedAt: '2026-12-01T09:30:00Z',
  intervention: 'Bateria trocada',
  repairMinutes: 90,
}

type Answers = Parameters<typeof mockApi>[0]
type Answer = Answers[string]

/** An operator opens the page with these open tickets (and two technicians to assign them to). */
function openAsOperator(tickets: Answer, more: Answers = {}) {
  tokenStore.set('jwt-operator')
  const fetchMock = mockApi({
    'GET /api/hubs': json(200, HUBS),
    'GET /api/operator/technicians': json(200, TECHNICIANS),
    'GET /api/operator/tickets': tickets,
    ...more,
  })
  renderAt('/maintenance')
  return fetchMock
}

/** The body of the request sent with that method. */
function bodyOf(fetchMock: ReturnType<typeof mockApi>, method: string): unknown {
  const call = fetchMock.mock.calls.find(([, init]) => init?.method === method)
  return JSON.parse(String(call?.[1]?.body))
}

const rowOf = (code: string) => screen.findByRole('row', { name: new RegExp(code) })

describe('maintenance page', () => {
  it('sends a visitor without a session to the login page', () => {
    renderAt('/maintenance')

    expect(screen.getByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('lists the open tickets in the order of the API, the overdue ones flagged', async () => {
    openAsOperator(json(200, [LATE, RECENT]))

    const late = await rowOf('SC-002')
    const rows = within(screen.getByTestId('ticket-table')).getAllByRole('row')

    expect(rows.slice(1).map((row) => within(row).getAllByRole('cell')[0].textContent)).toEqual(['SC-002', 'SC-001'])
    expect(late).toHaveTextContent('Portaria')
    expect(late).toHaveTextContent('Falha BRAKE_SENSOR')
    expect(late).toHaveTextContent('Crítica (4 h)')
    expect(late).toHaveTextContent('09:00')
    expect(late).toHaveTextContent('Em atraso')
    expect(await rowOf('SC-001')).toHaveTextContent('Bateria crítica')
    expect(await rowOf('SC-001')).not.toHaveTextContent('Em atraso')
  })

  it('shows a scooter still on a trip as such', async () => {
    openAsOperator(json(200, [{ ...RECENT, hubCode: null }]))

    expect(await rowOf('SC-001')).toHaveTextContent('Em viagem')
  })

  it('says so when there are no open tickets', async () => {
    openAsOperator(json(200, []))

    expect(await screen.findByText('Não há tickets abertos.')).toBeInTheDocument()
    expect(screen.queryByTestId('ticket-table')).not.toBeInTheDocument()
  })

  it('tells an employee that only operators see the tickets', async () => {
    openAsOperator(json(403, { detail: 'Access Denied' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Só os operadores e os administradores podem ver os tickets de manutenção.',
    )
    expect(screen.queryByRole('button', { name: 'Atualizar lista' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Tentar de novo' })).not.toBeInTheDocument()
  })

  it('lets the operator try again when the tickets cannot be loaded', async () => {
    openAsOperator([json(503, {}), json(200, [RECENT])])
    const user = userEvent.setup()

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os tickets (HTTP 503).')
    await user.click(screen.getByRole('button', { name: 'Tentar de novo' }))

    expect(await rowOf('SC-001')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('keeps the list on screen when a refresh fails', async () => {
    openAsOperator([json(200, [RECENT]), json(503, {})])
    const user = userEvent.setup()
    await rowOf('SC-001')

    await user.click(screen.getByRole('button', { name: 'Atualizar lista' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os tickets (HTTP 503).')
    expect(screen.getByRole('row', { name: /SC-001/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Atualizar lista' })).toBeEnabled()
  })

  it('closes a ticket with the intervention and takes it off the list', async () => {
    const fetchMock = openAsOperator(json(200, [LATE, RECENT]), {
      'POST /api/operator/tickets/5/close': json(200, CLOSED),
    })
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))

    expect(screen.getByRole('heading', { name: 'Fechar o ticket da trotinete SC-001' })).toBeInTheDocument()
    expect(screen.getByLabelText('Intervenção feita')).toHaveFocus()
    await user.type(screen.getByLabelText('Intervenção feita'), '  Bateria trocada ')
    await user.click(screen.getByRole('button', { name: 'Fechar ticket' }))

    expect(await screen.findByRole('status')).toHaveTextContent(
      'Ticket da trotinete SC-001 fechado em 90 min. A trotinete voltou à frota.',
    )
    expect(bodyOf(fetchMock, 'POST')).toEqual({ intervention: 'Bateria trocada' })
    expect(screen.queryByRole('row', { name: /SC-001/ })).not.toBeInTheDocument()
    expect(screen.getByRole('row', { name: /SC-002/ })).toBeInTheDocument()
    // The focus is on the confirmation, so a screen reader reads it out.
    expect(screen.getByRole('status')).toHaveFocus()
  })

  it('does not bring a closed ticket back when an older list answer arrives late', async () => {
    let answerRefresh: (response: Response) => void = () => undefined
    const lateList = new Promise<Response>((resolve) => (answerRefresh = resolve))
    const fetchMock = openAsOperator([json(200, [RECENT]), json(200, [])], {
      'POST /api/operator/tickets/5/close': json(200, CLOSED),
    })
    const user = userEvent.setup()
    await rowOf('SC-001')
    // The refresh is still on its way when the ticket is closed.
    const answer = fetchMock.getMockImplementation()!
    let refreshAsked = false
    fetchMock.mockImplementation((input, init) => {
      if (String(input) !== '/api/operator/tickets' || refreshAsked) return answer(input, init)
      refreshAsked = true
      return lateList
    })
    await user.click(screen.getByRole('button', { name: 'Atualizar lista' }))
    await user.click(screen.getByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))
    await user.type(screen.getByLabelText('Intervenção feita'), 'Bateria trocada')
    await user.click(screen.getByRole('button', { name: 'Fechar ticket' }))
    await screen.findByText(/fechado em 90 min/)

    // The refresh asked before the close answers now, with the ticket still open.
    await act(async () => {
      answerRefresh(json(200, [RECENT]))
      await new Promise((resolve) => setTimeout(resolve, 0))
    })

    expect(screen.queryByRole('row', { name: /SC-001/ })).not.toBeInTheDocument()
    expect(screen.getByText('Não há tickets abertos.')).toBeInTheDocument()
  })

  it('protects the closing form while the close is on its way', async () => {
    let answerClose: (response: Response) => void = () => undefined
    const fetchMock = openAsOperator(json(200, [LATE, RECENT]))
    const user = userEvent.setup()
    await rowOf('SC-001')
    const answer = fetchMock.getMockImplementation()!
    fetchMock.mockImplementation((input, init) =>
      init?.method === 'POST' ? new Promise<Response>((resolve) => (answerClose = resolve)) : answer(input, init),
    )
    await user.click(screen.getByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))
    await user.type(screen.getByLabelText('Intervenção feita'), 'Bateria trocada')
    await user.click(screen.getByRole('button', { name: 'Fechar ticket' }))

    // Neither cancelled, nor changed, nor swapped for the form of another ticket before the answer.
    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeDisabled()
    expect(screen.getByLabelText('Intervenção feita')).toHaveAttribute('readonly')
    expect(screen.getByRole('button', { name: 'Fechar o ticket da trotinete SC-002' })).toBeDisabled()
    await act(async () => answerClose(json(200, CLOSED)))

    expect(await screen.findByText(/Ticket da trotinete SC-001 fechado em 90 min/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Fechar o ticket da trotinete SC-002' })).toBeEnabled()
  })

  it('does not close a ticket without saying what was done', async () => {
    openAsOperator(json(200, [RECENT]))
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))

    expect(screen.getByRole('button', { name: 'Fechar ticket' })).toBeDisabled()
    await user.type(screen.getByLabelText('Intervenção feita'), '   ')
    expect(screen.getByRole('button', { name: 'Fechar ticket' })).toBeDisabled()
  })

  it('explains that the ticket of a scooter on a trip waits for the end of the trip', async () => {
    openAsOperator(json(200, [RECENT]), {
      'POST /api/operator/tickets/5/close': json(409, { detail: 'scooter still in use' }),
    })
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))
    await user.type(screen.getByLabelText('Intervenção feita'), 'Travões afinados')
    await user.click(screen.getByRole('button', { name: 'Fechar ticket' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'A trotinete ainda está numa viagem. Feche o ticket depois de a viagem terminar.',
    )
    expect(screen.getByRole('row', { name: /SC-001/ })).toBeInTheDocument()
  })

  it('reloads the list when someone else already closed the ticket', async () => {
    const fetchMock = openAsOperator([json(200, [LATE, RECENT]), json(200, [LATE])], {
      'POST /api/operator/tickets/5/close': json(409, { detail: 'ticket already closed' }),
    })
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))
    await user.type(screen.getByLabelText('Intervenção feita'), 'Bateria trocada')
    await user.click(screen.getByRole('button', { name: 'Fechar ticket' }))

    expect(await screen.findByText('O ticket da trotinete SC-001 já tinha sido fechado.')).toBeInTheDocument()
    expect(fetchMock.mock.calls.filter(([url]) => url === '/api/operator/tickets')).toHaveLength(2)
    await vi.waitFor(() => expect(screen.queryByRole('row', { name: /SC-001/ })).not.toBeInTheDocument())
  })

  it('leaves the ticket open when the technician cancels', async () => {
    const fetchMock = openAsOperator(json(200, [RECENT]))
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-001' }))

    await user.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(screen.queryByRole('heading', { name: /Fechar o ticket/ })).not.toBeInTheDocument()
    expect(screen.getByRole('row', { name: /SC-001/ })).toBeInTheDocument()
    // Back where the technician was, on the button that opened the form.
    expect(screen.getByRole('button', { name: 'Fechar o ticket da trotinete SC-001' })).toHaveFocus()
    expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false)
  })

  it('refreshes the list on demand, for the tickets telemetry opens meanwhile', async () => {
    openAsOperator([json(200, [RECENT]), json(200, [LATE, RECENT])])
    const user = userEvent.setup()
    await rowOf('SC-001')

    await user.click(screen.getByRole('button', { name: 'Atualizar lista' }))

    expect(await rowOf('SC-002')).toBeInTheDocument()
  })

  it('shows the maintenance link in the header only with a session', () => {
    mockFetch(json(200, []))
    renderAt('/')

    expect(screen.queryByRole('link', { name: 'Manutenção' })).not.toBeInTheDocument()
  })

  it('names the browser tab after the page', async () => {
    openAsOperator(json(200, []))

    await vi.waitFor(() => expect(document.title).toBe('Manutenção · WorkWheels'))
  })

  it('leads a logged-in user to the maintenance page from the header', async () => {
    openAsOperator(json(200, []))

    expect(screen.getByRole('link', { name: 'Manutenção' })).toHaveAttribute('href', '/maintenance')
    expect(await screen.findByText('Não há tickets abertos.')).toBeInTheDocument()
  })

  describe('opening a ticket by hand', () => {
    const OPENED = {
      ...LATE,
      id: 8,
      vehicleId: 13,
      vehicleCode: 'SC-010',
      reason: 'Guiador solto',
      priority: 'NORMAL',
      openedAt: '2026-12-01T10:00:00Z',
      dueAt: '2026-12-02T10:00:00Z',
      overdue: false,
    }

    it('opens a normal ticket and shows it in the list with the reason as written', async () => {
      const fetchMock = openAsOperator([json(200, []), json(200, [OPENED])], {
        'POST /api/operator/tickets': json(201, OPENED),
      })
      const user = userEvent.setup()
      await user.type(await screen.findByLabelText('Trotinete'), ' sc-010 ')
      await user.type(screen.getByLabelText('O que se passa'), ' Guiador solto ')
      await user.click(screen.getByRole('button', { name: 'Abrir ticket' }))

      expect(await screen.findByText(/Ticket aberto para a trotinete SC-010/)).toHaveAttribute('role', 'status')
      expect(bodyOf(fetchMock, 'POST')).toEqual({ vehicleCode: 'SC-010', reason: 'Guiador solto', priority: 'NORMAL' })
      const row = await rowOf('SC-010')
      expect(row).toHaveTextContent('Guiador solto')
      expect(row).not.toHaveTextContent('Falha')
      expect(row).toHaveTextContent('Normal (24 h)')
      expect(screen.getByLabelText('Trotinete')).toHaveValue('')
    })

    it('opens a critical ticket when the operator chooses it', async () => {
      const fetchMock = openAsOperator([json(200, []), json(200, [])], {
        'POST /api/operator/tickets': json(201, { ...OPENED, priority: 'CRITICAL' }),
      })
      const user = userEvent.setup()
      await user.type(await screen.findByLabelText('Trotinete'), 'SC-010')
      await user.type(screen.getByLabelText('O que se passa'), 'Travão partido')
      await user.selectOptions(screen.getByLabelText('Prioridade'), 'Crítica: resolver em 4 horas')
      await user.click(screen.getByRole('button', { name: 'Abrir ticket' }))

      await screen.findByText(/Ticket aberto para a trotinete SC-010/)
      expect(bodyOf(fetchMock, 'POST')).toEqual({ vehicleCode: 'SC-010', reason: 'Travão partido', priority: 'CRITICAL' })
    })

    it('shows the whole list after opening a ticket while only my tickets were shown, as it has no technician yet', async () => {
      openAsOperator([json(200, []), json(200, [OPENED])], {
        'GET /api/operator/tickets?mine=true': json(200, []),
        'POST /api/operator/tickets': json(201, OPENED),
      })
      const user = userEvent.setup()
      await user.click(await screen.findByRole('checkbox', { name: 'Só os meus tickets' }))
      await screen.findByText('Não tem tickets atribuídos.')
      await user.type(screen.getByLabelText('Trotinete'), 'SC-010')
      await user.type(screen.getByLabelText('O que se passa'), 'Guiador solto')
      await user.click(screen.getByRole('button', { name: 'Abrir ticket' }))

      expect(await rowOf('SC-010')).toBeInTheDocument()
      expect(screen.getByRole('checkbox', { name: 'Só os meus tickets' })).not.toBeChecked()
    })

    it('needs the scooter and what is wrong with it', async () => {
      openAsOperator(json(200, []))
      const user = userEvent.setup()

      expect(await screen.findByRole('button', { name: 'Abrir ticket' })).toBeDisabled()
      await user.type(screen.getByLabelText('Trotinete'), 'SC-010')
      expect(screen.getByRole('button', { name: 'Abrir ticket' })).toBeDisabled()
      await user.type(screen.getByLabelText('O que se passa'), '   ')
      expect(screen.getByRole('button', { name: 'Abrir ticket' })).toBeDisabled()
    })

    it('explains that the scooter already has an open ticket', async () => {
      openAsOperator(json(200, []), {
        'POST /api/operator/tickets': json(409, { detail: 'scooter already has an open ticket' }),
      })
      const user = userEvent.setup()
      await user.type(await screen.findByLabelText('Trotinete'), 'SC-010')
      await user.type(screen.getByLabelText('O que se passa'), 'Pneu furado')
      await user.click(screen.getByRole('button', { name: 'Abrir ticket' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('Esta trotinete já tem um ticket aberto.')
      expect(screen.getByLabelText('Trotinete')).toHaveValue('SC-010')
    })

    it('says when there is no scooter with that code', async () => {
      openAsOperator(json(200, []), {
        'POST /api/operator/tickets': json(404, { detail: 'scooter SC-999 not found' }),
      })
      const user = userEvent.setup()
      await user.type(await screen.findByLabelText('Trotinete'), 'SC-999')
      await user.type(screen.getByLabelText('O que se passa'), 'Pneu furado')
      await user.click(screen.getByRole('button', { name: 'Abrir ticket' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('Não existe nenhuma trotinete SC-999.')
    })
  })

  describe('assigning a ticket to a technician', () => {
    const ASSIGNED = { ...RECENT, assignedTo: 'rui@altamar.example', assignedAt: '2026-12-01T10:05:00Z' }

    it('assigns the ticket to the technician chosen in its row', async () => {
      const fetchMock = openAsOperator(json(200, [RECENT]), {
        'PUT /api/operator/tickets/5/assignee': json(200, ASSIGNED),
      })
      const user = userEvent.setup()
      await user.selectOptions(await screen.findByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))

      expect(await screen.findByRole('status')).toHaveTextContent('Ticket da trotinete SC-001 atribuído a Rui Costa.')
      expect(bodyOf(fetchMock, 'PUT')).toEqual({ technicianEmail: 'rui@altamar.example' })
      expect(screen.getByLabelText('Técnico do ticket da trotinete SC-001')).toHaveDisplayValue('Rui Costa')
      expect(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' })).toBeDisabled()
    })

    it('leaves the focus where the operator moved it while the assignment was on its way', async () => {
      let answerAssign: (response: Response) => void = () => undefined
      const fetchMock = openAsOperator(json(200, [RECENT]))
      const user = userEvent.setup()
      await rowOf('SC-001')
      const answer = fetchMock.getMockImplementation()!
      fetchMock.mockImplementation((input, init) =>
        init?.method === 'PUT' ? new Promise<Response>((resolve) => (answerAssign = resolve)) : answer(input, init),
      )
      await user.selectOptions(screen.getByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))
      await user.click(screen.getByLabelText('Trotinete'))

      await act(async () => answerAssign(json(200, ASSIGNED)))

      expect(await screen.findByRole('status')).toHaveTextContent('Ticket da trotinete SC-001 atribuído a Rui Costa.')
      expect(screen.getByLabelText('Trotinete')).toHaveFocus()
    })

    it('does not assign anything just by choosing a technician', async () => {
      const fetchMock = openAsOperator(json(200, [RECENT]))
      const user = userEvent.setup()

      await user.selectOptions(await screen.findByLabelText('Técnico do ticket da trotinete SC-001'), 'Inês Ramos')

      expect(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' })).toBeEnabled()
      expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'PUT')).toBe(false)
    })

    it('shows the technician each ticket is assigned to', async () => {
      openAsOperator(json(200, [ASSIGNED, LATE]))

      expect(await screen.findByLabelText('Técnico do ticket da trotinete SC-001')).toHaveDisplayValue('Rui Costa')
      expect(screen.getByLabelText('Técnico do ticket da trotinete SC-002')).toHaveDisplayValue('Sem técnico')
    })

    it('says the tickets cannot be assigned when the technicians cannot be loaded, and shows their emails', async () => {
      openAsOperator(json(200, [ASSIGNED, LATE]), { 'GET /api/operator/technicians': json(503, {}) })

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Não foi possível carregar os técnicos, por isso não é possível atribuir tickets (HTTP 503).',
      )
      expect(await rowOf('SC-001')).toHaveTextContent('rui@altamar.example')
      expect(await rowOf('SC-002')).toHaveTextContent('Sem técnico')
      expect(screen.queryByRole('combobox', { name: /Técnico do ticket/ })).not.toBeInTheDocument()
    })

    it('loads the technicians again when the list is refreshed', async () => {
      openAsOperator(json(200, [ASSIGNED]), {
        'GET /api/operator/technicians': [json(503, {}), json(200, TECHNICIANS)],
      })
      const user = userEvent.setup()
      await screen.findByRole('alert')

      await user.click(screen.getByRole('button', { name: 'Atualizar lista' }))

      expect(await screen.findByLabelText('Técnico do ticket da trotinete SC-001')).toHaveDisplayValue('Rui Costa')
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('explains when the chosen account is no longer a technician, and takes it off the choices', async () => {
      openAsOperator(json(200, [RECENT]), {
        'GET /api/operator/technicians': [json(200, TECHNICIANS), json(200, [TECHNICIANS[0]])],
        'PUT /api/operator/tickets/5/assignee': json(409, { detail: 'not a technician' }),
      })
      const user = userEvent.setup()
      await user.selectOptions(await screen.findByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('Esta conta já não é de um técnico. Escolha outro.')
      await vi.waitFor(() => expect(screen.queryByRole('option', { name: 'Rui Costa' })).not.toBeInTheDocument())
      expect(screen.getByLabelText('Técnico do ticket da trotinete SC-001')).toHaveDisplayValue('Sem técnico')
      expect(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' })).toBeDisabled()
    })

    it('names the scooter when an assignment fails', async () => {
      openAsOperator(json(200, [RECENT]), { 'PUT /api/operator/tickets/5/assignee': json(503, {}) })
      const user = userEvent.setup()
      await user.selectOptions(await screen.findByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Não foi possível atribuir o ticket da trotinete SC-001 (HTTP 503).',
      )
    })

    it('keeps the closing form of another ticket open when the assigned ticket was already closed', async () => {
      openAsOperator([json(200, [LATE, RECENT]), json(200, [LATE])], {
        'PUT /api/operator/tickets/5/assignee': json(404, { detail: 'ticket 5 not found' }),
      })
      const user = userEvent.setup()
      await user.click(await screen.findByRole('button', { name: 'Fechar o ticket da trotinete SC-002' }))
      await user.selectOptions(screen.getByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))

      expect(await screen.findByText('O ticket da trotinete SC-001 já tinha sido fechado.')).toBeInTheDocument()
      expect(screen.getByRole('heading', { name: 'Fechar o ticket da trotinete SC-002' })).toBeInTheDocument()
      await vi.waitFor(() => expect(screen.queryByRole('row', { name: /SC-001/ })).not.toBeInTheDocument())
    })

    it('shows only my tickets when asked', async () => {
      const fetchMock = openAsOperator(json(200, [LATE, RECENT]), {
        'GET /api/operator/tickets?mine=true': json(200, [ASSIGNED]),
      })
      const user = userEvent.setup()
      await rowOf('SC-002')

      await user.click(screen.getByRole('checkbox', { name: 'Só os meus tickets' }))

      await vi.waitFor(() => expect(screen.queryByRole('row', { name: /SC-002/ })).not.toBeInTheDocument())
      expect(screen.getByRole('row', { name: /SC-001/ })).toBeInTheDocument()
      expect(fetchMock.mock.calls.some(([url]) => url === '/api/operator/tickets?mine=true')).toBe(true)
    })

    it('keeps showing only my tickets when an assignment ends while that list loads', async () => {
      let answerAssign: (response: Response) => void = () => undefined
      const slowAssign = new Promise<Response>((resolve) => (answerAssign = resolve))
      const fetchMock = openAsOperator(json(200, [LATE, RECENT]), {
        'GET /api/operator/tickets?mine=true': json(200, [ASSIGNED]),
      })
      const user = userEvent.setup()
      await rowOf('SC-002')
      // The assignment and the first list of my tickets are both still on their way.
      const answer = fetchMock.getMockImplementation()!
      let mineAsked = false
      fetchMock.mockImplementation((input, init) => {
        if (init?.method === 'PUT') return slowAssign
        if (String(input) !== '/api/operator/tickets?mine=true' || mineAsked) return answer(input, init)
        mineAsked = true
        return new Promise<Response>(() => undefined)
      })
      await user.selectOptions(screen.getByLabelText('Técnico do ticket da trotinete SC-001'), 'Rui Costa')
      await user.click(screen.getByRole('button', { name: 'Atribuir o ticket da trotinete SC-001' }))
      await user.click(screen.getByRole('checkbox', { name: 'Só os meus tickets' }))

      await act(async () => answerAssign(json(200, ASSIGNED)))

      await vi.waitFor(() => expect(screen.queryByRole('row', { name: /SC-002/ })).not.toBeInTheDocument())
      expect(screen.getByRole('row', { name: /SC-001/ })).toBeInTheDocument()
      expect(screen.getByRole('checkbox', { name: 'Só os meus tickets' })).toBeChecked()
    })

    it('unticks the box when my tickets cannot be loaded, as the whole list stays on screen', async () => {
      openAsOperator(json(200, [LATE]), { 'GET /api/operator/tickets?mine=true': json(503, {}) })
      const user = userEvent.setup()
      await rowOf('SC-002')

      await user.click(screen.getByRole('checkbox', { name: 'Só os meus tickets' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar os tickets (HTTP 503).')
      expect(screen.getByRole('checkbox', { name: 'Só os meus tickets' })).not.toBeChecked()
      expect(screen.getByRole('row', { name: /SC-002/ })).toBeInTheDocument()
    })

    it('says so when the technician has no tickets', async () => {
      openAsOperator(json(200, [LATE]), { 'GET /api/operator/tickets?mine=true': json(200, []) })
      const user = userEvent.setup()
      await rowOf('SC-002')

      await user.click(screen.getByRole('checkbox', { name: 'Só os meus tickets' }))

      expect(await screen.findByText('Não tem tickets atribuídos.')).toBeInTheDocument()
    })
  })
})
