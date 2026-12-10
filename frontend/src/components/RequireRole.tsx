import type { ReactNode } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from '../hooks/useAuth';
import { hasRole, type Role } from '../lib/roles';
import { Forbidden } from './Forbidden';
import { Spinner } from './Spinner';

/**
 * Route guard. Not logged in → /login (remembering where they were going);
 * wrong role → "Not allowed". The server still checks every request.
 */
export function RequireRole({ roles, children }: { roles: readonly Role[]; children?: ReactNode }) {
  const { user, status } = useAuth();
  const location = useLocation();

  if (status === 'loading') {
    return <Spinner />;
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (!hasRole(user.role, roles)) {
    return <Forbidden />;
  }
  return children ?? <Outlet />;
}
