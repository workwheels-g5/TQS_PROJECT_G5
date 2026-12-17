import { useRef, useState } from 'react'
import type { Hub } from '../api/hubs'
import { listAvailableVehicles, type Vehicle } from '../api/vehicles'
import { reason } from './reasons'

type Props = {
  hubs: Hub[]
  vehicleId: number | null
  onPick: (vehicleId: number | null) => void
  onError: (message: string | null) => void
}

/** The hub and one of its available scooters, for a reservation or a trip. */
export function ScooterPicker({ hubs, vehicleId, onPick, onError }: Props) {
  const [hubId, setHubId] = useState('')
  const [vehicles, setVehicles] = useState<Vehicle[] | null>(null)
  // Only the answer for the last chosen hub counts, even if an earlier one arrives after it.
  const lastHub = useRef('')

  async function chooseHub(id: string) {
    lastHub.current = id
    setHubId(id)
    setVehicles(null)
    onPick(null)
    onError(null)
    if (!id) return
    try {
      const found = await listAvailableVehicles(Number(id))
      if (lastHub.current === id) setVehicles(found)
    } catch (e) {
      if (lastHub.current === id) onError(reason(e, 'Não foi possível carregar as trotinetes deste hub'))
    }
  }

  return (
    <>
      <label htmlFor="pick-hub">Hub onde está</label>
      <select id="pick-hub" value={hubId} onChange={(e) => void chooseHub(e.target.value)}>
        <option value="">Escolha um hub</option>
        {hubs.map((h) => (
          <option key={h.id} value={h.id}>
            {h.name}
          </option>
        ))}
      </select>
      {vehicles !== null && vehicles.length === 0 && <p className="note">Não há trotinetes disponíveis neste hub.</p>}
      {vehicles !== null && vehicles.length > 0 && (
        <fieldset className="options options-grid">
          <legend>Trotinete</legend>
          {vehicles.map((v) => (
            <label key={v.id} className="option">
              <input
                type="radio"
                name="vehicle"
                value={v.id}
                checked={vehicleId === v.id}
                onChange={() => onPick(v.id)}
              />
              <span className="scooter">
                <span>
                  <strong>{v.code}</strong> · {v.batteryLevel} % de bateria
                </span>
                <span className="meter" aria-hidden="true">
                  <span style={{ width: `${v.batteryLevel}%` }} />
                </span>
              </span>
            </label>
          ))}
        </fieldset>
      )}
    </>
  )
}
