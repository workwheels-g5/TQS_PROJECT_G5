import { ApiError } from '../api/client'

/** The backend's reasons (problem detail) in words for the employee. */
const REASONS: Record<string, string> = {
  'safety checklist not confirmed': 'Confirme a checklist de segurança antes de iniciar.',
  'outside operating hours (07:00-20:00)': 'O serviço só funciona entre as 07:00 e as 20:00.',
  'battery below 20 %': 'Esta trotinete tem menos de 20 % de bateria. Escolha outra.',
  'scooter not available': 'Esta trotinete já não está disponível. Escolha outra.',
  'employee already has an active trip': 'Já tem uma viagem ativa.',
  'employee already has an active reservation': 'Já tem uma reserva ativa. Veja-a na página Reservar.',
  'department quota': 'O seu departamento já tem o máximo de trotinetes em uso. Tente mais tarde.',
  'reservations only until 19:15': 'Só é possível reservar até às 19:15.',
  'reservation not active': 'Esta reserva já não está ativa.',
  'reservation expired': 'A sua reserva expirou. Faça uma nova.',
  'trip already ended': 'Esta viagem já tinha terminado.',
  'not your trip': 'Esta viagem não é sua.',
}

export function reason(e: unknown, fallback: string): string {
  if (e instanceof ApiError && e.detail && REASONS[e.detail]) return REASONS[e.detail]
  return `${fallback} (${e instanceof Error ? e.message : 'erro desconhecido'}).`
}
