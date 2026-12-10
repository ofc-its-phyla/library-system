import { Navigate, type RouteObject } from 'react-router';
import { AppLayout } from './components/AppLayout';
import { RequireRole } from './components/RequireRole';
import { LoginPage } from './features/auth/LoginPage';
import { ADMIN_ONLY, STAFF_ROLES } from './lib/roles';
import { strings } from './lib/strings';
import { DashboardPage } from './pages/app/DashboardPage';
import { PlaceholderPage } from './pages/app/PlaceholderPage';
import { PublicHome } from './pages/public/PublicHome';

/** All routes + role guards (CLAUDE.md section 13). */
export const routes: RouteObject[] = [
  { path: '/', element: <PublicHome /> },
  { path: '/login', element: <LoginPage /> },
  {
    path: '/app',
    element: (
      <RequireRole roles={STAFF_ROLES}>
        <AppLayout />
      </RequireRole>
    ),
    children: [
      { index: true, element: <DashboardPage /> },
      { path: 'circulation', element: <PlaceholderPage title={strings.nav.circulation} /> },
      { path: 'catalog', element: <PlaceholderPage title={strings.nav.catalog} /> },
      { path: 'members', element: <PlaceholderPage title={strings.nav.members} /> },
      { path: 'occupancy', element: <PlaceholderPage title={strings.nav.occupancy} /> },
      { path: 'reports', element: <PlaceholderPage title={strings.nav.reports} /> },
      {
        path: 'admin',
        element: <RequireRole roles={ADMIN_ONLY} />,
        children: [
          { path: 'users', element: <PlaceholderPage title={strings.nav.users} /> },
          { path: 'settings', element: <PlaceholderPage title={strings.nav.settings} /> },
          { path: 'zones', element: <PlaceholderPage title={strings.nav.zones} /> },
          { path: 'devices', element: <PlaceholderPage title={strings.nav.devices} /> },
          { path: 'audit', element: <PlaceholderPage title={strings.nav.audit} /> },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
];
