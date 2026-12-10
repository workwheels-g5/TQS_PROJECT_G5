import { useEffect, useState } from 'react'
import { listHubs, type Hub } from '../api/hubs'

export function HubsPage() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    listHubs()
      .then(setHubs)
      .catch((e: Error) => setError(e.message))
  }, [])

  return (
    <>
      <h1>Hubs</h1>
      {error && <p role="alert">Não foi possível carregar os hubs ({error}).</p>}
      <table data-testid="hub-table">
        <caption>Hubs do complexo e respetiva capacidade</caption>
        <thead>
          <tr>
            <th scope="col">Código</th>
            <th scope="col">Nome</th>
            <th scope="col">Capacidade</th>
          </tr>
        </thead>
        <tbody>
          {hubs.map((h) => (
            <tr key={h.id}>
              <td>{h.code}</td>
              <td>{h.name}</td>
              <td>{h.capacity}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  )
}
