import { api } from './client'

export type ReservationStatus = 'ACTIVE' | 'FULFILLED' | 'EXPIRED' | 'CANCELLED'

/** Same shape as the backend's ReservationDto (SCRUM-30). */
export type Reservation = {
  id: number
  vehicleId: number
  vehicleCode: string
  employeeEmail: string
  status: ReservationStatus
  reservedAt: string
  expiresAt: string
}

/** Holds the scooter for the logged-in employee for 10 minutes (R6). */
export const reserveScooter = (vehicleId: number) =>
  api<Reservation>('/reservations', { method: 'POST', body: { vehicleId } })

/** Gives the scooter back before the trip starts. */
export const cancelReservation = (id: number) => api<Reservation>(`/reservations/${id}/cancel`, { method: 'POST' })

/** The logged-in employee's ACTIVE reservation, or null when there is none (the backend answers 204). */
export const getActiveReservation = async (): Promise<Reservation | null> =>
  (await api<Reservation | undefined>('/reservations/active')) ?? null
