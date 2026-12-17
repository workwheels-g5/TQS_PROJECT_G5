import { api } from './client'

export type TripStatus = 'ACTIVE' | 'COMPLETED'

/** Same shape as the backend's TripDto (SCRUM-31). */
export type Trip = {
  id: number
  vehicleCode: string
  employeeEmail: string
  startHubCode: string | null
  endHubCode: string | null
  status: TripStatus
  startedAt: string
  endedAt: string | null
}

/** A hub with free slots, suggested when the destination is full (R7); the distance may be unknown. */
export type NearbyHub = { id: number; code: string; name: string; freeSlots: number; distanceMetres: number | null }

/** The employee is the one of the session token (SCRUM-192): the request carries no email. */
export const startTrip = (vehicleId: number, checklistConfirmed: boolean) =>
  api<Trip>('/trips', { method: 'POST', body: { vehicleId, checklistConfirmed } })

export const endTrip = (tripId: number, hubId: number) =>
  api<Trip>(`/trips/${tripId}/end`, { method: 'POST', body: { hubId } })

/** The logged-in employee's ACTIVE trip, or null when there is none (the backend answers 204). */
export const getActiveTrip = async (): Promise<Trip | null> => (await api<Trip | undefined>('/trips/active')) ?? null
