import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import { listHubs, type Hub } from '../api/hubs'
import {
  assignTicket,
  closeTicket,
  listOpenTickets,
  listTechnicians,
  openTicket,
  type Technician,
  type Ticket,
  type TicketPriority,
} from '../api/tickets'
import { PageHeader } from '../components/PageHeader'

/** The backend's reasons (problem detail) in words for the operator. */
const REASONS: Record<string, string> = {
  'scooter still in use': 'A trotinete ainda está numa viagem. Feche o ticket depois de a viagem terminar.',
  'scooter already has an open ticket': 'Esta trotinete já tem um ticket aberto.',
  'scooter retired': 'Esta trotinete foi abatida.',
  'not a technician': 'Esta conta já não é de um técnico. Escolha outro.',
}

function reason(e: unknown, fallback: string): string {
  if (e instanceof ApiError && e.detail && REASONS[e.detail]) return REASONS[e.detail]
  return `${fallback} (${e instanceof Error ? e.message : 'erro desconhecido'}).`
}

/** What opened the ticket: telemetry gives a code (LOW_BATTERY or a fault code), an operator writes it in words. */
function reasonLabel(text: string): string {
  if (text === 'LOW_BATTERY') return 'Bateria crítica'
  return /^[A-Z0-9_]+$/.test(text) ? `Falha ${text}` : text
}

// A non-breaking space keeps "4 h" together in the narrow table column.
const PRIORITIES: Record<TicketPriority, string> = { CRITICAL: 'Crítica (4\u00a0h)', NORMAL: 'Normal (24\u00a0h)' }

const dateTime = new Intl.DateTimeFormat('pt-PT', {
  day: '2-digit',
  month: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Lisbon',
})

/**
 * SCRUM-36 and SCRUM-37: the open tickets by SLA deadline (R12), opened by hand or by telemetry; the operator
 * assigns them to a technician, who closes them after the repair.
 */
