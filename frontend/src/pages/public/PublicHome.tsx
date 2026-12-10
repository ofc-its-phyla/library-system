import { Link } from 'react-router';
import { strings } from '../../lib/strings';

export function PublicHome() {
  return (
    <main className="mx-auto max-w-xl p-6">
      <h1 className="text-3xl font-semibold text-primary">{strings.publicHome.title}</h1>
      <p className="mt-2 text-gray-700">{strings.publicHome.subtitle}</p>
      <Link to="/login" className="mt-6 inline-block font-medium text-primary underline">
        {strings.publicHome.staffLogin}
      </Link>
    </main>
  );
}
