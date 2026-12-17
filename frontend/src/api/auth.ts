import { api } from './client'

/** Contract proposed to SCRUM-24 (employee registration and login): POST /api/auth/login → { token }. */
export type LoginResponse = { token: string }

export const login = (email: string, password: string) =>
  api<LoginResponse>('/auth/login', { method: 'POST', body: { email, password } })
