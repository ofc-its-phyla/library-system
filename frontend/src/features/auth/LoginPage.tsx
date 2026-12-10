import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Navigate, useLocation, useNavigate } from 'react-router';
import { toAppError } from '../../api/client';
import { Button } from '../../components/Button';
import { Logo } from '../../components/Logo';
import { useAuth } from '../../hooks/useAuth';
import { strings } from '../../lib/strings';
import { loginSchema, type LoginForm } from './loginSchema';

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? '/app';
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({ resolver: zodResolver(loginSchema) });

  if (user) {
    return <Navigate to={from} replace />;
  }

  async function onSubmit(values: LoginForm) {
    setServerError(null);
    try {
      await login(values.email, values.password);
      navigate(from, { replace: true });
    } catch (e) {
      setServerError(toAppError(e).message);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-panel p-4">
      <form
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className="w-full max-w-sm rounded border border-gray-200 bg-surface p-6"
      >
        <Logo className="mx-auto mb-4 h-32 w-32" />
        <h1 className="text-center text-2xl font-semibold text-primary">{strings.login.title}</h1>
        <p className="mt-1 text-center text-sm text-gray-700">{strings.login.subtitle}</p>

        {serverError && (
          <p role="alert" className="mt-4 rounded border border-full bg-full/10 p-3 text-sm text-gray-900">
            {serverError}
          </p>
        )}

        <label htmlFor="email" className="mt-4 block text-sm font-medium">
          {strings.login.email}
        </label>
        <input
          id="email"
          type="email"
          autoComplete="username"
          autoFocus
          aria-invalid={errors.email ? true : undefined}
          className="mt-1 w-full rounded border border-gray-300 px-3 py-2 focus:border-primary focus:outline-none"
          {...register('email')}
        />
        {errors.email && <p className="mt-1 text-sm text-full">{errors.email.message}</p>}

        <label htmlFor="password" className="mt-4 block text-sm font-medium">
          {strings.login.password}
        </label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          aria-invalid={errors.password ? true : undefined}
          className="mt-1 w-full rounded border border-gray-300 px-3 py-2 focus:border-primary focus:outline-none"
          {...register('password')}
        />
        {errors.password && <p className="mt-1 text-sm text-full">{errors.password.message}</p>}

        <Button type="submit" disabled={isSubmitting} className="mt-6 w-full">
          {isSubmitting ? strings.login.submitting : strings.login.submit}
        </Button>
      </form>
    </main>
  );
}
