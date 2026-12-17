import { api } from './client'

export type TicketPriority = 'CRITICAL' | 'NORMAL'

export type TicketStatus = 'OPEN' | 'CLOSED'

/**
 * Same shape as the backend's TicketDto. `hubCode` is null while the scooter is on a trip; `assignedTo` is the
 * technician's email, null until the ticket is assigned.
 */
export type Ticket = {
  id: number
  vehicleId: number
  vehicleCode: string
  hubCode: string | null
  reason: string
  priority: TicketPriority
  status: TicketStatus
  openedAt: string
  dueAt: string
  overdue: boolean
  closedAt: string | null
  intervention: string | null
  repairMinutes: number | null
  assignedTo: string | null
  assignedAt: string | null
}

/** Someone tickets can be assigned to: an OPERATOR account. */
export type Technician = { name: string; email: string }

/**
 * SCRUM-36: GET /api/operator/tickets → the open tickets, least time left to the SLA deadline first (R12);
 * with `mine`, only the ones assigned to the logged-in technician.
 */
export const listOpenTickets = (mine = false) => api<Ticket[]>(`/operator/tickets${mine ? '?mine=true' : ''}`)

/** SCRUM-36: POST /api/operator/tickets → a ticket opened by hand (NORMAL 24 h, CRITICAL 4 h). */
export const openTicket = (vehicleCode: string, reason: string, priority: TicketPriority) =>
  api<Ticket>('/operator/tickets', { method: 'POST', body: { vehicleCode, reason, priority } })

/** SCRUM-36: PUT /api/operator/tickets/{id}/assignee → the ticket, now assigned to that technician. */
export const assignTicket = (id: number, technicianEmail: string) =>
  api<Ticket>(`/operator/tickets/${id}/assignee`, { method: 'PUT', body: { technicianEmail } })

/** SCRUM-36: GET /api/operator/technicians → the OPERATOR accounts, by name. */
export const listTechnicians = () => api<Technician[]>('/operator/technicians')

/** SCRUM-37: POST /api/operator/tickets/{id}/close → the closed ticket; the scooter is back in the fleet. */
export const closeTicket = (id: number, intervention: string) =>
  api<Ticket>(`/operator/tickets/${id}/close`, { method: 'POST', body: { intervention } })
