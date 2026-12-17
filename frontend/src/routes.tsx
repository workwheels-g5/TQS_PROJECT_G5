import type { RouteObject } from 'react-router'
import { RequireAuth } from './auth/RequireAuth'
import { Layout } from './layout/Layout'
import { HubsPage } from './pages/HubsPage'
import { LoginPage } from './pages/LoginPage'
import { MaintenancePage } from './pages/MaintenancePage'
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
      // Operators and admins (SCRUM-36, SCRUM-37); the backend answers 403 to anyone else.
      { path: 'maintenance', element: <RequireAuth><MaintenancePage /></RequireAuth> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