export function MaintenancePage() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [technicians, setTechnicians] = useState<Technician[]>([])
  const [techniciansError, setTechniciansError] = useState<string | null>(null)
  const [tickets, setTickets] = useState<Ticket[] | null>(null)
  const [mine, setMine] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [forbidden, setForbidden] = useState(false)
  const [assignError, setAssignError] = useState<string | null>(null)
  const [closing, setClosing] = useState<Ticket | null>(null)
  // A close is on its way: no other closing form opens until it answers.
  const [sending, setSending] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const noticeText = useRef<HTMLParagraphElement>(null)
  // The "Fechar" button that opened the closing form, where the focus goes back on "Cancelar".
  const opener = useRef<HTMLElement | null>(null)
  // Only the answer to the latest list request counts: closing or assigning makes the requests made before it stale.
  const latestLoad = useRef(0)
  const loadPending = useRef(false)
  // The filter of the box and of the list on screen: they differ while the list of the other filter loads.
  const wantMine = useRef(false)
  const shownMine = useRef(false)

  const loadTickets = useCallback(() => {
    const load = ++latestLoad.current
    const onlyMine = wantMine.current
    loadPending.current = true
    setLoading(true)
    setError(null)
    setAssignError(null)
    listOpenTickets(onlyMine)
      .then((list) => {
        if (load !== latestLoad.current) return
        shownMine.current = onlyMine
        setTickets(list)
      })
      .catch((e: unknown) => {
        if (load !== latestLoad.current) return
        if (e instanceof ApiError && e.status === 403) {
          setForbidden(true)
          setTickets(null)
          setError('Só os operadores e os administradores podem ver os tickets de manutenção.')
        } else {
          // A failed refresh keeps the last list on screen, and the box goes back to the filter of that list.
          setError(`Não foi possível carregar os tickets (${e instanceof Error ? e.message : 'erro desconhecido'}).`)
          wantMine.current = shownMine.current
          setMine(shownMine.current)
        }
      })
      .finally(() => {
        if (load !== latestLoad.current) return
        loadPending.current = false
        setLoading(false)
      })
  }, [])

  const loadTechnicians = useCallback(() => {
    listTechnicians()
      .then((list) => {
        setTechnicians(list)
        setTechniciansError(null)
      })
      .catch((e: unknown) =>
        setTechniciansError(
          `Não foi possível carregar os técnicos, por isso não é possível atribuir tickets (${e instanceof Error ? e.message : 'erro desconhecido'}).`,
        ),
      )
  }, [])

  // The result of an action is read out: the keyboard focus goes to the message (a new status region alone is not),
  // but only if the control that was used is gone or disabled; an operator who moved on meanwhile keeps their place.
  useEffect(() => {
    const active = document.activeElement
    const lost = active === null || active === document.body || (active instanceof HTMLButtonElement && active.disabled)
    if (notice && lost) noticeText.current?.focus()
  }, [notice])

  useEffect(() => {
    // Hub names are only a nicety: without them the table shows the codes.
    listHubs()
      .then(setHubs)
      .catch(() => undefined)
    loadTechnicians()
  }, [loadTechnicians])

  useEffect(() => {
    loadTickets()
  }, [loadTickets])

  const hubName = (code: string | null) =>
    code === null ? 'Em viagem' : (hubs.find((h) => h.code === code)?.name ?? code)

  const technicianName = (email: string | null) =>
    email === null ? 'Sem técnico' : (technicians.find((t) => t.email === email)?.name ?? email)

  function refresh() {
    loadTickets()
    if (techniciansError) loadTechnicians()
  }

  function filter(onlyMine: boolean) {
    wantMine.current = onlyMine
    setMine(onlyMine)
    loadTickets()
  }

  /**
   * A list requested before this change may still arrive and would undo it (or be the list of the other filter):
   * it is asked again, and the answer to the old request is ignored.
   */
  function reloadPending() {
    if (loadPending.current) loadTickets()
  }

  function startClosing(ticket: Ticket, button: HTMLElement) {
    opener.current = button
    setNotice(null)
    setAssignError(null)
    setClosing(ticket)
  }

  /**
   * The form is cancelled: the keyboard focus goes back to the button that opened it (to the start of the content,
   * as the skip link does, if its row is gone).
   */
  function cancelClosing() {
    setClosing(null)
    const back = opener.current?.isConnected ? opener.current : document.getElementById('content')
    back?.focus()
  }

  function closed(ticket: Ticket) {
    reloadPending()
    setTickets((current) => current?.filter((t) => t.id !== ticket.id) ?? null)
    // Only its own form goes: an answer that arrives late never closes the form of another ticket.
    setClosing((current) => (current?.id === ticket.id ? null : current))
    setNotice(
      `Ticket da trotinete ${ticket.vehicleCode} fechado em ${ticket.repairMinutes ?? 0} min. A trotinete voltou à frota.`,
    )
  }

  /** Someone else closed the ticket meanwhile: its closing form (if open) goes, and the list is reloaded. */
  function gone(ticket: Ticket) {
    setClosing((current) => (current?.id === ticket.id ? null : current))
    setNotice(`O ticket da trotinete ${ticket.vehicleCode} já tinha sido fechado.`)
    loadTickets()
  }

  function opened(ticket: Ticket) {
    setNotice(`Ticket aberto para a trotinete ${ticket.vehicleCode}, com prazo até ${dateTime.format(new Date(ticket.dueAt))}.`)
    // A new ticket has no technician yet: the whole list shows it, ready to be assigned.
    wantMine.current = false
    setMine(false)
    loadTickets()
  }

  async function assign(ticket: Ticket, email: string) {
    setNotice(null)
    setAssignError(null)
    try {
      const assigned = await assignTicket(ticket.id, email)
      setTickets((current) => current?.map((t) => (t.id === assigned.id ? assigned : t)) ?? null)
      setNotice(`Ticket da trotinete ${ticket.vehicleCode} atribuído a ${technicianName(assigned.assignedTo)}.`)
      // Handed to someone else, it may no longer be one of "my" tickets.
      if (wantMine.current) loadTickets()
      else reloadPending()
    } catch (e) {
      if (e instanceof ApiError && (e.status === 404 || e.detail === 'ticket already closed')) {
        gone(ticket)
      } else {
        setAssignError(reason(e, `Não foi possível atribuir o ticket da trotinete ${ticket.vehicleCode}`))
        // Whoever was chosen is no longer a technician: the list of technicians is out of date.
        if (e instanceof ApiError && e.detail === 'not a technician') loadTechnicians()
      }
    }
  }

  return (
    <>
      <PageHeader
        title="Manutenção"
        lead="Tickets abertos, do prazo mais próximo para o mais distante. Os críticos têm 4 horas, os normais 24 horas."
      />
      {error && <p role="alert">{error}</p>}
      {error && !forbidden && tickets === null && (
        <button type="button" className="button button-secondary" onClick={refresh} disabled={loading}>
          Tentar de novo
        </button>
      )}
      {loading && <p role="status">A carregar os tickets…</p>}
      {notice && (
        <p role="status" tabIndex={-1} ref={noticeText}>
          {notice}
        </p>
      )}
      {tickets !== null && (
        <>
          <div className="actions">
            <button type="button" className="button button-secondary" onClick={refresh} disabled={loading}>
              Atualizar lista
            </button>
            <label className="option">
              <input type="checkbox" checked={mine} onChange={(e) => filter(e.target.checked)} />
              <span>Só os meus tickets</span>
            </label>
          </div>
          {techniciansError && <p role="alert">{techniciansError}</p>}
          {assignError && <p role="alert">{assignError}</p>}
          {tickets.length === 0 ? (
            <p className="note">{mine ? 'Não tem tickets atribuídos.' : 'Não há tickets abertos.'}</p>
          ) : (
            <div className="card table-card">
              <table data-testid="ticket-table">
                <caption>Tickets de manutenção abertos</caption>
                <thead>
                  <tr>
                    <th scope="col">Trotinete</th>
                    <th scope="col">Hub</th>
                    <th scope="col">Motivo</th>
                    <th scope="col">Prioridade</th>
                    <th scope="col">Prazo</th>
                    <th scope="col">Técnico</th>
                    <th scope="col">Ação</th>
                  </tr>
                </thead>
                <tbody>
                  {tickets.map((t) => (
                    <tr key={t.id}>
                      <td>
                        <span className="code">{t.vehicleCode}</span>
                      </td>
                      <td>{hubName(t.hubCode)}</td>
                      <td>{reasonLabel(t.reason)}</td>
                      <td>{PRIORITIES[t.priority]}</td>
                      <td>
                        {dateTime.format(new Date(t.dueAt))}
                        {t.overdue && (
                          <>
                            {' '}
                            · <strong>Em atraso</strong>
                          </>
                        )}
                      </td>
                      <td>
                        {technicians.length > 0 ? (
                          // Keyed by the assignment, so the choice starts over when someone else changes it.
                          <AssignControl
                            key={`${t.id}:${t.assignedTo ?? ''}`}
                            ticket={t}
                            technicians={technicians}
                            onAssign={assign}
                          />
                        ) : (
                          technicianName(t.assignedTo)
                        )}
                      </td>
                      <td>
                        <button
                          type="button"
                          className="button button-secondary"
                          aria-label={`Fechar o ticket da trotinete ${t.vehicleCode}`}
                          disabled={sending}
                          onClick={(e) => startClosing(t, e.currentTarget)}
                        >
                          Fechar
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
      {closing && (
        <CloseTicketForm
          key={closing.id}
          ticket={closing}
          onClosed={closed}
          onGone={() => gone(closing)}
          onCancel={cancelClosing}
          onSending={setSending}
        />
      )}
      {tickets !== null && <OpenTicketForm onOpened={opened} />}
    </>
  )
}

type AssignControlProps = {
  ticket: Ticket
  technicians: Technician[]
  onAssign: (ticket: Ticket, email: string) => Promise<void>
}

/** Choosing a technician only selects; the button assigns, so moving through the list changes nothing by itself. */
function AssignControl({ ticket, technicians, onAssign }: AssignControlProps) {
  const [choice, setChoice] = useState(ticket.assignedTo ?? '')
  const [busy, setBusy] = useState(false)
  const unknownAssignee = ticket.assignedTo !== null && !technicians.some((t) => t.email === ticket.assignedTo)
  // A choice that left the list (no longer a technician) goes back to the ticket's own technician.
  const value =
    choice === ticket.assignedTo || technicians.some((t) => t.email === choice) ? choice : (ticket.assignedTo ?? '')

  async function assign() {
    setBusy(true)
    try {
      await onAssign(ticket, value)
    } finally {
      setBusy(false)
    }
  }

  return (
    // "form" gives the select the same look as the ones in the forms.
    <div className="form">
      <select
        aria-label={`Técnico do ticket da trotinete ${ticket.vehicleCode}`}
        value={value}
        onChange={(e) => setChoice(e.target.value)}
      >
        {ticket.assignedTo === null && (
          <option value="" disabled>
            Sem técnico
          </option>
        )}
        {unknownAssignee && <option value={ticket.assignedTo ?? ''}>{ticket.assignedTo}</option>}
        {technicians.map((t) => (
          <option key={t.email} value={t.email}>
            {t.name}
          </option>
        ))}
      </select>
      <button
        type="button"
        className="button button-secondary"
        aria-label={`Atribuir o ticket da trotinete ${ticket.vehicleCode}`}
        disabled={busy || !value || value === ticket.assignedTo}
        onClick={() => void assign()}
      >
        Atribuir
      </button>
    </div>
  )
}

type CloseTicketFormProps = {
  ticket: Ticket
  onClosed: (ticket: Ticket) => void
  onGone: () => void
  onCancel: () => void
  onSending: (sending: boolean) => void
}

function CloseTicketForm({ ticket, onClosed, onGone, onCancel, onSending }: CloseTicketFormProps) {
  const [intervention, setIntervention] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const input = useRef<HTMLInputElement>(null)

  // The form opens below the table: the keyboard focus goes straight to the field.
  useEffect(() => input.current?.focus(), [])

  async function submit(event: FormEvent) {
    event.preventDefault()
    const done = intervention.trim()
    if (!done) return
    setError(null)
    setSubmitting(true)
    onSending(true)
    try {
      onClosed(await closeTicket(ticket.id, done))
    } catch (e) {
      if (e instanceof ApiError && (e.status === 404 || e.detail === 'ticket already closed')) onGone()
      else setError(reason(e, 'Não foi possível fechar o ticket'))
    } finally {
      setSubmitting(false)
      onSending(false)
    }
  }

  return (
    <form className="card form" onSubmit={submit} noValidate aria-labelledby="close-ticket">
      <h2 id="close-ticket">Fechar o ticket da trotinete {ticket.vehicleCode}</h2>
      <p>
        {reasonLabel(ticket.reason)}, aberto a {dateTime.format(new Date(ticket.openedAt))}.
      </p>
      <label htmlFor="intervention">Intervenção feita</label>
      <input
        id="intervention"
        ref={input}
        required
        maxLength={255}
        readOnly={submitting}
        value={intervention}
        onChange={(e) => setIntervention(e.target.value)}
      />
      {error && <p role="alert">{error}</p>}
      <p id="close-hint" className="hint">
        Descreva o que foi feito, por exemplo "Bateria trocada". A trotinete volta a ficar disponível no hub.
      </p>
      <div className="actions">
        <button
          type="submit"
          className="button"
          aria-describedby="close-hint"
          disabled={submitting || !intervention.trim()}
        >
          Fechar ticket
        </button>
        <button type="button" className="button button-secondary" disabled={submitting} onClick={onCancel}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

/** SCRUM-36: the operator opens a ticket by hand; the scooter goes to maintenance (after the trip, if in use). */
function OpenTicketForm({ onOpened }: { onOpened: (ticket: Ticket) => void }) {
  const [code, setCode] = useState('')
  const [what, setWhat] = useState('')
  const [priority, setPriority] = useState<TicketPriority>('NORMAL')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    const vehicleCode = code.trim().toUpperCase()
    const text = what.trim()
    if (!vehicleCode || !text) return
    setError(null)
    setSubmitting(true)
    try {
      const ticket = await openTicket(vehicleCode, text, priority)
      setCode('')
      setWhat('')
      setPriority('NORMAL')
      onOpened(ticket)
    } catch (e) {
      setError(
        e instanceof ApiError && e.status === 404
          ? `Não existe nenhuma trotinete ${vehicleCode}.`
          : reason(e, 'Não foi possível abrir o ticket'),
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="card form" onSubmit={submit} noValidate aria-labelledby="open-ticket">
      <h2 id="open-ticket">Abrir um ticket</h2>
      <label htmlFor="ticket-scooter">Trotinete</label>
      <input
        id="ticket-scooter"
        required
        maxLength={32}
        placeholder="SC-001"
        value={code}
        onChange={(e) => setCode(e.target.value)}
      />
      <label htmlFor="ticket-reason">O que se passa</label>
      <input id="ticket-reason" required maxLength={100} value={what} onChange={(e) => setWhat(e.target.value)} />
      <label htmlFor="ticket-priority">Prioridade</label>
      <select
        id="ticket-priority"
        value={priority}
        onChange={(e) => setPriority(e.target.value as TicketPriority)}
      >
        <option value="NORMAL">Normal: resolver em 24 horas</option>
        <option value="CRITICAL">Crítica: resolver em 4 horas</option>
      </select>
      {error && <p role="alert">{error}</p>}
      <p id="open-hint" className="hint">
        A trotinete passa a manutenção; se estiver numa viagem, passa quando a viagem terminar.
      </p>
      <button
        type="submit"
        className="button"
        aria-describedby="open-hint"
        disabled={submitting || !code.trim() || !what.trim()}
      >
        Abrir ticket
      </button>
    </form>
  )
}
