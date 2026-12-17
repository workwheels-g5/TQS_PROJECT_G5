import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/AuthContext'
import { ScooterMark } from '../components/ScooterMark'

export function Layout() {
  const { isAuthenticated, logout } = useAuth()
  return (
    <>
      <a className="skip-link" href="#content">
        Saltar para o conteúdo
      </a>
      <header className="site-header">
        <div className="site-header-inner">
          <Link to="/" className="brand">
            <ScooterMark className="brand-mark" />
            WorkWheels
          </Link>
          <nav aria-label="Principal">
            <NavLink to="/" end>
              Hubs
            </NavLink>
            <NavLink to="/reserve">Reservar</NavLink>
            <NavLink to="/trip">Viagem</NavLink>
            {isAuthenticated && <NavLink to="/maintenance">Manutenção</NavLink>}
          </nav>
          {isAuthenticated ? (
            <button type="button" className="session-action" onClick={logout}>
              Terminar sessão
            </button>
          ) : (
            <Link to="/login" className="session-action">
              Entrar
            </Link>
          )}
        </div>
      </header>
      <main id="content" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="site-footer">
        <p>Trotinetes elétricas da Altamar Industrial</p>
      </footer>
    </>
  )
}
