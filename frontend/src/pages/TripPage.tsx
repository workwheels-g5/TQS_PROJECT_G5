import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import { listHubs, type Hub } from '../api/hubs'
import { endTrip, getActiveTrip, startTrip, type NearbyHub, type Trip } from '../api/trips'
import { PageHeader } from '../components/PageHeader'
import { reason } from './reasons'
import { SafetyChecklist } from './SafetyChecklist'
import { ScooterPicker } from './ScooterPicker'

const time = new Intl.DateTimeFormat('pt-PT', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Lisbon' })

/** SCRUM-31: start a trip (without reservation) and end it at a hub with free space; SCRUM-192: of the logged-in employee. */
export function TripPage() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [hubsError, setHubsError] = useState<string | null>(null)
  const [trip, setTrip] = useState<Trip | null>(null)
  // Asking the backend for the employee's active trip: while loading or after a failure, no new trip can be started.
  const [resume, setResume] = useState<'loading' | 'failed' | 'done'>('loading')

  const resumeTrip = useCallback(() => {
    setResume('loading')
    getActiveTrip()
      .then((found) => {
        if (found) setTrip(found)
        setResume('done')
      })
      .catch(() => setResume('failed'))
  }, [])

  useEffect(() => {
    listHubs()
      .then(setHubs)
      .catch((e: Error) => setHubsError(e.message))
    resumeTrip()
  }, [resumeTrip])

  const hubName = (code: string | null) => hubs.find((h) => h.code === code)?.name ?? code ?? '—'

  return (
    <>
      <PageHeader title="Viagem" lead="Inicie uma viagem agora e termine-a em qualquer hub com lugar." />
      {hubsError && <p role="alert">Não foi possível carregar os hubs ({hubsError}).</p>}
      {resume === 'loading' && <p role="status">A recuperar a viagem em curso…</p>}
      {resume === 'failed' && (
        <>
          <p role="alert">Não foi possível recuperar a viagem em curso. Verifique a ligação e tente de novo.</p>
          <button type="button" className="button button-secondary" onClick={resumeTrip}>
            Tentar de novo
          </button>
        </>
      )}
      {resume === 'done' && trip === null && <StartTripForm hubs={hubs} onStarted={setTrip} />}
      {trip?.status === 'ACTIVE' && <ActiveTrip trip={trip} hubs={hubs} hubName={hubName} onEnded={setTrip} />}
      {trip?.status === 'COMPLETED' && (
        <section className="card" aria-labelledby="trip-ended">
          <h2 id="trip-ended">Viagem terminada</h2>
          <p>
            Deixou a trotinete <strong>{trip.vehicleCode}</strong> em {hubName(trip.endHubCode)}. Duração:{' '}
            {minutesBetween(trip.startedAt, trip.endedAt)} min.
          </p>
          <button type="button" className="button" onClick={() => setTrip(null)}>
            Nova viagem
          </button>
        </section>
      )}
    </>
  )
}

function minutesBetween(start: string, end: string | null): number {
  if (!end) return 0
  return Math.round((Date.parse(end) - Date.parse(start)) / 60_000)
}

function StartTripForm({ hubs, onStarted }: { hubs: Hub[]; onStarted: (trip: Trip) => void }) {
  const [vehicleId, setVehicleId] = useState<number | null>(null)
  const [checklistConfirmed, setChecklistConfirmed] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (vehicleId === null) return
    setError(null)
    setSubmitting(true)
    try {
      onStarted(await startTrip(vehicleId, checklistConfirmed))
    } catch (e) {
      setError(reason(e, 'Não foi possível iniciar a viagem'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="card form" onSubmit={submit} noValidate aria-labelledby="start-trip">
      <h2 id="start-trip">Iniciar uma viagem</h2>
      <ScooterPicker hubs={hubs} vehicleId={vehicleId} onPick={setVehicleId} onError={setError} />
      <SafetyChecklist onChange={setChecklistConfirmed} />
      {error && <p role="alert">{error}</p>}
      <p id="start-hint" className="hint">
        Escolha uma trotinete e confirme os três pontos da checklist para iniciar.
      </p>
      <button
        type="submit"
        className="button"
        aria-describedby="start-hint"
        disabled={submitting || vehicleId === null || !checklistConfirmed}
      >
        Iniciar viagem
      </button>
    </form>
  )
}

type ActiveTripProps = {
  trip: Trip
  hubs: Hub[]
  hubName: (code: string | null) => string
  onEnded: (trip: Trip) => void
}

function ActiveTrip({ trip, hubs, hubName, onEnded }: ActiveTripProps) {
  const [hubId, setHubId] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [nearest, setNearest] = useState<NearbyHub[]>([])
  const [submitting, setSubmitting] = useState(false)

  async function endAt(destination: number) {
    setError(null)
    setNearest([])
    setSubmitting(true)
    try {
      onEnded(await endTrip(trip.id, destination))
    } catch (e) {
      if (e instanceof ApiError && e.detail === 'hub full') {
        const full = hubs.find((h) => h.id === destination)?.name ?? 'escolhido'
        setError(`O hub ${full} está cheio. Escolha um dos hubs com lugar mais próximos.`)
        setNearest((e.problem?.nearestHubs as NearbyHub[] | undefined) ?? [])
      } else {
        setError(reason(e, 'Não foi possível terminar a viagem'))
      }
    } finally {
      setSubmitting(false)
    }
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    if (hubId) void endAt(Number(hubId))
  }

  return (
    <section className="card" aria-labelledby="active-trip">
      <h2 id="active-trip">Viagem em curso</h2>
      <p>
        Trotinete <strong>{trip.vehicleCode}</strong>, desde {hubName(trip.startHubCode)} às{' '}
        {time.format(new Date(trip.startedAt))}.
      </p>
      <form className="form" onSubmit={submit} noValidate>
        <label htmlFor="end-hub">Hub de chegada</label>
        <select id="end-hub" value={hubId} onChange={(e) => setHubId(e.target.value)}>
          <option value="">Escolha um hub</option>
          {hubs.map((h) => (
            <option key={h.id} value={h.id}>
              {h.name}
            </option>
          ))}
        </select>
        {error && <p role="alert">{error}</p>}
        <button type="submit" className="button" disabled={submitting || !hubId}>
          Terminar viagem
        </button>
      </form>
      {nearest.length > 0 && (
        <ul aria-label="Hubs com lugar mais próximos" className="nearest-hubs">
          {nearest.map((h) => (
            <li key={h.id}>
              <span>
                {h.name}: {h.freeSlots} {h.freeSlots === 1 ? 'lugar livre' : 'lugares livres'}
                {h.distanceMetres !== null && ` a ${h.distanceMetres} m`}
              </span>{' '}
              <button
                type="button"
                className="button button-secondary"
                disabled={submitting}
                onClick={() => void endAt(h.id)}
              >
                Terminar em {h.name}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
