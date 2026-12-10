import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from 'axios';
import { makeUser, renderApp } from './renderApp';

function apiError(status: number, code: string): AxiosError {
  const config = { headers: new AxiosHeaders() } as InternalAxiosRequestConfig;
  return new AxiosError('failed', String(status), config, null, {
    status,
    statusText: '',
    headers: {},
    config,
    data: { status, code, message: 'server text', path: '/api/auth/login', timestamp: '' },
  });
}

describe('login page', () => {
  it('shows validation messages and does not call login for an empty form', async () => {
    const login = vi.fn();
    renderApp('/login', { login });

    await userEvent.click(await screen.findByRole('button', { name: 'Log in' }));

    expect(await screen.findByText('Enter a valid email address.')).toBeInTheDocument();
    expect(screen.getByText('Enter your password.')).toBeInTheDocument();
    expect(login).not.toHaveBeenCalled();
  });

  it('logs in and goes to the dashboard', async () => {
    const login = vi.fn().mockResolvedValue(makeUser('LIBRARIAN'));
    const { router } = renderApp('/login', { login });

    await userEvent.type(await screen.findByLabelText('Email'), 'librarian@tvti.local');
    await userEvent.type(screen.getByLabelText('Password'), 'Librarian123!');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(login).toHaveBeenCalledWith('librarian@tvti.local', 'Librarian123!');
    await waitFor(() => expect(router.state.location.pathname).toBe('/app'));
  });

  it('shows the friendly message for a locked account', async () => {
    const login = vi.fn().mockRejectedValue(apiError(423, 'ACCOUNT_LOCKED'));
    renderApp('/login', { login });

    await userEvent.type(await screen.findByLabelText('Email'), 'admin@tvti.local');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-pass');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Too many failed logins. Try again in 15 minutes.',
    );
  });
});
