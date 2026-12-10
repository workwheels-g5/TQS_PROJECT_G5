import { api } from './client'

export type VehicleStatus = 'AVAILABLE' | 'INACTIVE' | 'RESERVED' | 'IN_USE' | 'MAINTENANCE' | 'RETIRED'

/** Same shape as the backend's VehicleDto. */
export type Vehicle = { id: number; code: string; hubCode: string | null; status: VehicleStatus; batteryLevel: number }

/**
 * Contract proposed to SCRUM-29 (see available scooters per hub): GET /api/hubs/{id}/vehicles → the scooters
 * an employee can take there (AVAILABLE, battery ≥ 20 %).
 */
export const listAvailableVehicles = (hubId: number) => api<Vehicle[]>(`/hubs/${hubId}/vehicles`)
