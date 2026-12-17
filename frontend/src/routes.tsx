import type { RouteObject } from 'react-router'
import { RequireAuth } from './auth/RequireAuth'
import { Layout } from './layout/Layout'
import { HubsPage } from './pages/HubsPage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { ReservationPage } from './pages/ReservationPage'
import { TripPage } from './pages/TripPage'

/** Shared by the app (browser router) and the tests (memory router). New pages that need a session use <RequireAuth>. */
export const routes: RouteObject[] = [
  {
    element: <Layout />,
    children: [
      { index: true, element: <HubsPage /> },
      { path: 'login', element: <LoginPage /> },
      { path: 'reserve', element: <RequireAuth><ReservationPage /></RequireAuth> },
      { path: 'trip', element: <RequireAuth><TripPage /></RequireAuth> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
