import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import { listHubs, type Hub } from '../api/hubs'
import { activeTripStore, endTrip, getTrip, startTrip, type NearbyHub, type Trip } from '../api/trips'
import { listAvailableVehicles, type Vehicle } from '../api/vehicles'

/** The backend's reasons (problem detail) in words for the employee. */
const REASONS: Record<string, string> = {
  'safety checklist not confirmed': 'Confirme a checklist de segurança antes de iniciar.',
  'outside operating hours (07:00-20:00)': 'O serviço só funciona entre as 07:00 e as 20:00.',
  'battery below 20 %': 'Esta trotinete tem menos de 20 % de bateria. Escolha outra.',
  'scooter not available': 'Esta trotinete já não está disponível. Escolha outra.',
  'employee already has an active trip': 'Já tem uma viagem ativa.',
  'trip already ended': 'Esta viagem já tinha terminado.',
}

function reason(e: unknown, fallback: string): string {
  if (e instanceof ApiError && e.detail && REASONS[e.detail]) return REASONS[e.detail]
  return `${fallback} (${e instanceof Error ? e.message : 'erro desconhecido'}).`
}

const time = new Intl.DateTimeFormat('pt-PT', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Lisbon' })

/** SCRUM-31: start a trip (without reservation) and end it at a hub with free space. */
export function TripPage() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [hubsError, setHubsError] = useState<string | null>(null)
  const [trip, setTrip] = useState<Trip | null>(null)
  // Recovering the trip remembered in the tab: while loading or after a failure, no new trip can be started.
  const [resume, setResume] = useState<'loading' | 'failed' | 'done'>(() =>
    activeTripStore.get() ? 'loading' : 'done',
  )

  const resumeTrip = useCallback(() => {
    const activeId = activeTripStore.get()
    if (!activeId) return
    setResume('loading')
    getTrip(activeId)
      .then((found) => {
        if (found.status === 'ACTIVE') setTrip(found)
        else activeTripStore.set(null)
        setResume('done')
      })
      .catch((e: unknown) => {
        // Only a trip the backend does not know is forgotten; on any other error (e.g. no network) it is kept.
        if (e instanceof ApiError && e.status === 404) {
          activeTripStore.set(null)
          setResume('done')
        } else {
          setResume('failed')
        }
      })
  }, [])

  useEffect(() => {
    listHubs()
      .then(setHubs)
      .catch((e: Error) => setHubsError(e.message))
    resumeTrip()
  }, [resumeTrip])

  const hubName = (code: string | null) => hubs.find((h) => h.code === code)?.name ?? code ?? '—'

  function started(newTrip: Trip) {
    activeTripStore.set(newTrip.id)
    setTrip(newTrip)
  }

  function ended(endedTrip: Trip) {
    activeTripStore.set(null)
    setTrip(endedTrip)
  }

  return (
    <>
      <h1>Viagem</h1>
      {hubsError && <p role="alert">Não foi possível carregar os hubs ({hubsError}).</p>}
      {resume === 'loading' && <p role="status">A recuperar a viagem em curso…</p>}
      {resume === 'failed' && (
        <>
          <p role="alert">Não foi possível recuperar a viagem em curso. Verifique a ligação e tente de novo.</p>
          <button type="button" onClick={resumeTrip}>
            Tentar de novo
          </button>
        </>
      )}
      {resume === 'done' && trip === null && <StartTripForm hubs={hubs} onStarted={started} />}
      {trip?.status === 'ACTIVE' && <ActiveTrip trip={trip} hubs={hubs} hubName={hubName} onEnded={ended} />}
      {trip?.status === 'COMPLETED' && (
        <section aria-labelledby="trip-ended">
          <h2 id="trip-ended">Viagem terminada</h2>
          <p>
            Deixou a trotinete <strong>{trip.vehicleCode}</strong> em {hubName(trip.endHubCode)}. Duração:{' '}
            {minutesBetween(trip.startedAt, trip.endedAt)} min.
          </p>
          <button type="button" onClick={() => setTrip(null)}>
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

const CHECKLIST = [
  { id: 'helmet', label: 'Tenho capacete' },
  { id: 'brakes', label: 'Verifiquei os travões' },
  { id: 'onePerson', label: 'Só vai uma pessoa na trotinete' },
] as const

type CheckId = (typeof CHECKLIST)[number]['id']

function StartTripForm({ hubs, onStarted }: { hubs: Hub[]; onStarted: (trip: Trip) => void }) {
  const [email, setEmail] = useState('')
  const [hubId, setHubId] = useState('')
  const [vehicles, setVehicles] = useState<Vehicle[] | null>(null)
  const [vehicleId, setVehicleId] = useState<number | null>(null)
  const [checked, setChecked] = useState<Record<CheckId, boolean>>({ helmet: false, brakes: false, onePerson: false })
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const checklistConfirmed = CHECKLIST.every((item) => checked[item.id])

  async function chooseHub(id: string) {
    setHubId(id)
    setVehicles(null)
    setVehicleId(null)
    setError(null)
    if (!id) return
    try {
      setVehicles(await listAvailableVehicles(Number(id)))
    } catch (e) {
      setError(reason(e, 'Não foi possível carregar as trotinetes deste hub'))
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (vehicleId === null) return
    setError(null)
    setSubmitting(true)
    try {
      onStarted(await startTrip(email, vehicleId, checklistConfirmed))
    } catch (e) {
      setError(reason(e, 'Não foi possível iniciar a viagem'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="form" onSubmit={submit} noValidate aria-labelledby="start-trip">
      <h2 id="start-trip">Iniciar uma viagem</h2>
      <label htmlFor="trip-email">Email da empresa</label>
      <input
        id="trip-email"
        type="email"
        autoComplete="email"
        required
        value={email}
        onChange={(e) => setEmail(e.target.value)}
      />
      <label htmlFor="trip-hub">Hub onde está</label>
      <select id="trip-hub" value={hubId} onChange={(e) => void chooseHub(e.target.value)}>
        <option value="">Escolha um hub</option>
        {hubs.map((h) => (
          <option key={h.id} value={h.id}>
            {h.name}
          </option>
        ))}
      </select>
      {vehicles !== null && vehicles.length === 0 && <p>Não há trotinetes disponíveis neste hub.</p>}
      {vehicles !== null && vehicles.length > 0 && (
        <fieldset>
          <legend>Trotinete</legend>
          {vehicles.map((v) => (
            <label key={v.id}>
              <input
                type="radio"
                name="vehicle"
                value={v.id}
                checked={vehicleId === v.id}
                onChange={() => setVehicleId(v.id)}
              />{' '}
              {v.code} · {v.batteryLevel} % de bateria
            </label>
          ))}
        </fieldset>
      )}
      <fieldset>
        <legend>Checklist de segurança</legend>
        {CHECKLIST.map((item) => (
          <label key={item.id}>
            <input
              type="checkbox"
              checked={checked[item.id]}
              onChange={(e) => setChecked({ ...checked, [item.id]: e.target.checked })}
            />{' '}
            {item.label}
          </label>
        ))}
      </fieldset>
      {error && <p role="alert">{error}</p>}
      <p id="start-hint" className="hint">
        Escolha uma trotinete e confirme os três pontos da checklist para iniciar.
      </p>
      <button
        type="submit"
        aria-describedby="start-hint"
        disabled={submitting || !email || vehicleId === null || !checklistConfirmed}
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
    <section aria-labelledby="active-trip">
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
        <button type="submit" disabled={submitting || !hubId}>
          Terminar viagem
        </button>
      </form>
      {nearest.length > 0 && (
        <ul aria-label="Hubs com lugar mais próximos" className="nearest-hubs">
          {nearest.map((h) => (
            <li key={h.id}>
              {h.name}: {h.freeSlots} {h.freeSlots === 1 ? 'lugar livre' : 'lugares livres'}
              {h.distanceMetres !== null && ` a ${h.distanceMetres} m`}{' '}
              <button type="button" disabled={submitting} onClick={() => void endAt(h.id)}>
                Terminar em {h.name}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
