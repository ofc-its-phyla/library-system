import { screen } from '@testing-library/react';
import { renderApp, signedInAs } from './renderApp';

describe('route guards', () => {
  it('sends an anonymous visitor from /app to the login page', async () => {
    const { router } = renderApp('/app');

    expect(await screen.findByRole('heading', { name: 'Staff login' })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('shows a loading state while the session is being restored', () => {
    renderApp('/app', { status: 'loading' });

    expect(screen.getByRole('status')).toHaveTextContent('Loading');
  });

  it('lets a librarian open the dashboard', async () => {
    renderApp('/app', signedInAs('LIBRARIAN'));

    expect(await screen.findByRole('heading', { name: 'Welcome, Dev Librarian' })).toBeInTheDocument();
  });

  it('blocks a librarian from an admin-only page', async () => {
    renderApp('/app/admin/users', signedInAs('LIBRARIAN'));

    expect(await screen.findByRole('heading', { name: 'Not allowed' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Users' })).not.toBeInTheDocument();
  });

  it('lets an admin open an admin-only page', async () => {
    renderApp('/app/admin/users', signedInAs('ADMIN'));

    expect(await screen.findByRole('heading', { name: 'Users' })).toBeInTheDocument();
  });

  it('redirects a logged-in user away from the login page', async () => {
    const { router } = renderApp('/login', signedInAs('ADMIN'));

    expect(await screen.findByRole('heading', { name: 'Welcome, Dev Admin' })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/app');
  });
});
