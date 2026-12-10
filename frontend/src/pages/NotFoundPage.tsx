import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <>
      <h1>Página não encontrada</h1>
      <p>
        <Link to="/">Voltar aos hubs</Link>
      </p>
    </>
  )
}
