import { useEffect, useState } from 'react'

type Hub = { id: number; code: string; name: string; capacity: number }

export default function App() {
  const [hubs, setHubs] = useState<Hub[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    fetch('/api/hubs')
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`)
        return res.json() as Promise<Hub[]>
      })
      .then(setHubs)
      .catch((e: Error) => setError(e.message))
  }, [])

  return (
    <main>
      <h1>WorkWheels</h1>
      <p>Trotinetes elétricas da Altamar Industrial</p>
      <h2>Hubs</h2>
      {error && <p role="alert">Não foi possível carregar os hubs ({error}).</p>}
      <table data-testid="hub-table">
        <thead>
          <tr><th>Código</th><th>Nome</th><th>Capacidade</th></tr>
        </thead>
        <tbody>
          {hubs.map((h) => (
            <tr key={h.id}><td>{h.code}</td><td>{h.name}</td><td>{h.capacity}</td></tr>
          ))}
        </tbody>
      </table>
    </main>
  )
}
