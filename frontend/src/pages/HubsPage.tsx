import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { listHubs, type Hub } from '../api/hubs'
import { PageHeader } from '../components/PageHeader'

export function HubsPage() {
  const [hubs, setHubs] = useState<Hub[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    listHubs()
      .then(setHubs)
      .catch((e: Error) => setError(e.message))
  }, [])

  return (
    <>
      <PageHeader title="Hubs" lead="Os pontos do complexo onde pode levantar e deixar uma trotinete." />
      {error && <p role="alert">Não foi possível carregar os hubs ({error}).</p>}
      {hubs === null && !error && <p role="status">A carregar os hubs…</p>}
      {hubs !== null && (
        <div className="card table-card">
          <table data-testid="hub-table">
            <caption>Hubs do complexo e respetiva capacidade</caption>
            <thead>
              <tr>
                <th scope="col">Código</th>
                <th scope="col">Nome</th>
                <th scope="col" className="number">
                  Capacidade
                </th>
              </tr>
            </thead>
            <tbody>
              {hubs.map((h) => (
                <tr key={h.id}>
                  <td>
                    <span className="code">{h.code}</span>
                  </td>
                  <td>{h.name}</td>
                  <td className="number">{h.capacity}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <div className="actions">
        <Link to="/reserve" className="button">
          Reservar uma trotinete
        </Link>
        <Link to="/trip" className="button button-secondary">
          Iniciar uma viagem
        </Link>
      </div>
    </>
  )
}
