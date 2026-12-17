import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/AuthContext'

export function Layout() {
  const { isAuthenticated, logout } = useAuth()
  return (
    <>
      <a className="skip-link" href="#content">
        Saltar para o conteúdo
      </a>
      <header className="site-header">
        <Link to="/" className="brand">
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
          <button type="button" onClick={logout}>
            Terminar sessão
          </button>
        ) : (
          <Link to="/login">Entrar</Link>
        )}
      </header>
      <main id="content" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="site-footer">Trotinetes elétricas da Altamar Industrial</footer>
    </>
  )
}
