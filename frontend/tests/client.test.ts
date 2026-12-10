import {
  AxiosError,
  AxiosHeaders,
  type AxiosAdapter,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios';
import { apiClient, onSessionExpired, toAppError, tokenStore } from '../src/api/client';

type Reply = { status: number; data?: unknown };

/** Fake transport: answers each call from a handler and records what was sent. */
function fakeServer(handler: (config: InternalAxiosRequestConfig) => Reply) {
  const calls: { url?: string; auth?: string }[] = [];
  const adapter: AxiosAdapter = async (config) => {
    calls.push({ url: config.url, auth: config.headers.get('Authorization')?.toString() });
    const { status, data } = handler(config);
    const response: AxiosResponse = { status, statusText: '', headers: {}, config, data };
    if (status >= 400) throw new AxiosError('failed', String(status), config, null, response);
    return response;
  };
  apiClient.defaults.adapter = adapter;
  return calls;
}

const session = (token: string) => ({
  accessToken: token,
  tokenType: 'Bearer',
  expiresIn: 3600,
  user: { id: 1, fullName: 'A', email: 'a@tvti.local', role: 'ADMIN', active: true, lastLoginAt: null },
});

afterEach(() => {
  tokenStore.set(null);
  onSessionExpired(null);
});

describe('api client', () => {
  it('attaches the access token from memory', async () => {
    tokenStore.set('token-1');
    const calls = fakeServer(() => ({ status: 200, data: {} }));

    await apiClient.get('/auth/me');

    expect(calls[0]?.auth).toBe('Bearer token-1');
  });

  it('on 401 refreshes once and retries the request with the new token', async () => {
    tokenStore.set('expired');
    const calls = fakeServer((config) => {
      if (config.url === '/auth/refresh') return { status: 200, data: session('fresh') };
      const auth = config.headers.get('Authorization');
      return auth === 'Bearer fresh' ? { status: 200, data: { ok: true } } : { status: 401 };
    });

    const res = await apiClient.get('/users');

    expect(res.data).toEqual({ ok: true });
    expect(calls.map((c) => c.url)).toEqual(['/users', '/auth/refresh', '/users']);
    expect(tokenStore.get()).toBe('fresh');
  });

  it('clears the token and reports session expiry when refresh fails', async () => {
    tokenStore.set('expired');
    const expired = vi.fn();
    onSessionExpired(expired);
    fakeServer(() => ({ status: 401, data: { code: 'UNAUTHORIZED' } }));

    await expect(apiClient.get('/users')).rejects.toBeInstanceOf(AxiosError);

    expect(expired).toHaveBeenCalledTimes(1);
    expect(tokenStore.get()).toBeNull();
  });

  it('does not try to refresh when the login call itself returns 401', async () => {
    const calls = fakeServer(() => ({ status: 401, data: { code: 'UNAUTHORIZED' } }));

    await expect(apiClient.post('/auth/login', {})).rejects.toBeInstanceOf(AxiosError);

    expect(calls.map((c) => c.url)).toEqual(['/auth/login']);
  });
});

describe('toAppError', () => {
  const config = { headers: new AxiosHeaders() } as InternalAxiosRequestConfig;
  const withBody = (status: number, data: unknown) =>
    new AxiosError('x', String(status), config, null, {
      status,
      statusText: '',
      headers: {},
      config,
      data,
    });

  it('maps a known backend code to friendly text', () => {
    expect(toAppError(withBody(409, { code: 'COPY_NOT_AVAILABLE' }))).toEqual({
      code: 'COPY_NOT_AVAILABLE',
      message: 'This copy is not available.',
      status: 409,
    });
  });

  it('falls back to UNKNOWN for an unrecognised code', () => {
    expect(toAppError(withBody(500, { code: 'SOMETHING_NEW' })).code).toBe('UNKNOWN');
  });

  it('reports a network error when there is no response', () => {
    expect(toAppError(new AxiosError('Network Error', 'ERR_NETWORK', config)).code).toBe('NETWORK');
  });
});
