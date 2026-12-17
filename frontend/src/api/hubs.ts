import { api } from './client'

export type Hub = { id: number; code: string; name: string; capacity: number }

export const listHubs = () => api<Hub[]>('/hubs')
