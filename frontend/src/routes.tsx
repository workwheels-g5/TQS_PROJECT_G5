import type { RouteObject } from 'react-router'
import { Layout } from './layout/Layout'
import { HubsPage } from './pages/HubsPage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { TripPage } from './pages/TripPage'

/** Shared by the app (browser router) and the tests (memory router). New pages that need a session use <RequireAuth>. */
export const routes: RouteObject[] = [
  {
    element: <Layout />,
    children: [
      { index: true, element: <HubsPage /> },
      { path: 'login', element: <LoginPage /> },
      // Not behind <RequireAuth> yet: login does not exist (SCRUM-24); the employee types the company email.
      { path: 'trip', element: <TripPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
