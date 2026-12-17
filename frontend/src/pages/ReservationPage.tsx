import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { listHubs, type Hub } from '../api/hubs'
import { cancelReservation, getActiveReservation, reserveScooter, type Reservation } from '../api/reservations'
import { startTrip } from '../api/trips'
import { PageHeader } from '../components/PageHeader'
import { reason } from './reasons'
import { SafetyChecklist } from './SafetyChecklist'
import { ScooterPicker } from './ScooterPicker'

/** The backend frees overdue scooters every 10 seconds; after the 10 minutes ask it until the reservation is gone. */
const EXPIRY_POLL_MS = 5_000

/** R6: how long a reservation lasts, only to draw the countdown bar. */
const HOLD_SECONDS = 600

const time = new Intl.DateTimeFormat('pt-PT', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Lisbon' })

/** SCRUM-30: reserve a scooter for 10 minutes and start the trip on it. */
export function ReservationPage() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [hubsError, setHubsError] = useState<string | null>(null)
  const [reservation, setReservation] = useState<Reservation | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  // While loading or after a failure nothing can be reserved: there may be an active reservation already.
  const [resume, setResume] = useState<'loading' | 'failed' | 'done'>('loading')

  const resumeReservation = useCallback(() => {
    setResume('loading')
    getActiveReservation()
      .then((found) => {
        setReservation(found)
        setResume('done')
      })
      .catch(() => setResume('failed'))
  }, [])

  useEffect(() => {
    listHubs()
      .then(setHubs)
      .catch((e: Error) => setHubsError(e.message))
    resumeReservation()
  }, [resumeReservation])

  const onReserved = useCallback((made: Reservation) => {
    setNotice(null)
    setReservation(made)
  }, [])

  const onExpired = useCallback(() => {
    setReservation(null)
    setNotice('A sua reserva expirou e a trotinete voltou a ficar disponível.')
  }, [])

  const onCancelled = useCallback(() => {
    setReservation(null)
    setNotice('Reserva cancelada. A trotinete voltou a ficar disponível.')
  }, [])

  return (
    <>
      <PageHeader title="Reservar" lead="Guarde uma trotinete por 10 minutos e siga para o hub." />
      {hubsError && <p role="alert">Não foi possível carregar os hubs ({hubsError}).</p>}
      {resume === 'loading' && <p role="status">A procurar a sua reserva…</p>}
      {resume === 'failed' && (
        <>
          <p role="alert">Não foi possível saber se tem uma reserva ativa. Verifique a ligação e tente de novo.</p>
          <button type="button" className="button button-secondary" onClick={resumeReservation}>
            Tentar de novo
          </button>
        </>
      )}
      {notice && <p role="status">{notice}</p>}
      {resume === 'done' && reservation === null && <ReserveForm hubs={hubs} onReserved={onReserved} />}
      {resume === 'done' && reservation !== null && (
        <ActiveReservation
          key={reservation.id}
          reservation={reservation}
          onExpired={onExpired}
          onCancelled={onCancelled}
        />
      )}
    </>
  )
}

function ReserveForm({ hubs, onReserved }: { hubs: Hub[]; onReserved: (reservation: Reservation) => void }) {
  const [vehicleId, setVehicleId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (vehicleId === null) return
    setError(null)
    setSubmitting(true)
    try {
      onReserved(await reserveScooter(vehicleId))
    } catch (e) {
      setError(reason(e, 'Não foi possível reservar a trotinete'))
      setSubmitting(false)
    }
  }

  return (
    <form className="card form" onSubmit={submit} noValidate aria-labelledby="reserve-scooter">
      <h2 id="reserve-scooter">Reservar uma trotinete</h2>
      <ScooterPicker hubs={hubs} vehicleId={vehicleId} onPick={setVehicleId} onError={setError} />
      {error && <p role="alert">{error}</p>}
      <p id="reserve-hint" className="hint">
        Escolha uma trotinete. Fica guardada para si durante 10 minutos.
      </p>
      <button
        type="submit"
        className="button"
        aria-describedby="reserve-hint"
        disabled={submitting || vehicleId === null}
      >
        Reservar
      </button>
    </form>
  )
}

type ActiveReservationProps = { reservation: Reservation; onExpired: () => void; onCancelled: () => void }

function ActiveReservation({ reservation, onExpired, onCancelled }: ActiveReservationProps) {
  const navigate = useNavigate()
  const secondsLeft = useSecondsUntil(reservation.expiresAt)
  const [checklistConfirmed, setChecklistConfirmed] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const overdue = secondsLeft === 0

  // The backend decides when the reservation is over: this clock may be wrong.
  useEffect(() => {
    if (!overdue) return
    let stopped = false
    const check = () =>
      getActiveReservation()
        .then((found) => {
          if (!stopped && found?.id !== reservation.id) onExpired()
        })
        .catch(() => undefined) // asked again in a few seconds
    void check()
    const timer = setInterval(() => void check(), EXPIRY_POLL_MS)
    return () => {
      stopped = true
      clearInterval(timer)
    }
  }, [overdue, reservation.id, onExpired])

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await startTrip(reservation.vehicleId, checklistConfirmed)
      // The trip page finds the trip that has just started and lets the employee end it.
      await navigate('/trip')
    } catch (e) {
      setError(reason(e, 'Não foi possível iniciar a viagem'))
      setSubmitting(false)
    }
  }

  async function cancel() {
    setError(null)
    setSubmitting(true)
    try {
      await cancelReservation(reservation.id)
      onCancelled()
    } catch (e) {
      setError(reason(e, 'Não foi possível cancelar a reserva'))
      setSubmitting(false)
    }
  }

  return (
    <section className="card" aria-labelledby="active-reservation">
      <h2 id="active-reservation">Reserva ativa</h2>
      <p>
        Trotinete <strong>{reservation.vehicleCode}</strong>, guardada para si até às{' '}
        {time.format(new Date(reservation.expiresAt))}.
      </p>
      {overdue ? (
        <p>O tempo da reserva terminou.</p>
      ) : (
        <div className="countdown">
          <p>
            Tempo restante{' '}
            <span role="timer" aria-label="Tempo restante">
              {minutesAndSeconds(secondsLeft)}
            </span>
          </p>
          <span className="meter" aria-hidden="true">
            <span style={{ width: `${Math.min(100, (secondsLeft / HOLD_SECONDS) * 100)}%` }} />
          </span>
        </div>
      )}
      <form className="form" onSubmit={submit} noValidate>
        <SafetyChecklist onChange={setChecklistConfirmed} />
        {error && <p role="alert">{error}</p>}
        <p id="ride-hint" className="hint">
          Confirme os três pontos da checklist para iniciar a viagem.
        </p>
        <div className="actions">
          <button
            type="submit"
            className="button"
            aria-describedby="ride-hint"
            disabled={submitting || !checklistConfirmed}
          >
            Iniciar viagem
          </button>
          <button type="button" className="button button-secondary" disabled={submitting} onClick={() => void cancel()}>
            Cancelar reserva
          </button>
        </div>
      </form>
    </section>
  )
}

function minutesAndSeconds(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}

/** Whole seconds until the instant, updated every second; 0 once it has passed. */
function useSecondsUntil(instant: string): number {
  const left = useCallback(() => Math.max(0, Math.ceil((Date.parse(instant) - Date.now()) / 1000)), [instant])
  const [seconds, setSeconds] = useState(left)
  useEffect(() => {
    const timer = setInterval(() => setSeconds(left()), 1000)
    return () => clearInterval(timer)
  }, [left])
  return seconds
}
