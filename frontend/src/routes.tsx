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
      // Not behind <RequireAuth> yet: trips still take the company email instead of the session token (SCRUM-192).
      { path: 'trip', element: <TripPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
