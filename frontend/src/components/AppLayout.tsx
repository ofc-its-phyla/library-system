import { Outlet, useNavigate } from 'react-router';
import { useAuth } from '../hooks/useAuth';
import { strings } from '../lib/strings';
import { Button } from './Button';
import { Sidebar } from './Sidebar';

/** Dashboard shell: left sidebar + top bar (CLAUDE.md section 13). Only rendered behind RequireRole. */
export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  if (!user) return null;

  async function handleLogout() {
    await logout();
    navigate('/login', { replace: true });
  }

  return (
    <div className="flex min-h-screen">
      <Sidebar role={user.role} />
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-end gap-4 border-b border-gray-200 bg-surface px-6 py-3">
          <span className="text-sm text-gray-700">
            {user.fullName} · {strings.roles[user.role]}
          </span>
          <Button variant="secondary" onClick={handleLogout}>
            {strings.nav.logout}
          </Button>
        </header>
        <main className="flex-1 bg-panel p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
