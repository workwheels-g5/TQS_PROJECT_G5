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

/** Until trips use the session token (SCRUM-192) the employee is identified by the company email. */
export const startTrip = (employeeEmail: string, vehicleId: number, checklistConfirmed: boolean) =>
  api<Trip>('/trips', { method: 'POST', body: { employeeEmail, vehicleId, checklistConfirmed } })

export const endTrip = (tripId: number, hubId: number) =>
  api<Trip>(`/trips/${tripId}/end`, { method: 'POST', body: { hubId } })

export const getTrip = (tripId: number) => api<Trip>(`/trips/${tripId}`)

const ACTIVE_TRIP_KEY = 'workwheels.activeTrip'

/** The active trip is remembered in the tab, so reloading the page does not lose it. */
export const activeTripStore = {
  get: (): number | null => {
    const id = Number(sessionStorage.getItem(ACTIVE_TRIP_KEY))
    return Number.isInteger(id) && id > 0 ? id : null
  },
  set: (tripId: number | null): void => {
    if (tripId) sessionStorage.setItem(ACTIVE_TRIP_KEY, String(tripId))
    else sessionStorage.removeItem(ACTIVE_TRIP_KEY)
  },
}
