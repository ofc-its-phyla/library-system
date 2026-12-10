import { render } from '@testing-library/react';
import { useState } from 'react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import type { User } from '../src/api/types';
import { AuthContext, type AuthContextValue } from '../src/hooks/authContext';
import type { Role } from '../src/lib/roles';
import { routes } from '../src/routes';

export function makeUser(role: Role): User {
  return {
    id: 1,
    fullName: role === 'ADMIN' ? 'Dev Admin' : 'Dev Librarian',
    email: `${role.toLowerCase()}@tvti.local`,
    role,
    active: true,
    lastLoginAt: null,
  };
}

/**
 * Renders the real routes at `path` with a fake auth state (no backend needed).
 * Like AuthProvider, a successful login() stores the returned user.
 */
export function renderApp(path: string, auth: Partial<AuthContextValue> = {}) {
  const fakeLogin = auth.login ?? vi.fn();
  const fakeLogout = auth.logout ?? vi.fn().mockResolvedValue(undefined);
  const router = createMemoryRouter(routes, { initialEntries: [path] });

  function FakeAuthProvider() {
    const [user, setUser] = useState<User | null>(auth.user ?? null);
    const value: AuthContextValue = {
      user,
      status: auth.status ?? (user ? 'authenticated' : 'anonymous'),
      login: async (email, password) => {
        const loggedIn = await fakeLogin(email, password);
        setUser(loggedIn);
        return loggedIn;
      },
      logout: async () => {
        await fakeLogout();
        setUser(null);
      },
    };
    return (
      <AuthContext.Provider value={value}>
        <RouterProvider router={router} />
      </AuthContext.Provider>
    );
  }

  render(<FakeAuthProvider />);
  return { router };
}

export function signedInAs(role: Role): Partial<AuthContextValue> {
  return { user: makeUser(role), status: 'authenticated' };
}
