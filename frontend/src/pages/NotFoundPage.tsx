import { Link } from 'react-router'
import { PageHeader } from '../components/PageHeader'
import { ScooterMark } from '../components/ScooterMark'

export function NotFoundPage() {
  return (
    <>
      <PageHeader title="Página não encontrada" lead="Este endereço não existe ou mudou de sítio." />
      <section className="card empty" aria-label="O que pode fazer">
        <ScooterMark className="empty-mark" />
        <p>Veja onde estão os hubs do complexo e siga a partir daí.</p>
        <Link to="/" className="button">
          Voltar aos hubs
        </Link>
      </section>
    </>
  )
}
